from __future__ import annotations

import os
import shutil
import subprocess
import tempfile
import hashlib
import re
from pathlib import Path

from fastapi import FastAPI, HTTPException, UploadFile, File
from fastapi.responses import HTMLResponse
from pydantic import BaseModel

from .tools.diagnostico_dispositivos import run_diagnostics
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status, search_cache

app = FastAPI(title="Infinity Taller", version="2.0.0")
TOOLS_DIR = Path(__file__).resolve().parent / "tools"
TALLER_TOOLS = ["adb", "fastboot", "termux-usb", "ip", "python", "curl", "git", "ffmpeg"]
INSTALLABLE_TOOL_GROUPS = {"android": ["android-tools"], "network": ["iproute2"]}


class DeviceRequest(BaseModel):
    device_id: str = "auto"
    action: str = "info"


class ToolInstallRequest(BaseModel):
    group: str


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
button{border:1px solid #e3bf56;background:linear-gradient(120deg,#ffdf73,#c6a440);color:#15121a;font-weight:800;padding:11px 15px;border-radius:10px;cursor:pointer}button:disabled{opacity:.5;cursor:wait}.action-link{display:inline-block;border:1px solid #e3bf56;background:linear-gradient(120deg,#ffdf73,#c6a440);color:#15121a;font-weight:800;padding:11px 15px;border-radius:10px;text-decoration:none;margin:4px 0}
.status{white-space:pre-wrap;overflow-wrap:anywhere;background:#0b0b12;border:1px solid #332b40;border-radius:10px;padding:12px;color:var(--silver);min-height:45px}
.notice{border-left:3px solid var(--gold);padding:12px;background:#201b13;color:#f2dfad;border-radius:8px}
.tools{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px}.tool{padding:10px;border:1px solid #30293a;background:#0e0d15;border-radius:9px;display:flex;justify-content:space-between;gap:8px}
.good{color:var(--green)}.bad{color:var(--red)}.small{color:var(--muted);font-size:.82rem}
@media(max-width:700px){.grid,.tools{grid-template-columns:1fr}.wide{grid-column:auto}}
</style>
<script>document.write('<link rel="stylesheet" href="'+location.protocol+'//'+location.hostname+':4445/static/kdf-theme.css">')</script>
</head>
<body><header><div class="brand">∞ INFINITY TALLER / TOOLS</div><div class="sub">Diagnóstico y mantenimiento autorizado · Puerto 4442</div>
<nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4443/">Studio</a><a href="http://127.0.0.1:4447/">Media</a><a href="http://127.0.0.1:4451/">MCP · Skills</a></nav></header>
<main><div class="grid">
<section class="card wide"><h1>Taller de dispositivos</h1><p>Elige una acción y ejecútala desde aquí. El diagnóstico y las consultas ADB no modifican el teléfono.</p>
<div class="notice">Las acciones de recuperación oficiales pueden borrar datos. Infinity no ofrece elusión de FRP, iCloud ni bloqueos financieros.</div></section>
<section class="card"><h2>Instalar herramientas en Termux</h2><p>Instala paquetes oficiales para ADB/Fastboot y diagnóstico de red.</p><button id="installAndroid" type="button">Instalar ADB y Fastboot</button> <button id="installNetwork" type="button">Instalar herramientas de red</button><div id="installResult" class="status" style="margin-top:10px">Los paquetes se instalan cuando presionas un botón.</div></section>
<section class="card"><h2>Buscar y diagnosticar</h2><p>Detecta herramientas, USB, dispositivos autorizados y red disponible.</p><button id="scan" type="button">Diagnosticar ahora</button><div id="summary" class="status" style="margin-top:10px">Esperando consulta…</div></section>
<section class="card wide"><h2>Optimizador seguro · vista previa</h2><p>Las APK mostraban métricas fijas y reportaban éxito aunque fallara el servidor. Aquí se miden datos reales de Termux y no se borran cachés, no se ejecuta TRIM ni se cierran procesos.</p><button type="button" onclick="previewMaintenance('clean')">Revisar cachés</button> <button type="button" onclick="previewMaintenance('trim')">Comprobar TRIM</button> <button type="button" onclick="previewMaintenance('boost')">Estado de RAM</button><pre id="maintenanceResult" class="status" style="margin-top:10px">Sin consulta todavía.</pre></section>
<section class="card wide"><h2>Acciones ADB de lectura</h2><p>Conecta y autoriza el dispositivo con Depuración USB para consultar esta información.</p><button id="deviceInfoBtn" type="button">Ver modelo, Android, batería y almacenamiento</button> <button id="deviceAppsBtn" type="button">Ver aplicaciones del usuario</button><div id="deviceInfo" class="status" style="margin-top:10px">Sin consulta todavía.</div></section>
<section class="card wide"><h2>Revisar una APK</h2><p>Elige un instalador para leer nombre, paquete, versión y permisos declarados. Infinity calcula su SHA-256; no instala ni ejecuta la APK.</p><input id="apkFile" type="file" accept=".apk,application/vnd.android.package-archive"><button id="inspectApk" type="button">Analizar APK</button><div id="apkResult" class="status" style="margin-top:10px">Selecciona una APK para revisar.</div></section>
<section class="card"><h2>Recuperación oficial</h2><p>Instrucciones del fabricante para recuperar acceso a un dispositivo propio.</p><a class="action-link" href="https://support.google.com/android/answer/9459346?hl=es" target="_blank" rel="noopener">Abrir ayuda de recuperación Google</a><br><a class="action-link" href="https://en-us.support.motorola.com/app/answers/detail/a_id/167770/p/154" target="_blank" rel="noopener">Abrir recuperación Motorola</a></section>
<section class="card"><h2>Estado de herramientas</h2><div id="tools" class="tools">Consultando…</div></section>
<section class="card wide"><details><summary>Catálogo técnico de referencia</summary><p>Documentación heredada y referencias; no son botones de reparación ni indican que se haya ejecutado una operación.</p><div id="catalog" class="status">Pulsa para cargar el catálogo.</div><button id="refreshCatalog" type="button">Cargar catálogo técnico</button></details></section>
<section class="card wide"><details><summary>Detalles del diagnóstico</summary><div id="details" class="status">Todavía no hay diagnóstico.</div></details></section>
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
async function installTools(group,button){
 const label=group==="android"?"ADB y Fastboot":"herramientas de red";
 if(!confirm("Termux instalará o actualizará "+label+" con pkg. ¿Continuar?"))return;
 button.disabled=true;$("installResult").textContent="Instalando paquetes oficiales de Termux…";
 try{const r=await fetch("/tools/install",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({group})});const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));$("installResult").textContent=d.output||("Instalados: "+d.packages.join(", "));await scan();}
 catch(e){$("installResult").textContent="No se completó la instalación: "+e.message;}
 finally{button.disabled=false;}
}
async function previewMaintenance(action){
 const box=$("maintenanceResult");box.textContent="Midiendo recursos locales…";
 try{const r=await fetch("/maintenance/preview?action="+encodeURIComponent(action));const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));box.textContent=JSON.stringify(d,null,2)}
 catch(e){box.textContent="No se pudo completar la medición: "+e.message}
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
async function inspectApk(button){
 const file=$("apkFile").files[0];if(!file){$("apkResult").textContent="Selecciona un archivo APK primero.";return;}
 button.disabled=true;$("apkResult").textContent="Leyendo metadatos y permisos…";
 try{const body=new FormData();body.append("apk",file);const r=await fetch("/apk/inspect",{method:"POST",body});const d=await r.json();if(!r.ok)throw new Error(d.detail||("HTTP "+r.status));
  const permissions=d.permissions.map(p=>"• "+p).join("\n")||"Sin permisos declarados";
  $("apkResult").textContent=["Aplicación: "+(d.label||"(sin nombre)"),"Paquete: "+d.package,"Versión: "+d.version,"Tamaño: "+d.size_human,"SHA-256: "+d.sha256,"\nPermisos declarados ("+d.permissions.length+"):",permissions,"\nLectura local · no instalada ni ejecutada"].join("\n");
 }catch(e){$("apkResult").textContent="No se pudo analizar: "+e.message;}finally{button.disabled=false;}
}
$("deviceInfoBtn").onclick=()=>deviceQuery("/device-details");
$("deviceAppsBtn").onclick=()=>deviceQuery("/device-apps");
$("inspectApk").onclick=e=>inspectApk(e.currentTarget);
$("installAndroid").onclick=e=>installTools("android",e.currentTarget);$("installNetwork").onclick=e=>installTools("network",e.currentTarget);
$("scan").onclick=scan;$("refreshCatalog").onclick=()=>loadCatalog().catch(e=>$("catalog").textContent=e.message);scan();
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/kdf-theme.js";document.body.appendChild(s)})();</script>
<script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="taller";s.dataset.label="Taller";document.head.appendChild(s)})();</script>
</body></html>"""


@app.get("/", response_class=HTMLResponse)
def home():
    return HTML


@app.post("/apk/inspect")
async def inspect_apk(apk: UploadFile = File(...)):
    """Inspecciona metadatos declarados de una APK sin instalarla ni ejecutarla."""
    if Path(apk.filename or "").suffix.lower() != ".apk":
        raise HTTPException(status_code=415, detail="Selecciona un archivo con extensión .apk.")
    aapt = shutil.which("aapt")
    if not aapt:
        raise HTTPException(status_code=503, detail="Falta aapt. Instala Android Build Tools para habilitar este análisis.")
    limit = 256 * 1024 * 1024
    digest = hashlib.sha256()
    size = 0
    with tempfile.NamedTemporaryFile(prefix="infinity-apk-", suffix=".apk") as temp:
        while chunk := await apk.read(1024 * 1024):
            size += len(chunk)
            if size > limit:
                raise HTTPException(status_code=413, detail="La APK supera el límite de 256 MiB.")
            digest.update(chunk)
            temp.write(chunk)
        temp.flush()
        if size == 0:
            raise HTTPException(status_code=400, detail="El archivo está vacío.")
        env = os.environ.copy()
        if env.get("PREFIX"):
            prefix_lib = str(Path(env["PREFIX"]) / "lib")
            env["LD_LIBRARY_PATH"] = prefix_lib + (":" + env["LD_LIBRARY_PATH"] if env.get("LD_LIBRARY_PATH") else "")
        try:
            result = subprocess.run([aapt, "dump", "badging", temp.name], capture_output=True, text=True,
                                    timeout=30, check=False, env=env)
            permission_result = subprocess.run([aapt, "dump", "permissions", temp.name], capture_output=True,
                                               text=True, timeout=30, check=False, env=env)
        except subprocess.TimeoutExpired as exc:
            raise HTTPException(status_code=504, detail="El análisis de la APK excedió 30 segundos.") from exc
        if result.returncode:
            raise HTTPException(status_code=422, detail="aapt no reconoce un APK válido.")
        package = re.search(r"^package: name='([^']+)' versionCode='([^']*)' versionName='([^']*)'", result.stdout, re.M)
        label = re.search(r"^application-label:'(.*)'$", result.stdout, re.M)
        if not package:
            raise HTTPException(status_code=422, detail="La APK no declara un paquete Android legible.")
        permissions = sorted(set(re.findall(r"^uses-permission: name='([^']+)'", permission_result.stdout, re.M)))
        return {"package": package.group(1), "version_code": package.group(2),
                "version_name": package.group(3), "version": package.group(3) or package.group(2),
                "label": label.group(1) if label else "", "permissions": permissions,
                "size_bytes": size, "size_human": f"{size / (1024 * 1024):.2f} MiB",
                "sha256": digest.hexdigest(), "mode": "metadata_only"}


@app.get("/maintenance/preview")
def maintenance_preview(action: str):
    """Reemplazo de solo lectura para botones de limpieza, TRIM y aceleración de RAM."""
    if action not in {"clean", "trim", "boost"}:
        raise HTTPException(status_code=422, detail="Acción de vista previa desconocida.")
    if action == "clean":
        roots = [Path.home() / ".cache", Path.home() / ".gradle" / "caches",
                 Path.home() / ".npm" / "_cacache"]
        candidates = []
        total = 0
        scanned = 0
        for root in roots:
            if not root.is_dir() or root.is_symlink():
                continue
            size = 0
            truncated = False
            for base, dirs, files in os.walk(root, followlinks=False):
                dirs[:] = [name for name in dirs if not (Path(base) / name).is_symlink()]
                for name in files:
                    file_path = Path(base) / name
                    if file_path.is_symlink():
                        continue
                    try:
                        size += file_path.stat().st_size
                    except OSError:
                        continue
                    scanned += 1
                    if scanned >= 20000:
                        truncated = True
                        break
                if truncated:
                    break
            candidates.append({"path": str(root), "size_bytes": size, "scan_truncated": truncated})
            total += size
            if scanned >= 20000:
                break
        return {"status": "preview", "action": action, "candidate_cache_bytes": total,
                "files_scanned": scanned, "candidates": candidates,
                "executed": False, "mode": "read_only",
                "detail": "Solo mide cachés conocidas de Termux; no borra archivos."}
    if action == "trim":
        tool = shutil.which("fstrim")
        return {"status": "preview", "action": action, "tool_available": bool(tool),
                "tool_path": tool, "executed": False, "mode": "read_only",
                "detail": "No se ejecuta TRIM: requiere compatibilidad del sistema y permisos privilegiados que Termux normalmente no tiene."}
    meminfo = {}
    try:
        for line in Path("/proc/meminfo").read_text(encoding="ascii").splitlines():
            key, _, rest = line.partition(":")
            if key in {"MemTotal", "MemAvailable", "MemFree", "SwapTotal", "SwapFree"}:
                parts = rest.strip().split()
                if parts:
                    meminfo[key] = int(parts[0]) * 1024
    except (OSError, ValueError):
        pass
    return {"status": "preview", "action": action, "memory": meminfo,
            "executed": False, "mode": "read_only",
            "detail": "No se terminan procesos ni se modifica la memoria del sistema."}


@app.get("/tools")
def list_tools():
    return {
        name: {"available": bool(shutil.which(name)), "path": shutil.which(name)}
        for name in TALLER_TOOLS
    }


@app.post("/tools/install")
def install_tools(req: ToolInstallRequest):
    """Instala únicamente grupos de paquetes Termux predefinidos por la interfaz."""
    packages = INSTALLABLE_TOOL_GROUPS.get(req.group)
    if packages is None:
        raise HTTPException(status_code=422, detail="Grupo de herramientas no válido.")
    pkg = shutil.which("pkg")
    if not pkg or not os.getenv("PREFIX"):
        raise HTTPException(status_code=503, detail="La instalación automática requiere Termux y su comando pkg.")
    env = os.environ.copy()
    prefix_lib = str(Path(env["PREFIX"]) / "lib")
    env["LD_LIBRARY_PATH"] = prefix_lib + (":" + env["LD_LIBRARY_PATH"] if env.get("LD_LIBRARY_PATH") else "")
    try:
        result = subprocess.run([pkg, "install", "-y", *packages], capture_output=True, text=True,
                                timeout=300, check=False, env=env)
    except subprocess.TimeoutExpired as exc:
        output = (exc.stdout or "") + (exc.stderr or "")
        raise HTTPException(status_code=504, detail="Instalación excedió 5 minutos. " + output[-3000:]) from exc
    output = (result.stdout or "") + (result.stderr or "")
    if result.returncode:
        raise HTTPException(status_code=502, detail=output[-4000:] or f"pkg terminó con código {result.returncode}.")
    return {"status": "installed", "packages": packages, "output": output[-6000:]}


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
        ("sha256_verification", "Verificación SHA-256 de archivos", "available", "Herramienta supervisada de Infinity Archivos; workspace/almacenamiento compartido, solo lectura y con evidencia"),
        ("ota_header_inspection", "Inspección de encabezado OTA", "available", "Lee CrAU y tamaños de manifiesto/firma sin extraer ni escribir particiones"),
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
        {"name": "Índice de firmware", "description": "Esquema de metadatos; URLs de ejemplo no se tratan como firmware real.", "status": "reference_only", "status_label": "Fuentes por verificar"},
        {"name": "Verificación SHA-256", "description": "Calcula y compara hashes de archivos del workspace mediante Infinity Archivos; genera evidencia local.", "status": "available", "status_label": "Disponible · solo lectura"},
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
        ("payload_extractor.py", "Inspección de encabezado OTA", "available", "Adaptado como taller.inspect_payload; valida CrAU, versión, manifiesto y firma en modo de solo lectura. No extrae particiones."),
        ("return_home.sh", "Reinicio del dispositivo", "restricted", "Reinicio requiere confirmación explícita."),
        ("unbrick_recovery.sh", "Recuperación de bootloop", "restricted", "Diagnóstico antes de cualquier escritura de firmware."),
        ("unlock_bootloader.sh", "Desbloqueo de bootloader", "blocked", "No se habilita bypass ni desbloqueo no autorizado."),
        ("verify_hashes.sh", "Verificación de hashes", "available", "Adaptada como files.verify_sha256: ruta confinada, cálculo SHA-256, aprendizaje y evidencia."),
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


@app.get("/offline-cache/search")
def offline_cache_search(q: str, limit: int = 40):
    return search_cache("taller", q, limit=limit)
