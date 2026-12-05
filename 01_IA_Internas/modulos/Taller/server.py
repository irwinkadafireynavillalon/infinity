from __future__ import annotations

import os
import shutil
from pathlib import Path

from fastapi import FastAPI, HTTPException
from fastapi.responses import HTMLResponse
from pydantic import BaseModel

from .tools.diagnostico_dispositivos import run_diagnostics
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status

app = FastAPI(title="Infinity Taller", version="2.0.0")
TOOLS_DIR = Path(__file__).resolve().parent / "tools"
TALLER_TOOLS = ["adb", "fastboot", "termux-usb", "python", "curl", "git", "ffmpeg"]


class DeviceRequest(BaseModel):
    device_id: str = "auto"
    action: str = "info"


HTML = r"""<!doctype html>
<html lang="es">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="theme-color" content="#090a0f"><title>Infinity Taller</title>
<style>
:root{color-scheme:dark;--bg:#090a0f;--panel:#15141d;--gold:#e5c158;--gold2:#ffdf73;--silver:#c8cdd6;--muted:#9ba2b2;--purple:#9d4edd;--border:#40354d;--green:#2bd67b;--red:#ff7777}
*{box-sizing:border-box}body{margin:0;background:radial-gradient(circle at top left,#26143b 0,#090a0f 44%);color:#f5f4f8;font:15px system-ui,Segoe UI,sans-serif}
header{padding:22px max(16px,calc((100% - 1080px)/2));background:#090a0fdc;border-bottom:1px solid var(--border)}
.brand{font-size:1.35rem;font-weight:850;color:var(--gold2)}.sub{color:var(--muted);font-size:.88rem;margin-top:4px}
nav{display:flex;gap:8px;flex-wrap:wrap;margin-top:14px}nav a{color:var(--silver);text-decoration:none;padding:8px 11px;border:1px solid var(--border);border-radius:9px}
main{max-width:1080px;margin:24px auto;padding:0 16px 40px}.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px}
.card{background:linear-gradient(145deg,#171520,#101018);border:1px solid var(--border);border-radius:16px;padding:18px;box-shadow:0 12px 28px #0005}.wide{grid-column:1/-1}
h1{font-size:1.35rem;color:var(--gold2);margin:0 0 8px}h2{font-size:1rem;color:var(--silver);margin:0 0 12px}p{color:var(--muted);line-height:1.55}
button{border:1px solid #e3bf56;background:linear-gradient(120deg,#ffdf73,#c6a440);color:#15121a;font-weight:800;padding:11px 15px;border-radius:10px;cursor:pointer}button:disabled{opacity:.5;cursor:wait}
.status{white-space:pre-wrap;overflow-wrap:anywhere;background:#0b0b12;border:1px solid #332b40;border-radius:10px;padding:12px;color:var(--silver);min-height:45px}
.notice{border-left:3px solid var(--gold);padding:12px;background:#201b13;color:#f2dfad;border-radius:8px}
.tools{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px}.tool{padding:10px;border:1px solid #30293a;background:#0e0d15;border-radius:9px;display:flex;justify-content:space-between;gap:8px}
.good{color:var(--green)}.bad{color:var(--red)}.small{color:var(--muted);font-size:.82rem}
@media(max-width:700px){.grid,.tools{grid-template-columns:1fr}.wide{grid-column:auto}}
</style></head>
<body><header><div class="brand">∞ INFINITY TALLER / TOOLS</div><div class="sub">Diagnóstico y mantenimiento autorizado · Puerto 4442</div>
<nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4443/">Studio</a><a href="http://127.0.0.1:4447/">Media</a><a href="http://127.0.0.1:4451/">MCP · Skills</a></nav></header>
<main><div class="grid">
<section class="card wide"><h1>Diagnóstico del dispositivo</h1><p>Comprueba herramientas, conexión USB, dispositivos ADB/Fastboot y red local. Estas comprobaciones son de solo lectura.</p>
<div class="notice">Taller no reportará un flasheo como listo si no se ha ejecutado. El borrado, desbloqueo del bootloader y escritura de firmware no están habilitados en esta interfaz.</div></section>
<section class="card"><h2>Herramientas instaladas</h2><div id="tools" class="tools">Consultando…</div></section>
<section class="card wide"><h2>Catálogo de funciones de reparación y diagnóstico</h2><p>Reúne herramientas locales, protocolos y funciones de referencia de KDF-Tools. Las operaciones de lectura se identifican por separado; no se ejecutan flasheos, desbloqueos, borrados ni bypass.</p><div id="catalog" class="status">Cargando catálogo…</div><button id="refreshCatalog" type="button">Actualizar catálogo</button></section>
<section class="card"><h2>Diagnóstico actual</h2><div id="summary" class="status">Esperando consulta…</div><button id="scan" type="button" style="margin-top:12px">Buscar dispositivos y diagnosticar</button></section>
<section class="card wide"><h2>Resultados detallados</h2><div id="details" class="status">Todavía no hay diagnóstico.</div></section><section class="card wide"><h2>Información del dispositivo · ADB</h2><p>Consultas de solo lectura al único dispositivo ADB conectado. No se ejecutan operaciones de escritura.</p><button id="deviceInfoBtn" type="button">Consultar modelo, Android, batería y almacenamiento</button><button id="deviceAppsBtn" type="button">Listar aplicaciones instaladas por el usuario</button><div id="deviceInfo" class="status" style="margin-top:10px">Sin consulta todavía.</div></section>
</div></main>
<script>
const $=id=>document.getElementById(id);
async function loadCatalog(){
 const r=await fetch("/tool-catalog");const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));
 const box=$("catalog");box.replaceChildren();
 for(const group of (d.groups||[])){
  const section=document.createElement("section");section.style.marginBottom="14px";
  const title=document.createElement("strong");title.textContent=group.name;section.appendChild(title);
  for(const item of (group.items||[])){
   const row=document.createElement("div");row.className="tool";
   const left=document.createElement("span");left.textContent=item.name+" · "+(item.description||"");
   const right=document.createElement("span");right.className="small";right.textContent=item.status_label||item.status;
   row.append(left,right);section.appendChild(row);
  }
  box.appendChild(section);
 }
}
async function scan(){
 $("scan").disabled=true;$("summary").textContent="Ejecutando comprobaciones de solo lectura…";
 try{
  const r=await fetch("/diagnostics");const d=await r.json();if(!r.ok)throw new Error(d.detail||"HTTP "+r.status);
  $("summary").textContent="Plataforma: "+d.platform+" · Arquitectura: "+d.architecture+"\nModo: "+d.operations;
  $("details").textContent=JSON.stringify(d.checks,null,2)+"\n\n"+d.warning;
  $("tools").replaceChildren();
  for(const [name,item] of Object.entries(d.tools||{})){const row=document.createElement("div");row.className="tool";const label=document.createElement("span");label.textContent=name;const state=document.createElement("strong");state.className=item.available?"good":"bad";state.textContent=item.available?"Disponible":"No instalado";row.append(label,state);$("tools").appendChild(row);}
 }catch(e){$("summary").textContent="Error: "+e.message;}
 finally{$("scan").disabled=false;}
}
async function deviceQuery(endpoint){
 $("deviceInfo").textContent="Consultando dispositivo ADB…";
 try{const r=await fetch(endpoint);const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));$("deviceInfo").textContent=JSON.stringify(d,null,2)}
 catch(e){$("deviceInfo").textContent="No se completó la consulta: "+e.message}
}
$("deviceInfoBtn").onclick=()=>deviceQuery("/device-details");
$("deviceAppsBtn").onclick=()=>deviceQuery("/device-apps");
$("scan").onclick=scan;$("refreshCatalog").onclick=()=>loadCatalog().catch(e=>$("catalog").textContent=e.message);loadCatalog().catch(e=>$("catalog").textContent=e.message);scan();
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="taller";s.dataset.label="Taller";document.head.appendChild(s)})();</script>
</body></html>"""


@app.get("/", response_class=HTMLResponse)
def home():
    return HTML


@app.get("/tools")
def list_tools():
    return {
        name: {"available": bool(shutil.which(name)), "path": shutil.which(name)}
        for name in TALLER_TOOLS
    }


@app.get("/tool-catalog")
def tool_catalog():
    """Catálogo seguro de herramientas locales y referencias KDF-Tools."""
    import json
    catalog_path = TOOLS_DIR.parent / "herramientas" / "catalogo" / "herramientas.json"
    catalog = json.loads(catalog_path.read_text(encoding="utf-8")) if catalog_path.is_file() else {}
    local_items = []
    for folder in (TOOLS_DIR, TOOLS_DIR.parent / "herramientas"):
        if folder.is_dir():
            for item in sorted(folder.rglob("*.py")):
                if "__pycache__" in item.parts:
                    continue
                local_items.append({
                    "name": item.relative_to(TOOLS_DIR.parent).as_posix(),
                    "description": "Código de herramienta local; se inspecciona, no se ejecuta desde el catálogo.",
                    "status": "available",
                    "status_label": "Código disponible · solo lectura",
                })
    reference_items = [
        {"name": item.get("nombre", item.get("id", "Herramienta")),
         "description": item.get("nota", "Referencia de protocolo o herramienta.")[:280],
         "status": item.get("estado", "reference_only"),
         "status_label": item.get("estado", "reference_only")}
        for item in catalog.get("herramientas", [])
    ]
    blocked = [
        {"name": name, "description": "Operación destructiva o de elusión no habilitada en Infinity Taller.",
         "status": "blocked", "status_label": "Bloqueada · no ejecutable"}
        for name in ("Flasheo de firmware/particiones", "Desbloqueo de bootloader", "Borrado de datos",
                     "FRP/iCloud/PayJoy bypass", "Reparación o alteración de IMEI", "Carga de loaders EDL/BROM")
    ]
    source_operations = [
        ("connectivity_diagnostics", "Diagnóstico ADB/OTG/Wi-Fi y conectividad", "available", "API de diagnóstico de solo lectura disponible"),
        ("low_level_tools", "Diagnóstico Fastboot/EDL/Test-Point", "restricted", "Solo lectura y revisión de compatibilidad"),
        ("partition_backup", "Respaldo de particiones críticas", "restricted", "Requiere permisos, espacio y destino confirmados"),
        ("mem_cleaner", "Limpieza de memoria y cachés", "restricted", "No ejecutar wipe ni borrar datos automáticamente"),
        ("app_blocker", "Administración de aplicaciones de usuario", "restricted", "Solo acciones reversibles y selección explícita"),
        ("mode_safe", "Gestión de modo seguro", "restricted", "Cambio de estado del dispositivo requiere permiso"),
        ("usb_boot_creator", "Creación de USB booteable", "restricted", "Puede borrar la unidad; confirmar dispositivo y destino"),
        ("return_home", "Reinicio a estado operativo", "restricted", "Reinicio requiere confirmación explícita"),
        ("unbrick_bootloop", "Recuperación de bootloop", "restricted", "Diagnóstico primero; escritura de firmware no automática"),
        ("flash_moto_g24", "Flasheo Motorola Moto G24", "restricted", "Firmware/modelo/particiones deben verificarse manualmente"),
        ("flash_stock_firmware", "Firmware oficial Stock ROM", "restricted", "Solo fuente oficial, hashes y procedimiento por modelo"),
        ("flash_aosp_custom", "Instalación AOSP/GSI", "restricted", "Escritura de particiones y riesgo de pérdida de datos"),
        ("edl_flasher", "Interfaz Qualcomm EDL / MediaTek BROM", "restricted", "No se cargan loaders ni payloads automáticamente"),
        ("mitool_service", "Diagnóstico Xiaomi/Redmi/POCO y ARB", "restricted", "Lectura permitida; cuenta Mi y flasheo no habilitados"),
        ("bootloader_unlock", "Desbloqueo de bootloader", "blocked", "No se habilita bypass ni desbloqueo no autorizado"),
        ("payjoy_unlock", "PayJoy/Finance Lock bypass", "blocked", "No se habilita elusión de bloqueos financieros"),
        ("icloud_bypass", "Bypass iCloud/Activation Lock", "blocked", "No se habilita elusión de bloqueo de activación"),
        ("imei_repair", "Alteración o reparación de IMEI/NV", "blocked", "No se habilita modificación de identificadores"),
        ("nh_root_tool", "Root/Magisk/KernelSU", "restricted", "Privilegios elevados; solo revisión manual"),
    ]
    operation_items = [
        {"name": name, "description": f"{identifier} · {note}", "status": status,
         "status_label": "Disponible" if status == "available" else "Bloqueada" if status == "blocked" else "Revisión/permiso manual"}
        for identifier, name, status, note in source_operations
    ]
    core_extra = [
        {"name": "Taxonomía universal de marcas, modelos y chipsets", "description": "Categorías de smartphones, tablets, PC, TV, wearables y automotriz.", "status": "available", "status_label": "Catálogo disponible"},
        {"name": "Índice de firmware y verificación SHA-256", "description": "Esquema de metadatos; URLs de ejemplo no se tratan como firmware real.", "status": "reference_only", "status_label": "Fuentes y hashes por verificar"},
        {"name": "Bóveda KDF y gestión de cuentas", "description": "El motor heredado usa cifrado XOR y claves estáticas; no se reutiliza hasta sustituirlo por una bóveda criptográfica auditada.", "status": "blocked", "status_label": "Bloqueado · diseño criptográfico inseguro"},
        {"name": "URL Sanitizer y defensa contra phishing/tracking", "description": "Sanitización de URL; requiere portado y pruebas antes de activar.", "status": "reference_only", "status_label": "Código fuente de referencia"},
        {"name": "Optimizer · TRIM, caché y RAM", "description": "Operaciones con efectos sobre almacenamiento y procesos; requieren diagnóstico y confirmación.", "status": "restricted", "status_label": "Manual · no automático"},
        {"name": "Auto-Healer y Service Sentinel", "description": "El script original usa rutas/puertos fijos y puede terminar procesos; no se copia al supervisor de Infinity.", "status": "blocked", "status_label": "No compatible sin adaptación"},
        {"name": "Security Guard e integridad de archivos/puertos", "description": "Vigilancia de integridad y puertos; falta adaptar rutas y almacenamiento a Infinity.", "status": "reference_only", "status_label": "Adaptador pendiente"},
        {"name": "GSM/AT y diagnóstico de módem", "description": "Consultas AT de lectura bajo selección explícita de puerto; no enviar comandos de escritura.", "status": "restricted", "status_label": "Permiso serie y lista segura pendientes"},
        {"name": "StressLab y pruebas de resiliencia APK", "description": "CPU/RAM/storage/network chaos puede degradar o bloquear el dispositivo; requiere sandbox y límites.", "status": "restricted", "status_label": "Sandbox pendiente"},
        {"name": "Licencias, cuotas y panel comercial", "description": "El módulo fuente contiene secretos por defecto y necesita rediseño de claves antes de migrarse.", "status": "blocked", "status_label": "Bloqueado · secretos heredados"},
    ]
    script_reference_items = [
        ("backup_partitions.sh", "Respaldo de particiones", "restricted", "Requiere permisos, almacenamiento y destino confirmados."),
        ("bootloader_unlock.sh", "Desbloqueo de bootloader", "blocked", "No habilitar bypass ni desbloqueo no autorizado."),
        ("clean_memory.sh", "Limpieza de caché y memoria", "restricted", "No ejecutar wipe ni borrar datos automáticamente."),
        ("create_usb_boot.sh", "Crear USB booteable", "restricted", "Puede sobrescribir y borrar unidades."),
        ("diagnose_connectivity.sh", "Diagnóstico de conectividad", "available", "La API de diagnóstico de Infinity ofrece una versión de solo lectura."),
        ("disable_blocker.sh", "Desactivar aplicaciones bloqueadoras", "restricted", "No eliminar MDM/financiación ni desactivar apps sin autorización."),
        ("download_firmware.sh", "Descargar firmware", "reference_only", "Solo fuentes oficiales y verificación criptográfica antes de usar."),
        ("download_manager.sh", "Gestor de descargas", "reference_only", "Debe verificar origen, tamaño, hash y cuota antes de almacenar."),
        ("editar_imagen.sh", "Edición de imágenes", "media_module", "Pertenece a Infinity Media; no al flujo de reparación de Taller."),
        ("edl_flasher.sh", "Flasheo EDL", "restricted", "No ejecutar escritura ni cargar loaders automáticamente."),
        ("enter_safe_mode.sh", "Gestión de modo seguro", "restricted", "Cambio de estado requiere selección y permiso."),
        ("flash_aosp_gsi.sh", "Flasheo AOSP/GSI", "restricted", "Escritura de particiones y posible pérdida de datos."),
        ("flash_moto_g24.sh", "Flasheo Motorola Moto G24", "restricted", "Validar variante, región, firmware y hashes manualmente."),
        ("frp_universal_engine.sh", "Motor FRP universal", "blocked", "No se habilita elusión de Factory Reset Protection."),
        ("generar_imagen.sh", "Generación de imágenes", "media_module", "Pertenece a Infinity Media; requiere proveedor configurado."),
        ("icloud_bypass.sh", "Bypass iCloud", "blocked", "No se habilita elusión de Activation Lock."),
        ("imei_repair.sh", "Alteración de IMEI", "blocked", "No se habilita modificación de identificadores del dispositivo."),
        ("install_apk.sh", "Instalar APK vía ADB", "restricted", "Requiere seleccionar dispositivo, paquete y confirmar instalación."),
        ("low_level_diagnostic.sh", "Diagnóstico de bajo nivel", "reference_only", "Revisar protocolo y permisos; sin comandos de escritura."),
        ("mitool_service.sh", "MiTool Service", "restricted", "Solo diagnóstico de lectura; no bypass de cuenta ni flasheo."),
        ("nh_root_tool.sh", "Root/Magisk/KernelSU", "restricted", "Privilegios elevados y cambios de arranque; no automático."),
        ("payjoy_unlock.sh", "Bypass PayJoy", "blocked", "No se habilita elusión de bloqueos financieros."),
        ("payload_extractor.py", "Extractor de payload.bin", "reference_only", "Puede adaptarse como parser de solo lectura con pruebas y límites."),
        ("return_home.sh", "Reinicio del dispositivo", "restricted", "Reinicio requiere confirmación explícita."),
        ("unbrick_recovery.sh", "Recuperación de bootloop", "restricted", "Diagnóstico antes de cualquier escritura de firmware."),
        ("unlock_bootloader.sh", "Desbloqueo de bootloader", "blocked", "No se habilita bypass ni desbloqueo no autorizado."),
        ("verify_hashes.sh", "Verificación de hashes", "reference_only", "Adaptar a SHA-256 con rutas seguras y evidencia."),
        ("gcloud_cost_optimizer.sh", "Optimización de costes cloud", "system_module", "Pertenece a Sistema/Finanzas, no al diagnóstico de hardware."),
    ]
    script_items = [
        {"name": filename, "description": f"{label} · {note}", "status": status,
         "status_label": status.replace("_", " ").title()}
        for filename, label, status, note in script_reference_items
    ]
    return {
        "module": "taller",
        "groups": [
            {"name": "Herramientas locales", "items": local_items},
            {"name": "Catálogo KDF-Tools y protocolos", "items": reference_items},
            {"name": "Operaciones heredadas KDF-Tools", "items": operation_items},
            {"name": "Índice completo de scripts KDF-Tools", "items": script_items},
            {"name": "Motores y servicios de KDF-Tools", "items": core_extra},
            {"name": "Límites de seguridad", "items": blocked},
        ],
        "categories": catalog.get("categorias", []),
        "policy": {"read_only_default": True, "execute_scripts_automatically": False,
                   "destructive_operations_enabled": False},
    }


def _resolve_adb_device(device_id: str = "auto") -> str:
    adb = shutil.which("adb")
    if not adb:
        raise HTTPException(status_code=503, detail="ADB no está instalado.")
    if device_id != "auto" and not __import__("re").fullmatch(r"[A-Za-z0-9._:-]{1,128}", device_id):
        raise HTTPException(status_code=422, detail="Identificador ADB no válido.")
    proc = __import__("subprocess").run([adb, "devices"], capture_output=True, text=True, timeout=8, check=False)
    if proc.returncode != 0:
        raise HTTPException(status_code=502, detail=(proc.stderr or proc.stdout)[-1500:])
    connected = [line.split()[0] for line in proc.stdout.splitlines()[1:]
                 if len(line.split()) >= 2 and line.split()[1] == "device"]
    if device_id == "auto":
        if len(connected) != 1:
            raise HTTPException(status_code=409, detail=f"Se requiere exactamente un dispositivo ADB autorizado; encontrados: {len(connected)}.")
        return connected[0]
    if device_id not in connected:
        raise HTTPException(status_code=404, detail="El dispositivo no está conectado o no autorizó ADB.")
    return device_id


def _adb_read(device_id: str, *arguments: str) -> str:
    adb = shutil.which("adb")
    proc = __import__("subprocess").run([adb, "-s", device_id, "shell", *arguments],
        capture_output=True, text=True, timeout=12, check=False)
    if proc.returncode != 0:
        raise HTTPException(status_code=502, detail=(proc.stderr or proc.stdout)[-1500:])
    return proc.stdout.strip()[:8000]


@app.get("/device-details")
def device_details(device_id: str = "auto"):
    """Consulta propiedades, batería y almacenamiento sin modificar el teléfono."""
    serial = _resolve_adb_device(device_id)
    return {
        "device_id": serial,
        "manufacturer": _adb_read(serial, "getprop", "ro.product.manufacturer"),
        "model": _adb_read(serial, "getprop", "ro.product.model"),
        "android_release": _adb_read(serial, "getprop", "ro.build.version.release"),
        "sdk": _adb_read(serial, "getprop", "ro.build.version.sdk"),
        "battery": _adb_read(serial, "dumpsys", "battery"),
        "storage": _adb_read(serial, "df", "-h", "/data"),
        "mode": "read_only",
    }


@app.get("/device-apps")
def device_apps(device_id: str = "auto"):
    """Lista paquetes de usuario; no desinstala ni deshabilita aplicaciones."""
    serial = _resolve_adb_device(device_id)
    output = _adb_read(serial, "pm", "list", "packages", "-3")
    packages = sorted(line.removeprefix("package:").strip() for line in output.splitlines() if line.strip())
    return {"device_id": serial, "count": len(packages), "packages": packages, "mode": "read_only"}


@app.get("/diagnostics")
@app.get("/devices")
def diagnostics():
    return run_diagnostics()


@app.post("/flash-device")
def flash_device(req: DeviceRequest):
    action = req.action.strip().lower()
    if action not in {"info", "diagnostics"}:
        raise HTTPException(
            status_code=501,
            detail="La operación solicitada no está implementada. Taller solo ofrece diagnósticos de lectura; no flashea ni borra dispositivos.",
        )
    return {
        "status": "diagnostics_only",
        "device_id": req.device_id,
        "diagnostics": run_diagnostics(),
    }


@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "taller",
        "mode": os.getenv("KDF_AI_MODE", "offline"),
        "operations": "read_only",
        "tools_available": sum(bool(shutil.which(name)) for name in TALLER_TOOLS),
    }


@app.get("/capabilities")
def capabilities():
    """Inventario de herramientas Taller descubierto sin ejecutar código."""
    items = module_tools("taller")
    return {"module": "taller", "tool_count": len(items), "tools": items,
            "policy": {"discovery_executes_code": False, "execution_requires_permission": True}}


@app.get("/offline-cache")
def offline_cache():
    """Uso de caché offline por carpeta, con cuota predeterminada de 200 MiB."""
    return cache_status()
