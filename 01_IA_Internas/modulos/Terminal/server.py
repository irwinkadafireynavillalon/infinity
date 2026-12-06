"""Terminal local compartida de Infinity.

El servidor se debe enlazar exclusivamente a 127.0.0.1. La consola ejecuta
comandos con los permisos del usuario que inició Infinity; por eso cada
ejecución requiere una petición explícita desde la interfaz del mismo origen.
"""
from __future__ import annotations

import json
import os
import platform
import re
import shutil
import subprocess
import tempfile
import threading
import time
import uuid
from pathlib import Path
from typing import Any
from urllib.parse import urlsplit

from fastapi import FastAPI, Header, HTTPException, Request
from fastapi.responses import HTMLResponse
from pydantic import BaseModel, Field

from modulos.Infinity.registry import MODULES_ROOT
from modulos.Infinity.offline_cache import cache_status, search_cache

APP_ROOT = MODULES_ROOT.parent.parent.resolve()
HOME = Path.home().resolve()
STATE_ROOT = Path(os.getenv("INFINITY_TERMINAL_STATE", HOME / ".cache" / "infinity" / "terminal")).expanduser()
SESSION_FILE = STATE_ROOT / "sessions.json"
HISTORY_FILE = STATE_ROOT / "history.jsonl"
MAX_COMMAND_CHARS = 4000
MAX_OUTPUT_CHARS = 50000
DEFAULT_TIMEOUT = 120
MAX_TIMEOUT = 180
_LOCK = threading.RLock()

TOOL_GROUPS = {
    "Python": ["python", "python3", "pip", "pip3"],
    "Java y Android": ["java", "javac", "kotlinc", "gradle", "adb", "fastboot", "sdkmanager", "aapt", "aapt2", "aidl", "d8", "apksigner", "zipalign", "bundletool", "keytool", "jarsigner", "javap"],
    "Web": ["node", "npm", "pnpm", "npx", "tsc", "vite"],
    "Compilación nativa": ["clang", "clang++", "cmake", "ninja", "make", "pkg-config", "ndk-build"],
    "Control de versiones": ["git", "gh"],
    "Multimedia": ["ffmpeg", "ffprobe", "sox", "magick"],
    "Termux y sistema": ["pkg", "termux-info", "termux-usb", "termux-microphone-record", "termux-tts-speak", "sqlite3", "jq", "rg"],
}

app = FastAPI(title="Infinity Terminal Local", version="1.0.0")
_SESSIONS: dict[str, dict[str, Any]] = {}


def _allowed_roots() -> list[Path]:
    roots = [HOME, APP_ROOT]
    shared = Path("/storage/emulated/0")
    if shared.is_dir():
        roots.append(shared.resolve())
    unique: list[Path] = []
    for root in roots:
        if root.is_dir() and root not in unique:
            unique.append(root)
    return unique


def _safe_cwd(value: str | Path) -> Path:
    candidate = Path(value).expanduser().resolve()
    for root in _allowed_roots():
        try:
            candidate.relative_to(root)
            if candidate.is_dir():
                return candidate
        except ValueError:
            continue
    raise HTTPException(status_code=403, detail="La carpeta debe estar dentro del proyecto, HOME o almacenamiento compartido autorizado.")


def _default_cwd() -> Path:
    try:
        return _safe_cwd(APP_ROOT)
    except HTTPException:
        return HOME


def _persist_sessions() -> None:
    STATE_ROOT.mkdir(parents=True, exist_ok=True)
    payload = {"schema_version": 1, "sessions": list(_SESSIONS.values())}
    fd, temporary = tempfile.mkstemp(prefix="sessions.", suffix=".tmp", dir=STATE_ROOT)
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as stream:
            json.dump(payload, stream, ensure_ascii=False, indent=2)
            stream.flush()
            os.fsync(stream.fileno())
        os.replace(temporary, SESSION_FILE)
    finally:
        try:
            os.unlink(temporary)
        except FileNotFoundError:
            pass


def _load_sessions() -> None:
    try:
        raw = json.loads(SESSION_FILE.read_text(encoding="utf-8"))
    except (OSError, ValueError, TypeError):
        return
    for item in raw.get("sessions", []) if isinstance(raw, dict) else []:
        if not isinstance(item, dict):
            continue
        session_id = str(item.get("id", ""))
        if not re.fullmatch(r"[0-9a-f-]{36}", session_id):
            continue
        try:
            cwd = _safe_cwd(str(item.get("cwd", HOME)))
        except HTTPException:
            cwd = _default_cwd()
        _SESSIONS[session_id] = {
            "id": session_id,
            "cwd": str(cwd),
            "created_at": float(item.get("created_at", time.time())),
            "updated_at": float(item.get("updated_at", time.time())),
            "command_count": int(item.get("command_count", 0)),
            "history": item.get("history", [])[-60:] if isinstance(item.get("history"), list) else [],
        }


_load_sessions()


class SessionCreate(BaseModel):
    cwd: str | None = None


class FileWrite(BaseModel):
    path: str = Field(min_length=1, max_length=2048)
    content: str = Field(max_length=500_000)
    confirm: bool = False


class RunCommand(BaseModel):
    session_id: str
    command: str = Field(min_length=1, max_length=MAX_COMMAND_CHARS)
    confirm: bool = False
    timeout_seconds: int = Field(default=DEFAULT_TIMEOUT, ge=1, le=MAX_TIMEOUT)


def _require_local_action(request: Request, action_header: str | None) -> None:
    if action_header != "1":
        raise HTTPException(status_code=403, detail="La acción debe iniciarse desde la interfaz local de Infinity.")
    origin = request.headers.get("origin")
    if origin:
        parsed = urlsplit(origin)
        if parsed.netloc != request.headers.get("host") or parsed.scheme not in {"http", "https"}:
            raise HTTPException(status_code=403, detail="Origen no autorizado para la Terminal local.")


def _get_session(session_id: str) -> dict[str, Any]:
    session = _SESSIONS.get(session_id)
    if not session:
        raise HTTPException(status_code=404, detail="La sesión ya no existe. Crea una sesión nueva.")
    return session


def _append_history(session: dict[str, Any], entry: dict[str, Any]) -> None:
    session["history"].append(entry)
    session["history"] = session["history"][-60:]
    session["updated_at"] = time.time()
    session["command_count"] += 1
    STATE_ROOT.mkdir(parents=True, exist_ok=True)
    with HISTORY_FILE.open("a", encoding="utf-8") as stream:
        stream.write(json.dumps({"session_id": session["id"], **entry}, ensure_ascii=False) + "\n")
    _persist_sessions()


@app.get("/", response_class=HTMLResponse)
def home() -> str:
    return HTML


@app.get("/health")
def health() -> dict:
    return {
        "status": "ok",
        "service": "terminal",
        "port": 4454,
        "sessions": len(_SESSIONS),
        "working_directory": str(_default_cwd()),
        "shell": shutil.which("bash") or shutil.which("sh"),
    }


@app.get("/offline-cache")
def offline_cache() -> dict:
    status = cache_status()
    status["modules"] = [item for item in status["modules"] if item["module"] == "terminal"]
    status["folders"] = [item for item in status["folders"] if item["module"] == "terminal"]
    status["module_count"] = len(status["modules"])
    status["folder_count"] = len(status["folders"])
    status["used_bytes"] = sum(item["used_bytes"] for item in status["modules"])
    return status


@app.get("/offline-cache/search")
def offline_cache_search(q: str, limit: int = 40) -> dict:
    return search_cache("terminal", q, limit=limit)


@app.get("/api/environment")
def environment() -> dict:
    tools = {}
    for group, names in TOOL_GROUPS.items():
        tools[group] = {
            name: {"available": bool(shutil.which(name)), "path": shutil.which(name)}
            for name in names
        }
    return {
        "platform": platform.platform(),
        "architecture": platform.machine(),
        "python": platform.python_version(),
        "python_executable": shutil.which("python") or shutil.which("python3"),
        "shell": shutil.which("bash") or shutil.which("sh"),
        "workspace": str(_default_cwd()),
        "allowed_roots": [str(path) for path in _allowed_roots()],
        "tools": tools,
    }


def _safe_file_path(value: str, *, directory: bool = False) -> Path:
    raw = Path(value).expanduser()
    candidate = raw if raw.is_absolute() else _default_cwd() / raw
    resolved = candidate.resolve()
    allowed = False
    for root in _allowed_roots():
        try:
            resolved.relative_to(root)
            allowed = True
            break
        except ValueError:
            continue
    if not allowed:
        raise HTTPException(status_code=403, detail="La ruta sale de las carpetas autorizadas.")
    if candidate.is_symlink():
        raise HTTPException(status_code=403, detail="No se permiten enlaces simbólicos en el editor.")
    if directory and not resolved.is_dir():
        raise HTTPException(status_code=404, detail="No existe ese directorio.")
    return resolved


@app.get("/api/files")
def list_local_files(path: str = "") -> dict:
    folder = _safe_file_path(path or str(_default_cwd()), directory=True)
    entries = []
    for item in sorted(folder.iterdir(), key=lambda entry: (not entry.is_dir(), entry.name.casefold()))[:300]:
        try:
            resolved = item.resolve()
            if not any(resolved == root or root in resolved.parents for root in _allowed_roots()):
                continue
            entries.append({
                "name": item.name,
                "path": str(resolved),
                "is_dir": item.is_dir(),
                "size_bytes": item.stat().st_size if item.is_file() else None,
            })
        except OSError:
            continue
    return {"path": str(folder), "entries": entries}


@app.get("/api/file")
def read_local_file(path: str) -> dict:
    target = _safe_file_path(path)
    if not target.is_file():
        raise HTTPException(status_code=404, detail="No existe el archivo.")
    if target.stat().st_size > 500_000:
        raise HTTPException(status_code=413, detail="El editor admite archivos de hasta 500 KB.")
    try:
        content = target.read_text(encoding="utf-8")
    except UnicodeDecodeError as exc:
        raise HTTPException(status_code=415, detail="El archivo no es texto UTF-8.") from exc
    return {"path": str(target), "content": content, "size_bytes": target.stat().st_size}


@app.post("/api/file")
def write_local_file(
    payload: FileWrite,
    request: Request,
    action_header: str | None = Header(default=None, alias="X-Infinity-Terminal-Request"),
) -> dict:
    _require_local_action(request, action_header)
    if not payload.confirm:
        raise HTTPException(status_code=400, detail="Confirma explícitamente el guardado del archivo.")
    target = _safe_file_path(payload.path)
    if target == Path("/") or not target.parent.is_dir() or target.is_dir():
        raise HTTPException(status_code=400, detail="La ruta de archivo no es válida.")
    backup = None
    if target.exists():
        backup = target.with_name(target.name + ".bak-" + time.strftime("%Y%m%d-%H%M%S"))
        shutil.copy2(target, backup)
    fd, temporary = tempfile.mkstemp(prefix=target.name + ".", suffix=".tmp", dir=str(target.parent))
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as stream:
            stream.write(payload.content)
            stream.flush()
            os.fsync(stream.fileno())
        os.replace(temporary, target)
    finally:
        try:
            os.unlink(temporary)
        except FileNotFoundError:
            pass
    return {"status": "saved", "path": str(target), "backup": str(backup) if backup else None,
            "bytes": target.stat().st_size}


@app.post("/api/session")
def create_session(
    payload: SessionCreate,
    request: Request,
    action_header: str | None = Header(default=None, alias="X-Infinity-Terminal-Request"),
) -> dict:
    _require_local_action(request, action_header)
    cwd = _safe_cwd(payload.cwd) if payload.cwd else _default_cwd()
    session_id = str(uuid.uuid4())
    now = time.time()
    session = {
        "id": session_id,
        "cwd": str(cwd),
        "created_at": now,
        "updated_at": now,
        "command_count": 0,
        "history": [],
    }
    with _LOCK:
        _SESSIONS[session_id] = session
        _persist_sessions()
    return {"session": {key: value for key, value in session.items() if key != "history"}}


@app.get("/api/session/{session_id}")
def get_session(session_id: str) -> dict:
    with _LOCK:
        session = _get_session(session_id)
        return {"session": dict(session)}


@app.delete("/api/session/{session_id}")
def delete_session(
    session_id: str,
    request: Request,
    action_header: str | None = Header(default=None, alias="X-Infinity-Terminal-Request"),
) -> dict:
    _require_local_action(request, action_header)
    with _LOCK:
        if session_id not in _SESSIONS:
            return {"deleted": False, "session_id": session_id}
        del _SESSIONS[session_id]
        _persist_sessions()
    return {"deleted": True, "session_id": session_id}


@app.post("/api/run")
def run_command(
    payload: RunCommand,
    request: Request,
    action_header: str | None = Header(default=None, alias="X-Infinity-Terminal-Request"),
) -> dict:
    _require_local_action(request, action_header)
    if not payload.confirm:
        raise HTTPException(status_code=400, detail="Confirma explícitamente la ejecución del comando.")
    command = payload.command.strip()
    if not command or "\x00" in command:
        raise HTTPException(status_code=422, detail="El comando está vacío o contiene caracteres no permitidos.")

    with _LOCK:
        session = _get_session(payload.session_id)
        cwd = _safe_cwd(session["cwd"])

    shell = shutil.which("bash") or shutil.which("sh")
    if not shell:
        raise HTTPException(status_code=503, detail="No se encontró bash ni sh en PATH.")
    marker = "__INFINITY_TERMINAL_CWD__"
    script = (
        command
        + "\n__infinity_status=$?\n"
        + f"printf '\\n{marker}%s\\n' \"$PWD\"\n"
        + "exit \"$__infinity_status\"\n"
    )
    started = time.monotonic()
    try:
        process = subprocess.run(
            [shell, "-lc", script],
            cwd=str(cwd),
            stdin=subprocess.DEVNULL,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            errors="replace",
            timeout=payload.timeout_seconds,
            check=False,
            env=os.environ.copy(),
        )
        output = process.stdout or ""
        next_cwd = cwd
        match = re.search(rf"\n{marker}([^\r\n]+)\s*$", output)
        if match:
            try:
                next_cwd = _safe_cwd(match.group(1))
            except HTTPException:
                output += "\n[Infinity] Se ignoró un directorio de trabajo fuera de las carpetas autorizadas."
            output = output[:match.start()]
        result = {
            "status": "completed" if process.returncode == 0 else "command_failed",
            "exit_code": process.returncode,
            "duration_ms": round((time.monotonic() - started) * 1000, 1),
            "output": output[-MAX_OUTPUT_CHARS:],
            "cwd": str(next_cwd),
        }
    except subprocess.TimeoutExpired as exc:
        partial = exc.stdout or ""
        if isinstance(partial, bytes):
            partial = partial.decode("utf-8", "replace")
        result = {
            "status": "timeout",
            "exit_code": None,
            "duration_ms": round((time.monotonic() - started) * 1000, 1),
            "output": str(partial)[-MAX_OUTPUT_CHARS:] + "\n[Infinity] Se agotó el tiempo límite; vuelve a ejecutar una tarea más pequeña.",
            "cwd": str(cwd),
        }
    except OSError as exc:
        raise HTTPException(status_code=500, detail=f"No se pudo iniciar el intérprete: {exc}") from exc

    entry = {
        "at": time.strftime("%Y-%m-%d %H:%M:%S"),
        "command": command,
        "status": result["status"],
        "exit_code": result["exit_code"],
        "duration_ms": result["duration_ms"],
        "output": result["output"][-8000:],
        "cwd": result["cwd"],
    }
    with _LOCK:
        session["cwd"] = result["cwd"]
        _append_history(session, entry)
    return {"session_id": payload.session_id, **result}


HTML = r"""<!doctype html>
<html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="theme-color" content="#09080f"><title>Infinity · Terminal compartida</title>
<style>
:root{color-scheme:dark;--bg:#09080f;--panel:#14121b;--gold:#e5c158;--gold2:#ffdf73;--purple:#9d4edd;--silver:#cbd0db;--muted:#9893a5;--line:#40334f}
*{box-sizing:border-box}body{margin:0;background:radial-gradient(circle at 10% 0,#2b1742 0,transparent 35%),var(--bg);color:#f6f3f8;font:14px system-ui,sans-serif;min-height:100vh}
header{padding:17px 20px;border-bottom:1px solid var(--line);background:#0b0912eF;position:sticky;top:0;z-index:2}
.brand{color:var(--gold2);font-weight:900;font-size:1.15rem}.muted{color:var(--muted)}main{max-width:1250px;margin:auto;padding:18px}
.grid{display:grid;grid-template-columns:minmax(0,1fr) 300px;gap:14px}.card{background:linear-gradient(145deg,#171520,#100e17);border:1px solid var(--line);border-radius:15px;padding:13px;min-width:0}
.toolbar{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin:8px 0 12px}
button,select,input{font:inherit;border-radius:9px;border:1px solid #57496a;background:#0d0b13;color:#f5f1f8;padding:9px}
button{cursor:pointer;background:linear-gradient(120deg,#ffdf73,#c5a143);border:0;color:#17121b;font-weight:800}
button.secondary{background:#201a2c;border:1px solid #5b486f;color:var(--gold2)}
#output{min-height:52vh;max-height:65vh;overflow:auto;white-space:pre-wrap;overflow-wrap:anywhere;background:#07070c;border:1px solid #342a41;border-radius:11px;padding:13px;font:13px/1.55 ui-monospace,Consolas,monospace}
form{display:flex;gap:8px;margin-top:10px}textarea{flex:1;min-width:0;min-height:62px;resize:vertical;background:#08070d;color:#fff;border:1px solid #564768;border-radius:10px;padding:11px;font:13px/1.5 ui-monospace,Consolas,monospace}
#tools{display:grid;grid-template-columns:1fr 1fr;gap:7px}.tool{padding:8px;background:#0e0c14;border:1px solid #342b40;border-radius:8px;color:var(--silver);font-size:12px}.on{color:#6ce6a1}.off{color:#f29a9a}
.small{font-size:12px;color:var(--muted)}.history{max-height:220px;overflow:auto}.history button{display:block;width:100%;text-align:left;margin:5px 0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
@media(max-width:850px){.grid{grid-template-columns:1fr}#output{min-height:42vh}.history{max-height:130px}}
</style></head>
<body><header><div class="brand">∞ INFINITY · TERMINAL COMPARTIDA</div><div class="muted">Un solo entorno local para Studio, Taller y los demás módulos · puerto 4454</div></header>
<main><div class="toolbar"><button id="newSession">Nueva sesión</button><button id="clear" class="secondary">Limpiar vista</button><span id="cwd" class="muted"></span></div>
<div class="grid"><section class="card"><div class="small">CONSOLA LOCAL · los comandos se ejecutan con los permisos de la cuenta que inició Infinity.</div><pre id="output">Conectando con la Terminal local…</pre>
<form id="commandForm"><textarea id="command" placeholder="Escribe un comando. Ejemplo: python --version, git status, ls, pkg list-installed" autocomplete="off"></textarea><button id="run" type="submit">Ejecutar</button></form>
<p class="small">Cada ejecución requiere pulsar «Ejecutar». Los comandos de instalación, escritura o eliminación tienen efectos reales en el dispositivo. No pegues tokens ni contraseñas en la consola.</p>
<section class="card" style="margin-top:12px"><h3>Explorador y editor rápido</h3><div class="toolbar"><input id="filePath" placeholder="Ruta dentro del workspace"><button id="listFiles" class="secondary">Explorar</button></div><select id="fileList" size="5" style="width:100%;margin-bottom:8px"></select><button id="openFile" class="secondary">Abrir seleccionado</button><textarea id="fileContent" style="width:100%;min-height:220px;margin-top:8px" placeholder="Contenido del archivo de texto (máximo 500 KB)"></textarea><div class="toolbar"><button id="saveFile">Guardar con respaldo</button><span id="fileStatus" class="small">El guardado exige confirmación y conserva copia .bak.</span></div></section>
</section>
<aside><section class="card"><h3>Herramientas detectadas</h3><div id="tools" class="small">Consultando PATH…</div></section><section class="card" style="margin-top:12px"><h3>Historial reciente</h3><div id="history" class="history small">Sin comandos todavía.</div></section><section class="card" style="margin-top:12px"><h3>Entorno</h3><pre id="environment" class="small">Cargando…</pre></section></aside></div></main>
<script>
const $=id=>document.getElementById(id);let sessionId=null;let busy=false;
function append(value){$("output").textContent+='\n'+value;$("output").scrollTop=$("output").scrollHeight}
async function api(path,options={}){const headers={"X-Infinity-Terminal-Request":"1",...(options.headers||{})};const response=await fetch(path,{...options,headers});const data=await response.json().catch(()=>({}));if(!response.ok)throw new Error(data.detail||("HTTP "+response.status));return data}
function showHistory(items){const box=$("history");box.replaceChildren();for(const item of [...items].reverse()){const b=document.createElement("button");b.className="secondary";b.textContent=item.command;b.title=item.command;b.onclick=()=>{$("command").value=item.command;$("command").focus()};box.append(b)}if(!items.length)box.textContent="Sin comandos todavía."}
async function newSession(){const d=await api("/api/session",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({})});sessionId=d.session.id;$("cwd").textContent=d.session.cwd;$("output").textContent="Sesión local lista: "+sessionId;showHistory([])}
async function listFiles(){const path=$("filePath").value.trim();const d=await api("/api/files?path="+encodeURIComponent(path));$("filePath").value=d.path;const box=$("fileList");box.replaceChildren();for(const item of d.entries){const option=document.createElement("option");option.value=item.path;option.textContent=(item.is_dir?"📁 ":"📄 ")+item.name;option.dataset.directory=String(item.is_dir);box.append(option)}$("fileStatus").textContent=d.entries.length+" elementos en "+d.path}
async function openFile(){const selected=$("fileList").selectedOptions[0];if(!selected)return;if(selected.dataset.directory==="true"){$("filePath").value=selected.value;await listFiles();return}const d=await api("/api/file?path="+encodeURIComponent(selected.value));$("filePath").value=d.path;$("fileContent").value=d.content;$("fileStatus").textContent="Abierto · "+d.size_bytes+" bytes"}
async function saveFile(){const path=$("filePath").value.trim();if(!path)throw new Error("Selecciona o escribe la ruta completa del archivo.");if(!confirm("¿Guardar el contenido? Si existe, se creará una copia .bak."))return;const d=await api("/api/file",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({path,content:$("fileContent").value,confirm:true})});$("fileStatus").textContent="Guardado: "+d.path+" · respaldo: "+(d.backup||"archivo nuevo")}
async function refresh(){const [env]=await Promise.all([api("/api/environment")]);$("environment").textContent=env.platform+"\nArquitectura: "+env.architecture+"\nPython: "+env.python+"\nShell: "+(env.shell||"No detectado")+"\nWorkspace: "+env.workspace;
const box=$("tools");box.replaceChildren();for(const [group,items] of Object.entries(env.tools)){const title=document.createElement("div");title.style.cssText="grid-column:1/-1;color:#ffdf73;font-weight:800;margin-top:7px";title.textContent=group;box.append(title);for(const [name,item] of Object.entries(items)){const d=document.createElement("div");d.className="tool";d.textContent=name+" · "+(item.available?"disponible":"no instalado");d.classList.add(item.available?"on":"off");box.append(d)}}}
$("commandForm").addEventListener("submit",async event=>{event.preventDefault();const command=$("command").value.trim();if(!command||busy)return;if(!sessionId)await newSession();if(/\b(rm|rmdir|mv|cp|chmod|chown|pkg|pip|npm|pnpm|apt|git\s+(reset|clean|push)|dd|mkfs|fastboot|adb\s+(sideload|push|shell))\b/i.test(command)&&!confirm("Este comando puede modificar el dispositivo, instalar paquetes o borrar datos. ¿Deseas ejecutarlo?"))return;
busy=true;$("run").disabled=true;append("$ "+command);$("command").value="";
try{const d=await api("/api/run",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({session_id:sessionId,command,confirm:true,timeout_seconds:120})});append(d.output||("(sin salida)"));append("[exit "+d.exit_code+" · "+d.duration_ms+" ms]");$("cwd").textContent=d.cwd;const state=await api("/api/session/"+sessionId);showHistory(state.session.history||[])}
catch(e){append("[ERROR] "+e.message)}finally{busy=false;$("run").disabled=false;$("command").focus()}});
$("newSession").onclick=()=>newSession().catch(e=>append("[ERROR] "+e.message));
$("listFiles").onclick=()=>listFiles().catch(e=>$("fileStatus").textContent=e.message);
$("openFile").onclick=()=>openFile().catch(e=>$("fileStatus").textContent=e.message);
$("saveFile").onclick=()=>saveFile().catch(e=>$("fileStatus").textContent=e.message);
$("clear").onclick=()=>$("output").textContent="Vista limpia. El historial persistente se conserva.";
Promise.all([newSession(),refresh()]).catch(e=>append("[ERROR] "+e.message));
</script></body></html>"""
