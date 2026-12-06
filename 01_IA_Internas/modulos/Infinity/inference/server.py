"""Servidor de inferencia de Infinity con API compatible con OpenAI.

Prioriza llama-server residente; usa llama-cpp-python como motor integrado y llama-cli como alternativa por petición.
"""
from __future__ import annotations

import os
import json
import time
import uuid
from pathlib import Path
from urllib.parse import quote
from typing import Iterator

from fastapi import FastAPI, HTTPException, Request
from fastapi.responses import HTMLResponse, JSONResponse, Response, StreamingResponse
import httpx

from modulos.Infinity.registry import service_url

from .engine import ENGINE
from .model_manager import MODEL_MANAGER

app = FastAPI(title="Infinity Inference", version="1.0.0")
_STARTED_AT = time.time()


def load_model(requested: str | None = None) -> str:
    """Compatibilidad histórica: delega la gestión del motor al Infinity Engine."""
    result = ENGINE.load_model(requested)
    return result["model"]


async def _proxy_json(service_id: str, path: str, payload: dict | None = None, *, timeout: float = 60.0):
    """Puente de Infinity a servicios multimedia existentes, sin duplicar motores."""
    method = "POST" if payload is not None else "GET"
    try:
        async with httpx.AsyncClient(timeout=timeout) as client:
            response = await client.request(method, service_url(service_id, path), json=payload)
    except httpx.HTTPError as exc:
        raise HTTPException(status_code=503, detail=f"Servicio {service_id} no disponible: {exc}") from exc
    try:
        result = response.json()
    except ValueError as exc:
        raise HTTPException(status_code=502, detail=f"Servicio {service_id} devolvió una respuesta inválida.") from exc
    if response.status_code >= 400:
        detail = result.get("detail", result) if isinstance(result, dict) else result
        raise HTTPException(status_code=response.status_code, detail=detail)
    return result


@app.get("/v1/capabilities")
async def capabilities():
    """Inventario real y consultado de capacidades de voz, texto, visión e imagen."""
    voice, media = await __import__("asyncio").gather(
        _proxy_json("infinity", "/voice/capabilities", timeout=3),
        _proxy_json("media", "/providers", timeout=3),
        return_exceptions=True,
    )
    return {
        "text": {"available": bool(ENGINE.backend_order()), "api": "/v1/chat/completions"},
        "voice": {"available": not isinstance(voice, Exception), "capabilities": voice if not isinstance(voice, Exception) else {},
                  "error": str(voice) if isinstance(voice, Exception) else None},
        "media": {"available": not isinstance(media, Exception), "providers": media.get("providers", []) if isinstance(media, dict) else [],
                  "error": str(media) if isinstance(media, Exception) else None},
        "api": {"transcription": "/v1/audio/transcriptions", "speech": "/v1/audio/speech",
                "image_generation": "/v1/images/generations", "image_edit": "/v1/images/edits",
                "vision": "/v1/vision/analyze"},
        "backends": ENGINE.backend_order(),
    }


@app.post("/v1/audio/transcriptions")
async def audio_transcriptions(request: Request):
    body = await request.json()
    if not body.get("audio_base64"):
        raise HTTPException(status_code=400, detail="Falta audio_base64")
    return await _proxy_json("infinity", "/voice/transcribe", {
        "audio_base64": body["audio_base64"], "extension": body.get("extension", "webm"),
        "language": body.get("language", "es"),
    }, timeout=180)


@app.post("/v1/audio/speech")
async def audio_speech(request: Request):
    body = await request.json()
    text = str(body.get("input") or body.get("text") or "").strip()
    if not text:
        raise HTTPException(status_code=400, detail="Falta input")
    try:
        async with httpx.AsyncClient(timeout=180) as client:
            response = await client.post(service_url("infinity", "/voice/speak"), json={"text": text})
    except httpx.HTTPError as exc:
        raise HTTPException(status_code=503, detail=f"Servicio de voz no disponible: {exc}") from exc
    if response.status_code >= 400:
        try:
            detail = response.json().get("detail", "Error de síntesis")
        except ValueError:
            detail = "Error de síntesis"
        raise HTTPException(status_code=response.status_code, detail=detail)
    content_type = response.headers.get("content-type", "application/json")
    if "audio/" in content_type:
        return Response(response.content, media_type=content_type)
    try:
        return JSONResponse(response.json(), status_code=response.status_code)
    except ValueError:
        raise HTTPException(status_code=502, detail="El servicio de voz devolvió una respuesta inválida.")


def _infinity_media_url(result: dict):
    filename = result.get("filename")
    if isinstance(filename, str) and filename and Path(filename).name == filename:
        result["url"] = f"/v1/media/files/{quote(filename)}"
    return result


@app.post("/v1/images/generations")
async def image_generations(request: Request):
    body = await request.json()
    if not str(body.get("prompt") or "").strip():
        raise HTTPException(status_code=400, detail="Falta prompt")
    result = await _proxy_json("media", "/generate-image", {key: body[key] for key in ("prompt", "width", "height", "model") if key in body}, timeout=600)
    return _infinity_media_url(result) if isinstance(result, dict) else result


@app.post("/v1/images/edits")
async def image_edits(request: Request):
    body = await request.json()
    if not body.get("image_base64"):
        raise HTTPException(status_code=400, detail="Falta image_base64")
    result = await _proxy_json("media", "/edit-image", {key: body[key] for key in ("prompt", "image_base64", "width", "height", "model") if key in body}, timeout=600)
    return _infinity_media_url(result) if isinstance(result, dict) else result


@app.get("/v1/media/files/{filename}")
async def media_file(filename: str):
    if Path(filename).name != filename or any(ch not in "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789._-" for ch in filename):
        raise HTTPException(status_code=400, detail="Nombre de archivo inválido")
    try:
        async with httpx.AsyncClient(timeout=30) as client:
            response = await client.get(service_url("media", f"/media-files/{quote(filename)}"))
    except httpx.HTTPError as exc:
        raise HTTPException(status_code=503, detail=f"Servicio Media no disponible: {exc}") from exc
    if response.status_code >= 400:
        raise HTTPException(status_code=response.status_code, detail="Archivo multimedia no encontrado")
    return Response(response.content, media_type=response.headers.get("content-type", "application/octet-stream"))


@app.post("/v1/vision/analyze")
async def vision_analyze(request: Request):
    body = await request.json()
    if not body.get("image_base64"):
        raise HTTPException(status_code=400, detail="Falta image_base64")
    return await _proxy_json("media", "/analyze-image", {key: body[key] for key in ("prompt", "image_base64") if key in body}, timeout=120)


@app.get("/offline-cache")
def offline_library():
    status = cache_status()
    status["modules"] = [item for item in status["modules"] if item["module"] == "chat"]
    status["folders"] = [item for item in status["folders"] if item["module"] == "chat"]
    status["module_count"] = len(status["modules"])
    status["folder_count"] = len(status["folders"])
    status["used_bytes"] = sum(item["used_bytes"] for item in status["modules"])
    return status


@app.get("/offline-cache/search")
def offline_library_search(q: str, limit: int = 40):
    return search_cache("chat", q, limit=limit)


@app.get("/health")
def health():
    return {"status": "ok", **ENGINE.status(), "uptime_seconds": round(time.time() - _STARTED_AT, 1)}


@app.get("/v1/models")
def models():
    status = ENGINE.status()
    return {"object": "list", "data": [
        {"id": item["id"], "object": "model", "owned_by": "infinity", "format": item["format"],
         "size_bytes": item["size_bytes"], "role": item["role"]}
        for item in ENGINE.available_models()
    ], "active": status.get("model_selected")}


@app.get("/admin/models")
def model_inventory():
    return MODEL_MANAGER.list()


@app.post("/admin/models/download")
async def download_model(request: Request):
    payload = await request.json()
    try:
        return await __import__("asyncio").to_thread(
            MODEL_MANAGER.download, str(payload.get("name", "")), str(payload.get("url", "")),
            confirm=payload.get("confirm") is True,
        )
    except PermissionError as exc:
        raise HTTPException(status_code=403, detail=str(exc)) from exc
    except (ValueError, FileExistsError) as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"Falló la descarga: {exc}") from exc


@app.post("/admin/load")
async def admin_load(request: Request):
    body = await request.json()
    try:
        return await __import__("asyncio").to_thread(ENGINE.load_model, body.get("model"))
    except (ValueError, FileNotFoundError) as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc


@app.get("/admin/backends")
def list_backends():
    status = ENGINE.status()
    return {"preferred": status["preferred_backend"], "active": status["backend"],
            "order": ENGINE.backend_order(), "backends": status["backends"]}


@app.post("/admin/backend")
async def select_backend(request: Request):
    body = await request.json()
    try:
        return ENGINE.set_backend(str(body.get("backend", "auto")))
    except (ValueError, RuntimeError) as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc


@app.post("/admin/cache/clear")
def clear_response_cache():
    return {"cleared": ENGINE.cache.clear(), "cache": ENGINE.cache.status()}


@app.post("/admin/unload")
def unload_backend():
    ENGINE.unload()
    return {"status": "unloaded", "detail": "Se liberaron recursos propios; procesos externos no administrados por Infinity permanecen activos."}


@app.post("/v1/sessions")
async def create_session(request: Request):
    body = await request.json()
    return ENGINE.sessions.create(body.get("system"))


@app.get("/v1/sessions")
def list_sessions():
    return {"data": ENGINE.sessions.list(), "volatile": True}


@app.get("/v1/sessions/{session_id}")
def get_session(session_id: str):
    item = ENGINE.sessions.get(session_id)
    if item is None:
        raise HTTPException(status_code=404, detail="Sesión no encontrada o expirada.")
    return item


@app.delete("/v1/sessions/{session_id}")
def delete_session(session_id: str):
    if not ENGINE.sessions.delete(session_id):
        raise HTTPException(status_code=404, detail="Sesión no encontrada o expirada.")
    return {"deleted": True, "id": session_id}


@app.post("/v1/chat/completions")
async def chat_completions(request: Request):
    body = await request.json()
    session_id = body.get("session_id")
    persist_session = False
    if session_id:
        session = ENGINE.sessions.get(str(session_id))
        if session is None:
            raise HTTPException(status_code=404, detail="Sesión no encontrada o expirada.")
        if isinstance(body.get("input"), str):
            messages = list(session["messages"]) + [{"role": "user", "content": body["input"]}]
            persist_session = True
        elif isinstance(body.get("messages"), list) and body.get("use_session"):
            messages = list(session["messages"]) + list(body["messages"])
            persist_session = True
        else:
            messages = body.get("messages")
            persist_session = isinstance(messages, list)
    else:
        messages = body.get("messages")
    if not isinstance(messages, list) or not messages:
        raise HTTPException(status_code=400, detail="messages debe ser una lista no vacía (o input con session_id)")
    if any(not isinstance(item, dict) or item.get("role") not in {"system", "user", "assistant", "tool"}
           for item in messages):
        raise HTTPException(status_code=400, detail="Cada mensaje debe tener un role compatible y content.")
    streaming = bool(body.get("stream", False))
    options = {key: body[key] for key in ("temperature", "max_tokens", "top_p", "n_ctx", "threads", "timeout") if key in body}
    requested_model = body.get("model")
    try:
        if streaming:
            model_name, backend_name, pieces = ENGINE.stream(messages, options, requested_model)
            response_id = "chatcmpl-" + uuid.uuid4().hex
            def events() -> Iterator[str]:
                collected = []
                try:
                    for piece in pieces:
                        collected.append(piece)
                        chunk = {"id": response_id, "object": "chat.completion.chunk", "model": model_name,
                                 "choices": [{"index": 0, "delta": {"content": piece}, "finish_reason": None}]}
                        yield "data: " + json.dumps(chunk, ensure_ascii=False) + "\n\n"
                    final_chunk = {"id": response_id, "object": "chat.completion.chunk", "model": model_name,
                                   "infinity": {"backend": backend_name},
                                   "choices": [{"index": 0, "delta": {}, "finish_reason": "stop"}]}
                    yield "data: " + json.dumps(final_chunk, ensure_ascii=False) + "\n\n"
                    yield "data: [DONE]\n\n"
                    if persist_session:
                        ENGINE.sessions.replace_messages(str(session_id), messages + [{"role": "assistant", "content": "".join(collected)}])
                except Exception as exc:
                    yield "data: " + json.dumps({"error": {"message": str(exc), "type": "inference_error"}}, ensure_ascii=False) + "\n\n"
            return StreamingResponse(events(), media_type="text/event-stream")
        import asyncio
        result = await asyncio.to_thread(ENGINE.complete, messages, options, requested_model)
        if persist_session:
            ENGINE.sessions.replace_messages(str(session_id), messages + [result["choices"][0]["message"]])
        return JSONResponse(result)
    except HTTPException:
        raise
    except (ValueError, FileNotFoundError) as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=503, detail=f"Error de inferencia: {exc}") from exc


@app.get("/api")
def api_info():
    return {"service": "Infinity Inference", "api": "/v1/chat/completions", "models": "/v1/models",
            "health": "/health", "backends": "/admin/backends", "sessions": "/v1/sessions"}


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
