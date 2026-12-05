"""Interfaz local de Alpha CyberLab y puente acotado a Sherlock OSINT."""
from __future__ import annotations

import importlib.util
import re
import sys
from pathlib import Path
from typing import Any

from fastapi import FastAPI, HTTPException, Request
from fastapi.responses import HTMLResponse

ROOT = Path(__file__).resolve().parent
SHERLOCK_ROOT = ROOT / "OSINT" / "sherlock"
sys.path.insert(0, str(SHERLOCK_ROOT))
app = FastAPI(title="Infinity Alpha", version="1.0.0")

CORE_IMPORTS = ("requests", "requests_futures", "colorama", "tomli")
USERNAME_RE = re.compile(r"^[A-Za-z0-9_.-]{1,32}$")


def sherlock_status() -> dict[str, Any]:
    missing = [name for name in CORE_IMPORTS if importlib.util.find_spec(name) is None]
    optional = [name for name in ("pandas", "openpyxl") if importlib.util.find_spec(name) is None]
    return {"available": not missing, "missing_dependencies": missing,
            "optional_dependencies": optional,
            "sites_file": str((SHERLOCK_ROOT / "sherlock_project" / "resources" / "data.json").relative_to(ROOT))}


@app.get("/health")
def health():
    tool = sherlock_status()
    return {"service": "infinity_alpha", "status": "available" if tool["available"] else "degraded",
            "sherlock": tool}


@app.get("/api/tools")
def tools_catalog():
    status = sherlock_status()
    return {"module": "Alpha CyberLab", "tools": [
        {"id": "osint_username_search", "name": "Búsqueda pública de usuario",
         "engine": "Sherlock", "status": "available" if status["available"] else "dependencies_missing",
         "description": "Comprueba perfiles públicos que coinciden con un nombre de usuario.",
         "requires_confirmation": True, "network_access": True},
        {"id": "network_audit", "name": "Auditoría de red", "status": "planned"},
        {"id": "web_security", "name": "Seguridad web", "status": "planned"},
        {"id": "android_security", "name": "Diagnóstico Android", "status": "planned"},
        {"id": "digital_forensics", "name": "Análisis forense", "status": "planned"},
        {"id": "password_audit", "name": "Auditoría de contraseñas", "status": "planned"},
    ], "sherlock": status}


@app.post("/api/osint/username")
def search_username(payload: dict[str, Any]):
    username = str(payload.get("username") or "").strip()
    if not USERNAME_RE.fullmatch(username):
        raise HTTPException(400, "Usa un nombre de usuario de 1 a 32 caracteres (letras, números, punto, guion o guion bajo).")
    if payload.get("confirm") is not True:
        raise HTTPException(400, "Confirma la búsqueda: consultará sitios web públicos usando Internet.")
    try:
        from sherlock_project.sherlock import sherlock
        from sherlock_project.sites import SitesInformation
        from sherlock_project.notify import QueryNotify
        from sherlock_project.result import QueryStatus
    except (ImportError, ModuleNotFoundError) as exc:
        raise HTTPException(503, {"message": "Sherlock necesita dependencias de Python.", "detail": str(exc),
                                  "missing": sherlock_status()["missing_dependencies"]}) from exc

    sites_file = SHERLOCK_ROOT / "sherlock_project" / "resources" / "data.json"
    try:
        site_data = SitesInformation(str(sites_file), honor_exclusions=False).sites
        requested_site = str(payload.get("site") or "").strip()
        if requested_site:
            match = next((name for name in site_data if name.casefold() == requested_site.casefold()), None)
            if not match:
                raise HTTPException(400, "El sitio solicitado no está en el catálogo local de Sherlock.")
            site_data = {match: site_data[match]}
        elif len(site_data) > 25:
            # Default remains useful without firing hundreds of requests at once.
            site_data = dict(list(site_data.items())[:25])
        found = sherlock(username, site_data, QueryNotify(), timeout=20)
    except HTTPException:
        raise
    except Exception as exc:
        raise HTTPException(502, f"Sherlock no pudo completar la consulta: {exc}") from exc

    results = []
    for name, result in found.items():
        status = result.get("status")
        state = getattr(status, "status", status)
        state = getattr(state, "value", str(state))
        if state == QueryStatus.CLAIMED.value:
            results.append({"site": name, "url": result.get("url_user"), "status": state})
    return {"username": username, "checked_sites": len(site_data), "matches": results,
            "note": "Coincidencias públicas; no confirma identidad ni titularidad de una cuenta."}


@app.get("/", response_class=HTMLResponse)
def index():
    return HTMLResponse(r"""<!doctype html>
<html lang="es">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="theme-color" content="#0b0d13"><title>Infinity · Alpha</title>
<style>
:root{color-scheme:dark;font-family:system-ui,"Segoe UI",sans-serif;--bg:#0b0d13;--surface:#171524;--surface2:#1e1b2e;--gold:#ffd700;--silver:#f1f5f9;--muted:#a8b2c1;--line:#524564;--green:#2bd67b;--red:#ff7777}
*{box-sizing:border-box}body{margin:0;min-height:100vh;background:radial-gradient(circle at 12% 0,#2b1745 0,transparent 36%),var(--bg);color:#fafafc}
header{position:sticky;top:0;z-index:3;padding:18px max(16px,calc((100% - 1060px)/2));background:#0b0d13ed;border-bottom:1px solid #50445d;backdrop-filter:blur(12px)}
.brand{font-weight:850;font-size:1.2rem;color:var(--gold)}.sub{color:var(--muted);font-size:.88rem;margin-top:4px}nav{display:flex;gap:8px;flex-wrap:wrap;margin-top:12px}nav a,.action-link{color:var(--silver);text-decoration:none;padding:8px 11px;border:1px solid var(--line);border-radius:10px}nav a:hover,.action-link:hover{border-color:var(--gold);color:var(--gold)}
main{max-width:1060px;margin:24px auto;padding:0 16px 40px;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px}.card{background:linear-gradient(145deg,#171524f5,#101018f5);border:1px solid #554467;border-radius:16px;padding:18px;box-shadow:0 12px 28px #0005}.wide{grid-column:1/-1}
h1,h2{color:var(--gold)}h1{font-size:1.35rem;margin:0 0 7px}h2{font-size:1rem;margin:0 0 10px}p{color:var(--muted);line-height:1.55}label{display:block;margin:12px 0 6px;color:var(--silver)}input{width:100%;padding:12px;border:1px solid #554467;border-radius:10px;background:#0b0b12;color:white;font:inherit}
button{margin-top:10px;border:1px solid var(--gold);border-radius:10px;padding:11px 16px;background:linear-gradient(120deg,#ffdf73,#c6a440);color:#15121a;font-weight:800;cursor:pointer}button:disabled{opacity:.55;cursor:wait}.status{min-height:44px;padding:12px;border:1px solid #40354d;border-radius:10px;background:#0b0b12;color:var(--silver);white-space:pre-wrap;overflow-wrap:anywhere}.tools{display:grid;gap:8px}.tool{display:flex;justify-content:space-between;gap:10px;padding:10px;border:1px solid #30293a;border-radius:9px;background:#0e0d15}.good{color:var(--green)}.bad{color:var(--red)}
@media(max-width:700px){main{grid-template-columns:1fr}.wide{grid-column:auto}header{position:static}}
</style>
<script>document.write('<link rel="stylesheet" href="'+location.protocol+'//'+location.hostname+':4445/static/kdf-theme.css">')</script>
</head><body>
<header><div class="brand">∞ INFINITY ALPHA</div><div class="sub">Herramientas locales de investigación pública · Puerto 4454</div>
<nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4442/">Taller</a><a href="http://127.0.0.1:4443/">Studio</a><a href="http://127.0.0.1:4447/">Media</a><a href="http://127.0.0.1:4451/">MCP · Skills</a></nav></header>
<main><section class="card wide"><h1>Alpha · CyberLab</h1><p>Consulta sitios públicos con las herramientas instaladas. La consulta envía el nombre de usuario a sitios web externos y pide confirmación antes de comenzar.</p></section>
<section class="card"><h2>Búsqueda pública de usuario</h2><label for="u">Nombre de usuario</label><input id="u" maxlength="32" autocomplete="off" placeholder="Ejemplo: usuario123"><button id="go" type="button">Consultar en Internet</button></section>
<section class="card"><h2>Resultado</h2><div id="o" class="status">Listo para consultar.</div></section>
<section class="card wide"><h2>Herramientas y dependencias</h2><div id="s" class="tools status">Consultando disponibilidad…</div></section></main>
<script>
const output=document.querySelector('#o'),button=document.querySelector('#go');
button.onclick=async()=>{const username=document.querySelector('#u').value.trim();if(!/^[A-Za-z0-9_.-]{1,32}$/.test(username)){output.textContent='Escribe un usuario válido (1–32 letras, números, punto, guion o guion bajo).';return;}if(!confirm('La consulta enviará este nombre de usuario a sitios web públicos. ¿Continuar?'))return;button.disabled=true;output.textContent='Consultando sitios públicos…';try{const r=await fetch('/api/osint/username',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({username,confirm:true})});const d=await r.json();output.textContent=r.ok?JSON.stringify(d,null,2):JSON.stringify(d.detail||d,null,2)}catch(e){output.textContent='No se completó la consulta: '+e.message}finally{button.disabled=false}};
fetch('/api/tools').then(r=>r.json()).then(d=>{const box=document.querySelector('#s');box.replaceChildren();for(const tool of(d.tools||[])){const row=document.createElement('div');row.className='tool';const name=document.createElement('span');name.textContent=tool.name||tool.id||'Herramienta';const state=document.createElement('strong');state.className=tool.status==='available'?'good':'bad';state.textContent=tool.status==='available'?'Disponible':(tool.status==='dependencies_missing'?'Faltan dependencias':tool.status==='planned'?'En desarrollo':tool.status);row.append(name,state);box.append(row)}if(!d.tools?.length)box.textContent='No hay herramientas registradas.'}).catch(e=>document.querySelector('#s').textContent='No se pudo consultar: '+e.message);
</script>
<script>(function(){var s=document.createElement('script');s.src=location.protocol+'//'+location.hostname+':4445/static/kdf-theme.js';document.body.appendChild(s)})();</script>
<script>(function(){var s=document.createElement('script');s.src=location.protocol+'//'+location.hostname+':4445/static/module-assistant.js';s.dataset.module='alpha';s.dataset.label='Alpha';document.head.appendChild(s)})();</script>
</body></html>""")
