"""Adaptador opcional ONNX Runtime GenAI; no confunde ONNX Runtime base con un LLM."""
from __future__ import annotations

import importlib.util
from pathlib import Path
from typing import Any

from .base import BackendAdapter, BackendError


class OnnxRuntimeGenAIBackend(BackendAdapter):
    name = "onnxruntime-genai"
    formats = ("onnx-genai-directory",)
    resident = True

    def __init__(self) -> None:
        self._model = None
        self._tokenizer = None
        self._path: Path | None = None

    def available(self) -> bool:
        try:
            return importlib.util.find_spec("onnxruntime_genai") is not None
        except (ImportError, ValueError):
            return False

    def load(self, model: Path) -> None:
        if not self.available():
            raise BackendError("Instala onnxruntime-genai en un entorno compatible para habilitar este backend")
        if not model.is_dir() or not (model / "genai_config.json").is_file():
            raise BackendError("ONNX Runtime GenAI requiere una carpeta de modelo con genai_config.json")
        if self._path == model and self._model is not None:
            return
        try:
            import onnxruntime_genai as og
            self._model = og.Model(str(model))
            self._tokenizer = og.Tokenizer(self._model)
            self._path = model
        except Exception as exc:
            raise BackendError(f"No se pudo abrir el modelo ONNX GenAI: {exc}") from exc

    def chat(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> dict[str, Any]:
        self.load(model)
        prompt = "\n".join(f"{item.get('role', 'user')}: {item.get('content', '')}" for item in messages) + "\nassistant:"
        try:
            import onnxruntime_genai as og
            params = og.GeneratorParams(self._model)
            params.set_search_options(max_length=int(options.get("max_tokens", 512)),
                                      temperature=float(options.get("temperature", 0.7)),
                                      top_p=float(options.get("top_p", 0.95)))
            generator = og.Generator(self._model, params)
            generator.append_tokens(self._tokenizer.encode(prompt))
            while not generator.is_done():
                generator.generate_next_token()
            text = self._tokenizer.decode(generator.get_sequence(0))
            from ..native_engine import openai_response
            return openai_response(text, model.name)
        except Exception as exc:
            raise BackendError(f"ONNX Runtime GenAI falló: {exc}") from exc

    def unload(self) -> None:
        self._tokenizer = None
        self._model = None
        self._path = None
