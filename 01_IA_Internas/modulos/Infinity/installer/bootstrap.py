#!/usr/bin/env python3
"""Infinity Bootstrap: detecta el dispositivo e instala dependencias seguras.

No elimina configuraciones ni modelos. No compila llama.cpp automáticamente.
Uso: python -m modulos.Infinity.installer.bootstrap [--repair] [--install-backend]
"""
from __future__ import annotations

import argparse
import importlib.util
import json
import os
import platform
import shutil
import subprocess
import sys
from pathlib import Path

from modulos.Infinity.registry import MODULES_ROOT, REGISTRY, module_path

ROOT = MODULES_ROOT.parent
STATE_DIR = Path.home() / ".config" / "infinity"
STATE_FILE = STATE_DIR / "installation.json"


def detect() -> dict:
    system = platform.system().lower()
    termux = bool(os.getenv("TERMUX_VERSION")) or (
        sys.platform.startswith("linux") and bool(os.getenv("ANDROID_ROOT"))
    )
    family = "android-termux" if termux else {
        "windows": "windows", "linux": "linux", "darwin": "macos"
    }.get(system, "unsupported")
    return {
        "family": family,
        "architecture": platform.machine().lower(),
        "python": platform.python_version(),
        "python_executable": sys.executable,
        "python_supported": sys.version_info >= (3, 10),
        "pip": shutil.which("pip") or shutil.which("pip3"),
        "ffmpeg": shutil.which("ffmpeg"),
        "llama_server": shutil.which("llama-server") or shutil.which("llama.cpp"),
        "llama_cpp_python": importlib.util.find_spec("llama_cpp") is not None,
        "models_dir": str(module_path(*REGISTRY["runtime"]["model_dir"].split("/"))),
    }


def run(command: list[str]) -> tuple[int, str]:
    result = subprocess.run(command, text=True, stdout=subprocess.PIPE,
                            stderr=subprocess.STDOUT, check=False)
    return result.returncode, result.stdout.strip()


def install_core() -> dict:
    # Mantener la capa base pequeña y compatible; no instalar paquetes nativos
    # de aceleración ni forzar compilaciones desde código fuente.
    packages = ["fastapi", "uvicorn", "httpx", "pydantic"]
    code, output = run([sys.executable, "-m", "pip", "install", "--upgrade", *packages])
    return {"ok": code == 0, "packages": packages, "output": output[-5000:]}


def install_backend(family: str) -> dict:
    if importlib.util.find_spec("llama_cpp") is not None:
        return {"ok": True, "backend": "llama-cpp-python", "state": "already-installed"}
    # Android/Termux y Python muy reciente: nunca iniciar compilaciones pesadas
    # o incompatibles de forma silenciosa. Solo aceptar wheels precompiladas.
    command = [sys.executable, "-m", "pip", "install", "--upgrade",
               "--only-binary=:all:", "llama-cpp-python"]
    code, output = run(command)
    available = importlib.util.find_spec("llama_cpp") is not None
    if available:
        return {"ok": True, "backend": "llama-cpp-python", "state": "installed",
                "output": output[-5000:]}
    return {
        "ok": False,
        "backend": None,
        "state": "wheel-unavailable",
        "detail": "No hay una wheel compatible para este Python/dispositivo. No se compiló ni modificó el entorno nativo.",
        "family": family,
        "pip_exit_code": code,
        "output": output[-5000:],
        "next": "Usar un backend binario compatible o un proveedor remoto; no descargar ni compilar automáticamente sin validar soporte.",
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Instalador y reparador de Infinity")
    parser.add_argument("--repair", action="store_true", help="reinstala/actualiza dependencias base")
    parser.add_argument("--install-backend", action="store_true", help="intenta instalar backend local solo con wheel compatible")
    args = parser.parse_args()
    report = detect()
    if not report["python_supported"]:
        report["error"] = "Infinity requiere Python 3.10 o posterior."
        print(json.dumps(report, ensure_ascii=False, indent=2))
        return 2

    # Primera ejecución instala el núcleo; --repair permite repetirlo sin tocar datos.
    if args.repair or not STATE_FILE.exists():
        report["core_install"] = install_core()
    if args.install_backend or not STATE_FILE.exists():
        report["backend_install"] = install_backend(report["family"])

    models = Path(report["models_dir"])
    report["models"] = sorted(
        p.name for p in models.glob("*.gguf")
        if p.is_file() and p.stat().st_size > 1024 * 1024
    ) if models.is_dir() else []
    report["backend_ready"] = importlib.util.find_spec("llama_cpp") is not None
    report["state_file"] = str(STATE_FILE)

    STATE_DIR.mkdir(parents=True, exist_ok=True)
    STATE_FILE.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps(report, ensure_ascii=False, indent=2))
    return 0 if report.get("core_install", {}).get("ok", True) else 1


if __name__ == "__main__":
    raise SystemExit(main())
