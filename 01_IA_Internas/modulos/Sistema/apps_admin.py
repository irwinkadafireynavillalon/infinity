"""Administración de aplicaciones Android mediante ADB explícitamente autorizado."""
from __future__ import annotations

import re
import shutil
import subprocess
import tempfile
import zipfile
from pathlib import Path

from fastapi import APIRouter, HTTPException, Query
from fastapi.responses import FileResponse
from pydantic import BaseModel, Field
from starlette.background import BackgroundTask

router = APIRouter()


class AppAction(BaseModel):
    package: str = Field(min_length=3, max_length=255)
    action: str
    device_id: str = "auto"
    confirm: bool = False


class PermissionAction(BaseModel):
    package: str
    permission: str
    action: str
    device_id: str = "auto"
    confirm: bool = False


class AppOpAction(BaseModel):
    package: str
    operation: str
    mode: str = "default"
    device_id: str = "auto"
    confirm: bool = False


ALLOWED_APP_OPS = {
    "RUN_IN_BACKGROUND", "RUN_ANY_IN_BACKGROUND", "WAKE_LOCK",
    "SYSTEM_ALERT_WINDOW", "GET_USAGE_STATS", "REQUEST_INSTALL_PACKAGES",
    "MANAGE_EXTERNAL_STORAGE", "POST_NOTIFICATION",
}


def _package(value: str) -> str:
    value = value.strip()
    if not re.fullmatch(r"[A-Za-z0-9_]+(?:\.[A-Za-z0-9_]+)+", value):
        raise HTTPException(status_code=422, detail="Identificador de paquete no válido.")
    return value


def _run(args: list[str], timeout: int = 10) -> dict:
    if not args or not shutil.which(args[0]):
        return {"ok": False, "detail": "ADB no está instalado."}
    try:
        p = subprocess.run(args, capture_output=True, text=True, timeout=timeout, check=False)
        return {"ok": p.returncode == 0, "code": p.returncode,
                "output": (p.stdout or p.stderr or "").strip()[:12000]}
    except (OSError, subprocess.TimeoutExpired) as exc:
        return {"ok": False, "detail": str(exc)[:1000]}


def _serial(device_id: str) -> str:
    result = _run(["adb", "devices"])
    if not result["ok"]:
        raise HTTPException(status_code=503, detail=result.get("detail") or result.get("output"))
    devices = [row.split()[0] for row in result["output"].splitlines()[1:]
               if len(row.split()) >= 2 and row.split()[1] == "device"]
    if device_id != "auto":
        if device_id not in devices:
            raise HTTPException(status_code=404, detail="El dispositivo solicitado no está autorizado por ADB.")
        return device_id
    if not devices:
        raise HTTPException(status_code=503, detail="No hay dispositivo ADB autorizado.")
    return devices[0]


def _dump(serial: str, package: str) -> str:
    result = _run(["adb", "-s", serial, "shell", "dumpsys", "package", package], 12)
    if not result["ok"]:
        raise HTTPException(status_code=502, detail=result.get("detail") or result.get("output"))
    return result["output"]


@router.get("/admin/apps/{package}/permissions")
def app_permissions(package: str, device_id: str = Query(default="auto")):
    package = _package(package)
    serial = _serial(device_id)
    dump = _dump(serial, package)
    requested, granted = [], {}
    in_requested = False
    in_runtime = False
    for line in dump.splitlines():
        value = line.strip()
        if value == "requested permissions:":
            in_requested = True
            continue
        if value == "runtime permissions:":
            in_runtime = True
            in_requested = False
            continue
        if value.endswith(":") and not value.startswith("android.permission."):
            in_requested = False
            if value != "runtime permissions:":
                in_runtime = False
        if in_requested and value.startswith("android.permission."):
            requested.append(value)
        match = re.match(r"(android\.permission\.[A-Z0-9_.]+):\s*granted=(true|false)", value)
        if in_runtime and match:
            granted[match.group(1)] = match.group(2) == "true"
    ops = _run(["adb", "-s", serial, "shell", "cmd", "appops", "get", package], 8)
    return {
        "package": package, "device_id": serial,
        "requested_permissions": [
            {"name": name, "granted": granted.get(name), "runtime_change_supported": name in granted}
            for name in sorted(set(requested))
        ],
        "special_app_ops": ops.get("output", ops.get("detail", "No disponible")),
        "note": "Los permisos de firma, sistema y algunos permisos especiales no pueden cambiarse con pm grant/revoke."
    }


@router.post("/admin/apps/permission")
def change_permission(req: PermissionAction):
    package = _package(req.package)
    permission = req.permission.strip()
    if not re.fullmatch(r"android\.permission\.[A-Z0-9_]+", permission):
        raise HTTPException(status_code=422, detail="Permiso Android no válido.")
    if req.action not in {"grant", "revoke"} or not req.confirm:
        raise HTTPException(status_code=400, detail="Acción no válida o falta confirmación.")
    serial = _serial(req.device_id)
    if permission not in _dump(serial, package):
        raise HTTPException(status_code=403, detail="La aplicación no declara este permiso.")
    result = _run(["adb", "-s", serial, "shell", "pm", req.action, package, permission], 12)
    if not result["ok"]:
        raise HTTPException(status_code=502, detail={"message": "Android rechazó el cambio.", "adb": result})
    return {"status": "updated", "package": package, "permission": permission,
            "action": req.action, "adb": result["output"]}


@router.post("/admin/apps/app-op")
def change_app_op(req: AppOpAction):
    package = _package(req.package)
    operation, mode = req.operation.strip().upper(), req.mode.strip().lower()
    if operation not in ALLOWED_APP_OPS or mode not in {"allow", "ignore", "deny", "default"}:
        raise HTTPException(status_code=422, detail="Operación AppOps o modo no permitido.")
    if not req.confirm:
        raise HTTPException(status_code=400, detail="Confirma el cambio del acceso especial.")
    serial = _serial(req.device_id)
    result = _run(["adb", "-s", serial, "shell", "cmd", "appops", "set",
                   package, operation, mode], 12)
    if not result["ok"]:
        raise HTTPException(status_code=502, detail={"message": "Android rechazó AppOps.", "adb": result})
    return {"status": "updated", "package": package, "operation": operation,
            "mode": mode, "adb": result["output"]}


@router.post("/admin/apps/action")
def app_action(req: AppAction):
    package = _package(req.package)
    if req.action not in {"force-stop", "disable", "enable", "uninstall"}:
        raise HTTPException(status_code=422, detail="Acción no permitida.")
    if not req.confirm:
        raise HTTPException(status_code=400, detail="Confirma explícitamente esta acción.")
    serial = _serial(req.device_id)
    inventory = _run(["adb", "-s", serial, "shell", "pm", "list", "packages", package], 10)
    installed_packages = {line.split(":", 1)[-1].strip() for line in inventory.get("output", "").splitlines() if line.startswith("package:")}
    if not inventory["ok"] or package not in installed_packages:
        raise HTTPException(status_code=404, detail="El paquete no está instalado o no se pudo verificar; no se ejecutó ninguna acción.")
    system_packages = _run(["adb", "-s", serial, "shell", "pm", "list", "packages", "-s"], 12)
    installed_system = {line.split(":", 1)[-1].strip() for line in system_packages.get("output", "").splitlines() if line.startswith("package:")}
    protected = {
        "android", "com.android.systemui", "com.android.settings",
        "com.android.providers.settings", "com.android.packageinstaller",
        "com.google.android.packageinstaller", "com.android.permissioncontroller",
        "com.google.android.permissioncontroller", "com.android.phone",
        "com.android.server.telecom", "com.android.providers.media",
        "com.android.providers.downloads", "com.android.launcher3",
        "com.google.android.apps.nexuslauncher", "com.miui.home",
        "com.sec.android.app.launcher", "com.motorola.launcher3",
        "com.oppo.launcher", "com.vivo.launcher", "com.huawei.android.launcher"
    }
    if not system_packages["ok"]:
        raise HTTPException(status_code=502, detail="No se pudo verificar el inventario del sistema; operación cancelada.")
    if package in protected and req.action != "enable":
        raise HTTPException(status_code=403, detail="Infinity protege este componente esencial de Android para evitar dejar el dispositivo sin interfaz, telefonía o instalador.")
    commands = {
        "force-stop": ["adb", "-s", serial, "shell", "am", "force-stop", package],
        "disable": ["adb", "-s", serial, "shell", "pm", "disable-user", "--user", "0", package],
        "enable": ["adb", "-s", serial, "shell", "pm", "enable", "--user", "0", package],
        "uninstall": ["adb", "-s", serial, "shell", "pm", "uninstall", "--user", "0", package],
    }
    result = _run(commands[req.action], 30)
    output = result.get("output", "").lower()
    success = result["ok"] and (
        req.action == "force-stop" or "success" in output or "new state:" in output
    )
    if not success:
        raise HTTPException(status_code=502, detail={
            "message": "Android no confirmó la operación; puede requerir privilegios superiores.",
            "adb": result
        })
    return {
        "status": "success", "action": req.action, "package": package,
        "device_id": serial, "scope": "user_0",
        "is_system_app": package in installed_system,
        "adb": result["output"],
        "system_app_note": (
            "En apps preinstaladas, uninstall --user 0 las retira solo del usuario; "
            "no borra el APK de la partición del sistema."
        )
    }


@router.get("/admin/apps/export")
def export_apk(package: str = Query(...), device_id: str = Query(default="auto")):
    package = _package(package)
    serial = _serial(device_id)
    result = _run(["adb", "-s", serial, "shell", "pm", "path", package], 10)
    paths = [line.split(":", 1)[1].strip() for line in result.get("output", "").splitlines()
             if line.startswith("package:")]
    if not paths:
        raise HTTPException(status_code=404, detail="No se encontraron APK para exportar.")
    temp = Path(tempfile.mkdtemp(prefix="infinity-apk-"))
    try:
        if len(paths) == 1:
            apk_path = temp / (package.replace(".", "_") + ".apk")
            pulled = _run(["adb", "-s", serial, "pull", paths[0], str(apk_path)], 60)
            if not pulled["ok"] or not apk_path.is_file():
                raise HTTPException(status_code=502, detail="No se pudo exportar APK: " + pulled.get("output", pulled.get("detail", "")))
            return FileResponse(
                apk_path, filename=apk_path.name,
                media_type="application/vnd.android.package-archive",
                background=BackgroundTask(shutil.rmtree, temp, ignore_errors=True)
            )
        archive_path = temp / (package.replace(".", "_") + ".zip")
        with zipfile.ZipFile(archive_path, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            for index, remote in enumerate(paths):
                local = temp / f"split-{index}.apk"
                pulled = _run(["adb", "-s", serial, "pull", remote, str(local)], 60)
                if not pulled["ok"] or not local.is_file():
                    raise HTTPException(status_code=502, detail="No se pudo extraer un APK: " + pulled.get("output", pulled.get("detail", "")))
                archive.write(local, arcname=Path(remote).name or f"split-{index}.apk")
        return FileResponse(
            archive_path, filename=archive_path.name, media_type="application/zip",
            background=BackgroundTask(shutil.rmtree, temp, ignore_errors=True)
        )
    except Exception:
        shutil.rmtree(temp, ignore_errors=True)
        raise


@router.get("/admin/apps/{package}/storage")
def app_storage(package: str, device_id: str = Query(default="auto")):
    package = _package(package)
    serial = _serial(device_id)
    paths = _run(["adb", "-s", serial, "shell", "pm", "path", package], 10)
    apk_paths = [line.split(":", 1)[1].strip() for line in paths.get("output", "").splitlines()
                 if line.startswith("package:")]
    dump = _dump(serial, package)
    match = re.search(r"dataDir=([^\s]+)", dump)
    data_dir = match.group(1) if match else None
    apk_sizes = []
    for apk in apk_paths:
        size = _run(["adb", "-s", serial, "shell", "du", "-k", apk], 8)
        apk_sizes.append({"path": apk, "result": size.get("output") if size["ok"] else size.get("detail", size.get("output"))})
    data_size = _run(["adb", "-s", serial, "shell", "du", "-sk", data_dir], 8) if data_dir else {"ok": False, "detail": "dataDir no disponible"}
    cache_path = data_dir.rstrip("/") + "/cache" if data_dir else None
    cache_size = _run(["adb", "-s", serial, "shell", "du", "-sk", cache_path], 8) if cache_path else {"ok": False, "detail": "cache no disponible"}
    return {
        "package": package, "device_id": serial, "apk": apk_sizes,
        "data": data_size.get("output") if data_size["ok"] else data_size.get("detail", data_size.get("output")),
        "cache": cache_size.get("output") if cache_size["ok"] else cache_size.get("detail", cache_size.get("output")),
        "note": "Android puede impedir a ADB leer el tamaño privado de datos o caché de algunas apps; esos valores se indican como no disponibles."
    }


@router.post("/admin/apps/open-special-settings")
def open_special_settings(req: AppOpAction):
    package = _package(req.package)
    key = req.operation.strip().lower()
    actions = {
        "overlay": ("android.settings.action.MANAGE_OVERLAY_PERMISSION", True),
        "usage": ("android.settings.USAGE_ACCESS_SETTINGS", False),
        "battery": ("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", True),
        "unknown_sources": ("android.settings.MANAGE_UNKNOWN_APP_SOURCES", True),
        "all_files": ("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION", True),
        "notifications": ("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS", False),
        "accessibility": ("android.settings.ACCESSIBILITY_SETTINGS", False),
    }
    if key not in actions or not req.confirm:
        raise HTTPException(status_code=400, detail="Tipo de ajuste no válido o falta confirmación.")
    serial = _serial(req.device_id)
    action, needs_package = actions[key]
    command = ["adb", "-s", serial, "shell", "am", "start", "-a", action]
    if needs_package:
        command.extend(["-d", "package:" + package])
    result = _run(command, 15)
    if not result["ok"]:
        raise HTTPException(status_code=502, detail={"message": "No se pudo abrir el ajuste de Android.", "adb": result})
    return {"status": "opened", "setting": key, "package": package,
            "action": action, "adb": result["output"],
            "note": "El usuario debe revisar y aceptar el permiso en la pantalla nativa de Android."}


@router.get("/admin/device/special-access")
def device_special_access(device_id: str = Query(default="auto")):
    serial = _serial(device_id)
    queries = {
        "accessibility_services": ["settings", "get", "secure", "enabled_accessibility_services"],
        "notification_listeners": ["settings", "get", "secure", "enabled_notification_listeners"],
        "input_methods": ["settings", "get", "secure", "enabled_input_methods"],
    }
    values = {
        key: _run(["adb", "-s", serial, "shell", *command], 8)
        for key, command in queries.items()
    }
    return {
        "device_id": serial, "special_access": values,
        "note": "Algunos accesos sensibles solo pueden cambiarse desde la pantalla de Ajustes de Android."
    }
