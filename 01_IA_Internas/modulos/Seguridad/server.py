from __future__ import annotations

from fastapi import FastAPI
from fastapi.responses import HTMLResponse

from modulos.Infinity.orchestrator import capability_status
from modulos.Infinity.service_manager import all_status
from modulos.Seguridad.observability.log import get_observability_snapshot
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status

app = FastAPI(title="Infinity Seguridad", version="1.0.0")

HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Seguridad</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:20px;max-width:1100px;margin:auto}h1,h2{color:#ffdf73}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:14px}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:16px}.muted{color:#aaa1b4}.status{white-space:pre-wrap;overflow-wrap:anywhere;max-height:420px;overflow:auto;background:#0b0b12;padding:12px;border-radius:9px}button{background:#e5c158;color:#17131f;border:0;padding:10px 14px;border-radius:9px;font-weight:800}nav a{color:#ffdf73;margin-right:12px}
</style></head><body><header><h1>∞ Infinity · Seguridad</h1><p class="muted">Observabilidad, auditoría de capacidades y estado de servicios. Modo de solo lectura.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4442/">Taller</a><a href="http://127.0.0.1:4443/">Studio</a><a href="http://127.0.0.1:4447/">Media</a></nav></header>
<div class="grid"><section class="card"><h2>Métricas</h2><div id="metrics" class="status">Consultando…</div></section><section class="card"><h2>Servicios</h2><div id="services" class="status">Consultando…</div></section><section class="card"><h2>Capacidades</h2><div id="caps" class="status">Consultando…</div></section><section class="card"><h2>Eventos recientes</h2><div id="events" class="status">Consultando…</div></section></div>
<p><button id="refresh">Actualizar auditoría</button></p>
<script>
async function load(){const [a,b,c]=await Promise.all([fetch('/snapshot').then(r=>r.json()),fetch('/services').then(r=>r.json()),fetch('/capabilities').then(r=>r.json())]);document.getElementById('metrics').textContent=JSON.stringify(a.metrics,null,2);document.getElementById('events').textContent=JSON.stringify(a.recent_events,null,2);document.getElementById('services').textContent=JSON.stringify(b.services,null,2);document.getElementById('caps').textContent=JSON.stringify(c.capabilities,null,2)}
document.getElementById('refresh').onclick=()=>load().catch(e=>alert(e.message));load().catch(e=>{document.getElementById('metrics').textContent=e.message});
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="security";s.dataset.label="Seguridad";document.head.appendChild(s)})();</script></body></html>"""

@app.get("/", response_class=HTMLResponse)
def home():
    return HTML

@app.get("/snapshot")
def snapshot():
    return get_observability_snapshot()

@app.get("/services")
def services():
    return {"services": all_status()}

@app.get("/capabilities")
def capabilities():
    return capability_status()

@app.get("/health")
def health():
    return {"status": "ok", "service": "security", "mode": "read_only"}


@app.get("/tool-inventory")
def tool_inventory():
    items = module_tools("seguridad")
    return {"module": "seguridad", "tool_count": len(items), "tools": items,
            "source_references": [
                {"name": "DeviceShieldManager", "source": "Laucher-LuX", "status": "reference_only_android"},
                {"name": "KdfDeviceGuard", "source": "Launcher-KDF", "status": "reference_only_android"},
                {"name": "RiskScannerDialog", "source": "LinguaFlow", "status": "reference_only_rules_review"}
            ]}


@app.get("/offline-cache")
def offline_cache():
    return cache_status()
