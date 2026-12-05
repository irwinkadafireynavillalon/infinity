from __future__ import annotations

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


class AppActionRequest(BaseModel):
    package: str
    device_id: str = "auto"
    confirm: bool = False

HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Sistema</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:20px;max-width:1100px;margin:auto}h1,h2{color:#ffdf73}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:16px;margin:14px 0}.muted{color:#aaa1b4}.task{display:flex;justify-content:space-between;gap:12px;align-items:center;border-bottom:1px solid #393040;padding:12px 0}.task:last-child{border:0}button{background:#e5c158;color:#17131f;border:0;padding:9px 12px;border-radius:9px;font-weight:800}pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#0b0b12;padding:12px;border-radius:9px}nav a{color:#ffdf73;margin-right:12px}@media(max-width:600px){.task{align-items:flex-start;flex-direction:column}}
</style></head><body><header><h1>∞ Infinity · Sistema</h1><p class="muted">Automatización y tareas programadas con confirmación para operaciones que modifican o eliminan datos.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4448/">Seguridad</a><a href="http://127.0.0.1:4450/">Archivos</a></nav></header>
<section class="card"><h2>Estado del dispositivo y recursos</h2><button id="refreshDevice">Actualizar estado</button><pre id="resources">Consultando métricas disponibles…</pre></section><section class="card"><h2>Aplicaciones instaladas</h2><p class="muted">Lectura mediante ADB autorizado. No desinstala ni altera paquetes.</p><div id="apps">Consultando inventario…</div></section><section class="card"><h2>Automatizaciones disponibles</h2><div id="tasks">Cargando…</div></section><section class="card"><h2>Resultado</h2><pre id="result">Selecciona una tarea.</pre></section>
<script>
async function load(){const r=await fetch('/tasks');const d=await r.json();const root=document.getElementById('tasks');root.replaceChildren();for(const t of d.tasks){const row=document.createElement('div');row.className='task';const info=document.createElement('div');const title=document.createElement('strong');title.textContent=t.name;const desc=document.createElement('p');desc.className='muted';desc.textContent=t.description+' · Estado: '+t.last_status;info.append(title,desc);const btn=document.createElement('button');btn.textContent='Ejecutar';btn.onclick=()=>run(t);row.append(info,btn);root.append(row)}}
async function refreshDevice(){const r=await fetch('/resources').then(x=>x.json());const a=await fetch('/apps').then(x=>x.json());document.getElementById('resources').textContent=JSON.stringify(r,null,2);const box=document.getElementById('apps');box.replaceChildren();const meta=document.createElement('p');meta.className='muted';meta.textContent=a.available?(a.count+' aplicaciones · origen: '+a.source):('Inventario no disponible: '+(a.detail||'No hay Termux:API ni dispositivo ADB autorizado.'));box.append(meta);for(const item of (a.apps||[])){const row=document.createElement('div');row.className='task';const label=document.createElement('span');label.textContent=(item.label||item.package||item.name||'Aplicación')+' · '+(item.package||'');row.append(label);if(item.package){const btn=document.createElement('button');btn.textContent='Desinstalar';btn.onclick=async()=>{if(!window.confirm('¿Desinstalar esta aplicación de usuario?\\n'+item.package+'\\n\\nNo se tocarán aplicaciones del sistema.'))return;btn.disabled=true;try{const response=await fetch('/apps/uninstall',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({package:item.package,confirm:true})});const result=await response.json();if(!response.ok)throw new Error(result.detail||('HTTP '+response.status));document.getElementById('result').textContent=JSON.stringify(result,null,2);await refreshDevice()}catch(error){document.getElementById('result').textContent='No se completó la desinstalación: '+error.message;btn.disabled=false}};row.append(btn)}box.append(row)}}
async function run(t){let confirm=false;if(t.id==='cleanup_outputs'){confirm=window.confirm('Esta tarea elimina archivos multimedia de más de 24 horas. ¿Confirmas la limpieza?');if(!confirm)return}const r=await fetch('/tasks/'+encodeURIComponent(t.id)+'/run',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({confirm})});const d=await r.json();document.getElementById('result').textContent=JSON.stringify(d,null,2);await load()}
load().catch(e=>document.getElementById('tasks').textContent=e.message);
document.getElementById('refreshDevice').onclick=()=>refreshDevice().catch(e=>document.getElementById('resources').textContent=e.message);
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
    return plan


@app.post("/tasks/{task_id}/run")
async def execute_task(task_id: str, req: TaskRunRequest):
    return await run_task(task_id, confirm=req.confirm)

def _run_readonly(command: list[str], timeout: int = 8) -> dict:
    if not command or not shutil.which(command[0]):
        return {"available": False, "detail": f"No está instalado: {command[0] if command else 'comando'}"}
    try:
        result = subprocess.run(command, capture_output=True, text=True, timeout=timeout, check=False)
        return {"available": result.returncode == 0, "exit_code": result.returncode,
                "output": (result.stdout or result.stderr or "").strip()[:12000]}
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
    category: str = Query(default="all", pattern="^(all|system|user|disabled)$"),
    device_id: str = Query(default="auto", max_length=128),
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
    listed = _run_readonly(command, timeout=15)
    if not listed.get("available"):
        return {"available": False, "source": "adb", "count": 0, "apps": [],
                "detail": listed.get("detail") or listed.get("output"), "device_id": serial}
    packages = sorted(line.split(":", 1)[-1].strip() for line in listed["output"].splitlines()
                      if line.strip().startswith("package:"))
    apps = []
    for package in packages[:200]:
        info = _run_readonly(["adb", "-s", serial, "shell", "dumpsys", "package", package], timeout=6)
        details = info.get("output", "")
        version_name = re.search(r"versionName=([^\s]+)", details)
        version_code = re.search(r"versionCode=(\d+)", details)
        system_list = _run_readonly(["adb", "-s", serial, "shell", "pm", "list", "packages", "-s", package], timeout=5)
        system_names = {line.split(":", 1)[-1].strip() for line in system_list.get("output", "").splitlines() if line.startswith("package:")}
        disabled_list = _run_readonly(["adb", "-s", serial, "shell", "pm", "list", "packages", "-d", package], timeout=5)
        disabled_names = {line.split(":", 1)[-1].strip() for line in disabled_list.get("output", "").splitlines() if line.startswith("package:")}
        label_match = re.search(r"nonLocalizedLabel=([^,}]+)", details)
        apps.append({"package": package, "label": label_match.group(1).strip() if label_match else package,
                     "is_system": package in system_names, "disabled": package in disabled_names,
                     "version_name": version_name.group(1) if version_name else None,
                     "version_code": int(version_code.group(1)) if version_code else None})
    return {"available": True, "source": "adb", "device_id": serial,
            "category": category, "count": len(packages), "returned": len(apps), "apps": apps,
            "include_system": include_system}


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
