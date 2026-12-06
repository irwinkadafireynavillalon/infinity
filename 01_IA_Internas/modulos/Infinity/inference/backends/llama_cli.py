"""Adaptador one-shot para binarios de llama.cpp."""
from __future__ import annotations

from pathlib import Path
from typing import Any

from ..native_engine import find_cli, run_cli, stream_cli
from .base import BackendAdapter


class LlamaCliBackend(BackendAdapter):
    name = "llama-cli"
    formats = ("gguf",)
    resident = False

    def __init__(self) -> None:
        self.executable: str | None = None

    def available(self) -> bool:
        self.executable = find_cli()
        return self.executable is not None

    def load(self, model: Path) -> None:
        if not model.is_file():
            raise FileNotFoundError(model)
        if not self.available():
            raise RuntimeError("llama-cli no está instalado o no está en PATH")

    def chat(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> dict[str, Any]:
        self.load(model)
        text = run_cli(self.executable, model, messages, options)
        from ..native_engine import openai_response
        return openai_response(text, model.name)

    def stream(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]):
        self.load(model)
        yield from stream_cli(self.executable, model, messages, options)
