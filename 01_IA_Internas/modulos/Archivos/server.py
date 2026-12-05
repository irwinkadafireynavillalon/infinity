from __future__ import annotations

import os
from pathlib import Path

from fastapi import FastAPI, HTTPException, Query
from fastapi.responses import FileResponse, HTMLResponse
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status

app = FastAPI(title="Infinity Archivos", version="1.0.0")

def _root() -> Path:
    configured = os.getenv("INFINITY_FILES_ROOT")
    if configured:
        root = Path(configured).expanduser().resolve()
    else:
        shared = Path.home() / "storage" / "shared"
        root = (shared if shared.is_dir() else Path.home()).resolve()
    root.mkdir(parents=True, exist_ok=True)
    return root

def _safe_path(relative: str = "") -> Path:
    root = _root()
    candidate = (root / relative).resolve()
    if candidate != root and root not in candidate.parents:
        raise HTTPException(status_code=403, detail="La ruta solicitada sale del directorio permitido.")
    return candidate

HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Archivos</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:18px;max-width:1100px;margin:auto}h1,h2{color:#ffdf73}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:15px;margin:14px 0}.muted{color:#aaa1b4}.entry{display:flex;justify-content:space-between;gap:10px;padding:10px;border-bottom:1px solid #393040}.entry button{background:#30263c;color:#ffdf73;border:1px solid #59476d;border-radius:8px;padding:7px 10px}pre{white-space:pre-wrap;overflow-wrap:anywhere;max-height:55vh;overflow:auto;background:#0b0b12;padding:12px;border-radius:9px}nav a{color:#ffdf73;margin-right:12px}
</style></head><body><header><h1>∞ Infinity · Archivos</h1><p class="muted">Explorador seguro de lectura. Solo muestra contenido dentro de la carpeta autorizada del dispositivo.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4449/">Sistema</a><a href="http://127.0.0.1:4448/">Seguridad</a></nav></header>
<section class="card"><strong id="root">Directorio permitido</strong><div id="path" class="muted"></div><div id="entries">Cargando…</div></section><section class="card"><h2>Vista previa de texto</h2><pre id="preview">Selecciona un archivo de texto.</pre></section>
<script>
let current='';async function browse(path=''){const r=await fetch('/browse?path='+encodeURIComponent(path));const d=await r.json();if(!r.ok)throw new Error(d.detail||'Error');current=d.path;document.getElementById('root').textContent='Raíz: '+d.root;document.getElementById('path').textContent='/'+current;const box=document.getElementById('entries');box.replaceChildren();if(current){const up=document.createElement('button');up.textContent='↑ Subir';up.onclick=()=>browse(current.split('/').slice(0,-1).join('/'));box.append(up)}for(const item of d.entries){const row=document.createElement('div');row.className='entry';const label=document.createElement('span');label.textContent=(item.is_dir?'📁 ':'📄 ')+item.name;const btn=document.createElement('button');btn.textContent=item.is_dir?'Abrir':'Vista previa';btn.onclick=()=>item.is_dir?browse(item.path):read(item.path);row.append(label,btn);if(!item.is_dir){const dl=document.createElement('a');dl.href='/download?path='+encodeURIComponent(item.path);dl.textContent='Descargar';dl.style.color='#ffdf73';dl.style.alignSelf='center';row.append(dl)}box.append(row)}}
async function read(path){const r=await fetch('/read?path='+encodeURIComponent(path));const d=await r.json();document.getElementById('preview').textContent=r.ok?d.content:(d.detail||'No se pudo leer el archivo')}
browse().catch(e=>document.getElementById('entries').textContent=e.message);
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="files";s.dataset.label="Archivos";document.head.appendChild(s)})();</script></body></html>"""

@app.get("/", response_class=HTMLResponse)
def home():
    return HTML

@app.get("/browse")
def browse(path: str = Query(default="")):
    folder = _safe_path(path)
    if not folder.is_dir():
        raise HTTPException(status_code=404, detail="No existe ese directorio.")
    entries = []
    try:
        children = sorted(folder.iterdir(), key=lambda p: (not p.is_dir(), p.name.casefold()))
    except PermissionError as exc:
        raise HTTPException(status_code=403, detail="No hay permiso para leer este directorio.") from exc
    for item in children[:500]:
        try:
            resolved = item.resolve()
            if resolved != _root() and _root() not in resolved.parents:
                continue
            entries.append({"name": item.name, "path": resolved.relative_to(_root()).as_posix(), "is_dir": item.is_dir(), "size": item.stat().st_size if item.is_file() else None})
        except OSError:
            continue
    return {"root": str(_root()), "path": folder.relative_to(_root()).as_posix() if folder != _root() else "", "entries": entries}

@app.get("/read")
def read_file(path: str = Query(...)):
    target = _safe_path(path)
    if not target.is_file():
        raise HTTPException(status_code=404, detail="No se encontró el archivo.")
    if target.stat().st_size > 1024 * 1024:
        raise HTTPException(status_code=413, detail="La vista previa está limitada a 1 MB.")
    try:
        content = target.read_text(encoding="utf-8")
    except UnicodeDecodeError as exc:
        raise HTTPException(status_code=415, detail="El archivo no es texto UTF-8; usa Descargar.") from exc
    return {"path": target.relative_to(_root()).as_posix(), "content": content}

@app.get("/download")
def download(path: str = Query(...)):
    target = _safe_path(path)
    if not target.is_file():
        raise HTTPException(status_code=404, detail="No se encontró el archivo.")
    return FileResponse(target, filename=target.name)

@app.get("/health")
def health():
    return {"status": "ok", "service": "files", "root": str(_root()), "mode": "read_only"}


@app.get("/capabilities")
def capabilities():
    items = module_tools("archivos")
    return {"module": "archivos", "tool_count": len(items), "tools": items,
            "policy": {"discovery_executes_code": False, "execution_requires_permission": True}}


@app.get("/offline-cache")
def offline_cache():
    return cache_status()
