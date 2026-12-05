"""Servidor de inferencia propio de Infinity con API compatible con OpenAI.

Backends: llama-cpp-python o llama-server nativo. En Termux se prefiere el ejecutable nativo cuando falta la biblioteca Python.
"""
from __future__ import annotations

import os
import gc
import importlib.util
import shutil
import subprocess
import json
import threading
import time
import uuid
from pathlib import Path
from typing import Any, Iterator

from fastapi import FastAPI, HTTPException, Request
from fastapi.responses import HTMLResponse, JSONResponse, StreamingResponse

from modulos.Infinity.registry import REGISTRY, module_path

app = FastAPI(title="Infinity Inference", version="1.0.0")
_MODEL: Any = None
_MODEL_PATH: Path | None = None
_MODEL_LOCK = threading.RLock()
_STARTED_AT = time.time()
_EXTERNAL_PROCESS = None
_EXTERNAL_MODEL = None
_EXTERNAL_URL = None
_EXTERNAL_LOCK = threading.RLock()
_EXTERNAL_PORT = int(os.getenv('INFINITY_LLAMA_SERVER_PORT', '4452'))


def _models_dir() -> Path:
    return module_path(*REGISTRY["runtime"]["model_dir"].split("/"))


def _available_models() -> list[Path]:
    directory = _models_dir()
    if not directory.is_dir():
        return []
    return sorted(p for p in directory.glob("*.gguf") if p.is_file() and p.stat().st_size > 1024 * 1024)


def _select_model(requested: str | None = None) -> Path:
    candidates = _available_models()
    if not candidates:
        raise HTTPException(status_code=503, detail=f"No hay modelos GGUF válidos en {_models_dir()}")
    if requested and requested not in ("auto", "default"):
        candidate = Path(requested)
        if not candidate.is_absolute():
            candidate = _models_dir() / candidate.name
        candidate = candidate.resolve()
        if candidate.parent != _models_dir().resolve() or not candidate.is_file():
            raise HTTPException(status_code=404, detail="Modelo no encontrado dentro del directorio permitido")
        return candidate
    preferred = os.getenv('INFINITY_MODEL')
    if preferred:
        for item in candidates:
            if item.name == preferred:
                return item
    # No seleccionar por orden alfabético: eso podía elegir Flux, embeddings o vision.
    chat_priority = (
        'Llama-3.2-1B-Instruct-Q4_K_M.gguf',
        'qwen2.5-1.5b-instruct-q4_k_m.gguf',
        'qwen2.5-coder-1.5b-instruct-q4_k_m.gguf',
        'gemma-2-2b-it-Q4_K_M.gguf',
    )
    by_name = {item.name: item for item in candidates}
    for name in chat_priority:
        if name in by_name:
            return by_name[name]
    raise HTTPException(status_code=503, detail='Hay GGUF instalados, pero ninguno está reconocido como modelo de conversación compatible.')


def _external_executable():
    configured = os.getenv('INFINITY_LLAMA_SERVER')
    if configured and Path(configured).is_file():
        return configured
    return shutil.which('llama-server')

def _stop_external_backend():
    global _EXTERNAL_PROCESS, _EXTERNAL_MODEL, _EXTERNAL_URL
    process = _EXTERNAL_PROCESS
    _EXTERNAL_PROCESS = None
    _EXTERNAL_MODEL = None
    _EXTERNAL_URL = None
    if process is not None and process.poll() is None:
        process.terminate()
        try:
            process.wait(timeout=8)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait(timeout=3)

def _start_external_backend(target: Path) -> str:
    global _EXTERNAL_PROCESS, _EXTERNAL_MODEL, _EXTERNAL_URL
    executable = _external_executable()
    if not executable:
        raise HTTPException(status_code=503, detail='No se encontró llama-server ni llama-cpp-python.')
    with _EXTERNAL_LOCK:
        if (_EXTERNAL_PROCESS is not None and _EXTERNAL_PROCESS.poll() is None and _EXTERNAL_MODEL == target and _EXTERNAL_URL):
            return _EXTERNAL_URL
        _stop_external_backend()
        host = REGISTRY['runtime'].get('host', '127.0.0.1')
        context = str(int(os.getenv('INFINITY_N_CTX', REGISTRY['runtime'].get('default_context', 2048))))
        threads = str(int(os.getenv('INFINITY_THREADS', REGISTRY['runtime'].get('default_threads', 4))))
        command = [executable, '--model', str(target), '--host', host, '--port', str(_EXTERNAL_PORT), '--ctx-size', context, '--threads', threads]
        state_root = Path(os.getenv('INFINITY_STATE_DIR', Path.home() / '.cache' / 'infinity'))
        state_root.mkdir(parents=True, exist_ok=True)
        log_path = state_root / 'llama-server.log'
        log_handle = open(log_path, 'ab', buffering=0)
        try:
            process = subprocess.Popen(command, stdin=subprocess.DEVNULL, stdout=log_handle, stderr=subprocess.STDOUT, close_fds=True, start_new_session=(os.name != 'nt'))
        except OSError as exc:
            log_handle.close()
            raise HTTPException(status_code=503, detail=f'No se pudo iniciar llama-server: {exc}') from exc
        log_handle.close()
        _EXTERNAL_PROCESS, _EXTERNAL_MODEL = process, target
        _EXTERNAL_URL = f'http://{host}:{_EXTERNAL_PORT}'
        import urllib.request
        deadline = time.monotonic() + float(os.getenv('INFINITY_BACKEND_START_TIMEOUT', '120'))
        last_error = 'el motor está cargando el modelo'
        while time.monotonic() < deadline:
            if process.poll() is not None:
                tail = log_path.read_text(encoding='utf-8', errors='replace')[-2500:] if log_path.exists() else ''
                _stop_external_backend()
                raise HTTPException(status_code=503, detail=f'llama-server terminó al cargar {target.name}: {tail}')
            try:
                with urllib.request.urlopen(_EXTERNAL_URL + '/health', timeout=2) as response:
                    if response.status == 200:
                        return _EXTERNAL_URL
            except Exception as exc:
                last_error = str(exc)
            time.sleep(0.5)
        _stop_external_backend()
        raise HTTPException(status_code=503, detail=f'Tiempo agotado al iniciar llama-server: {last_error}. Revisa {log_path}')

def load_model(requested: str | None = None) -> str:
    global _MODEL, _MODEL_PATH
    target = _select_model(requested)
    if importlib.util.find_spec('llama_cpp') is None and _external_executable():
        _start_external_backend(target)
        return target.name
    with _MODEL_LOCK:
        if _MODEL is not None and _MODEL_PATH == target:
            return target.name
        try:
            from llama_cpp import Llama
        except ImportError as exc:
            raise HTTPException(
                status_code=503,
                detail="No se encontró un backend local compatible. Instala llama-cpp-python o configura el ejecutable llama-server.",
            ) from exc
        context = int(os.getenv("INFINITY_N_CTX", REGISTRY["runtime"].get("default_context", 2048)))
        threads = int(os.getenv("INFINITY_THREADS", REGISTRY["runtime"].get("default_threads", 4)))
        try:
            _MODEL = None
            _MODEL_PATH = None
            gc.collect()
            instance = Llama(model_path=str(target), n_ctx=context, n_threads=threads, verbose=False)
        except Exception as exc:
            raise HTTPException(status_code=503, detail=f"No se pudo cargar {target.name}: {exc}") from exc
        _MODEL = instance
        _MODEL_PATH = target
    return target.name


@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "infinity_inference",
        "backend": "llama-cpp-python" if importlib.util.find_spec("llama_cpp") is not None else "llama-server" if _external_executable() else None,
        "backend_available": importlib.util.find_spec("llama_cpp") is not None or _external_executable() is not None,
        "model_loaded": _MODEL is not None or (_EXTERNAL_PROCESS is not None and _EXTERNAL_PROCESS.poll() is None),
        "model": _MODEL_PATH.name if _MODEL_PATH else _EXTERNAL_MODEL.name if _EXTERNAL_MODEL else None,
    }


@app.get("/v1/models")
def models():
    active = _MODEL_PATH.name if _MODEL_PATH else _EXTERNAL_MODEL.name if _EXTERNAL_MODEL else None
    data = [{"id": p.name, "object": "model", "owned_by": "infinity"} for p in _available_models()]
    return {"object": "list", "data": data, "active": active}


@app.post("/admin/load")
async def admin_load(request: Request):
    body = await request.json()
    name = body.get("model")
    return {"status": "loaded", "model": await _load_async(name)}


async def _load_async(name: str | None) -> str:
    import asyncio
    return await asyncio.to_thread(load_model, name)


def _completion(messages: list[dict[str, Any]], body: dict[str, Any]):
    requested = body.get("model")
    if _MODEL is None or (requested not in (None, "", "auto", "default") and (_MODEL_PATH is None or Path(requested).name != _MODEL_PATH.name)):
        load_model(requested)
    with _MODEL_LOCK:
        return _MODEL.create_chat_completion(
            messages=messages,
            temperature=float(body.get("temperature", 0.7)),
            max_tokens=int(body.get("max_tokens", 512)),
            top_p=float(body.get("top_p", 0.95)),
            stream=bool(body.get("stream", False)),
        )


@app.post("/v1/chat/completions")
async def chat_completions(request: Request):
    body = await request.json()
    messages = body.get("messages")
    if not isinstance(messages, list) or not messages:
        raise HTTPException(status_code=400, detail="messages debe ser una lista no vacía")
    streaming = bool(body.get("stream", False))
    try:
        if importlib.util.find_spec('llama_cpp') is None and _external_executable():
            target = _select_model(body.get('model'))
            base_url = _start_external_backend(target)
            import httpx
            endpoint = base_url + '/v1/chat/completions'
            if streaming:
                async def external_events():
                    async with httpx.AsyncClient(timeout=None) as client:
                        async with client.stream('POST', endpoint, json=body) as response:
                            if response.status_code >= 400:
                                detail = (await response.aread()).decode('utf-8', 'replace')
                                yield 'data: ' + json.dumps({'error': detail}, ensure_ascii=False) + '\n\n'
                                return
                            async for chunk in response.aiter_raw():
                                if chunk:
                                    yield chunk
                return StreamingResponse(external_events(), media_type='text/event-stream')
            async with httpx.AsyncClient(timeout=None) as client:
                response = await client.post(endpoint, json=body)
            if response.status_code >= 400:
                raise HTTPException(status_code=response.status_code, detail=response.text)
            return JSONResponse(response.json())
        if streaming:
            requested = body.get('model')
            if _MODEL is None or (requested not in (None, "", "auto", "default") and (_MODEL_PATH is None or Path(requested).name != _MODEL_PATH.name)):
                await _load_async(requested)
            with _MODEL_LOCK:
                iterator = _MODEL.create_chat_completion(
                    messages=messages,
                    temperature=float(body.get("temperature", 0.7)),
                    max_tokens=int(body.get("max_tokens", 512)),
                    top_p=float(body.get("top_p", 0.95)),
                    stream=True,
                )
            response_id = "chatcmpl-" + uuid.uuid4().hex
            response_model = _MODEL_PATH.name if _MODEL_PATH else "default"
            def events() -> Iterator[str]:
                try:
                    with _MODEL_LOCK:
                        for item in iterator:
                            item.setdefault("id", response_id)
                            item.setdefault("object", "chat.completion.chunk")
                            item.setdefault("model", response_model)
                            yield "data: " + json.dumps(item, ensure_ascii=False) + "\n\n"
                    yield "data: [DONE]\n\n"
                except Exception as exc:
                    yield "data: " + json.dumps({"error": str(exc)}, ensure_ascii=False) + "\n\n"
            return StreamingResponse(events(), media_type="text/event-stream")
        import asyncio
        result = await asyncio.to_thread(_completion, messages, body)
        return JSONResponse(result)
    except HTTPException:
        raise
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"Error de inferencia: {exc}") from exc


@app.get("/")
def root():
    return {"service": "Infinity Inference", "api": "/v1/chat/completions", "health": "/health"}


INFERENCE_HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Inferencia</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:18px;max-width:1000px;margin:auto}h1,h2{color:#ffdf73}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:16px;margin:14px 0}.muted{color:#aaa1b4}select,button{padding:10px;border-radius:9px;border:1px solid #59476d;background:#100b1c;color:#fff;margin:5px}button{background:#e5c158;color:#17131f;font-weight:800}pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#0b0b12;padding:12px;border-radius:9px}nav a{color:#ffdf73;margin-right:12px}
</style></head><body><header><h1>∞ Infinity · Inferencia</h1><p class="muted">Motor local de modelos GGUF. Selecciona y carga un modelo de conversación.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4453/">Memoria</a><a href="http://127.0.0.1:4448/">Seguridad</a></nav></header>
<section class="card"><h2>Estado del motor</h2><pre id="health">Consultando…</pre><button id="refresh">Actualizar</button></section>
<section class="card"><h2>Modelos disponibles</h2><select id="model"></select><button id="load">Cargar modelo seleccionado</button><pre id="result">Selecciona un modelo.</pre></section>
<script>
async function refresh(){const [h,m]=await Promise.all([fetch('/health').then(r=>r.json()),fetch('/v1/models').then(r=>r.json())]);document.getElementById('health').textContent=JSON.stringify(h,null,2);const s=document.getElementById('model');s.replaceChildren();for(const x of m.data||[]){const o=document.createElement('option');o.value=x.id;o.textContent=x.id+(m.active===x.id?' · activo':'');s.append(o)}document.getElementById('result').textContent='Modelo activo: '+(m.active||'ninguno')}
document.getElementById('refresh').onclick=()=>refresh().catch(e=>document.getElementById('health').textContent=e.message);
document.getElementById('load').onclick=async()=>{const b=document.getElementById('load');b.disabled=true;document.getElementById('result').textContent='Cargando modelo…';try{const r=await fetch('/admin/load',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({model:document.getElementById('model').value})});const d=await r.json();document.getElementById('result').textContent=JSON.stringify(d,null,2);if(!r.ok)throw new Error(d.detail||'Error al cargar');await refresh()}catch(e){document.getElementById('result').textContent='No se pudo cargar: '+e.message}finally{b.disabled=false}};
refresh().catch(e=>document.getElementById('health').textContent=e.message);
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="inference";s.dataset.label="Inferencia";document.head.appendChild(s)})();</script></body></html>"""

@app.get("/", response_class=HTMLResponse)
def inference_home():
    return INFERENCE_HTML
