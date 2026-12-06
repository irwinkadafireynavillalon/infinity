"""Clasificación estricta del origen real de un resultado multimedia."""

_AI_OPERATION_PREFIXES = (
    "generación/transformación con ia gemini",
    "generación/transformación con ia openai",
    "generación ia gemini",
    "generación ia openai",
    "generación ia local stable diffusion",
    "edición ia (gemini)",
    "edición ia (openai)",
    "edición ia local stable diffusion",
)


def used_ai_provider(operations: list[str]) -> bool:
    """Solo marca IA si la operación exitosa nombra el motor ejecutado."""
    return any(str(operation).strip().casefold().startswith(_AI_OPERATION_PREFIXES) for operation in operations)
