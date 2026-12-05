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
    return HTMLResponse("""<!doctype html><html lang=es><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>
<title>Infinity · Alpha</title><style>body{font:16px system-ui;max-width:760px;margin:3rem auto;padding:0 1rem;background:#111019;color:#eee}h1{color:#f2ce64}section{padding:1rem;margin:1rem 0;border:1px solid #50445d;border-radius:12px}input,button{font:inherit;padding:.7rem;border-radius:8px}input{background:#090910;color:#fff;border:1px solid #50445d}button{background:#e5c158;border:0;cursor:pointer}pre{white-space:pre-wrap;overflow-wrap:anywhere}</style>
<h1>∞ Alpha · CyberLab</h1><p>Herramientas de investigación pública y estado real de sus dependencias.</p>
<section><h2>Búsqueda pública de usuario</h2><p>Consulta hasta 25 sitios del catálogo local. Solo se envía el nombre de usuario tras confirmar.</p>
<input id=u maxlength=32 placeholder='nombre de usuario'><button id=go>Consultar Internet</button><pre id=o></pre></section>
<section><h2>Estado de herramientas</h2><pre id=s>cargando…</pre></section>
<script>const out=document.querySelector('#o');document.querySelector('#go').onclick=async()=>{const username=document.querySelector('#u').value.trim();if(!username)return; if(!confirm('La consulta enviará este nombre a sitios web públicos. ¿Continuar?'))return;out.textContent='Consultando…';try{const r=await fetch('/api/osint/username',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({username,confirm:true})});const d=await r.json();out.textContent=r.ok?JSON.stringify(d,null,2):JSON.stringify(d.detail||d,null,2)}catch(e){out.textContent=String(e)}};fetch('/api/tools').then(r=>r.json()).then(d=>document.querySelector('#s').textContent=JSON.stringify(d,null,2)).catch(e=>document.querySelector('#s').textContent=String(e));</script>
""")
