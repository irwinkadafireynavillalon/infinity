#!/usr/bin/env python3
"""Servidor MCP HTTP/JSON-RPC ligero en Python puro sobre 127.0.0.1:8080."""

import json
import os
import uuid
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

HOST = os.getenv("TERMUX_MCP_HOST", "127.0.0.1")
PORT = int(os.getenv("TERMUX_MCP_PORT", "8080"))
WORKSPACE_ROOT = Path(__file__).resolve().parents[4]

TOOLS = [
    {
        "name": "list_files",
        "description": "Lista archivos en una ruta dentro de KDF-LX-AO.",
        "inputSchema": {
            "type": "object",
            "properties": {"path": {"type": "string"}},
        },
    },
    {
        "name": "system_status",
        "description": "Devuelve información básica del servidor MCP y espacio de trabajo.",
        "inputSchema": {"type": "object", "properties": {}},
    },
]


def _safe_path(raw: str) -> Path:
    target = (WORKSPACE_ROOT / (raw or ".")).resolve()
    if WORKSPACE_ROOT not in target.parents and target != WORKSPACE_ROOT:
        raise ValueError("Ruta fuera del workspace permitido")
    return target


def _handle_tool(name: str, args: dict) -> str:
    if name == "system_status":
        return json.dumps(
            {
                "service": "kdf-mcp-python",
                "port": PORT,
                "workspace": str(WORKSPACE_ROOT),
                "status": "online",
            },
            ensure_ascii=False,
        )
    if name == "list_files":
        target = _safe_path(str(args.get("path", ".")))
        if not target.is_dir():
            return f"No es un directorio: {target}"
        entries = sorted(p.name + ("/" if p.is_dir() else "") for p in target.iterdir())[:100]
        return "\n".join(entries)
    raise KeyError(f"Herramienta desconocida: {name}")


class MCPHandler(BaseHTTPRequestHandler):
    def _send_json(self, code: int, payload: dict, extra_headers: dict | None = None):
        raw = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        if extra_headers:
            for k, v in extra_headers.items():
                self.send_header(k, v)
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        if self.path in ("/health", "/"):
            self._send_json(200, {"status": "ok", "service": "mcp", "port": PORT})
        else:
            self._send_json(404, {"error": "not found"})

    def do_POST(self):
        if self.path != "/mcp":
            self._send_json(404, {"error": "not found"})
            return
        length = int(self.headers.get("Content-Length", "0") or 0)
        try:
            req = json.loads(self.rfile.read(length).decode("utf-8") or "{}")
        except json.JSONDecodeError:
            self._send_json(400, {"jsonrpc": "2.0", "id": None, "error": {"code": -32700, "message": "Invalid JSON"}})
            return

        req_id = req.get("id")
        method = req.get("method", "")
        params = req.get("params") or {}

        if method == "initialize":
            sid = str(uuid.uuid4())
            self._send_json(
                200,
                {
                    "jsonrpc": "2.0",
                    "id": req_id,
                    "result": {
                        "protocolVersion": "2025-03-26",
                        "capabilities": {"tools": {}},
                        "serverInfo": {"name": "kdf-mcp", "version": "1.0.0"},
                    },
                },
                {"Mcp-Session-Id": sid},
            )
            return

        if method == "tools/list":
            self._send_json(200, {"jsonrpc": "2.0", "id": req_id, "result": {"tools": TOOLS}})
            return

        if method == "tools/call":
            try:
                text = _handle_tool(params.get("name", ""), params.get("arguments") or {})
                self._send_json(
                    200,
                    {"jsonrpc": "2.0", "id": req_id, "result": {"content": [{"type": "text", "text": text}]}},
                )
            except Exception as exc:
                self._send_json(
                    200,
                    {"jsonrpc": "2.0", "id": req_id, "error": {"code": -32000, "message": str(exc)}},
                )
            return

        self._send_json(200, {"jsonrpc": "2.0", "id": req_id, "error": {"code": -32601, "message": "Method not found"}})

    def log_message(self, format, *args):
        return


if __name__ == "__main__":
    print(f"Iniciando servidor MCP Python en http://{HOST}:{PORT}/mcp ...")
    HTTPServer((HOST, PORT), MCPHandler).serve_forever()
