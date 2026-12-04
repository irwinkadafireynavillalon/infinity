"""Núcleo unificado de orquestación de Infinity.

Este módulo coordina capacidades existentes; no crea servidores duplicados.
La ejecución de acciones externas/destructivas siempre queda sujeta a permisos.
"""
from __future__ import annotations

import json
import socket
import urllib.request
from typing import Any

from modulos.Infinity.registry import REGISTRY, module_path
from modulos.Infinity.extension_manager import all_routes, capability_definitions, capability_owner, extension_catalog, service_definitions, module_supports_capability

MODELS_DIR = module_path(*REGISTRY["runtime"]["model_dir"].split("/"))

# Inventario canónico de capacidades del cerebro. Los módulos especializados
# conservan sus implementaciones; Infinity los enruta y supervisa.
CAPABILITIES: dict[str, dict[str, Any]] = REGISTRY["capabilities"]
ROUTES = REGISTRY["routes"]


def _tcp_open(port: int, timeout: float = 0.25) -> bool:
    try:
        with socket.create_connection(("127.0.0.1", port), timeout=timeout):
            return True
    except OSError:
        return False

def _path_exists(relative: str) -> bool:
    return module_path(*relative.split("/")).exists()

def capability_status() -> dict[str, Any]:
    """Devuelve disponibilidad observada, sin afirmar que una función se probó."""
    models = []
    if MODELS_DIR.is_dir():
        models = [p.name for p in MODELS_DIR.glob("*.gguf") if p.is_file() and p.stat().st_size > 1024 * 1024]

    services = dict(REGISTRY.get("services", {}))
    services.update(service_definitions())
    items = []
    definitions = capability_definitions()
    for key, spec in definitions.items():
        kind = spec.get("kind", "code")
        owner = capability_owner(key)
        implemented = module_supports_capability(owner, key)
        port: int | None = None
        if not implemented:
            status = "not_implemented"
        elif kind == "service":
            service_spec = services.get(str(spec.get("service", "")))
            if not service_spec:
                status = "not_available"
            else:
                port = int(service_spec["port"])
                online = _tcp_open(port)
                if key == "mcp":
                    bridge_port = int(REGISTRY["services"]["mcp_catalog"]["external_dependency"]["port"])
                    bridge_online = _tcp_open(bridge_port)
                    status = "available" if online and bridge_online else ("degraded" if online else "offline")
                elif key == "inference" and online:
                    try:
                        url = f"http://127.0.0.1:{port}/health"
                        with urllib.request.urlopen(url, timeout=1.0) as response:
                            health = json.load(response)
                        status = "available" if health.get("backend_available") else "degraded"
                    except Exception:
                        status = "degraded"
                else:
                    status = "available" if online else "offline"
        elif kind == "models":
            status = "available" if models else "not_available"
        elif kind in ("code", "agent"):
            status = "available" if spec.get("path") and _path_exists(str(spec["path"])) else "not_available"
        else:
            status = "not_available"
        items.append({
            "id": key,
            "name": spec.get("label", key),
            "status": status,
            "module": owner,
            "implemented": implemented,
            "port": port,
        })
    return {
        "product": "Infinity",
        "identity": "Infinity unificado",
        "role": "cerebro_orquestador",
        "capabilities": items,
        "extensions": extension_catalog(),
        "models": models,
        "model_count": len(models),
        "policy": {
            "bind_host": "127.0.0.1",
            "confirm_destructive_actions": True,
            "termux_mcp_port": 8080,
            "termux_mcp_mutable": False,
        },
    }

def plan_request(prompt: str) -> dict[str, Any]:
    """Planifica el destino probable de una petición sin ejecutar herramientas."""
    text = (prompt or "").strip().lower()
    selected = "inference"
    reason = "Conversación general; usar inferencia y contexto del cerebro."
    definitions = capability_definitions()
    for route in all_routes():
        capability, keywords = route["capability"], route["keywords"]
        if capability not in definitions:
            continue
        if any(word in text for word in keywords):
            selected = capability
            reason = f"Coincidencia con la capacidad {definitions[capability]['label']}."
            break
    return {
        "product": "Infinity",
        "capability": selected,
        "label": definitions[selected]["label"],
        "module": capability_owner(selected),
        "reason": reason,
        "execution": "not_started",
        "requires_confirmation": selected in {"automation", "mcp"},
    }
