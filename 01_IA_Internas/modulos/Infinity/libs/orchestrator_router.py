from modulos.Infinity.registry import REGISTRY, module_path

MODELS_DIR = module_path(*REGISTRY["runtime"]["model_dir"].split("/"))

# Modelos GGUF dañados o incompatibles con el flujo de chat que no deben seleccionarse
EXCLUDED_CHAT_MODELS = {
    "gemma-3-270m.Q8_0.gguf",
    "multilingual-e5-small-q8_0.gguf",
    "paraphrase-multilingual-MiniLM-L12-118M-v2-Q8_0.gguf",
    "paraphrase-multilingual-minilm-l12-v2-q8_0.gguf",
    "mmproj-SmolVLM-256M-Instruct-Q8_0.gguf",
    "Flux-Prompt-Enhance.Q4_K_M.gguf",
    "SmolVLM-256M-Instruct-Q8_0.gguf",
}

VISION_MODEL = "SmolVLM-256M-Instruct-Q8_0.gguf"
VISION_MMPROJ = "mmproj-SmolVLM-256M-Instruct-Q8_0.gguf"

EMBEDDING_MODELS = [
    "paraphrase-multilingual-MiniLM-L12-118M-v2-Q8_0.gguf",
    "multilingual-e5-small-q8_0.gguf",
]

RULES = [
    (
        "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf",
        "Programación / Código / Studio",
        [
            "código", "codigo", "programar", "programa", "python", "kotlin", "java",
            "javascript", "html", "css", "bash", "script", "api", "fastapi", "sql",
            "git", "android", "gradle", "bug", "error", "función", "funcion", "clase",
            "cli", "studio", "json", "regex", "compilar", "apk", "typescript", "react", "constructor",
            "interfaz", "interface", "modifica", "modificar", "construye", "construir",
            "implementa", "frontend", "front-end",
        ],
    ),
    (
        "qwen2.5-1.5b-instruct-q4_k_m.gguf",
        "Taller / Automatización / Sistema / MCP",
        [
            "adb", "fastboot", "bootloop", "brick", "frp", "bypass", "imei", "flash",
            "flashear", "firmware", "reparar", "celular", "tableta", "bootloader",
            "nethunter", "metasploit", "termux", "usb", "root", "taller", "recovery",
            "automatiz", "workflow", "cron", "mcp", "servicio", "servidor", "puerto",
        ],
    ),
    (
        "Flux-Prompt-Enhance.Q4_K_M.gguf",
        "Multimedia / Prompt Visual",
        [
            "imagen", "foto", "video", "animación", "animacion", "dibujo", "logo",
            "poster", "wallpaper", "diseño", "visual", "render", "flux",
        ],
    ),
    (
        "gemma-2-2b-it-Q4_K_M.gguf",
        "Investigación / RAG / Análisis Profundo",
        [
            "explica", "analiza", "resume", "redacta", "ensayo", "historia",
            "investigación", "investigacion", "busca", "búsqueda", "busqueda",
            "compara", "estrategia", "arquitectura", "rag", "memoria", "documento",
            "vector", "embedding",
        ],
    ),
]


def _available_models() -> set[str]:
    if not MODELS_DIR.exists():
        return set()
    return {
        p.name
        for p in MODELS_DIR.glob("*.gguf")
        if p.is_file() and p.stat().st_size > 1024 * 1024
    }


def select_embedding_model() -> str | None:
    available = _available_models()
    for name in EMBEDDING_MODELS:
        if name in available:
            return name
    return None


def select_model_for_prompt(prompt: str) -> tuple[str, str]:
    """Select the best local GGUF chat model for a given prompt."""
    available = _available_models() - EXCLUDED_CHAT_MODELS
    text = (prompt or "").lower().strip()

    for filename, reason, keywords in RULES:
        if filename in available and any(kw in text for kw in keywords):
            return filename, reason

    for fallback in (
        "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
        "qwen2.5-1.5b-instruct-q4_k_m.gguf",
        "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf",
        "gemma-2-2b-it-Q4_K_M.gguf",
    ):
        if fallback in available:
            return fallback, "Chat general"

    if available:
        first = sorted(available)[0]
        return first, "Modelo disponible"

    raise FileNotFoundError(f"No hay modelos GGUF válidos en {MODELS_DIR}")
