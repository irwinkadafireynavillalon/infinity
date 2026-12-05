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
import urllib.error
import urllib.request
from pathlib import Path

from modulos.Infinity.registry import MODULES_ROOT, REGISTRY, module_path

ROOT = MODULES_ROOT.parent
STATE_DIR = Path.home() / ".config" / "infinity"
STATE_FILE = STATE_DIR / "installation.json"

# Modelo conversacional compacto y cuantizado. No se descargan modelos de visión,
# embeddings ni multimedia como si fueran modelos de chat.
DEFAULT_CHAT_MODEL = {
    "filename": "qwen2.5-1.5b-instruct-q4_k_m.gguf",
    "url": "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
    "minimum_bytes": 500_000_000,
}
CHAT_MODELS = {
    "qwen2.5-1.5b-instruct-q4_k_m.gguf",
    "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf",
    "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
    "gemma-2-2b-it-Q4_K_M.gguf",
    "gemma-3-270m.Q8_0.gguf",
}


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
        "node": shutil.which("node"),
        "npm": shutil.which("npm"),
        "termux_api_microphone": shutil.which("termux-microphone-record"),
        "termux_api_tts": shutil.which("termux-tts-speak"),
        "websockets": importlib.util.find_spec("websockets") is not None,
        "llama_server": shutil.which("llama-server"),
        "llama_cli": shutil.which("llama-cli") or shutil.which("llama") or shutil.which("llama-completion"),
        "llama_cpp_python": importlib.util.find_spec("llama_cpp") is not None,
        "models_dir": str(module_path(*REGISTRY["runtime"]["model_dir"].split("/"))),
    }


def run(command: list[str]) -> tuple[int, str]:
    result = subprocess.run(command, text=True, stdout=subprocess.PIPE,
                            stderr=subprocess.STDOUT, check=False)
    return result.returncode, result.stdout.strip()


def install_termux_system() -> dict:
    """Instala herramientas nativas con pkg; nunca compila motores por sorpresa."""
    if not (os.getenv("TERMUX_VERSION") or shutil.which("pkg")):
        return {"ok": True, "state": "not-termux"}
    if not shutil.which("pkg"):
        return {"ok": False, "state": "pkg-not-found",
                "detail": "Instala Termux desde una fuente compatible y ejecuta pkg update."}
    packages = ["python", "python-pip", "python-numpy", "python-pillow",
                "nodejs-lts", "ffmpeg", "sox", "libsndfile", "git", "openssl",
                "curl", "wget", "unzip", "zip", "file", "which", "openssh", "termux-api", "termux-services", "jq", "ripgrep",
                "llama-cpp", "openjdk-21", "gradle", "android-sdk", "android-tools", "aapt", "aapt2", "aidl", "apksigner", "d8", "zipalign", "clang", "cmake", "ninja", "make", "pkg-config", "ndk-sysroot", "gh"]
    # Toolchain Android nativa de Termux: usa binarios Bionic del dispositivo.
    os.environ.setdefault("ANDROID_HOME", str(Path(os.getenv("PREFIX", "/data/data/com.termux/files/usr")) / "opt" / "android-sdk"))
    os.environ.setdefault("ANDROID_SDK_ROOT", os.environ["ANDROID_HOME"])
    os.environ.setdefault("JAVA_HOME", str(Path(os.getenv("PREFIX", "/data/data/com.termux/files/usr")) / "lib" / "jvm" / "java-21-openjdk"))
    steps = []
    code, output = run(["pkg", "update", "-y"])
    steps.append({"command": "pkg update -y", "exit_code": code, "output": output[-2500:]})
    if code != 0:
        return {"ok": False, "state": "pkg-update-failed", "steps": steps}
    code, output = run(["pkg", "upgrade", "-y"])
    steps.append({"command": "pkg upgrade -y", "exit_code": code, "output": output[-3000:]})
    if code != 0:
        return {"ok": False, "state": "pkg-upgrade-failed", "steps": steps}
    code, output = run(["pkg", "install", "-y", *packages])
    steps.append({"command": "pkg install -y " + " ".join(packages),
                  "exit_code": code, "output": output[-5000:]})
    return {"ok": code == 0, "state": "installed" if code == 0 else "package-install-failed",
            "packages": packages, "steps": steps,
            "llama_server": shutil.which("llama-server"),
            "llama_cli": shutil.which("llama-cli")}


def install_core() -> dict:
    # NumPy/Pillow se instalan como paquetes nativos en Termux para evitar
    # reemplazar sus wheels optimizadas por builds pip incompatibles.
    packages = ["fastapi", "uvicorn", "httpx", "pydantic", "pypdf",
                "websockets", "wsproto", "python-multipart"]
    is_termux = bool(os.getenv("TERMUX_VERSION")) or bool(shutil.which("pkg"))
    if not is_termux:
        # Media necesita NumPy/Pillow y el administrador de procesos usa psutil
        # fuera de Termux; en Android se conservan las bibliotecas nativas de pkg.
        packages.extend(["numpy", "Pillow", "psutil"])
    command = [sys.executable, "-m", "pip", "install", "--upgrade", *packages]
    code, output = run(command)
    # Verifica los imports después de instalar; pip puede terminar sin que
    # todos los módulos queden disponibles en el intérprete activo.
    required_imports = ["fastapi", "uvicorn", "httpx", "pydantic",
                        "pypdf", "websockets", "wsproto", "multipart", "numpy", "PIL"]
    if not is_termux:
        required_imports.append("psutil")
    missing = [name for name in required_imports if importlib.util.find_spec(name) is None]
    return {
        "ok": code == 0 and not missing,
        "state": "installed" if code == 0 and not missing else "install-failed",
        "packages": packages,
        "missing_imports": missing,
        "pip_exit_code": code,
        "output": output[-5000:],
    }


def install_backend(family: str) -> dict:
    if importlib.util.find_spec("llama_cpp") is not None:
        return {"ok": True, "backend": "llama-cpp-python", "state": "already-installed"}
    native_cli = shutil.which("llama-cli") or shutil.which("llama") or shutil.which("llama-completion")
    if native_cli:
        return {"ok": True, "backend": "llama-cli", "state": "already-installed",
                "executable": native_cli, "resident": False}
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


def prepare_chat_model(models_dir: Path, allow_download: bool = True) -> dict:
    """Conserva modelos existentes y descarga un chat GGUF solo si falta."""
    models_dir.mkdir(parents=True, exist_ok=True)
    existing = [
        p for p in models_dir.glob("*.gguf")
        if p.is_file() and p.name in CHAT_MODELS and p.stat().st_size >= 100_000_000
    ]
    if existing:
        return {"ok": True, "state": "already-present",
                "model": sorted(existing, key=lambda p: p.name)[0].name}
    if not allow_download:
        return {"ok": False, "state": "download-disabled",
                "detail": "No se encontró un modelo de conversación y la descarga está desactivada."}

    spec = DEFAULT_CHAT_MODEL
    target = models_dir / spec["filename"]
    partial = target.with_name(target.name + ".part")
    free = shutil.disk_usage(models_dir).free
    # Evita iniciar una descarga grande si no hay espacio holgado.
    if free < spec["minimum_bytes"] + 200_000_000:
        return {"ok": False, "state": "insufficient-storage",
                "required_at_least_bytes": spec["minimum_bytes"] + 200_000_000,
                "available_bytes": free}
    offset = partial.stat().st_size if partial.exists() else 0
    request = urllib.request.Request(spec["url"], headers={"User-Agent": "Infinity-Bootstrap/1.0"})
    if offset:
        request.add_header("Range", f"bytes={offset}-")
    try:
        with urllib.request.urlopen(request, timeout=45) as response:
            status = getattr(response, "status", 200)
            resume = bool(offset and status == 206)
            if offset and not resume:
                offset = 0
            length = response.headers.get("Content-Length")
            expected = (int(length) + offset) if length and str(length).isdigit() else None
            content_type = (response.headers.get("Content-Type") or "").lower()
            if "text/html" in content_type:
                raise ValueError("El servidor devolvió HTML en lugar del archivo GGUF.")
            with partial.open("ab" if resume else "wb") as output:
                shutil.copyfileobj(response, output, 1024 * 1024)
        size = partial.stat().st_size
        if expected is not None and size != expected:
            return {"ok": False, "state": "incomplete-download",
                    "bytes": size, "expected_bytes": expected,
                    "partial_file": str(partial)}
        if size < spec["minimum_bytes"]:
            return {"ok": False, "state": "invalid-download",
                    "bytes": size, "detail": "El archivo es demasiado pequeño para ser el modelo esperado.",
                    "partial_file": str(partial)}
        # El nombre final solo aparece después de validar el tamaño.
        partial.replace(target)
        return {"ok": True, "state": "downloaded", "model": target.name, "bytes": size}
    except (urllib.error.URLError, OSError, TimeoutError, ValueError) as exc:
        return {"ok": False, "state": "download-failed", "detail": str(exc),
                "partial_file": str(partial) if partial.exists() else None}


def main() -> int:
    parser = argparse.ArgumentParser(description="Instalador y reparador de Infinity")
    parser.add_argument("--repair", action="store_true", help="reinstala/actualiza dependencias base")
    parser.add_argument("--install-backend", action="store_true", help="intenta instalar backend local solo con wheel compatible")
    parser.add_argument("--no-model-download", action="store_true", help="no descargar modelos GGUF automáticamente")
    parser.add_argument("--skip-system-packages", action="store_true", help="no instalar paquetes nativos con pkg")
    args = parser.parse_args()
    report = detect()
    if not report["python_supported"]:
        report["error"] = "Infinity requiere Python 3.10 o posterior."
        print(json.dumps(report, ensure_ascii=False, indent=2))
        return 2

    # Termux necesita primero bibliotecas nativas; no se alteran modelos ni datos.
    if report["family"] == "android-termux" and not args.skip_system_packages:
        report["system_install"] = install_termux_system()
        if not report["system_install"].get("ok"):
            print(json.dumps(report, ensure_ascii=False, indent=2))
            return 1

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
    report["chat_model"] = prepare_chat_model(models, allow_download=not args.no_model_download)
    report["models"] = sorted(p.name for p in models.glob("*.gguf") if p.is_file() and p.stat().st_size > 1024 * 1024) if models.is_dir() else []
    report["backend_ready"] = (importlib.util.find_spec("llama_cpp") is not None
                            or bool(shutil.which("llama-cli") or shutil.which("llama") or shutil.which("llama-completion")))
    report["llama_cpp_python_ready"] = importlib.util.find_spec("llama_cpp") is not None
    report["llama_cli_ready"] = bool(shutil.which("llama-cli") or shutil.which("llama") or shutil.which("llama-completion"))
    report["llama_server_ready"] = shutil.which("llama-server") is not None
    report["recommended_next"] = (
        "Ejecuta install-termux.sh desde la raíz del repositorio para preparar dependencias y servicios."
        if report["family"] == "android-termux" else
        "Consulta el perfil de instalación de esta plataforma."
    )
    report["state_file"] = str(STATE_FILE)

    STATE_DIR.mkdir(parents=True, exist_ok=True)
    STATE_FILE.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps(report, ensure_ascii=False, indent=2))
    return 0 if report.get("core_install", {}).get("ok", True) else 1


if __name__ == "__main__":
    raise SystemExit(main())
