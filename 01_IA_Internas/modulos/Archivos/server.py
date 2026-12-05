from __future__ import annotations

import os
import shutil
import tempfile
import time
from pathlib import Path

from pydantic import BaseModel, Field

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



class CreateFolderRequest(BaseModel):
    parent: str = ""
    name: str = Field(min_length=1, max_length=120)
    confirm: bool = False


class RenameRequest(BaseModel):
    path: str = Field(min_length=1, max_length=2048)
    new_name: str = Field(min_length=1, max_length=120)
    confirm: bool = False


class TransferRequest(BaseModel):
    source: str = Field(min_length=1, max_length=2048)
    destination: str = Field(min_length=1, max_length=2048)
    confirm: bool = False


class DeleteRequest(BaseModel):
    path: str = Field(min_length=1, max_length=2048)
    recursive: bool = False
    confirm: bool = False


class WriteRequest(BaseModel):
    path: str = Field(min_length=1, max_length=2048)
    content: str = Field(max_length=1_000_000)
    overwrite: bool = False
    confirm: bool = False


HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Archivos</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:18px;max-width:1100px;margin:auto}h1,h2{color:#ffdf73}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:15px;margin:14px 0}.muted{color:#aaa1b4}.entry{display:flex;justify-content:space-between;gap:10px;padding:10px;border-bottom:1px solid #393040}.entry button{background:#30263c;color:#ffdf73;border:1px solid #59476d;border-radius:8px;padding:7px 10px}pre{white-space:pre-wrap;overflow-wrap:anywhere;max-height:55vh;overflow:auto;background:#0b0b12;padding:12px;border-radius:9px}nav a{color:#ffdf73;margin-right:12px}
</style></head><body><header><h1>∞ Infinity · Archivos</h1><p class="muted">Explorador de archivos dentro de la raíz autorizada: vista previa, descarga, crear, copiar, mover, renombrar, escribir y eliminar con confirmación.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4449/">Sistema</a><a href="http://127.0.0.1:4448/">Seguridad</a></nav></header>
<section class="card"><strong id="root">Directorio permitido</strong><div id="path" class="muted"></div><div style="display:flex;gap:8px;flex-wrap:wrap;margin:12px 0"><input id="folderName" placeholder="Nombre de nueva carpeta" maxlength="120"><button onclick="createFolder()">Crear carpeta</button></div><div id="entries">Cargando…</div></section><section class="card"><h2>Vista previa de texto</h2><pre id="preview">Selecciona un archivo de texto.</pre></section>
<script>
let current='';
async function postAction(url,payload){const r=await fetch(url,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({...payload,confirm:true})});const d=await r.json();if(!r.ok)throw new Error(d.detail||'La operación no se completó');return d}
function actionButton(label,fn){const b=document.createElement('button');b.textContent=label;b.onclick=fn;return b}
async function browse(path=''){const r=await fetch('/browse?path='+encodeURIComponent(path));const d=await r.json();if(!r.ok)throw new Error(d.detail||'Error');current=d.path;document.getElementById('root').textContent='Raíz: '+d.root;document.getElementById('path').textContent='/'+current;const box=document.getElementById('entries');box.replaceChildren();if(current){const up=actionButton('↑ Subir',()=>browse(current.split('/').slice(0,-1).join('/')));box.append(up)}for(const item of d.entries){const row=document.createElement('div');row.className='entry';const label=document.createElement('span');label.textContent=(item.is_dir?'📁 ':'📄 ')+item.name;const open=actionButton(item.is_dir?'Abrir':'Vista previa',()=>item.is_dir?browse(item.path):read(item.path));row.append(label,open);row.append(actionButton('Renombrar',()=>renameItem(item.path)));row.append(actionButton('Copiar',()=>transferItem(item.path,'/copy')));row.append(actionButton('Mover',()=>transferItem(item.path,'/move')));row.append(actionButton('Eliminar',()=>deleteItem(item.path,item.is_dir)));if(!item.is_dir){const dl=document.createElement('a');dl.href='/download?path='+encodeURIComponent(item.path);dl.textContent='Descargar';dl.style.color='#ffdf73';dl.style.alignSelf='center';row.append(dl)}box.append(row)}}
async function createFolder(){const input=document.getElementById('folderName');const name=input.value.trim();if(!name)return alert('Escribe un nombre de carpeta.');if(!confirm('¿Crear la carpeta '+name+' en esta ubicación?'))return;try{await postAction('/mkdir',{parent:current,name});input.value='';await browse(current)}catch(e){alert(e.message)}}
async function renameItem(path){const name=prompt('Nuevo nombre para '+path.split('/').pop());if(!name||!name.trim())return;try{await postAction('/rename',{path,new_name:name.trim()});await browse(current)}catch(e){alert(e.message)}}
async function transferItem(path,operation){const destination=prompt('Escribe la ruta de destino relativa a la raíz, incluyendo el nuevo nombre. Ejemplo: Download/copia.txt',path);if(!destination||!destination.trim())return;if(!confirm((operation==='/move'?'Mover':'Copiar')+' '+path+' a '+destination+'?'))return;try{await postAction(operation,{source:path,destination:destination.trim()});await browse(current)}catch(e){alert(e.message)}}
async function deleteItem(path,isDir){const recursive=isDir&&confirm('La carpeta puede contener archivos. ¿Confirmas eliminar todo su contenido?');if(isDir&&!recursive)return;if(!confirm('Esta eliminación no se puede deshacer. ¿Eliminar '+path+'?'))return;try{await postAction('/delete',{path,recursive});await browse(current)}catch(e){alert(e.message)}}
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



def _mutation_target(relative: str) -> Path:
    root = _root()
    raw = root / relative
    if raw.is_symlink():
        raise HTTPException(status_code=403, detail="No se permiten operaciones sobre enlaces simbólicos.")
    return _safe_path(relative)


def _require_confirm(confirm: bool) -> None:
    if not confirm:
        raise HTTPException(status_code=400, detail="Confirma explícitamente esta modificación de archivos.")


@app.post("/mkdir")
def create_folder(req: CreateFolderRequest):
    _require_confirm(req.confirm)
    if req.name in {".", ".."} or Path(req.name).name != req.name or "/" in req.name or "\\\\" in req.name:
        raise HTTPException(status_code=422, detail="El nombre de carpeta no es válido.")
    parent = _mutation_target(req.parent) if req.parent else _root()
    if not parent.is_dir():
        raise HTTPException(status_code=404, detail="La carpeta contenedora no existe.")
    target = _safe_path((Path(req.parent) / req.name).as_posix())
    if target.exists():
        raise HTTPException(status_code=409, detail="Ya existe un elemento con ese nombre.")
    target.mkdir()
    return {"status": "created", "path": target.relative_to(_root()).as_posix()}


@app.post("/rename")
def rename_item(req: RenameRequest):
    _require_confirm(req.confirm)
    if req.new_name in {".", ".."} or Path(req.new_name).name != req.new_name or "/" in req.new_name or "\\\\" in req.new_name:
        raise HTTPException(status_code=422, detail="El nuevo nombre no es válido.")
    source = _mutation_target(req.path)
    if not source.exists() or source == _root():
        raise HTTPException(status_code=404, detail="No existe el elemento que intentas renombrar.")
    destination = source.with_name(req.new_name)
    if destination.exists():
        raise HTTPException(status_code=409, detail="Ya existe un elemento con ese nombre.")
    source.rename(destination)
    return {"status": "renamed", "path": destination.relative_to(_root()).as_posix()}


def _transfer(source_value: str, destination_value: str, move: bool):
    source = _mutation_target(source_value)
    destination = _safe_path(destination_value)
    if not source.exists() or source == _root():
        raise HTTPException(status_code=404, detail="No existe el origen o no está permitido operar sobre la raíz.")
    if destination.exists():
        raise HTTPException(status_code=409, detail="El destino ya existe; no se sobrescribió nada.")
    if not destination.parent.is_dir():
        raise HTTPException(status_code=404, detail="La carpeta de destino no existe.")
    if source.is_dir():
        if source == destination or source in destination.parents:
            raise HTTPException(status_code=400, detail="No puedes copiar o mover una carpeta dentro de sí misma.")
        if any(item.is_symlink() for item in source.rglob("*")):
            raise HTTPException(status_code=403, detail="La carpeta contiene enlaces simbólicos; se canceló la operación.")
    try:
        if move:
            shutil.move(str(source), str(destination))
        elif source.is_dir():
            shutil.copytree(source, destination)
        else:
            shutil.copy2(source, destination)
    except OSError as exc:
        raise HTTPException(status_code=500, detail=f"La operación no se completó: {exc}") from exc
    return {"status": "moved" if move else "copied", "source": source_value,
            "destination": destination.relative_to(_root()).as_posix()}


@app.post("/copy")
def copy_item(req: TransferRequest):
    _require_confirm(req.confirm)
    return _transfer(req.source, req.destination, False)


@app.post("/move")
def move_item(req: TransferRequest):
    _require_confirm(req.confirm)
    return _transfer(req.source, req.destination, True)


@app.post("/delete")
def delete_item(req: DeleteRequest):
    _require_confirm(req.confirm)
    target = _mutation_target(req.path)
    if not target.exists() or target == _root():
        raise HTTPException(status_code=404, detail="No existe el elemento o no está permitido borrar la raíz.")
    if target.is_dir():
        if req.recursive:
            if any(item.is_symlink() for item in target.rglob("*")):
                raise HTTPException(status_code=403, detail="La carpeta contiene enlaces simbólicos; se canceló la eliminación.")
            shutil.rmtree(target)
        else:
            try:
                target.rmdir()
            except OSError as exc:
                raise HTTPException(status_code=409, detail="La carpeta no está vacía. Solicita eliminación recursiva de forma explícita.") from exc
    else:
        target.unlink()
    return {"status": "deleted", "path": req.path, "recursive": req.recursive}


@app.post("/write")
def write_text_file(req: WriteRequest):
    _require_confirm(req.confirm)
    target = _mutation_target(req.path)
    if target == _root() or not target.parent.is_dir() or target.is_dir():
        raise HTTPException(status_code=400, detail="La ruta de archivo no es válida.")
    if target.exists() and not req.overwrite:
        raise HTTPException(status_code=409, detail="El archivo ya existe; activa overwrite para reemplazarlo conscientemente.")
    backup = None
    if target.exists():
        backup = target.with_name(target.name + ".bak-" + time.strftime("%Y%m%d-%H%M%S"))
        shutil.copy2(target, backup)
    fd, temporary = tempfile.mkstemp(prefix=target.name + ".", suffix=".tmp", dir=target.parent)
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as stream:
            stream.write(req.content)
            stream.flush()
            os.fsync(stream.fileno())
        os.replace(temporary, target)
    finally:
        try:
            os.unlink(temporary)
        except FileNotFoundError:
            pass
    return {"status": "written", "path": target.relative_to(_root()).as_posix(),
            "bytes": target.stat().st_size, "backup": backup.name if backup else None}

@app.get("/health")
def health():
    return {"status": "ok", "service": "files", "root": str(_root()), "mode": "read_write_confirmed", "mutations_require_confirmation": True}


@app.get("/capabilities")
def capabilities():
    items = module_tools("archivos")
    return {"module": "archivos", "tool_count": len(items), "tools": items,
            "policy": {"discovery_executes_code": False, "execution_requires_permission": True}}


@app.get("/offline-cache")
def offline_cache():
    return cache_status()
