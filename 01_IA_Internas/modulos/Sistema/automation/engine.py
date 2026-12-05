from __future__ import annotations

import asyncio
import hashlib
import json
import shutil
import socket
import subprocess
import time
from pathlib import Path

import httpx

from modulos.Infinity.chatbot.agents.agent_embeddings import embed_texts
from modulos.Memoria.memory import add_document
from modulos.Seguridad.observability.log import record_event
from modulos.Infinity.service_manager import all_status
from modulos.Memoria.vector_store.store import add_vector

MODULOS_DIR = Path(__file__).resolve().parents[2]
BASE_DIR = Path(__file__).resolve().parents[4]
TASKS_FILE = Path(__file__).resolve().parent / "tasks.json"
OUTPUTS_DIR = MODULOS_DIR / "Media" / "outputs"
TERMUX_PACKAGES = [
    "python", "python-pip", "python-numpy", "python-pillow", "nodejs-lts",
    "ffmpeg", "sox", "libsndfile", "git", "openssl", "curl", "wget",
    "unzip", "zip", "file", "which", "openssh", "termux-api",
    "termux-services", "jq", "ripgrep", "llama-cpp", "openjdk-21",
    "gradle", "android-sdk", "android-tools", "aapt", "aapt2", "aidl",
    "apksigner", "d8", "zipalign", "clang", "cmake", "ninja", "make",
    "pkg-config", "ndk-sysroot", "gh",
]
DESTRUCTIVE_TASKS = {"cleanup_outputs", "termux_toolchain_repair"}

DEFAULT_TASKS = [
    {"id": "index_docs_rag", "name": "Indexar documentación Infinity en RAG",
     "description": "Lee archivos de documentación permitidos y actualiza su memoria textual y vectorial.",
     "last_run": None, "last_status": "pendiente"},
    {"id": "check_mcp_health", "name": "Auditoría de servicios y MCP",
     "description": "Consulta los servicios registrados y la disponibilidad del MCP externo.",
     "last_run": None, "last_status": "pendiente"},
    {"id": "cleanup_outputs", "name": "Limpiar temporales de Media mayores de 24 horas",
     "description": "Previsualiza archivos antiguos de Media/outputs y los elimina solo con confirmación.",
     "last_run": None, "last_status": "pendiente"},
    {"id": "termux_toolchain_audit", "name": "Auditar paquetes y herramientas de Termux",
     "description": "Compara los paquetes requeridos por Infinity con los instalados; no modifica el sistema.",
     "last_run": None, "last_status": "pendiente"},
    {"id": "termux_toolchain_repair", "name": "Actualizar e instalar toolchain de Termux",
     "description": "Actualiza índices, paquetes instalados e instala dependencias faltantes del toolchain Infinity.",
     "last_run": None, "last_status": "pendiente"},
]


def _load_tasks() -> list[dict]:
    if not TASKS_FILE.exists():
        _save_tasks(DEFAULT_TASKS)
        return [dict(item) for item in DEFAULT_TASKS]
    try:
        stored = json.loads(TASKS_FILE.read_text(encoding="utf-8"))
        known = {item.get("id") for item in stored if isinstance(item, dict)}
        stored.extend(dict(item) for item in DEFAULT_TASKS if item["id"] not in known)
        return stored
    except Exception:
        return [dict(item) for item in DEFAULT_TASKS]


def _save_tasks(tasks: list[dict]):
    TASKS_FILE.parent.mkdir(parents=True, exist_ok=True)
    temporary = TASKS_FILE.with_suffix(".json.tmp")
    temporary.write_text(json.dumps(tasks, indent=2, ensure_ascii=False), encoding="utf-8")
    temporary.replace(TASKS_FILE)


def list_tasks() -> list[dict]:
    return _load_tasks()


def _termux_package_inventory() -> dict:
    pkg = shutil.which("pkg")
    dpkg = shutil.which("dpkg-query")
    if not pkg or not dpkg:
        return {"available": False, "detail": "No se detectó pkg/dpkg de Termux. Esta tarea solo funciona dentro de Termux."}
    result = subprocess.run([dpkg, "-W", "-f=${binary:Package}\\n"],
                            capture_output=True, text=True, timeout=30, check=False)
    if result.returncode != 0:
        return {"available": False, "detail": (result.stderr or result.stdout)[-2000:]}
    installed = {line.strip().split(":", 1)[0] for line in result.stdout.splitlines() if line.strip()}
    missing = [name for name in TERMUX_PACKAGES if name not in installed]
    apt = shutil.which("apt-get")
    upgradable = []
    simulation = {"available": False, "detail": "apt-get no está disponible."}
    if apt:
        try:
            sim = subprocess.run([apt, "-s", "upgrade"], capture_output=True, text=True,
                                 timeout=45, check=False)
            simulation = {"available": sim.returncode == 0,
                          "detail": (sim.stderr or "")[-1000:]}
            if sim.returncode == 0:
                upgradable = [line.split()[1] for line in sim.stdout.splitlines()
                              if line.startswith("Inst ") and len(line.split()) > 1]
        except (OSError, subprocess.TimeoutExpired) as exc:
            simulation = {"available": False, "detail": str(exc)[:1000]}
    return {"available": True, "installed_count": len(installed), "required_count": len(TERMUX_PACKAGES),
            "missing": missing, "installed_required": len(TERMUX_PACKAGES) - len(missing),
            "upgradable": upgradable, "upgrade_simulation": simulation}


def _cleanup_preview() -> dict:
    cutoff = time.time() - 86400
    files = []
    total_bytes = 0
    if OUTPUTS_DIR.exists():
        for item in OUTPUTS_DIR.iterdir():
            try:
                if item.is_file() and not item.is_symlink() and item.stat().st_mtime < cutoff:
                    size = item.stat().st_size
                    total_bytes += size
                    stat = item.stat()
                    files.append({"name": item.name, "path": str(item), "size_bytes": size,
                                  "mtime_ns": stat.st_mtime_ns, "inode": stat.st_ino,
                                  "modified": time.strftime("%Y-%m-%d %H:%M:%S", time.localtime(stat.st_mtime))})
            except OSError:
                continue
    selected = files[:300]
    selected_bytes = sum(item["size_bytes"] for item in selected)
    return {"target": str(OUTPUTS_DIR), "older_than_hours": 24, "count": len(selected),
            "eligible_count": len(files), "total_bytes": selected_bytes, "files": selected,
            "truncated": len(files) > 300, "execution_limit": 300,
            "note": "Solo se mostrarán y eliminarán hasta 300 archivos regulares directamente dentro de outputs; no recorre subdirectorios ni sigue enlaces."}


def task_plan(task_id: str) -> dict:
    task = next((item for item in _load_tasks() if item["id"] == task_id), None)
    if not task:
        return {"status": "error", "detail": f"Tarea desconocida: {task_id}"}
    if task_id == "cleanup_outputs":
        preview = _cleanup_preview()
        return {"status": "plan_ready", "task": task, "requires_confirmation": True,
                "action": "delete_files", "preview": preview,
                "summary": f"Se eliminarían {preview['count']} archivos antiguos de {preview['target']} ({preview['total_bytes']} bytes)."}
    if task_id == "termux_toolchain_audit":
        inventory = _termux_package_inventory()
        return {"status": "plan_ready" if inventory.get("available") else "unavailable",
                "task": task, "requires_confirmation": False, "action": "read_only_audit",
                "preview": inventory, "summary": "Consulta de solo lectura; no instala ni actualiza paquetes."}
    if task_id == "termux_toolchain_repair":
        inventory = _termux_package_inventory()
        return {"status": "plan_ready" if inventory.get("available") else "unavailable",
                "task": task, "requires_confirmation": True, "action": "update_and_install",
                "preview": {"required_packages": TERMUX_PACKAGES, "missing_before": inventory.get("missing", []),
                            "upgradable_before": inventory.get("upgradable", []),
                            "upgrade_simulation": inventory.get("upgrade_simulation"),
                            "package_count": len(TERMUX_PACKAGES)},
                "summary": "Ejecutará pkg update, pkg upgrade y después instalará las dependencias faltantes. Puede descargar paquetes y cambiar versiones."}
    if task_id == "index_docs_rag":
        candidates = [BASE_DIR / "README.md", BASE_DIR / "README_ES.md",
                      BASE_DIR / "design_overview.md", BASE_DIR / "config.yaml"]
        found = [{"path": str(path), "size_bytes": path.stat().st_size,
                  "mtime_ns": path.stat().st_mtime_ns}
                 for path in candidates if path.is_file()]
        return {"status": "plan_ready", "task": task, "requires_confirmation": True,
                "action": "index_documents", "preview": found,
                "summary": f"Actualizará la memoria textual y vectorial con hasta 2,500 caracteres por archivo de {len(found)} documentos encontrados."}
    if task_id == "check_mcp_health":
        return {"status": "plan_ready", "task": task, "requires_confirmation": False,
                "action": "health_check", "preview": {"services": "registry", "external_mcp_port": 8080},
                "summary": "Consultará estado de servicios y puerto MCP 8080; no cambia configuración."}
    return {"status": "error", "detail": "La tarea no tiene un plan de ejecución definido."}


async def run_task(task_id: str, confirm: bool = False, plan_token: str | None = None) -> dict:
    tasks = _load_tasks()
    target = next((item for item in tasks if item["id"] == task_id), None)
    if not target:
        return {"status": "error", "detail": f"Tarea desconocida: {task_id}"}
    plan = task_plan(task_id)
    if plan.get("status") == "unavailable":
        return {"status": "unavailable", "plan": plan}
    current_token = hashlib.sha256(json.dumps(plan, sort_keys=True, ensure_ascii=False).encode("utf-8")).hexdigest()
    if plan.get("requires_confirmation") and confirm and plan_token != current_token:
        return {"status": "plan_changed", "requires_confirmation": True,
                "detail": "El contenido del plan cambió desde que se mostró. Revisa el nuevo plan y confirma otra vez.",
                "plan": plan, "plan_token": current_token}
    if plan.get("requires_confirmation") and not confirm:
        return {"status": "confirmation_required", "requires_confirmation": True,
                "detail": plan.get("summary"), "plan": plan, "plan_token": current_token}

    started = time.time()
    result: dict
    try:
        if task_id == "index_docs_rag":
            candidates = [BASE_DIR / "README.md", BASE_DIR / "README_ES.md",
                          BASE_DIR / "design_overview.md", BASE_DIR / "config.yaml"]
            indexed = 0
            for path in candidates:
                if path.is_file():
                    text_content = path.read_text(encoding="utf-8", errors="ignore")[:2500]
                    if text_content.strip():
                        emb = embed_texts([text_content])["embeddings"][0]
                        add_vector(f"doc:{path.name}", text_content, emb, {"source": path.name})
                        add_document(f"doc:{path.name}", text_content)
                        indexed += 1
            result = {"status": "ok", "indexed_files": indexed, "sources": plan["preview"]}
        elif task_id == "check_mcp_health":
            services = await asyncio.to_thread(all_status)
            try:
                with socket.create_connection(("127.0.0.1", 8080), timeout=0.5):
                    external_mcp = True
            except OSError:
                external_mcp = False
            result = {"status": "ok", "services": {
                item["id"]: {"status": item["status"], "port": item["port"],
                             "managed_by_infinity": item["managed_by_infinity"]} for item in services},
                "termux_mcp_8080": "online" if external_mcp else "offline"}
        elif task_id == "cleanup_outputs":
            preview = plan["preview"]
            removed, errors, changed = [], [], []
            for entry in preview["files"]:
                path = Path(entry["path"])
                try:
                    if (path.is_file() and not path.is_symlink()
                            and path.parent.resolve() == OUTPUTS_DIR.resolve()):
                        current = path.stat()
                        if (current.st_size != entry["size_bytes"]
                                or current.st_mtime_ns != entry["mtime_ns"]
                                or current.st_ino != entry["inode"]):
                            changed.append(entry["name"])
                            continue
                        path.unlink()
                        removed.append({"name": entry["name"], "size_bytes": entry["size_bytes"]})
                except OSError as exc:
                    errors.append({"path": entry["path"], "error": str(exc)})
            result = {"status": "ok" if not errors and not changed else "partial",
                      "target": preview["target"], "removed": removed,
                      "removed_count": len(removed), "errors": errors,
                      "changed_since_preview": changed,
                      "bytes_freed": sum(item["size_bytes"] for item in removed)}
        elif task_id == "termux_toolchain_audit":
            result = {"status": "ok", "inventory": _termux_package_inventory()}
        elif task_id == "termux_toolchain_repair":
            if not shutil.which("pkg"):
                result = {"status": "unavailable", "detail": "pkg no está disponible; no es un entorno Termux."}
            else:
                update_command = ["pkg", "update", "-y"]
                update_result = await asyncio.to_thread(subprocess.run, update_command,
                    capture_output=True, text=True, timeout=1200, check=False)
                logs = [{"command": update_command, "exit_code": update_result.returncode,
                         "output": ((update_result.stdout or "") + (update_result.stderr or ""))[-6000:]}]
                if update_result.returncode != 0:
                    result = {"status": "error", "failed_command": update_command,
                              "commands": logs, "inventory_after": _termux_package_inventory()}
                else:
                    refreshed = _termux_package_inventory()
                    before_missing = sorted(plan["preview"].get("missing_before", []))
                    after_missing = sorted(refreshed.get("missing", []))
                    before_upgradable = sorted(plan["preview"].get("upgradable_before", []))
                    after_upgradable = sorted(refreshed.get("upgradable", []))
                    simulation_known = bool((plan["preview"].get("upgrade_simulation") or {}).get("available"))
                    if before_missing != after_missing or (simulation_known and before_upgradable != after_upgradable):
                        result = {"status": "plan_changed",
                                  "detail": "pkg update refrescó los índices y cambió la lista de paquetes. No se ejecutó pkg upgrade ni pkg install; revisa el nuevo plan.",
                                  "commands": logs, "inventory_after": refreshed}
                    else:
                        commands = [["pkg", "upgrade", "-y"], ["pkg", "install", "-y", *TERMUX_PACKAGES]]
                        failed = None
                        for command in commands:
                            proc = await asyncio.to_thread(subprocess.run, command, capture_output=True,
                                                           text=True, timeout=1200, check=False)
                            logs.append({"command": command, "exit_code": proc.returncode,
                                         "output": ((proc.stdout or "") + (proc.stderr or ""))[-6000:]})
                            if proc.returncode != 0:
                                failed = command
                                break
                        result = {"status": "ok" if failed is None else "error",
                                  "failed_command": failed, "commands": logs,
                                  "inventory_after": _termux_package_inventory()}
        else:
            return {"status": "error", "detail": "No existe un ejecutor para esta tarea."}
    except subprocess.TimeoutExpired as exc:
        result = {"status": "timeout", "error": str(exc), "plan": plan}
    except Exception as exc:
        result = {"status": "error", "error_type": type(exc).__name__,
                  "detail": str(exc)[:1500], "plan": plan}

    target["last_run"] = time.strftime("%Y-%m-%d %H:%M:%S")
    target["last_status"] = result.get("status", "unknown")
    _save_tasks(tasks)
    try:
        record_event("automation", json.dumps({"task": task_id, "plan": plan,
                                               "result": result}, ensure_ascii=False)[:6000],
                     latency_ms=(time.time() - started) * 1000)
    except Exception:
        pass
    return {"task": target, "plan": plan, "plan_token": current_token, "result": result,
            "duration_ms": round((time.time() - started) * 1000, 2)}
