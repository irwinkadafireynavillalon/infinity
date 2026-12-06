"""Contrato común para motores de inferencia de Infinity.

GGUF es un formato de modelo, no un backend. Los adaptadores anuncian los
formatos que aceptan para que el motor no dependa de un proveedor concreto.
"""
from __future__ import annotations

from abc import ABC, abstractmethod
from pathlib import Path
from typing import Any, Iterator


class BackendError(RuntimeError):
    pass


class BackendAdapter(ABC):
    name = "unknown"
    formats: tuple[str, ...] = ()
    resident = False

    @abstractmethod
    def available(self) -> bool:
        """Indica si el runtime puede usarse en este dispositivo."""

    @abstractmethod
    def load(self, model: Path) -> None:
        """Prepara el modelo o runtime necesario."""

    @abstractmethod
    def chat(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> dict[str, Any]:
        """Devuelve una respuesta compatible con OpenAI."""

    def stream(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> Iterator[str]:
        result = self.chat(model, messages, options)
        content = result["choices"][0]["message"]["content"]
        for offset in range(0, len(content), 48):
            yield content[offset:offset + 48]

    def status(self) -> dict[str, Any]:
        return {"name": self.name, "available": self.available(), "resident": self.resident,
                "formats": list(self.formats)}

    def unload(self) -> None:
        """Libera recursos propios; adaptadores sin estado no hacen nada."""
