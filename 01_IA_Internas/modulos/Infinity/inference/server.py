"""Servidor de inferencia propio de Infinity con API compatible con OpenAI.

Backend: llama-cpp-python (biblioteca). No requiere ejecutar llama-server.
"""
from __future__ import annotations

import os
import gc
import importlib.util
import json
import threading
import time
import uuid
from pathlib import Path
from typing import Any, Iterator

from fastapi import FastAPI, HTTPException, Request
from fastapi.responses import JSONResponse, StreamingResponse

from modulos.Infinity.registry import REGISTRY, module_path

app = FastAPI(title="Infinity Inference", version="1.0.0")
_MODEL: Any = None
_MODEL_PATH: Path | None = None
_MODEL_LOCK = threading.RLock()
_STARTED_AT = time.time()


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
    preferred = os.getenv("INFINITY_MODEL")
    if preferred:
        for item in candidates:
            if item.name == preferred:
                return item
    return candidates[0]


def load_model(requested: str | None = None) -> str:
    global _MODEL, _MODEL_PATH
    target = _select_model(requested)
    with _MODEL_LOCK:
        if _MODEL is not None and _MODEL_PATH == target:
            return target.name
        try:
            from llama_cpp import Llama
        except ImportError as exc:
            raise HTTPException(
                status_code=503,
                detail="Falta llama-cpp-python. Instala/compila el backend compatible con Termux; Infinity no iniciará llama-server como sustituto.",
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
        "backend": "llama-cpp-python",
        "backend_available": importlib.util.find_spec("llama_cpp") is not None,
        "model_loaded": _MODEL is not None,
        "model": _MODEL_PATH.name if _MODEL_PATH else None,
    }


@app.get("/v1/models")
def models():
    active = _MODEL_PATH.name if _MODEL_PATH else None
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
        if streaming:
            requested = body.get("model")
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
