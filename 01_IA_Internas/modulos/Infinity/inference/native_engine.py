"""Motor GGUF de Infinity sin servidor HTTP externo.

Prioridad:
1. llama-server residente cuando el binario está disponible.
2. llama-cpp-python como biblioteca residente dentro del proceso Infinity.
3. llama-cli como alternativa nativa de una sola petición.

El modo llama-cli vuelve a cargar el modelo en cada petición. El servidor residente conserva
el modelo cargado entre peticiones para reducir la latencia después de su arranque inicial.
"""
from __future__ import annotations

import importlib.util
import os
import re
import shutil
import subprocess
from functools import lru_cache
from pathlib import Path
from typing import Any, Iterator


def _cli_environment() -> dict[str, str]:
    """Evita que la libc++ privada del host Codex tape las bibliotecas de Termux."""
    env = os.environ.copy()
    paths = env.get("LD_LIBRARY_PATH", "").split(os.pathsep)
    safe_paths = [path for path in paths if path and "@mmmbuto/codex-cli-termux/bin" not in path]
    if safe_paths:
        env["LD_LIBRARY_PATH"] = os.pathsep.join(safe_paths)
    else:
        env.pop("LD_LIBRARY_PATH", None)
    return env


def find_cli() -> str | None:
    configured = os.getenv("INFINITY_LLAMA_CLI")
    if configured and Path(configured).is_file():
        return configured
    for name in ("llama-cli", "llama", "llama-completion"):
        found = shutil.which(name)
        if found:
            return found
    return None


def has_python_binding() -> bool:
    try:
        return importlib.util.find_spec("llama_cpp") is not None
    except (ImportError, ValueError):
        return False


def legacy_server_allowed() -> bool:
    return os.getenv("INFINITY_ALLOW_LEGACY_LLAMA_SERVER", "0").strip().lower() in {"1", "true", "yes", "on"}


@lru_cache(maxsize=16)
def supported_cli_flags(executable: str) -> frozenset[str]:
    """Detecta opciones reales del binario instalado; evita flags incompatibles entre versiones."""
    try:
        result = subprocess.run(
            [executable, "--help"], stdin=subprocess.DEVNULL,
            stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
            text=True, encoding="utf-8", errors="replace",
            timeout=8, check=False, env=_cli_environment(),
        )
        help_text = result.stdout or ""
    except (OSError, subprocess.SubprocessError):
        return frozenset()
    flags = set()
    if re.search(r"(?<![\w-])--single-turn(?![\w-])", help_text):
        flags.add("--single-turn")
    if re.search(r"(?<![\w-])-no-cnv(?![\w-])", help_text):
        flags.add("-no-cnv")
    if re.search(r"(?<![\w-])--log-disable(?![\w-])", help_text):
        flags.add("--log-disable")
    return frozenset(flags)


def format_prompt(messages: list[dict[str, Any]], model_name: str) -> str:
    """Aplica plantillas conocidas para modelos locales habituales."""
    family = model_name.lower()
    system = "\n".join(str(m.get("content", "")) for m in messages if m.get("role") == "system")
    turns = [m for m in messages if m.get("role") in {"user", "assistant"}]
    if "llama-3" in family or "llama3" in family:
        parts = ["<|begin_of_text|>"]
        if system:
            parts.append(f"<|start_header_id|>system<|end_header_id|>\n{system}<|eot_id|>")
        for item in turns:
            role = item["role"]
            parts.append(f"<|start_header_id|>{role}<|end_header_id|>\n{item.get('content', '')}<|eot_id|>")
        parts.append("<|start_header_id|>assistant<|end_header_id|>\n")
        return "".join(parts)
    if "qwen" in family:
        parts = []
        if system:
            parts.append(f"<|im_start|>system\n{system}<|im_end|>")
        for item in turns:
            parts.append(f"<|im_start|>{item['role']}\n{item.get('content', '')}<|im_end|>")
        parts.append("<|im_start|>assistant\n")
        return "\n".join(parts)
    if "gemma" in family:
        parts = []
        if system:
            parts.append(f"<start_of_turn>user\nInstrucciones del sistema: {system}<end_of_turn>")
        for item in turns:
            role = "model" if item["role"] == "assistant" else "user"
            parts.append(f"<start_of_turn>{role}\n{item.get('content', '')}<end_of_turn>")
        parts.append("<start_of_turn>model\n")
        return "\n".join(parts)
    parts = [f"SYSTEM:\n{system}"] if system else []
    for item in turns:
        parts.append(f"{item['role'].upper()}:\n{item.get('content', '')}")
    parts.append("ASSISTANT:\n")
    return "\n\n".join(parts)


def cli_command(executable: str, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> list[str]:
    context = max(512, min(int(options.get("n_ctx", os.getenv("INFINITY_N_CTX", "2048"))), 32768))
    threads = max(1, min(int(options.get("threads", os.getenv("INFINITY_THREADS", str(os.cpu_count() or 2)))), 64))
    max_tokens = max(1, min(int(options.get("max_tokens", 512)), 8192))
    temperature = max(0.0, min(float(options.get("temperature", 0.7)), 2.0))
    top_p = max(0.01, min(float(options.get("top_p", 0.95)), 1.0))
    prompt = format_prompt(messages, model.name)
    command = [
        executable, "-m", str(model), "-p", prompt,
        "-n", str(max_tokens), "-c", str(context), "-t", str(threads),
        "--temp", str(temperature), "--top-p", str(top_p),
        "--no-display-prompt", "--simple-io",
    ]
    flags = supported_cli_flags(executable)
    # Las versiones de llama.cpp de Termux no comparten el mismo nombre.
    if "--single-turn" in flags:
        command.append("--single-turn")
    elif "-no-cnv" in flags:
        command.append("-no-cnv")
    if "--log-disable" in flags:
        command.append("--log-disable")
    return command


def run_cli(executable: str, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> str:
    command = cli_command(executable, model, messages, options)
    timeout = max(30, int(options.get("timeout", os.getenv("INFINITY_INFERENCE_TIMEOUT", "600"))))
    completed = subprocess.run(
        command, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
        text=True, encoding="utf-8", errors="replace", timeout=timeout, check=False,
        env=_cli_environment(),
    )
    if completed.returncode:
        detail = completed.stderr.strip()[-2500:] or f"llama-cli terminó con código {completed.returncode}"
        raise RuntimeError(detail)
    return clean_cli_output(completed.stdout)


def clean_cli_output(raw_output: str) -> str:
    output = raw_output.strip()
    # Algunas compilaciones imprimen el diálogo de consola y los tiempos aun
    # con --no-display-prompt. Extrae solamente el turno del asistente.
    markers = (
        "<|start_header_id|>assistant<|end_header_id|>",
        "<|im_start|>assistant",
        "<start_of_turn>model",
    )
    for marker in markers:
        position = output.rfind(marker)
        if position >= 0:
            output = output[position + len(marker):]
            break
    for footer in ("\n[ Prompt:", "\nExiting...", "\n> "):
        position = output.find(footer)
        if position >= 0:
            output = output[:position]
    return output.strip()


def stream_cli(executable: str, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> Iterator[str]:
    # llama-cli puede mezclar el prompt y sus métricas con la respuesta. Recopila
    # su salida completa, la limpia y luego la entrega en fragmentos SSE seguros.
    generated = run_cli(executable, model, messages, options)
    for offset in range(0, len(generated), 48):
        yield generated[offset:offset + 48]


def openai_response(text: str, model: str) -> dict[str, Any]:
    import time
    import uuid
    return {
        "id": "chatcmpl-" + uuid.uuid4().hex,
        "object": "chat.completion",
        "created": int(time.time()),
        "model": model,
        "choices": [{"index": 0, "message": {"role": "assistant", "content": text},
                     "finish_reason": "stop"}],
    }
