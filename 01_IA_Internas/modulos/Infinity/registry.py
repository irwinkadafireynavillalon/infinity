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
    # Si el propietario activó el sello, impedir que Infinity arranque con cambios silenciosos.
    lock_file = Path.home() / ".config" / "infinity" / "orchestrator-lock.json"
    if lock_file.is_file():
        import hashlib
        manifest = json.loads(lock_file.read_text(encoding="utf-8"))
        for item in manifest.get("files", []):
            protected = Path(item["path"])
            valid = protected.is_file() and hashlib.sha256(protected.read_bytes()).hexdigest() == item["sha256"]
            if not valid:
                # El sello incluye copia privada; recuperar el registro borrado/alterado al iniciar.
                backup = Path(item.get("backup", ""))
                if not backup.is_file() or hashlib.sha256(backup.read_bytes()).hexdigest() != item.get("backup_sha256"):
                    raise RuntimeError(f"Integridad alterada y respaldo inválido: {protected}")
                protected.parent.chmod(0o700)
                temporary = protected.with_suffix(protected.suffix + ".restore")
                temporary.write_bytes(backup.read_bytes())
                temporary.chmod(0o400)
                temporary.replace(protected)
                if hashlib.sha256(protected.read_bytes()).hexdigest() != item["sha256"]:
                    raise RuntimeError(f"La restauración no verificó: {protected}")
                protected.parent.chmod(0o500)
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
