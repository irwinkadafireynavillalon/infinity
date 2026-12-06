"""Registro único de modelos GGUF, roles y reglas de selección de Infinity."""
from __future__ import annotations

from pathlib import Path
from modulos.Infinity.registry import REGISTRY, module_path

MODELS_DIR = module_path(*REGISTRY["runtime"]["model_dir"].split("/"))

MODEL_PROFILES = {
    "qwen2.5-1.5b-instruct-q4_k_m.gguf": {
        "role": "chat", "tasks": ["taller", "tools", "automation", "device_reasoning"], "status": "supported",
        "description": "Razonamiento operativo, diagnóstico y planificación de herramientas.",
    },
    "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf": {
        "role": "chat", "tasks": ["code", "studio", "debugging"], "status": "supported",
        "description": "Programación, depuración, Kotlin/Java/Python y construcción.",
    },
    "gemma-2-2b-it-Q4_K_M.gguf": {
        "role": "chat", "tasks": ["research", "analysis", "summarization"], "status": "supported",
        "description": "Análisis, investigación, síntesis y tareas de contexto largo dentro de la memoria disponible.",
    },
    "SmolVLM-256M-Instruct-Q8_0.gguf": {
        "role": "vision", "tasks": ["image_understanding"], "status": "vision_only",
        "description": "Modelo visual ligero; requiere el proyector mmproj correspondiente.",
    },
    "mmproj-SmolVLM-256M-Instruct-Q8_0.gguf": {
        "role": "vision_projector", "tasks": ["image_understanding"], "status": "component_only",
        "description": "Proyector visual; no es un modelo conversacional independiente.",
    },
    "Flux-Prompt-Enhance.Q4_K_M.gguf": {
        "role": "prompt_enhancer", "tasks": ["image_prompt"], "status": "specialized",
        "description": "Mejora prompts visuales; no se usa como modelo de chat.",
    },
    "multilingual-e5-small-q8_0.gguf": {
        "role": "embedding", "tasks": ["semantic_search", "rag"], "status": "embedding_only",
        "description": "Embeddings multilingües para búsqueda semántica.",
    },
    "paraphrase-multilingual-MiniLM-L12-118M-v2-Q8_0.gguf": {
        "role": "embedding", "tasks": ["semantic_search", "rag"], "status": "embedding_only",
        "description": "Embeddings multilingües alternativos.",
    },
    "gemma-3-270m-it-Q4_K_M.gguf": {
        "role": "chat", "tasks": ["fast_chat_candidate", "classification"], "status": "supported",
        "description": "Gemma 3 270M IT Q4_K_M; GGUF compatible con llama.cpp, candidato auxiliar ligero.",
    },
    "gemma-3-270m.Q8_0.gguf": {
        "role": "chat", "tasks": ["fast_chat_candidate"], "status": "quarantined",
        "description": "Aislado por error de lectura de pesos/file bounds observado; no seleccionarlo ni borrarlo.",
    },
    "IA-LuX.gguf": {
        "role": "candidate", "tasks": [], "status": "unverified",
        "description": "Modelo local propio pendiente de identificar arquitectura, tokenizer y compatibilidad.",
    },
}

CHAT_PRIORITY = (
    "gemma-3-270m-it-Q4_K_M.gguf",
    "qwen2.5-1.5b-instruct-q4_k_m.gguf",
    "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf",
    "gemma-2-2b-it-Q4_K_M.gguf",
)
EMBEDDING_MODELS = (
    "paraphrase-multilingual-MiniLM-L12-118M-v2-Q8_0.gguf",
    "multilingual-e5-small-q8_0.gguf",
)
VISION_MODEL = "SmolVLM-256M-Instruct-Q8_0.gguf"
VISION_MMPROJ = "mmproj-SmolVLM-256M-Instruct-Q8_0.gguf"

TASK_RULES = (
    ("qwen2.5-coder-1.5b-instruct-q4_k_m.gguf", "Programación / Studio", (
        "código", "codigo", "programar", "python", "kotlin", "java", "javascript", "html",
        "css", "bash", "script", "api", "fastapi", "sql", "git", "android", "gradle",
        "bug", "error", "función", "funcion", "clase", "cli", "studio", "json", "regex",
        "compilar", "apk", "typescript", "react", "constructor", "interfaz", "interface",
        "modifica", "modificar", "construye", "construir", "implementa", "frontend",
    )),
    ("qwen2.5-1.5b-instruct-q4_k_m.gguf", "Taller / Herramientas / Sistema", (
        "adb", "fastboot", "bootloop", "brick", "flash", "flashear", "firmware", "reparar",
        "celular", "tableta", "bootloader", "termux", "usb", "root", "taller", "recovery",
        "automatiz", "workflow", "cron", "mcp", "servicio", "servidor", "puerto",
    )),
    ("gemma-2-2b-it-Q4_K_M.gguf", "Investigación / Análisis / RAG", (
        "explica", "analiza", "resume", "redacta", "ensayo", "historia", "investigación",
        "investigacion", "busca", "búsqueda", "busqueda", "compara", "estrategia",
        "arquitectura", "rag", "memoria", "documento", "vector", "embedding",
    )),
)


def available_models(models_dir: Path | None = None) -> dict[str, int]:
    directory = (models_dir or MODELS_DIR)
    if not directory.is_dir():
        return {}
    return {
        path.name: path.stat().st_size
        for path in directory.glob("*.gguf")
        if path.is_file() and path.stat().st_size > 1024 * 1024
    }


def chat_models(models_dir: Path | None = None) -> dict[str, int]:
    available = available_models(models_dir)
    return {name: available[name] for name in CHAT_PRIORITY if name in available}


def select_embedding_model(models_dir: Path | None = None) -> str | None:
    available = available_models(models_dir)
    for name in EMBEDDING_MODELS:
        if name in available:
            return name
    return None


def select_model_for_prompt(prompt: str, models_dir: Path | None = None) -> tuple[str, str]:
    available = chat_models(models_dir)
    text = (prompt or "").casefold().strip()
    for filename, reason, keywords in TASK_RULES:
        if filename in available and any(keyword in text for keyword in keywords):
            return filename, reason
    for filename in CHAT_PRIORITY:
        if filename in available:
            return filename, "Chat general"
    raise FileNotFoundError(f"No hay modelos GGUF de conversación compatibles en {models_dir or MODELS_DIR}")


def model_inventory(models_dir: Path | None = None) -> dict:
    available = available_models(models_dir)
    items = []
    for name, profile in MODEL_PROFILES.items():
        items.append({
            "name": name,
            **profile,
            "available": name in available,
            "size_bytes": available.get(name),
            "selectable_for_chat": profile["role"] == "chat" and profile["status"] == "supported" and name in CHAT_PRIORITY and name in available,
        })
    return {
        "models_dir": str(models_dir or MODELS_DIR),
        "models": items,
        "available_count": len(available),
        "chat_models_available": len(chat_models(models_dir)),
        "embedding_model": select_embedding_model(models_dir),
        "vision_model": VISION_MODEL if VISION_MODEL in available and VISION_MMPROJ in available else None,
    }
