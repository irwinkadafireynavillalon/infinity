"""Compatibilidad pública del router de modelos; la fuente única es model_registry."""
from modulos.Infinity.model_registry import (
    MODELS_DIR,
    select_embedding_model,
    select_model_for_prompt,
)

__all__ = ["MODELS_DIR", "select_embedding_model", "select_model_for_prompt"]
