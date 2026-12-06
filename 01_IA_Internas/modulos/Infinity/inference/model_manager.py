"""Administración de modelos que reutiliza el registro y directorio existentes."""
from __future__ import annotations

import os
import urllib.request
from pathlib import Path
from typing import Any

from modulos.Infinity.model_registry import MODELS_DIR, MODEL_PROFILES, model_inventory


class ModelManager:
    def __init__(self, model_dir: Path | None = None, max_download_bytes: int = 20 * 1024**3) -> None:
        self.model_dir = model_dir or MODELS_DIR
        self.max_download_bytes = max_download_bytes

    def list(self) -> dict[str, Any]:
        inventory = model_inventory(self.model_dir)
        inventory["backends_are_separate_from_model_formats"] = True
        for path in sorted(self.model_dir.iterdir()) if self.model_dir.is_dir() else []:
            if path.is_dir() and (path / "genai_config.json").is_file():
                inventory["models"].append({"name": path.name, "role": "chat", "tasks": ["general"],
                                            "status": "supported", "available": True,
                                            "size_bytes": None, "selectable_for_chat": True,
                                            "format": "onnx-genai-directory"})
        return inventory

    def resolve(self, name: str) -> Path:
        candidate = (self.model_dir / Path(name).name).resolve()
        if candidate.parent != self.model_dir.resolve():
            raise ValueError("Ruta de modelo fuera del directorio registrado")
        if not candidate.is_file():
            raise FileNotFoundError(candidate.name)
        return candidate

    def download(self, name: str, url: str, *, confirm: bool = False) -> dict[str, Any]:
        """Descarga GGUF bajo consentimiento, valida formato y jamás sobrescribe."""
        if confirm is not True:
            raise PermissionError("La descarga requiere confirm=true")
        target_name = Path(name).name
        if target_name != name or not target_name.lower().endswith(".gguf"):
            raise ValueError("El nombre debe ser un archivo .gguf sin rutas")
        profile = MODEL_PROFILES.get(target_name)
        if not profile or profile.get("role") not in {"chat", "vision", "embedding", "prompt_enhancer"}:
            raise ValueError("El modelo debe estar declarado en el registro de Infinity")
        if not url.startswith("https://"):
            raise ValueError("Solo se admiten URL HTTPS para descargar modelos")
        self.model_dir.mkdir(parents=True, exist_ok=True)
        target = self.model_dir / target_name
        if target.exists():
            raise FileExistsError(f"El modelo ya existe: {target_name}")
        temporary = target.with_name(target.name + ".part")
        request = urllib.request.Request(url, headers={"User-Agent": "Infinity-Local-AI/1.0"})
        size = 0
        try:
            with urllib.request.urlopen(request, timeout=60) as response, temporary.open("wb") as output:
                if not response.geturl().startswith("https://"):
                    raise ValueError("La descarga salió de HTTPS después de una redirección")
                header = response.read(4)
                if header != b"GGUF":
                    raise ValueError("El recurso descargado no empieza con la firma GGUF")
                output.write(header)
                size = 4
                while True:
                    chunk = response.read(1024 * 1024)
                    if not chunk:
                        break
                    size += len(chunk)
                    if size > self.max_download_bytes:
                        raise ValueError("El modelo excede el límite de descarga configurado")
                    output.write(chunk)
                output.flush()
                os.fsync(output.fileno())
            if size < 1024 * 1024:
                raise ValueError("El modelo descargado es demasiado pequeño")
            if target.exists():
                raise FileExistsError(f"El modelo apareció durante la descarga: {target_name}")
            temporary.replace(target)
        except Exception:
            temporary.unlink(missing_ok=True)
            raise
        return {"name": target_name, "path": str(target), "size_bytes": size, "status": "downloaded"}


MODEL_MANAGER = ModelManager()
