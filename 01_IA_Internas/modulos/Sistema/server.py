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

from modulos.Sistema.automation.engine import list_tasks, run_task
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status

app = FastAPI(title="Infinity Sistema", version="1.0.0")

class TaskRunRequest(BaseModel):
    confirm: bool = False

HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Sistema</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:20px;max-width:1100px;margin:auto}h1,h2{color:#ffdf73}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:16px;margin:14px 0}.muted{color:#aaa1b4}.task{display:flex;justify-content:space-between;gap:12px;align-items:center;border-bottom:1px solid #393040;padding:12px 0}.task:last-child{border:0}button{background:#e5c158;color:#17131f;border:0;padding:9px 12px;border-radius:9px;font-weight:800}pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#0b0b12;padding:12px;border-radius:9px}nav a{color:#ffdf73;margin-right:12px}@media(max-width:600px){.task{align-items:flex-start;flex-direction:column}}
</style></head><body><header><h1>∞ Infinity · Sistema</h1><p class="muted">Automatización y tareas programadas con confirmación para operaciones que modifican o eliminan datos.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4448/">Seguridad</a><a href="http://127.0.0.1:4450/">Archivos</a></nav></header>
<section class="card"><h2>Estado del dispositivo y recursos</h2><button id="refreshDevice">Actualizar estado</button><pre id="resources">Consultando métricas disponibles…</pre></section><section class="card"><h2>Aplicaciones instaladas</h2><p class="muted">Lectura mediante Termux:API o ADB autorizado. No desinstala ni altera paquetes.</p><div id="apps">Consultando inventario…</div></section><section class="card"><h2>Automatizaciones disponibles</h2><div id="tasks">Cargando…</div></section><section class="card"><h2>Resultado</h2><pre id="result">Selecciona una tarea.</pre></section>
<script>
async function load(){const r=await fetch('/tasks');const d=await r.json();const root=document.getElementById('tasks');root.replaceChildren();for(const t of d.tasks){const row=document.createElement('div');row.className='task';const info=document.createElement('div');const title=document.createElement('strong');title.textContent=t.name;const desc=document.createElement('p');desc.className='muted';desc.textContent=t.description+' · Estado: '+t.last_status;info.append(title,desc);const btn=document.createElement('button');btn.textContent='Ejecutar';btn.onclick=()=>run(t);row.append(info,btn);root.append(row)}}
async function refreshDevice(){const r=await fetch('/resources').then(x=>x.json());const a=await fetch('/apps').then(x=>x.json());document.getElementById('resources').textContent=JSON.stringify(r,null,2);const box=document.getElementById('apps');box.replaceChildren();const meta=document.createElement('p');meta.className='muted';meta.textContent=a.available?(a.count+' aplicaciones · origen: '+a.source):('Inventario no disponible: '+(a.detail||'No hay Termux:API ni dispositivo ADB autorizado.'));box.append(meta);for(const item of (a.apps||[])){const row=document.createElement('div');row.className='task';const label=document.createElement('span');label.textContent=(item.label||item.package||item.name||'Aplicación')+' · '+(item.package||'');row.append(label);box.append(row)}}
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

@app.post("/tasks/{task_id}/run")
async def execute_task(task_id: str, req: TaskRunRequest):
    return await run_task(task_id, confirm=req.confirm)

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
