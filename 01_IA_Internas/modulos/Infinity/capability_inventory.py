"""Inventario vivo de módulos y herramientas instaladas en Infinity.

Descubre código y manifiestos sin importarlos ni ejecutarlos. La disponibilidad
de un archivo nunca se interpreta como permiso ni como prueba de funcionamiento.
"""
from __future__ import annotations

from pathlib import Path
from typing import Any

from .registry import MODULES_ROOT, REGISTRY

TOOL_DIR_NAMES = ("tools", "herramientas", "scripts", "suite")
TOOL_SUFFIXES = {".py", ".sh", ".js", ".json", ".kt", ".java", ".gradle", ".kts"}


def _module_roots() -> list[dict[str, Any]]:
    registered: dict[str, tuple[str, dict[str, Any]]] = {}
    for service_id, spec in REGISTRY.get("services", {}).items():
        app = str(spec.get("app", ""))
        parts = app.split(":", 1)[0].split(".") if app else []
        if len(parts) >= 2 and parts[0] == "modulos":
            directory = parts[1]
            registered[directory] = (service_id, spec)

    entries: list[dict[str, Any]] = []
    if not MODULES_ROOT.is_dir():
        return entries
    for root in sorted(path for path in MODULES_ROOT.iterdir() if path.is_dir() and not path.name.startswith(".")):
        if root.name in {"__pycache__", "node_modules", ".git"}:
            continue
        service_id, spec = registered.get(root.name, ("", {}))
        entries.append({
            "id": root.name.lower(),
            "name": spec.get("label", root.name.replace("_", " ").title()),
            "root": root,
            "service_id": service_id or None,
            "port": spec.get("port"),
        })
    return entries


def module_inventory() -> dict[str, Any]:
    """Devuelve módulos y herramientas encontradas, sin ejecutar archivos."""
    modules = []
    for module in _module_roots():
        root: Path = module["root"]
        tools: list[dict[str, Any]] = []
        for folder_name in TOOL_DIR_NAMES:
            folder = root / folder_name
            if not folder.is_dir():
                continue
            for path in sorted(folder.rglob("*")):
                if not path.is_file() or path.suffix.lower() not in TOOL_SUFFIXES:
                    continue
                if any(part in {"__pycache__", ".git", "build", ".gradle", "node_modules"} for part in path.parts):
                    continue
                relative = path.relative_to(MODULES_ROOT).as_posix()
                tools.append({
                    "id": relative.replace("/", ":"),
                    "name": path.name,
                    "path": relative,
                    "kind": path.suffix.lower().lstrip("."),
                    "category": folder_name,
                    "size_bytes": path.stat().st_size,
                    "discovered": True,
                    "executable": False,
                    "execution_policy": "inspect_before_use",
                })
        modules.append({
            "id": module["id"],
            "name": module["name"],
            "service_id": module["service_id"],
            "port": module["port"],
            "root": root.relative_to(MODULES_ROOT).as_posix(),
            "tool_count": len(tools),
            "tools": tools,
        })
    return {
        "schema_version": 1,
        "product": "Infinity",
        "source": "filesystem_and_registry",
        "modules": modules,
        "module_count": len(modules),
        "tool_count": sum(item["tool_count"] for item in modules),
        "policy": {
            "discovery_executes_code": False,
            "file_presence_means_working": False,
            "execution_requires_capability_and_permission": True,
        },
    }


def module_tools(module_id: str) -> list[dict[str, Any]]:
    wanted = (module_id or "").strip().lower()
    for module in module_inventory()["modules"]:
        if module["id"] == wanted:
            return module["tools"]
    raise KeyError(f"Módulo Infinity desconocido: {module_id}")
