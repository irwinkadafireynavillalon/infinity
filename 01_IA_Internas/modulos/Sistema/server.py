from __future__ import annotations

import hashlib
import json
import os
import re
import shutil
import subprocess
import time
from pathlib import Path

from fastapi import FastAPI, HTTPException, Query
from fastapi.responses import HTMLResponse
from pydantic import BaseModel

from modulos.Sistema.automation.engine import list_tasks, run_task, task_plan
from modulos.Sistema.apps_admin import router as apps_admin_router
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status

app = FastAPI(title="Infinity Sistema", version="1.0.0")
app.include_router(apps_admin_router)

class TaskRunRequest(BaseModel):
    confirm: bool = False
    plan_token: str | None = None


class AppActionRequest(BaseModel):
    package: str
    device_id: str = "auto"
    confirm: bool = False

HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Sistema</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:20px;max-width:1100px;margin:auto}h1,h2{color:#ffdf73}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:16px;margin:14px 0}.muted{color:#aaa1b4}.task{display:flex;justify-content:space-between;gap:12px;align-items:center;border-bottom:1px solid #393040;padding:12px 0}.task:last-child{border:0}button{background:#e5c158;color:#17131f;border:0;padding:9px 12px;border-radius:9px;font-weight:800}pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#0b0b12;padding:12px;border-radius:9px}nav a{color:#ffdf73;margin-right:12px}@media(max-width:600px){.task{align-items:flex-start;flex-direction:column}}
</style></head><body><header><h1>∞ Infinity · Sistema</h1><p class="muted">Automatización y tareas programadas con confirmación para operaciones que modifican o eliminan datos.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4448/">Seguridad</a><a href="http://127.0.0.1:4450/">Archivos</a></nav></header>
<section class="card"><h2>Estado del dispositivo y recursos</h2><button id="refreshDevice">Actualizar estado</button><pre id="resources">Consultando métricas disponibles…</pre></section><section class="card"><h2>Administrador de aplicaciones</h2><p class="muted">Todas las aplicaciones, incluidas las del sistema y las deshabilitadas. Los cambios dependen de los permisos reales de Android.</p><select id="appFilter"><option value="all">Todas</option><option value="system">Sistema</option><option value="user">Usuario</option><option value="disabled">Deshabilitadas</option><option value="hidden">Ocultas</option></select> <button id="refreshApps">Actualizar</button> <button id="deviceSpecial">Permisos especiales del dispositivo</button><pre id="deviceSpecialDetails">Consulta los accesos especiales del sistema.</pre><div id="apps">Consultando inventario…</div><h3>Permisos y accesos especiales de la aplicación</h3><pre id="appDetails">Selecciona una aplicación.</pre></section><section class="card"><h2>Automatizaciones disponibles</h2><div id="tasks">Cargando…</div></section><section class="card"><h2>Resultado</h2><pre id="result">Selecciona una tarea.</pre></section>
<script>
async function load(){const r=await fetch('/tasks');const d=await r.json();const root=document.getElementById('tasks');root.replaceChildren();for(const t of d.tasks){const row=document.createElement('div');row.className='task';const info=document.createElement('div');const title=document.createElement('strong');title.textContent=t.name;const desc=document.createElement('p');desc.className='muted';desc.textContent=t.description+' · Estado: '+t.last_status;info.append(title,desc);const btn=document.createElement('button');btn.textContent='Ver plan y ejecutar';btn.onclick=()=>run(t);row.append(info,btn);root.append(row)}}
async function refreshDevice(){const r=await fetch('/resources').then(x=>x.json());document.getElementById('resources').textContent=JSON.stringify(r,null,2)}
async function performAppAction(item,action){const labels={'force-stop':'Forzar detención','disable':'Deshabilitar','enable':'Habilitar','uninstall':'Desinstalar'};const message=action==='uninstall'?'Desinstalar '+item.package+' para el usuario actual? Si es preinstalada, el APK seguirá en la partición del sistema.':labels[action]+' '+item.package+'?';if(!confirm(message+'\n\nAndroid puede rechazar la operación si Infinity no tiene privilegios suficientes.'))return;const response=await fetch('/admin/apps/action',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({package:item.package,action,confirm:true})});const result=await response.json();document.getElementById('appDetails').textContent=JSON.stringify(result,null,2);if(!response.ok)alert(result.detail?.message||result.detail||'Android rechazó la operación');await refreshApps()}
async function shareAppApk(item,share){const response=await fetch('/admin/apps/export?package='+encodeURIComponent(item.package));if(!response.ok){const error=await response.json();return alert(error.detail||'No se pudo exportar APK')}const blob=await response.blob();const apk=response.headers.get('content-type')==='application/vnd.android.package-archive';const file=new File([blob],item.package.replaceAll('.','_')+(apk?'.apk':'.zip'),{type:apk?'application/vnd.android.package-archive':'application/zip'});if(share&&navigator.share&&navigator.canShare&&navigator.canShare({files:[file]})){await navigator.share({files:[file],title:'APK '+item.package})}else{const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=file.name;a.click();setTimeout(()=>URL.revokeObjectURL(url),30000);alert('El paquete se descargó. Puedes compartirlo desde Descargas.')}}
let appOffset=0;async function refreshApps(reset=true){const filter=document.getElementById('appFilter').value;const box=document.getElementById('apps');if(reset){appOffset=0;box.replaceChildren()}else{const previousMore=box.querySelector('#loadMoreApps');if(previousMore)previousMore.remove()}const r=await fetch('/apps?category='+encodeURIComponent(filter)+'&offset='+appOffset+'&limit=200');const d=await r.json();if(reset){const meta=document.createElement('p');meta.className='muted';meta.textContent=d.available?(d.count+' paquetes · '+d.category+' · dispositivo '+d.device_id):(d.detail||'Inventario no disponible');box.append(meta)}for(const item of d.apps||[]){const row=document.createElement('div');row.className='task';const label=document.createElement('span');label.textContent=(item.label||item.package)+' · '+item.package+' · '+(item.is_system?'Sistema':'Usuario')+(item.disabled?' · Deshabilitada':'');row.append(label);const button=(text,fn)=>{const b=document.createElement('button');b.textContent=text;b.onclick=()=>fn().catch(e=>alert(e.message));row.append(b)};button('Permisos',async()=>{const response=await fetch('/admin/apps/'+encodeURIComponent(item.package)+'/permissions');const details=await response.json();if(!response.ok)throw new Error(details.detail||'No se pudieron leer permisos');const panel=document.getElementById('appDetails');panel.replaceChildren();const title=document.createElement('div');title.textContent='Permisos de '+item.package;panel.append(title);for(const permission of details.requested_permissions||[]){const permissionRow=document.createElement('div');permissionRow.className='task';const permissionLabel=document.createElement('span');permissionLabel.textContent=permission.name+' · '+(permission.granted===true?'Concedido':permission.granted===false?'Denegado':'Estado desconocido');permissionRow.append(permissionLabel);if(permission.runtime_change_supported){for(const actionName of ['grant','revoke']){const b=document.createElement('button');b.textContent=actionName==='grant'?'Conceder':'Revocar';b.onclick=async()=>{if(!confirm(actionName+' '+permission.name+' para '+item.package+'?'))return;const result=await fetch('/admin/apps/permission',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({package:item.package,permission:permission.name,action:actionName,confirm:true})});const data=await result.json();if(!result.ok)alert(data.detail||'Android rechazó el permiso');else alert('Permiso actualizado');};permissionRow.append(b)}}panel.append(permissionRow)}const ops=document.createElement('pre');ops.textContent='Accesos especiales / AppOps:\n'+details.special_app_ops;panel.append(ops);const opSelect=document.createElement('select');for(const op of ['RUN_IN_BACKGROUND','RUN_ANY_IN_BACKGROUND','WAKE_LOCK','SYSTEM_ALERT_WINDOW','GET_USAGE_STATS','REQUEST_INSTALL_PACKAGES','MANAGE_EXTERNAL_STORAGE','POST_NOTIFICATION']){const option=document.createElement('option');option.value=op;option.textContent=op;opSelect.append(option)}const modeSelect=document.createElement('select');for(const mode of ['allow','ignore','deny','default']){const option=document.createElement('option');option.value=mode;option.textContent=mode;modeSelect.append(option)}const apply=document.createElement('button');apply.textContent='Cambiar acceso especial';apply.onclick=async()=>{if(!confirm('Cambiar '+opSelect.value+' a '+modeSelect.value+' para '+item.package+'?'))return;const result=await fetch('/admin/apps/app-op',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({package:item.package,operation:opSelect.value,mode:modeSelect.value,confirm:true})});const data=await result.json();ops.textContent=JSON.stringify(data,null,2)};panel.append(opSelect,modeSelect,apply);const storage=document.createElement('button');storage.textContent='Ver tamaño, datos y caché';storage.onclick=async()=>{const response=await fetch('/admin/apps/'+encodeURIComponent(item.package)+'/storage');const data=await response.json();const info=document.createElement('pre');info.textContent=JSON.stringify(data,null,2);panel.append(info)};panel.append(storage);const special=document.createElement('select');for(const setting of ['overlay','usage','battery','unknown_sources','all_files','notifications','accessibility']){const option=document.createElement('option');option.value=setting;option.textContent='Abrir ajuste: '+setting;special.append(option)}const openSetting=document.createElement('button');openSetting.textContent='Abrir ajustes especiales de Android';openSetting.onclick=async()=>{if(!confirm('Android abrirá el ajuste nativo '+special.value+' para '+item.package+'. Tú decidirás si concedes el acceso. ¿Continuar?'))return;const response=await fetch('/admin/apps/open-special-settings',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({package:item.package,operation:special.value,confirm:true})});const data=await response.json();const info=document.createElement('pre');info.textContent=JSON.stringify(data,null,2);panel.append(info)};panel.append(special,openSetting)});button('Forzar detención',()=>performAppAction(item,'force-stop'));button(item.disabled?'Habilitar':'Deshabilitar',()=>performAppAction(item,item.disabled?'enable':'disable'));button('Desinstalar',()=>performAppAction(item,'uninstall'));button('Compartir',()=>shareAppApk(item,true));button('Exportar APK',()=>shareAppApk(item,false));box.append(row)}if(Number.isInteger(d.next_offset)){const more=document.createElement('button');more.id='loadMoreApps';more.textContent='Cargar más aplicaciones';more.onclick=()=>{appOffset=d.next_offset;refreshApps(false)};box.append(more)}}
async function run(t){const out=document.getElementById('result');try{const planResponse=await fetch('/tasks/'+encodeURIComponent(t.id)+'/plan');const plan=await planResponse.json();out.textContent=JSON.stringify(plan,null,2);if(!planResponse.ok||plan.status==='unavailable'||plan.status==='error')return;let confirm=false;if(plan.requires_confirmation){let detail=plan.summary||'Esta tarea modificará el dispositivo.';const p=plan.preview||{};if(p.files)detail+='\n\nArchivos que se eliminarían:\n'+p.files.map(x=>x.name+' · '+x.size_bytes+' bytes').join('\n');if(p.missing_before)detail+='\n\nPaquetes que faltan:\n'+p.missing_before.join(', ');if(p.upgradable_before)detail+='\n\nPaquetes con actualización disponible (simulación local):\n'+p.upgradable_before.join(', ');confirm=window.confirm('PLAN DE AUTOMATIZACIÓN\n\n'+detail+'\n\n¿Autorizas continuar?');if(!confirm)return;}const response=await fetch('/tasks/'+encodeURIComponent(t.id)+'/run',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({confirm,plan_token:plan.plan_token})});const result=await response.json();out.textContent=JSON.stringify(result,null,2);await load()}catch(error){out.textContent='Error: '+error.message}}

load().catch(e=>document.getElementById('tasks').textContent=e.message);
document.getElementById('refreshDevice').onclick=()=>refreshDevice().catch(e=>document.getElementById('resources').textContent=e.message);
document.getElementById('refreshApps').onclick=()=>refreshApps().catch(e=>document.getElementById('apps').textContent=e.message);
document.getElementById('appFilter').onchange=()=>refreshApps();document.getElementById('deviceSpecial').onclick=async()=>{const response=await fetch('/admin/device/special-access');const data=await response.json();document.getElementById('deviceSpecialDetails').textContent=JSON.stringify(data,null,2)};
refreshApps().catch(e=>document.getElementById('apps').textContent=e.message);
refreshDevice().catch(e=>document.getElementById('resources').textContent=e.message);
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="system";s.dataset.label="Sistema";document.head.appendChild(s)})();</script></body></html>"""

@app.get("/", response_class=HTMLResponse)
def home():
    return HTML

@app.get("/tasks")
def tasks():
    return {"tasks": list_tasks()}


@app.get("/tasks/{task_id}/plan")
def task_preview(task_id: str):
    plan = task_plan(task_id)
    if plan.get("status") == "error":
        raise HTTPException(status_code=404, detail=plan.get("detail"))
    plan["plan_token"] = hashlib.sha256(json.dumps(plan, sort_keys=True, ensure_ascii=False).encode("utf-8")).hexdigest()
    return plan


@app.post("/tasks/{task_id}/run")
async def execute_task(task_id: str, req: TaskRunRequest):
    return await run_task(task_id, confirm=req.confirm, plan_token=req.plan_token)

def _run_readonly(command: list[str], timeout: int = 8, max_output: int = 12000) -> dict:
    if not command or not shutil.which(command[0]):
        return {"available": False, "detail": f"No está instalado: {command[0] if command else 'comando'}"}
    try:
        result = subprocess.run(command, capture_output=True, text=True, timeout=timeout, check=False)
        return {"available": result.returncode == 0, "exit_code": result.returncode,
                "output": (result.stdout or result.stderr or "").strip()[:max_output]}
    except subprocess.TimeoutExpired:
        return {"available": False, "detail": "Tiempo de espera agotado."}
    except OSError as exc:
        return {"available": False, "detail": str(exc)}


def _read_meminfo() -> dict:
    values = {}
    try:
        for line in Path("/proc/meminfo").read_text(encoding="ascii").splitlines():
            match = re.match(r"^(\w+):\s+(\d+)\s+kB", line)
            if match:
                values[match.group(1)] = int(match.group(2)) * 1024
    except OSError:
        pass
    total = values.get("MemTotal")
    available = values.get("MemAvailable")
    swaps = []
    try:
        lines = Path("/proc/swaps").read_text(encoding="utf-8").splitlines()[1:]
        for line in lines:
            parts = line.split()
            if len(parts) >= 5:
                swaps.append({"path": parts[0], "type": parts[1], "size_kib": int(parts[2]),
                              "used_kib": int(parts[3]), "priority": int(parts[4])})
    except (OSError, ValueError):
        pass
    return {"total_bytes": total, "available_bytes": available,
            "used_bytes": (total - available) if total is not None and available is not None else None,
            "swap": swaps, "source": "/proc/meminfo and /proc/swaps" if values else "unavailable"}


@app.get("/resources")
def resources():
    storage = shutil.disk_usage(Path.home())
    memory = _read_meminfo()
    battery = _run_readonly(["termux-battery-status"], timeout=5)
    if battery.get("available"):
        try:
            battery["data"] = json.loads(battery.pop("output"))
        except (ValueError, TypeError):
            battery["detail"] = battery.get("output", "Respuesta de batería no JSON.")
    adb = _run_readonly(["adb", "devices"], timeout=5)
    return {
        "timestamp": time.strftime("%Y-%m-%d %H:%M:%S"),
        "memory": memory,
        "storage": {"path": str(Path.home()), "total_bytes": storage.total,
                    "used_bytes": storage.used, "free_bytes": storage.free},
        "battery": battery,
        "adb_devices": adb,
        "note": "Solo se muestran métricas expuestas por el sistema. No se simulan GPU, NPU, temperatura ni mediciones eléctricas."
    }


def _adb_serial(device_id: str) -> str | None:
    result = _run_readonly(["adb", "devices"], timeout=5)
    if not result.get("available"):
        return None
    rows = [line.split() for line in result.get("output", "").splitlines()[1:] if line.strip()]
    devices = [row[0] for row in rows if len(row) >= 2 and row[1] == "device"]
    if device_id != "auto":
        return device_id if device_id in devices else None
    return devices[0] if devices else None


@app.get("/apps")
def applications(
    include_system: bool = Query(default=True),
    category: str = Query(default="all", pattern="^(all|system|user|disabled|hidden)$"),
    device_id: str = Query(default="auto", max_length=128),
    offset: int = Query(default=0, ge=0),
    limit: int = Query(default=200, ge=1, le=500),
):
    serial = _adb_serial(device_id)
    if not serial:
        return {"available": False, "source": None, "count": 0, "apps": [],
                "detail": "No se detectó un dispositivo ADB autorizado. Conecta y autoriza ADB para consultar paquetes.",
                "include_system": include_system}
    command = ["adb", "-s", serial, "shell", "pm", "list", "packages"]
    if category == "system":
        command.append("-s")
    elif category == "user":
        command.append("-3")
    elif category == "disabled":
        command.append("-d")
    elif not include_system:
        command.append("-3")
    listed = _run_readonly(command, timeout=15, max_output=500000)
    if not listed.get("available"):
        return {"available": False, "source": "adb", "count": 0, "apps": [],
                "detail": listed.get("detail") or listed.get("output"), "device_id": serial}
    packages = sorted(line.split(":", 1)[-1].strip() for line in listed["output"].splitlines()
                      if line.strip().startswith("package:"))
    system_list = _run_readonly(["adb", "-s", serial, "shell", "pm", "list", "packages", "-s"], timeout=10, max_output=500000)
    disabled_list = _run_readonly(["adb", "-s", serial, "shell", "pm", "list", "packages", "-d"], timeout=10, max_output=500000)
    system_names = {line.split(":", 1)[-1].strip() for line in system_list.get("output", "").splitlines() if line.startswith("package:")}
    disabled_names = {line.split(":", 1)[-1].strip() for line in disabled_list.get("output", "").splitlines() if line.startswith("package:")}
    # Una sola consulta de dumpsys evita cientos de procesos ADB en el primer render.
    dump_all = _run_readonly(["adb", "-s", serial, "shell", "dumpsys", "package"], timeout=25, max_output=2_000_000)
    package_blocks = {}
    if dump_all.get("available"):
        matches = list(re.finditer(r"(?m)^\s*Package \[([^\]]+)\] \([^)]*\):", dump_all.get("output", "")))
        for index, match in enumerate(matches):
            block_end = matches[index + 1].start() if index + 1 < len(matches) else len(dump_all["output"])
            package_blocks[match.group(1)] = dump_all["output"][match.end():block_end]
    candidate_packages = packages if category == "hidden" else packages[offset:offset + limit]
    apps = []
    for package in candidate_packages:
        details = package_blocks.get(package, "")
        version_name = re.search(r"versionName=([^\s]+)", details)
        version_code = re.search(r"versionCode=(\d+)", details)
        label_match = re.search(r"nonLocalizedLabel=([^,}]+)", details)
        user_state = re.search(r"(?m)^\s*User 0:.*$", details)
        hidden = bool(user_state and re.search(r"\bhidden=true\b", user_state.group(0)))
        apps.append({"package": package, "label": label_match.group(1).strip() if label_match else package,
                     "is_system": package in system_names, "disabled": package in disabled_names,
                     "hidden": hidden,
                     "version_name": version_name.group(1) if version_name else None,
                     "version_code": int(version_code.group(1)) if version_code else None,
                     "details_available": bool(details)})
    if category == "hidden":
        apps = [item for item in apps if item["hidden"]]
        total = len(apps)
        apps = apps[offset:offset + limit]
    else:
        total = len(packages)
    next_offset = offset + len(apps) if offset + len(apps) < total else None
    return {"available": True, "source": "adb", "device_id": serial,
            "category": category, "count": total, "offset": offset,
            "limit": limit, "returned": len(apps), "next_offset": next_offset,
            "apps": apps, "include_system": include_system}


@app.post("/apps/uninstall")
def uninstall_user_application(req: AppActionRequest):
    """Desinstala solo una app de usuario, con confirmación y dispositivo ADB autorizado."""
    package = req.package.strip()
    if not re.fullmatch(r"[A-Za-z0-9_]+(?:\.[A-Za-z0-9_]+)+", package):
        raise HTTPException(status_code=422, detail="Identificador de paquete no válido.")
    if req.confirm is not True:
        raise HTTPException(status_code=400, detail="Confirma explícitamente la desinstalación.")
    serial = _adb_serial(req.device_id)
    if not serial:
        raise HTTPException(status_code=503, detail="No hay un dispositivo ADB autorizado.")
    installed = _run_readonly(["adb", "-s", serial, "shell", "pm", "list", "packages", "-3"], timeout=12)
    if not installed.get("available"):
        raise HTTPException(status_code=502, detail="No se pudo consultar la lista de aplicaciones de usuario.")
    packages = {line.split(":", 1)[-1].strip() for line in installed.get("output", "").splitlines()
                if line.strip().startswith("package:")}
    if package not in packages:
        raise HTTPException(status_code=403, detail="Solo se permite desinstalar paquetes identificados como aplicaciones de usuario.")
    result = _run_readonly(["adb", "-s", serial, "shell", "pm", "uninstall", "--user", "0", package], timeout=30)
    if not result.get("available") or "success" not in result.get("output", "").lower():
        raise HTTPException(status_code=502, detail="ADB no confirmó la desinstalación: " + result.get("output", result.get("detail", "sin detalle")))
    return {"status": "uninstalled", "package": package, "device_id": serial,
            "scope": "user_0", "output": result.get("output", "")}


@app.get("/health")
def health():
    return {"status": "ok", "service": "system", "tasks": len(list_tasks())}


@app.get("/capabilities")
def capabilities():
    items = module_tools("sistema")
    return {"module": "sistema", "tool_count": len(items), "tools": items,
            "source_references": [
                {"name": "FloatingAssistantService / HUD / gestos", "source": "Launcher-KDF + Laucher-LuX", "status": "reference_only_android"},
                {"name": "KdfTermuxApiClient / sincronización Termux", "source": "Launcher-KDF", "status": "reference_only_android"},
                {"name": "KdfBootReceiver / Watchdog / LauncherPersistence", "source": "Launcher-KDF + Laucher-LuX", "status": "partial"},
                {"name": "ComputeAccelerationManager / KdfAccelerationEngine", "source": "Laucher-LuX + Launcher-KDF", "status": "reference_only_device_benchmark"},
                {"name": "AutonomousEvolutionEngine / InternalAiManager", "source": "Laucher-LuX", "status": "reference_only_requires_audit"}
            ],
            "policy": {"discovery_executes_code": False, "execution_requires_permission": True}}


@app.get("/offline-cache")
def offline_cache():
    return cache_status()
