from __future__ import annotations

import os
import shutil
from pathlib import Path

from fastapi import FastAPI, HTTPException, Query, Request
from fastapi.responses import FileResponse, HTMLResponse

app = FastAPI(title="Infinity Archivos", version="1.0.0")

def _roots() -> dict[str, tuple[str, Path]]:
    configured = os.getenv("INFINITY_FILES_ROOT")
    if configured:
        shared = Path(configured).expanduser().resolve()
        shared_label = "Almacenamiento compartido configurado"
    else:
        shared = Path.home() / "storage" / "shared"
        if shared.is_dir():
            shared_label = "Almacenamiento compartido Android"
        else:
            shared = Path.home()
            shared_label = "Archivos de Termux (falta permiso de almacenamiento Android)"
        shared = shared.resolve()
    workspace = Path(os.getenv("INFINITY_WORKSPACE_ROOT", Path(__file__).resolve().parents[3])).expanduser().resolve()
    return {"shared": (shared_label, shared), "workspace": ("Ir a Workspace", workspace)}

def _root(root_id: str = "shared") -> Path:
    roots = _roots()
    if root_id not in roots:
        raise HTTPException(status_code=400, detail="Raíz de archivos desconocida.")
    root = roots[root_id][1]
    root.mkdir(parents=True, exist_ok=True)
    return root

def _safe_path(relative: str = "", root_id: str = "shared") -> Path:
    root = _root(root_id)
    candidate = (root / relative).resolve()
    if candidate != root and root not in candidate.parents:
        raise HTTPException(status_code=403, detail="La ruta solicitada sale del directorio permitido.")
    return candidate

HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Archivos</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:18px;max-width:1100px;margin:auto}h1,h2{color:#ffdf73}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:15px;margin:14px 0}.muted{color:#aaa1b4}.entry{display:flex;justify-content:space-between;align-items:center;gap:8px;padding:10px;border-bottom:1px solid #393040;flex-wrap:wrap}.entry button,.toolbar button{background:#30263c;color:#ffdf73;border:1px solid #59476d;border-radius:8px;padding:7px 10px}pre{white-space:pre-wrap;overflow-wrap:anywhere;max-height:55vh;overflow:auto;background:#0b0b12;padding:12px;border-radius:9px}nav a{color:#ffdf73;margin-right:12px}
</style></head><body><header><h1>∞ Infinity · Archivos</h1><p class="muted">Gestiona elementos dentro de la carpeta autorizada. Las rutas externas están bloqueadas y borrar pide confirmación.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4449/">Sistema</a><a href="http://127.0.0.1:4448/">Seguridad</a></nav></header>
<section class="card"><label for="root-choice">Ir a:</label> <select id="root-choice"></select><strong id="root">Directorio permitido</strong><div id="path" class="muted"></div><div class="toolbar"><button id="new-folder">Nueva carpeta</button><button id="paste" disabled>Pegar aquí</button><span id="notice" class="muted" aria-live="polite"></span></div><div id="entries">Cargando…</div></section><section class="card"><h2>Vista previa de texto</h2><pre id="preview">Selecciona un archivo de texto.</pre></section>
<script>
let current='',copyPath='',movePath='',rootId='shared';const note=t=>document.getElementById('notice').textContent=t;async function action(body){const r=await fetch('/action',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({...body,root:rootId})});const d=await r.json();if(!r.ok)throw new Error(d.detail||'No se pudo completar la operación');return d}async function browse(path=''){const r=await fetch('/browse?root='+encodeURIComponent(rootId)+'&path='+encodeURIComponent(path));const d=await r.json();if(!r.ok)throw new Error(d.detail||'Error');current=d.path;document.getElementById('root').textContent='Raíz autorizada: '+d.root;document.getElementById('path').textContent='/'+current;const box=document.getElementById('entries');box.replaceChildren();if(current){const up=document.createElement('button');up.textContent='↑ Subir';up.onclick=()=>browse(current.split('/').slice(0,-1).join('/'));box.append(up)}for(const item of d.entries){const row=document.createElement('div');row.className='entry';const label=document.createElement('span');label.textContent=(item.is_dir?'📁 ':'📄 ')+item.name;const btn=document.createElement('button');btn.textContent=item.is_dir?'Abrir':'Vista previa';btn.onclick=()=>item.is_dir?browse(item.path):read(item.path);row.append(label,btn);const copy=document.createElement('button');copy.textContent='Copiar';copy.onclick=()=>{copyPath=item.path;movePath='';document.getElementById('paste').disabled=false;note('Seleccionado para copiar: '+item.name)};row.append(copy);const cut=document.createElement('button');cut.textContent='Mover';cut.onclick=()=>{movePath=item.path;copyPath='';document.getElementById('paste').disabled=false;note('Seleccionado para mover: '+item.name)};row.append(cut);const rename=document.createElement('button');rename.textContent='Renombrar';rename.onclick=async()=>{const name=prompt('Nuevo nombre',item.name);if(!name)return;try{await action({action:'rename',source:item.path,name});note('Elemento renombrado.');await browse(current)}catch(e){note(e.message)}};row.append(rename);const del=document.createElement('button');del.textContent='Eliminar';del.onclick=async()=>{if(!confirm('¿Eliminar «'+item.name+'»? Esta acción no se puede deshacer.'))return;try{await action({action:'delete',source:item.path,confirm:true});note('Elemento eliminado.');await browse(current)}catch(e){note(e.message)}};row.append(del);if(!item.is_dir){const dl=document.createElement('a');dl.href='/download?root='+encodeURIComponent(rootId)+'&path='+encodeURIComponent(item.path);dl.textContent='Descargar';dl.style.color='#ffdf73';dl.style.alignSelf='center';row.append(dl);const share=document.createElement('button');share.textContent='Compartir';share.onclick=async()=>{try{const response=await fetch(dl.href);if(!response.ok)throw new Error();const blob=await response.blob();const file=new File([blob],item.name,{type:blob.type||'application/octet-stream'});if(navigator.canShare?.({files:[file]}))await navigator.share({title:item.name,files:[file]});else if(navigator.share)await navigator.share({title:item.name,text:'Archivo descargable: '+item.name});else{await navigator.clipboard.writeText(item.name);note('Nombre copiado; usa Descargar para compartir el archivo.')}}catch(e){if(e.name!=='AbortError')note('No se pudo compartir desde este navegador.')}};row.append(share)}box.append(row)}}
async function read(path){const r=await fetch('/read?root='+encodeURIComponent(rootId)+'&path='+encodeURIComponent(path));const d=await r.json();document.getElementById('preview').textContent=r.ok?d.content:(d.detail||'No se pudo leer el archivo')}
document.getElementById('root-choice').addEventListener('change',e=>{rootId=e.target.value;current='';copyPath='';movePath='';document.getElementById('paste').disabled=true;browse().catch(err=>note(err.message))});async function loadRoots(){const r=await fetch('/roots');const d=await r.json();const select=document.getElementById('root-choice');for(const item of d.roots){const option=document.createElement('option');option.value=item.id;option.textContent=item.label;select.append(option)}browse().catch(e=>document.getElementById('entries').textContent=e.message)}
document.getElementById('new-folder').onclick=async()=>{const name=prompt('Nombre de la carpeta nueva');if(!name)return;try{await action({action:'mkdir',destination:current,name});note('Carpeta creada.');await browse(current)}catch(e){note(e.message)}};document.getElementById('paste').onclick=async()=>{const source=movePath||copyPath;if(!source)return;try{await action({action:movePath?'move':'copy',source,destination:current,confirm:true});note(movePath?'Elemento movido.':'Copia creada.');copyPath='';movePath='';document.getElementById('paste').disabled=true;await browse(current)}catch(e){note(e.message)}};
loadRoots().catch(e=>document.getElementById('entries').textContent=e.message);
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="files";s.dataset.label="Archivos";document.head.appendChild(s)})();</script></body></html>"""

@app.get("/", response_class=HTMLResponse)
def home():
    return HTML

@app.get("/roots")
def list_roots():
    return {"roots": [{"id": key, "label": label, "path": str(path)} for key, (label, path) in _roots().items()]}

@app.get("/browse")
def browse(path: str = Query(default=""), root: str = Query(default="shared")):
    base = _root(root)
    folder = _safe_path(path, root)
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
            if resolved != base and base not in resolved.parents:
                continue
            entries.append({"name": item.name, "path": resolved.relative_to(base).as_posix(), "is_dir": item.is_dir(), "size": item.stat().st_size if item.is_file() else None})
        except OSError:
            continue
    return {"root": str(base), "root_id": root, "path": folder.relative_to(base).as_posix() if folder != base else "", "entries": entries}

@app.get("/read")
def read_file(path: str = Query(...), root: str = Query(default="shared")):
    base = _root(root)
    target = _safe_path(path, root)
    if not target.is_file():
        raise HTTPException(status_code=404, detail="No se encontró el archivo.")
    if target.stat().st_size > 1024 * 1024:
        raise HTTPException(status_code=413, detail="La vista previa está limitada a 1 MB.")
    try:
        content = target.read_text(encoding="utf-8")
    except UnicodeDecodeError as exc:
        raise HTTPException(status_code=415, detail="El archivo no es texto UTF-8; usa Descargar.") from exc
    return {"path": target.relative_to(base).as_posix(), "content": content}

@app.get("/download")
def download(path: str = Query(...), root: str = Query(default="shared")):
    target = _safe_path(path, root)
    if not target.is_file():
        raise HTTPException(status_code=404, detail="No se encontró el archivo.")
    return FileResponse(target, filename=target.name)

@app.post("/action")
async def file_action(request: Request):
    body = await request.json()
    action = str(body.get("action", ""))
    root = str(body.get("root", "shared"))
    base = _root(root)
    source = _safe_path(str(body.get("source", "")), root) if body.get("source") else None
    name = str(body.get("name", ""))
    if name and (name in {".", ".."} or "/" in name or "\\" in name or Path(name).name != name):
        raise HTTPException(status_code=400, detail="El nombre debe ser un solo elemento, sin rutas.")
    try:
        if action == "mkdir":
            parent = _safe_path(str(body.get("destination", "")), root)
            target = _safe_path((parent / name).relative_to(base).as_posix(), root)
            if not name or target.exists():
                raise HTTPException(status_code=409, detail="Nombre vacío o elemento ya existente.")
            target.mkdir()
            return {"status": "created", "path": target.relative_to(base).as_posix()}
        if source is None or not source.exists() or source == base:
            raise HTTPException(status_code=404, detail="No se encontró el elemento o no se permite operar sobre la raíz.")
        if action == "delete":
            if body.get("confirm") is not True:
                raise HTTPException(status_code=400, detail="Eliminar requiere confirmación explícita.")
            if source.is_dir():
                shutil.rmtree(source)
            else:
                source.unlink()
            return {"status": "deleted"}
        if action == "rename":
            if not name:
                raise HTTPException(status_code=400, detail="Falta el nombre nuevo.")
            target = _safe_path((source.parent / name).relative_to(base).as_posix(), root)
        elif action in {"copy", "move"}:
            destination = _safe_path(str(body.get("destination", "")), root)
            if not destination.is_dir():
                raise HTTPException(status_code=404, detail="La carpeta destino no existe.")
            if action == "move" and body.get("confirm") is not True:
                raise HTTPException(status_code=400, detail="Mover requiere confirmación explícita.")
            target = _safe_path((destination / source.name).relative_to(base).as_posix(), root)
        else:
            raise HTTPException(status_code=400, detail="Acción no válida.")
        if target.exists():
            raise HTTPException(status_code=409, detail="Ya existe un elemento con ese nombre.")
        if action in {"rename", "move"}:
            if action == "move" and source.is_dir() and (destination == source or source in destination.parents):
                raise HTTPException(status_code=400, detail="No se puede mover una carpeta dentro de sí misma.")
            source.rename(target)
        elif source.is_dir():
            shutil.copytree(source, target, symlinks=True)
        else:
            shutil.copy2(source, target)
        return {"status": "ok", "path": target.relative_to(base).as_posix()}
    except PermissionError as exc:
        raise HTTPException(status_code=403, detail="Android o el sistema denegó el permiso.") from exc
    except OSError as exc:
        raise HTTPException(status_code=400, detail=f"No se pudo completar la operación: {exc}") from exc

@app.get("/health")
def health():
    return {"status": "ok", "service": "files", "roots": {key: str(path) for key, (_, path) in _roots().items()}, "mode": "root_scoped_read_write"}
