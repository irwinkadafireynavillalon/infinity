from __future__ import annotations

import json
import re
import shutil
import subprocess
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from fastapi.responses import HTMLResponse

from modulos.Infinity.orchestrator import capability_status
from modulos.Infinity.service_manager import all_status
from modulos.Seguridad.observability.log import get_observability_snapshot
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status
from modulos.Seguridad.url_audit import audit_url

app = FastAPI(title="Infinity Seguridad", version="1.0.0")

HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Seguridad</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:20px;max-width:1100px;margin:auto}h1,h2{color:#ffdf73}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:14px}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:16px}.muted{color:#aaa1b4}.status{white-space:pre-wrap;overflow-wrap:anywhere;max-height:420px;overflow:auto;background:#0b0b12;padding:12px;border-radius:9px}button{background:#e5c158;color:#17131f;border:0;padding:10px 14px;border-radius:9px;font-weight:800}nav a{color:#ffdf73;margin-right:12px}
</style></head><body><header><h1>∞ Infinity · Seguridad</h1><p class="muted">Observabilidad, auditoría de capacidades y estado de servicios. Modo de solo lectura.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4442/">Taller</a><a href="http://127.0.0.1:4443/">Studio</a><a href="http://127.0.0.1:4447/">Media</a></nav></header>
<div class="grid"><section class="card"><h2>Métricas</h2><div id="metrics" class="status">Consultando…</div></section><section class="card"><h2>Red, DNS y VPN</h2><div id="network" class="status">Consultando…</div></section><section class="card"><h2>Servicios</h2><div id="services" class="status">Consultando…</div></section><section class="card"><h2>Capacidades</h2><div id="caps" class="status">Consultando…</div></section><section class="card"><h2>Eventos recientes</h2><div id="events" class="status">Consultando…</div></section></div>
<p><button id="refresh">Actualizar auditoría</button></p>
<section class="card" style="margin-top:14px"><h2>Auditor local de URL</h2><p class="muted">Normaliza la dirección y marca señales visibles. No abre el sitio ni consulta reputación remota.</p><label for="auditUrl">URL HTTP o HTTPS</label><input id="auditUrl" type="url" placeholder="https://ejemplo.com" autocomplete="off" style="display:block;width:100%;margin:8px 0 12px;padding:11px;background:#0b0b12;color:#fff;border:1px solid #493b58;border-radius:9px"><button id="auditButton">Analizar URL</button><pre id="auditResult" class="status" aria-live="polite">El análisis se ejecuta en este dispositivo.</pre></section>
<script>
async function load(){const [a,b,c,n]=await Promise.all([fetch('/snapshot').then(r=>r.json()),fetch('/services').then(r=>r.json()),fetch('/capabilities').then(r=>r.json()),fetch('/network').then(r=>r.json())]);document.getElementById('metrics').textContent=JSON.stringify(a.metrics,null,2);document.getElementById('events').textContent=JSON.stringify(a.recent_events,null,2);document.getElementById('services').textContent=JSON.stringify(b.services,null,2);document.getElementById('caps').textContent=JSON.stringify(c.capabilities,null,2);document.getElementById('network').textContent=JSON.stringify(n,null,2)}
document.getElementById('refresh').onclick=()=>load().catch(e=>alert(e.message));load().catch(e=>{document.getElementById('metrics').textContent=e.message});
document.getElementById('auditButton').onclick=async()=>{const out=document.getElementById('auditResult');out.textContent='Analizando localmente…';try{const r=await fetch('/url/audit',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({url:document.getElementById('auditUrl').value})});const data=await r.json();if(!r.ok)throw new Error(data.detail||'No se pudo analizar la URL');out.textContent=JSON.stringify(data,null,2)}catch(e){out.textContent=e.message}};
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="security";s.dataset.label="Seguridad";document.head.appendChild(s)})();</script></body></html>"""

@app.get("/", response_class=HTMLResponse)
def home():
    return HTML

class URLAuditRequest(BaseModel):
    url: str

@app.post("/url/audit")
def url_audit(request: URLAuditRequest):
    try:
        return audit_url(request.url)
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc

@app.get("/snapshot")
def snapshot():
    return get_observability_snapshot()

@app.get("/services")
def services():
    return {"services": all_status()}

@app.get("/capabilities")
def capabilities():
    return capability_status()


def _read_command(command: list[str], timeout: int = 5) -> dict:
    if not command or not shutil.which(command[0]):
        return {"available": False, "detail": f"No disponible: {command[0] if command else 'comando'}"}
    try:
        result = subprocess.run(command, capture_output=True, text=True, timeout=timeout, check=False)
        output = (result.stdout or result.stderr or "").strip()
        return {"available": result.returncode == 0, "exit_code": result.returncode,
                "output": output[:10000]}
    except (OSError, subprocess.TimeoutExpired) as exc:
        return {"available": False, "detail": str(exc)}


@app.get("/network")
def network_snapshot():
    interfaces = _read_command(["ip", "-brief", "address"])
    routes = _read_command(["ip", "route", "show"])
    links = _read_command(["ip", "-brief", "link"])
    dns = []
    for key in ("net.dns1", "net.dns2", "net.dns3", "net.dns4"):
        item = _read_command(["getprop", key], timeout=2)
        value = item.get("output", "").strip()
        if item.get("available") and value and value not in {"0.0.0.0", "::"}:
            dns.append({"source": key, "value": value})
    private_dns = {
        "mode": _read_command(["settings", "get", "global", "private_dns_mode"], timeout=2),
        "specifier": _read_command(["settings", "get", "global", "private_dns_specifier"], timeout=2),
    }
    link_text = links.get("output", "")
    vpn_interfaces = sorted({
        line.split()[0].rstrip(":")
        for line in link_text.splitlines()
        if line.split() and re.search(r"(tun|wg|ppp|ipsec)", line.split()[0], re.I)
    })
    wifi = _read_command(["termux-wifi-connectioninfo"], timeout=5)
    if wifi.get("available"):
        try:
            parsed = json.loads(wifi.get("output", "{}"))
            wifi["summary"] = {key: parsed.get(key) for key in
                               ("ssid", "ip", "link_speed_mbps", "frequency_mhz", "network_id")
                               if parsed.get(key) is not None}
            wifi.pop("output", None)
        except ValueError:
            pass
    return {
        "interfaces": interfaces,
        "routes": routes,
        "dns": dns,
        "android_private_dns": private_dns,
        "vpn_interfaces_detected": vpn_interfaces,
        "wifi": wifi,
        "mode": "read_only",
        "limitations": "Detectar una interfaz VPN no confirma que todo el tráfico esté tunelizado. Android/OEM puede bloquear la lectura de DNS o ajustes globales."
    }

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
