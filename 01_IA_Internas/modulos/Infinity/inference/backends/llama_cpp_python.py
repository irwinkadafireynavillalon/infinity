"""Adaptador opcional a la biblioteca llama-cpp-python."""
from __future__ import annotations

import gc
import importlib.util
import threading
from pathlib import Path
from typing import Any

from .base import BackendAdapter, BackendError


class LlamaCppPythonBackend(BackendAdapter):
    name = "llama-cpp-python"
    formats = ("gguf",)
    resident = True

    def __init__(self) -> None:
        self._model: Any = None
        self._path: Path | None = None
        self._lock = threading.RLock()

    def available(self) -> bool:
        try:
            return importlib.util.find_spec("llama_cpp") is not None
        except (ImportError, ValueError):
            return False

    def load(self, model: Path) -> None:
        with self._lock:
            if self._model is not None and self._path == model:
                return
            try:
                from llama_cpp import Llama
                import os
                self._model = None
                self._path = None
                gc.collect()
                self._model = Llama(
                    model_path=str(model),
                    n_ctx=max(512, int(os.getenv("INFINITY_N_CTX", "2048"))),
                    n_threads=max(1, int(os.getenv("INFINITY_THREADS", str(os.cpu_count() or 2)))),
                    verbose=False,
                )
                self._path = model
            except Exception as exc:
                raise BackendError(f"No se pudo cargar {model.name} con llama-cpp-python: {exc}") from exc

    def chat(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> dict[str, Any]:
        self.load(model)
        with self._lock:
            try:
                return self._model.create_chat_completion(
                    messages=messages,
                    temperature=float(options.get("temperature", 0.7)),
                    max_tokens=int(options.get("max_tokens", 512)),
                    top_p=float(options.get("top_p", 0.95)),
                    stream=False,
                )
            except Exception as exc:
                raise BackendError(f"llama-cpp-python falló: {exc}") from exc

    def stream(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]):
        self.load(model)
        with self._lock:
            iterator = self._model.create_chat_completion(
                messages=messages,
                temperature=float(options.get("temperature", 0.7)),
                max_tokens=int(options.get("max_tokens", 512)),
                top_p=float(options.get("top_p", 0.95)),
                stream=True,
            )
            for item in iterator:
                text = item.get("choices", [{}])[0].get("delta", {}).get("content")
                if text:
                    yield text

    def unload(self) -> None:
        with self._lock:
            self._model = None
            self._path = None
            gc.collect()

    def status(self) -> dict[str, Any]:
        data = super().status()
        data["model"] = self._path.name if self._path else None
        return data
