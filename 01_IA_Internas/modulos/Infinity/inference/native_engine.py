"""Motor GGUF de Infinity sin servidor HTTP externo.

Prioridad:
1. llama-cpp-python (biblioteca residente en el proceso Infinity).
2. llama-cli (ejecutable nativo one-shot; no abre otro servidor ni puerto).
3. llama-server solo como compatibilidad explícita si INFINITY_ALLOW_LEGACY_LLAMA_SERVER=1.

El modo llama-cli vuelve a cargar el modelo en cada petición. Es una vía de compatibilidad,
no el modo residente ideal; el modo residente requiere llama-cpp-python o un binding nativo.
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
            timeout=8, check=False,
        )
        help_text = result.stdout or ""
    except (OSError, subprocess.SubprocessError):
        return frozenset()
    flags = set()
    if re.search(r"(?<![\w-])--single-turn(?![\w-])", help_text):
        flags.add("--single-turn")
    if re.search(r"(?<![\w-])-no-cnv(?![\w-])", help_text):
        flags.add("-no-cnv")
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
    return command


def run_cli(executable: str, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> str:
    command = cli_command(executable, model, messages, options)
    timeout = max(30, int(options.get("timeout", os.getenv("INFINITY_INFERENCE_TIMEOUT", "600"))))
    completed = subprocess.run(
        command, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
        text=True, encoding="utf-8", errors="replace", timeout=timeout, check=False,
    )
    if completed.returncode:
        detail = completed.stderr.strip()[-2500:] or f"llama-cli terminó con código {completed.returncode}"
        raise RuntimeError(detail)
    return completed.stdout.strip()


def stream_cli(executable: str, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> Iterator[str]:
    command = cli_command(executable, model, messages, options)
    timeout = max(30, int(options.get("timeout", os.getenv("INFINITY_INFERENCE_TIMEOUT", "600"))))
    process = subprocess.Popen(
        command, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
        text=True, encoding="utf-8", errors="replace", bufsize=1,
    )
    try:
        assert process.stdout is not None
        while True:
            char = process.stdout.read(1)
            if not char:
                break
            yield char
        code = process.wait(timeout=timeout)
        if code:
            error = process.stderr.read()[-2500:] if process.stderr else ""
            raise RuntimeError(error.strip() or f"llama-cli terminó con código {code}")
    finally:
        if process.poll() is None:
            process.terminate()
            try:
                process.wait(timeout=3)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()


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
