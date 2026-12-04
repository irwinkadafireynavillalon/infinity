"""Detecta el dispositivo anfitrión y las funciones disponibles sin asumir hardware."""
from __future__ import annotations
import importlib.util
import os
import platform
import shutil
import sys
from typing import Any

def _has_module(name: str) -> bool:
    try:
        return importlib.util.find_spec(name) is not None
    except (ImportError, ValueError):
        return False

def detect_runtime() -> dict[str, Any]:
    system = platform.system().lower()
    is_termux = bool(os.getenv("TERMUX_VERSION")) or (sys.platform.startswith("linux") and bool(os.getenv("ANDROID_ROOT")))
    if is_termux:
        family, label = "android", "Android · Termux"
    elif system == "windows":
        family, label = "windows", "Windows"
    elif system == "darwin":
        family, label = "macos", "macOS"
    elif system == "linux":
        family, label = "linux", "Linux"
    else:
        family, label = "unsupported", platform.platform()
    tools = {
        "python": shutil.which("python") or shutil.which("python3") or sys.executable,
        "uvicorn": shutil.which("uvicorn") is not None,
        "ffmpeg": shutil.which("ffmpeg") is not None,
        "adb": shutil.which("adb") is not None,
        "fastboot": shutil.which("fastboot") is not None,
        "piper": shutil.which("piper") is not None,
        "whisper_cli": shutil.which("whisper") is not None,
        "termux_api_tts": shutil.which("termux-tts-speak") is not None,
    }
    libraries = {
        "fastapi": _has_module("fastapi"), "httpx": _has_module("httpx"),
        "numpy": _has_module("numpy"), "pillow": _has_module("PIL"),
        "llama_cpp_python": _has_module("llama_cpp"), "faster_whisper": _has_module("faster_whisper"),
        "cryptography": _has_module("cryptography"),
    }
    return {
        "product": "Infinity", "platform": family, "platform_label": label,
        "system": platform.system(), "release": platform.release(), "machine": platform.machine(),
        "python": platform.python_version(), "executable": sys.executable,
        "is_mobile_host": family == "android", "browser_client_supported": True,
        "native_server_supported": family in {"android", "windows", "macos", "linux"},
        "tools": tools, "libraries": libraries,
        "capabilities": {
            "local_inference": libraries["llama_cpp_python"],
            "media_processing": libraries["numpy"] and libraries["pillow"] and tools["ffmpeg"],
            "local_voice_transcription": libraries["faster_whisper"] or tools["whisper_cli"],
            "local_voice_synthesis": tools["piper"] or tools["termux_api_tts"],
            "remote_extensions": True,
        },
        "acceleration": "auto_detect_on_backend_install",
        "note": "Las funciones dependen del hardware y paquetes presentes; una función no disponible debe mostrarse como tal.",
    }
