"""Servidor de inferencia de Infinity con API compatible con OpenAI.

Backends: llama-cpp-python residente, llama-cli sin servidor HTTP lateral, o
llama-server heredado únicamente si INFINITY_ALLOW_LEGACY_LLAMA_SERVER=1.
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
from modulos.Infinity.model_registry import CHAT_PRIORITY
from .native_engine import (find_cli, has_python_binding, legacy_server_allowed,
                            run_cli, stream_cli, openai_response)

app = FastAPI(title="Infinity Inference", version="1.0.0")
_MODEL: Any = None
_MODEL_PATH: Path | None = None
_CLI_MODEL: Path | None = None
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
    by_name = {item.name: item for item in candidates}
    chat_candidates = [name for name in CHAT_PRIORITY if name in by_name]
    if not chat_candidates:
        raise HTTPException(status_code=503, detail="Hay GGUF instalados, pero ninguno está reconocido como modelo de conversación compatible.")
    if requested and requested not in ("auto", "default"):
        candidate = Path(requested)
        name = candidate.name
        if name not in CHAT_PRIORITY:
            raise HTTPException(status_code=400, detail="Ese GGUF no está clasificado como modelo de chat; visión, embeddings y proyectores usan rutas especializadas.")
        if name not in by_name:
            raise HTTPException(status_code=404, detail="Modelo de chat no encontrado dentro del directorio permitido.")
        return by_name[name]
    preferred = os.getenv("INFINITY_MODEL")
    if preferred:
        preferred_name = Path(preferred).name
        if preferred_name not in CHAT_PRIORITY:
            raise HTTPException(status_code=400, detail="INFINITY_MODEL apunta a un modelo no clasificado para conversación.")
        if preferred_name in by_name:
            return by_name[preferred_name]
    for name in CHAT_PRIORITY:
        if name in by_name:
            return by_name[name]
    raise HTTPException(status_code=503, detail="No hay modelos GGUF de chat compatibles.")


def _external_executable():
    if not legacy_server_allowed():
        return None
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
        raise HTTPException(status_code=503, detail='No se encontró llama-cli ni llama-cpp-python; el backend llama-server heredado está desactivado por defecto.')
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
    global _MODEL, _MODEL_PATH, _CLI_MODEL
    target = _select_model(requested)
    if not has_python_binding():
        executable = find_cli()
        if executable:
            _CLI_MODEL = target
            _MODEL_PATH = target
            return target.name
    if not has_python_binding() and _external_executable():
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
                detail="No se encontró un backend local compatible. Instala llama-cpp-python o llama-cli; llama-server solo se admite con INFINITY_ALLOW_LEGACY_LLAMA_SERVER=1.",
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
    external_running = _EXTERNAL_PROCESS is not None and _EXTERNAL_PROCESS.poll() is None
    if external_running:
        active_backend = "llama-server"
    elif _MODEL is not None:
        active_backend = "llama-cpp-python"
    elif _CLI_MODEL is not None or find_cli():
        active_backend = "llama-cli"
    elif has_python_binding():
        active_backend = "llama-cpp-python"
    elif _external_executable():
        active_backend = "llama-server"
    else:
        active_backend = None
    return {
        "status": "ok",
        "service": "infinity_inference",
        "backend": active_backend,
        "backend_available": active_backend is not None,
        "model_loaded": _MODEL is not None or external_running,
        "model_selected": _MODEL_PATH.name if _MODEL_PATH else None,
        "resident_in_process": _MODEL is not None,
        "model": _MODEL_PATH.name if _MODEL_PATH else _EXTERNAL_MODEL.name if external_running and _EXTERNAL_MODEL else None,
        "backend_port": _EXTERNAL_PORT if external_running else None,
        "uptime_seconds": round(time.time() - _STARTED_AT, 1),
        "process_running": external_running if active_backend == "llama-server" else _MODEL is not None,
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
    selected = await _load_async(name)
    if _CLI_MODEL is not None:
        return {"status": "selected", "backend": "llama-cli", "model": selected,
                "detail": "Modelo seleccionado; llama-cli lo carga al iniciar cada inferencia."}
    return {"status": "loaded", "backend": "llama-cpp-python", "model": selected}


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
        if not has_python_binding() and find_cli():
            target = _select_model(body.get("model"))
            global _CLI_MODEL, _MODEL_PATH
            _CLI_MODEL = target
            _MODEL_PATH = target
            options = {key: body[key] for key in ("temperature", "top_p", "max_tokens", "n_ctx", "threads", "timeout") if key in body}
            response_id = "chatcmpl-" + uuid.uuid4().hex
            if streaming:
                def cli_events():
                    try:
                        for piece in stream_cli(find_cli(), target, messages, options):
                            chunk = {"id": response_id, "object": "chat.completion.chunk", "model": target.name, "choices": [{"index": 0, "delta": {"content": piece}, "finish_reason": None}]}
                            yield "data: " + json.dumps(chunk, ensure_ascii=False) + "\n\n"
                        final_chunk = {"id": response_id, "object": "chat.completion.chunk", "model": target.name, "choices": [{"index": 0, "delta": {}, "finish_reason": "stop"}]}
                        yield "data: " + json.dumps(final_chunk) + "\n\n"
                        yield "data: [DONE]\n\n"
                    except Exception as exc:
                        yield "data: " + json.dumps({"error": str(exc)}, ensure_ascii=False) + "\n\n"
                return StreamingResponse(cli_events(), media_type="text/event-stream")
            import asyncio
            generated = await asyncio.to_thread(run_cli, find_cli(), target, messages, options)
            return JSONResponse(openai_response(generated, target.name))
        if not has_python_binding() and _external_executable():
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


@app.get("/api")
def api_info():
    return {"service": "Infinity Inference", "api": "/v1/chat/completions", "models": "/v1/models", "health": "/health"}


INFERENCE_HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="theme-color" content="#090b12"><title>Infinity · Neural Engine</title>
<style>
:root{color-scheme:dark;--bg:#090b12;--panel:#121a26;--line:#29374b;--gold:#f3ca73;--cyan:#70ddd2;--text:#edf3fa;--muted:#91a0b4;--green:#79dfaa;--red:#ff7777}*{box-sizing:border-box}body{margin:0;min-height:100vh;background:radial-gradient(900px 500px at 85% -10%,#26334b 0%,transparent 60%),radial-gradient(700px 450px at -10% 30%,#202039 0%,transparent 65%),var(--bg);color:var(--text);font:15px/1.5 Inter,system-ui,sans-serif}.shell{max-width:1160px;margin:auto;padding:28px 22px 55px}.top{display:flex;align-items:center;justify-content:space-between;gap:16px;margin-bottom:28px}.brand{display:flex;align-items:center;gap:14px}.mark{width:48px;height:48px;border:1px solid #75613c;border-radius:16px;display:grid;place-items:center;color:var(--gold);font-size:27px;background:linear-gradient(145deg,#2a2630,#151b27)}.eyebrow{color:var(--cyan);font-size:11px;letter-spacing:.19em;text-transform:uppercase;font-weight:800}.brand h1{font-size:22px;line-height:1.2;margin:2px 0}.brand p,.muted,.sub{color:var(--muted);font-size:13px;margin:4px 0 0}.nav{display:flex;gap:8px;flex-wrap:wrap}.nav a,.secondary{color:#d9e5f4;text-decoration:none;border:1px solid var(--line);padding:9px 12px;border-radius:11px;background:#111824;font-size:13px}.hero{display:grid;grid-template-columns:1.4fr .8fr;gap:16px;margin-bottom:16px}.panel{background:linear-gradient(145deg,#151e2bee,#101620f2);border:1px solid var(--line);border-radius:20px;padding:22px;box-shadow:0 18px 55px #0003}.hero-main{min-height:210px;display:flex;flex-direction:column;justify-content:space-between;position:relative;overflow:hidden}.hero-main:after{content:"∞";position:absolute;right:20px;bottom:-75px;font-size:250px;color:#ffffff08;pointer-events:none}.hero h2{font-size:27px;letter-spacing:-.04em;margin:8px 0}.hero p{color:var(--muted);max-width:590px;margin:0}.status{display:flex;align-items:center;gap:9px;color:var(--muted);font-size:13px;margin-top:24px}.dot{width:9px;height:9px;border-radius:50%;background:var(--red)}.dot.ok{background:var(--green);box-shadow:0 0 14px var(--green)}.dot.warn{background:var(--gold)}.metric{display:flex;flex-direction:column;justify-content:center;gap:8px}.big{font-size:30px;font-weight:750;overflow-wrap:anywhere}.grid{display:grid;grid-template-columns:1fr 1fr;gap:16px}.panel h3{margin:0 0 6px;font-size:17px}.sub{margin:0 0 18px}.row{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:12px 0;border-top:1px solid #263244}.label{color:var(--muted);font-size:13px}.value{font-weight:650;text-align:right;overflow-wrap:anywhere}select{flex:1;min-width:190px;background:#0b111b;color:var(--text);border:1px solid #34465d;border-radius:12px;padding:12px;font:inherit}button{border:0;border-radius:12px;padding:12px 16px;background:linear-gradient(135deg,#f5d58a,#d6a94e);color:#17140d;font:inherit;font-weight:800;cursor:pointer}button:disabled{opacity:.55;cursor:wait}.select-wrap,.actions{display:flex;gap:10px;flex-wrap:wrap}.result{margin-top:14px;min-height:48px;padding:12px 14px;border:1px solid #263548;border-radius:12px;background:#0a1019;color:#b9c9dc;white-space:pre-wrap;overflow-wrap:anywhere;font:12px/1.5 ui-monospace,monospace}.actions{margin-top:14px}.foot{color:#728197;font-size:12px;text-align:center;margin-top:24px}@media(max-width:760px){.shell{padding:18px 14px 40px}.top{align-items:flex-start;flex-direction:column}.hero,.grid{grid-template-columns:1fr}.hero h2{font-size:23px}.panel{padding:18px}}
</style></head><body><main class="shell">
<header class="top"><div class="brand"><div class="mark">∞</div><div><div class="eyebrow">KDF · Local AI Platform</div><h1>Infinity Neural Engine</h1><p>Motor nativo de Infinity · GGUF · llama.cpp</p></div></div><nav class="nav"><a id="chatLink" href="#">Chat Infinity ↗</a><a id="studioLink" href="#">Studio ↗</a><a id="memoryLink" href="#">Memoria ↗</a></nav></header>
<section class="hero"><article class="panel hero-main"><div><div class="eyebrow">Inference control plane · 4444</div><h2>Tu inteligencia. Tu motor. Tu control.</h2><p>Administra modelos locales, revisa la salud del backend y conecta tus aplicaciones mediante una API compatible con OpenAI.</p></div><div class="status"><span id="healthDot" class="dot"></span><span id="healthText">Consultando estado del motor…</span></div></article><article class="panel metric"><div class="eyebrow">Modelo en ejecución</div><div id="activeModel" class="big">—</div><small id="backendName" class="muted">Backend pendiente de detección</small><div class="row"><span class="label">Motor local</span><span class="value" id="enginePort">Integrado en 4444</span></div><div class="row"><span class="label">Tiempo activo</span><span class="value" id="uptime">—</span></div></article></section>
<section class="grid"><article class="panel"><h3>Biblioteca de modelos</h3><p class="sub">Selecciona un GGUF detectado en el directorio autorizado.</p><div class="select-wrap"><select id="model"><option value="">Buscando modelos…</option></select><button id="load">Cargar modelo</button></div><div id="result" class="result" role="status">Elige un modelo para iniciar el motor.</div><div class="actions"><button class="secondary" id="refresh">Actualizar estado</button><button class="secondary" id="apiLink">Ver información API</button></div></article>
<article class="panel"><h3>Conexión de servicios</h3><p class="sub">Puntos de acceso locales de Infinity.</p><div class="row"><span class="label">API de chat</span><span class="value">/v1/chat/completions</span></div><div class="row"><span class="label">Catálogo de modelos</span><span class="value">/v1/models</span></div><div class="row"><span class="label">Estado / salud</span><span class="value">/health</span></div><div class="row"><span class="label">Motor nativo</span><span class="value">Integrado en Infinity · 4444</span></div><div class="row"><span class="label">Chat principal</span><span class="value">127.0.0.1:4445</span></div></article></section><p class="foot">Infinity · Ejecución local primero · Los modelos permanecen en tu dispositivo.</p></main>
<script>
const $=id=>document.getElementById(id);$("chatLink").href=location.protocol+"//"+location.hostname+":4445/";$("studioLink").href=location.protocol+"//"+location.hostname+":4443/";$("memoryLink").href=location.protocol+"//"+location.hostname+":4453/";$("apiLink").onclick=()=>location.href="/api";
function uptime(s){if(!Number.isFinite(s))return"—";const h=Math.floor(s/3600),m=Math.floor(s%3600/60),v=Math.floor(s%60);return h?h+" h "+m+" min":m?m+" min "+v+" s":v+" s"}
async function refresh(){const [hr,mr]=await Promise.all([fetch("/health"),fetch("/v1/models")]);if(!hr.ok||!mr.ok)throw new Error("No se pudo consultar la API del motor");const h=await hr.json(),m=await mr.json();$("healthDot").className="dot "+(h.model_loaded?"ok":h.backend_available?"warn":"");$("healthText").textContent=h.model_loaded?"Motor activo · modelo cargado":h.model_selected&&h.backend==="llama-cli"?"Modelo seleccionado · carga bajo demanda":h.backend_available?"Backend disponible · sin modelo cargado":"Backend no disponible";$("activeModel").textContent=h.model||"Sin modelo";$("backendName").textContent=h.backend||"Sin backend detectado";$("enginePort").textContent=h.backend_port||"integrado · 4444";$("uptime").textContent=uptime(h.uptime_seconds);const s=$("model"),prev=s.value;s.replaceChildren();for(const x of m.data||[]){const o=document.createElement("option");o.value=x.id;o.textContent=x.id+(m.active===x.id?" · activo":"");s.append(o)}if(prev&&[...s.options].some(o=>o.value===prev))s.value=prev;if(!s.options.length){const o=document.createElement("option");o.value="";o.textContent="No hay modelos GGUF disponibles";s.append(o)}$("result").textContent="Modelos detectados: "+(m.data||[]).length+" · Activo: "+(m.active||"ninguno")}
$("refresh").onclick=()=>refresh().catch(e=>$("result").textContent="Error: "+e.message);$("load").onclick=async()=>{const b=$("load"),model=$("model").value;if(!model){$("result").textContent="No hay un modelo seleccionado.";return}b.disabled=true;$("result").textContent="Iniciando carga de "+model+"…";try{const r=await fetch("/admin/load",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({model})}),d=await r.json();if(!r.ok)throw new Error(d.detail||"Error al cargar");$("result").textContent="Modelo cargado: "+d.model;await refresh()}catch(e){$("result").textContent="No se pudo cargar el modelo: "+e.message}finally{b.disabled=false}};refresh().catch(e=>{$("healthText").textContent="No se pudo conectar con el motor";$("result").textContent="Error de conexión: "+e.message});
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="inference";s.dataset.label="Inferencia";document.head.appendChild(s)})();</script></body></html>"""

@app.get("/", response_class=HTMLResponse)
def inference_home():
    return INFERENCE_HTML
