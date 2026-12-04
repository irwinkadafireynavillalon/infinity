"""Núcleo unificado de orquestación de Infinity.

Este módulo coordina capacidades existentes; no crea servidores duplicados.
La ejecución de acciones externas/destructivas siempre queda sujeta a permisos.
"""
from __future__ import annotations

import json
import socket
import urllib.request
from typing import Any

from modulos.Infinity.registry import MODULES_ROOT, REGISTRY, module_path

MODELS_DIR = module_path(*REGISTRY["runtime"]["model_dir"].split("/"))

# Inventario canónico de capacidades del cerebro. Los módulos especializados
# conservan sus implementaciones; Infinity los enruta y supervisa.
CAPABILITIES: dict[str, dict[str, Any]] = {
    "foundation_models": {"label": "Modelos fundacionales", "kind": "models"},
    "inference": {"label": "Inferencia", "kind": "service", "port": int(REGISTRY["services"]["inference"]["port"])},
    "agents": {"label": "Agentes", "kind": "code", "path": "Infinity/chatbot/agents"},
    "rag": {"label": "RAG", "kind": "code", "path": "Memoria"},
    "embeddings": {"label": "Embeddings", "kind": "code", "path": "Infinity/chatbot/agents/agent_embeddings.py"},
    "mcp": {"label": "MCP / Skills / Tools", "kind": "service", "port": int(REGISTRY["services"]["mcp_catalog"]["port"])},
    "observability": {"label": "Observabilidad", "kind": "code", "path": "Seguridad/observability"},
    "memory": {"label": "Memoria", "kind": "code", "path": "../../Memoria"},
    "automation": {"label": "Automatización", "kind": "code", "path": "Sistema/automation"},
    "vector_database": {"label": "Base vectorial", "kind": "code", "path": "Memoria/vector_store"},
    "programming": {"label": "Programación", "kind": "agent"},
    "research": {"label": "Búsqueda e investigación", "kind": "code", "path": "Servidor/ui/app.py"},
    "media": {"label": "Diseño, edición y creación de imagen/vídeo", "kind": "service", "port": int(REGISTRY["services"]["media"]["port"])},
    "productivity": {"label": "Productividad y contenido", "kind": "agent"},
}

ROUTES = (
    ("media", ("imagen", "foto", "video", "vídeo", "editar", "diseño", "diseñar", "render")),
    ("programming", ("código", "codigo", "programar", "python", "kotlin", "java", "bug", "apk", "gradle", "script")),
    ("research", ("investiga", "investigación", "investigacion", "buscar", "busca", "fuentes", "noticias", "compara")),
    ("automation", ("automatiza", "automatización", "automatizacion", "workflow", "programa tarea", "agenda")),
    ("rag", ("rag", "documentos", "mis archivos", "base de conocimiento", "memoria", "recuerda")),
    ("mcp", ("herramienta", "tool", "skill", "mcp", "conector")),
    ("productivity", ("redacta", "documento", "resumen", "correo", "plan", "organiza")),
)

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
    items = []
    for key, spec in CAPABILITIES.items():
        kind = spec["kind"]
        if kind == "service":
            online = _tcp_open(int(spec["port"]))
            if key == "mcp":
                bridge_online = _tcp_open(int(REGISTRY["services"]["mcp_catalog"]["external_dependency"]["port"]))
                status = "available" if online and bridge_online else ("degraded" if online else "offline")
            elif key == "inference" and online:
                try:
                    url = f"http://127.0.0.1:{int(spec['port'])}/health"
                    with urllib.request.urlopen(url, timeout=1.0) as response:
                        health = json.load(response)
                    status = "available" if health.get("backend_available") else "degraded"
                except Exception:
                    status = "degraded"
            else:
                status = "available" if online else "offline"
        elif kind == "models":
            status = "available" if models else "not_available"
        elif kind == "code":
            status = "available" if _path_exists(str(spec["path"])) else "not_available"
        else:
            status = "available" if _path_exists("chatbot/agents") else "not_available"
        items.append({
            "id": key,
            "name": spec["label"],
            "status": status,
            "port": spec.get("port"),
        })
    return {
        "product": "Infinity",
        "identity": "Infinity + Definity unificados",
        "role": "cerebro_orquestador",
        "capabilities": items,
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
    for capability, keywords in ROUTES:
        if any(word in text for word in keywords):
            selected = capability
            reason = f"Coincidencia con la capacidad {CAPABILITIES[capability]['label']}."
            break
    return {
        "product": "Infinity",
        "capability": selected,
        "label": CAPABILITIES[selected]["label"],
        "reason": reason,
        "execution": "not_started",
        "requires_confirmation": selected in {"automation", "mcp"},
    }
