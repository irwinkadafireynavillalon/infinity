"""Adaptador SuperLuX al runtime único de Infinity.

No acepta ni ejecuta comandos de shell arbitrarios. Toda acción debe existir
en el catálogo allowlisted de AgentToolRuntime y pasa por supervisor/evidencia.
Uso: python -m modulos.Servidor.scripts.superlux_worker <tool> '<json arguments>'
"""
from __future__ import annotations

import json
import sys
from pathlib import Path
from typing import Any


INFINITY_PYTHON_ROOT = Path(__file__).resolve().parents[3]
if str(INFINITY_PYTHON_ROOT) not in sys.path:
    sys.path.insert(0, str(INFINITY_PYTHON_ROOT))


def execute_tool(tool: str, arguments: dict[str, Any]) -> dict:
    from modulos.Infinity.agent_runtime import AgentToolRuntime

    runtime = AgentToolRuntime()
    return runtime.execute(tool, arguments)


def main(argv: list[str] | None = None) -> int:
    args = list(sys.argv[1:] if argv is None else argv)
    if len(args) != 2:
        print(json.dumps({
            "status": "usage",
            "usage": "superlux_worker <registered_tool> '<json arguments>'",
            "detail": "No se acepta cmd, shell ni ejecución de scripts arbitrarios.",
        }, ensure_ascii=False))
        return 2
    try:
        payload = json.loads(args[1])
        if not isinstance(payload, dict):
            raise ValueError("Los argumentos deben ser un objeto JSON.")
        result = execute_tool(args[0], payload)
        print(json.dumps(result, ensure_ascii=False, default=str))
        return 0 if result.get("status") == "completed" else 1
    except Exception as exc:
        print(json.dumps({
            "status": "needs_attention",
            "error": f"{type(exc).__name__}: {exc}",
        }, ensure_ascii=False))
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
