"""Descubrimiento central de rutas, módulos y servicios de Infinity."""
from __future__ import annotations

import json
import os
from pathlib import Path
from typing import Any

REGISTRY_NAME = "registry.json"


def _find_modules_root() -> Path:
    override = os.getenv("INFINITY_MODULES_ROOT")
    if override:
        root = Path(override).expanduser().resolve()
        if (root / "Infinity" / REGISTRY_NAME).is_file():
            return root
        raise RuntimeError(f"INFINITY_MODULES_ROOT no contiene Infinity/{REGISTRY_NAME}: {root}")

    here = Path(__file__).resolve()
    for parent in here.parents:
        if (parent / "Infinity" / REGISTRY_NAME).is_file() and (parent / "Servidor").is_dir():
            return parent
    raise RuntimeError("No se pudo descubrir la raíz de módulos Infinity")


MODULES_ROOT = _find_modules_root()
INFINITY_DIR = MODULES_ROOT / "Infinity"
REGISTRY_PATH = INFINITY_DIR / REGISTRY_NAME


def load_registry() -> dict[str, Any]:
    data = json.loads(REGISTRY_PATH.read_text(encoding="utf-8"))
    if data.get("product") != "Infinity":
        raise RuntimeError("Registro incompatible: el producto debe ser Infinity")
    return data


REGISTRY = load_registry()
SERVICES: dict[str, dict[str, Any]] = REGISTRY["services"]


def module_path(*parts: str) -> Path:
    """Resuelve rutas relativas a la raíz modular, no al cwd ni al nombre del script."""
    return MODULES_ROOT.joinpath(*parts).resolve()


def service(service_id: str) -> dict[str, Any]:
    try:
        return SERVICES[service_id]
    except KeyError as exc:
        raise KeyError(f"Servicio no registrado en Infinity: {service_id}") from exc


def service_url(service_id: str, suffix: str = "") -> str:
    spec = service(service_id)
    host = REGISTRY["runtime"].get("host", "127.0.0.1")
    return f"http://{host}:{int(spec['port'])}{suffix}"
