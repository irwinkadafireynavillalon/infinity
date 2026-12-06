"""Infinity CLI: cliente del servidor y ejecución local bajo demanda."""
from __future__ import annotations

import argparse
import getpass
import json
import sys
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

from modulos.Infinity.inference.engine import ENGINE
from modulos.Infinity.inference.model_manager import MODEL_MANAGER

DEFAULT_SERVER = "http://127.0.0.1:4444"


def request(server: str, path: str, method: str = "GET", payload: dict[str, Any] | None = None) -> Any:
    data = json.dumps(payload).encode() if payload is not None else None
    req = urllib.request.Request(server.rstrip("/") + path, data=data,
                                 headers={"Content-Type": "application/json"}, method=method)
    try:
        with urllib.request.urlopen(req, timeout=600) as response:
            raw = response.read().decode("utf-8", "replace")
            return json.loads(raw) if raw else {}
    except urllib.error.HTTPError as exc:
        detail = exc.read().decode("utf-8", "replace")
        raise RuntimeError(f"HTTP {exc.code}: {detail}") from exc


def _print(data: Any) -> None:
    print(json.dumps(data, ensure_ascii=False, indent=2, default=str))


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(prog="infinity", description="Servidor y motor local de Infinity")
    parser.add_argument("--server", default=DEFAULT_SERVER, help="URL del servidor Infinity")
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("status", help="Estado del servidor, recursos y backends")
    sub.add_parser("diagnose", help="Diagnóstico local y endpoints registrados")
    models = sub.add_parser("models", aliases=["model"], help="Administrar modelos")
    model_sub = models.add_subparsers(dest="model_command", required=True)
    model_sub.add_parser("list")
    load = model_sub.add_parser("load")
    load.add_argument("name")
    download = model_sub.add_parser("download")
    download.add_argument("name")
    download.add_argument("url")
    backend = sub.add_parser("backend", help="Seleccionar o consultar motores")
    backend_sub = backend.add_subparsers(dest="backend_command", required=True)
    backend_sub.add_parser("list")
    use = backend_sub.add_parser("use")
    use.add_argument("name", choices=["auto", *ENGINE.BACKEND_ORDER])
    backend_sub.add_parser("unload", help="Liberar el backend administrado por Infinity")
    chat = sub.add_parser("chat", help="Chatear mediante Infinity Server")
    chat.add_argument("prompt", nargs="*")
    chat.add_argument("--model")
    chat.add_argument("--session")
    chat.add_argument("--direct", action="store_true", help="Ejecutar directamente en este proceso")
    run = sub.add_parser("run", help="Inferencia local directa, sin servidor HTTP")
    run.add_argument("model")
    run.add_argument("prompt", nargs="+")
    sessions = sub.add_parser("sessions", help="Administrar sesiones volátiles del servidor")
    session_sub = sessions.add_subparsers(dest="session_command", required=True)
    session_sub.add_parser("list")
    session_new = session_sub.add_parser("new")
    session_new.add_argument("--system")
    session_item = session_sub.add_parser("show")
    session_item.add_argument("id")
    session_delete = session_sub.add_parser("delete")
    session_delete.add_argument("id")
    server = sub.add_parser("server", help="Administrar el servicio registrado")
    server.add_argument("action", choices=["start", "stop", "status"], default="status", nargs="?")
    cache = sub.add_parser("cache", help="Administrar biblioteca offline por módulo")
    cache.add_argument("action", choices=["status", "sync", "search", "read"], default="status", nargs="?")
    cache.add_argument("module", nargs="?", choices=["studio", "taller", "chat", "terminal"])
    cache.add_argument("query", nargs="?")
    protect = sub.add_parser("protect", help="Proteger y verificar configuración del orquestador")
    protect.add_argument("action", choices=["status", "lock", "unlock", "restore"], default="status", nargs="?")
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    server = args.server.rstrip("/")
    try:
        if args.command == "status":
            _print(request(server, "/health"))
        elif args.command == "diagnose":
            try:
                status = request(server, "/health")
            except Exception as exc:
                status = {"server": "offline", "error": str(exc)}
            _print({"server": status, "local_resources": __import__("modulos.Infinity.inference.engine", fromlist=["resource_snapshot"]).resource_snapshot(),
                    "local_backends": ENGINE.backend_order(), "models": MODEL_MANAGER.list()})
        elif args.command in ("models", "model"):
            if args.model_command == "list":
                _print(request(server, "/admin/models"))
            elif args.model_command == "load":
                _print(request(server, "/admin/load", "POST", {"model": args.name}))
            else:
                answer = input(f"Descargar {args.name} desde {args.url}? [s/N] ").strip().lower()
                if answer not in {"s", "si", "sí", "y", "yes"}:
                    print("Descarga cancelada.")
                    return 1
                _print(MODEL_MANAGER.download(args.name, args.url, confirm=True))
        elif args.command == "backend":
            if args.backend_command == "list":
                _print(request(server, "/admin/backends"))
            elif args.backend_command == "use":
                _print(request(server, "/admin/backend", "POST", {"backend": args.name}))
            else:
                _print(request(server, "/admin/unload", "POST", {}))
        elif args.command == "chat":
            prompt = " ".join(args.prompt).strip()
            if args.direct:
                if not prompt:
                    prompt = input("∞ › ")
                result = ENGINE.complete([{"role": "user", "content": prompt}], {}, args.model)
                print(result["choices"][0]["message"]["content"])
            elif prompt:
                payload: dict[str, Any] = {"input": prompt}
                if args.model:
                    payload["model"] = args.model
                if args.session:
                    payload["session_id"] = args.session
                result = request(server, "/v1/chat/completions", "POST", payload)
                print(result["choices"][0]["message"]["content"])
            else:
                session_id = args.session
                if not session_id:
                    session_id = request(server, "/v1/sessions", "POST", {})["id"]
                print(f"Sesión {session_id}; escribe /salir para terminar.")
                while True:
                    try:
                        line = input("∞ › ").strip()
                    except (EOFError, KeyboardInterrupt):
                        break
                    if line in {"/salir", "/exit", "/quit"}:
                        break
                    if not line:
                        continue
                    payload = {"session_id": session_id, "input": line}
                    if args.model:
                        payload["model"] = args.model
                    result = request(server, "/v1/chat/completions", "POST", payload)
                    print(result["choices"][0]["message"]["content"])
        elif args.command == "run":
            prompt = " ".join(args.prompt)
            result = ENGINE.complete([{"role": "user", "content": prompt}], {}, args.model)
            print(result["choices"][0]["message"]["content"])
        elif args.command == "sessions":
            if args.session_command == "list":
                _print(request(server, "/v1/sessions"))
            elif args.session_command == "new":
                _print(request(server, "/v1/sessions", "POST", {"system": args.system}))
            elif args.session_command == "show":
                _print(request(server, f"/v1/sessions/{args.id}"))
            else:
                _print(request(server, f"/v1/sessions/{args.id}", "DELETE"))
        elif args.command == "server":
            from modulos.Infinity.service_manager import start, stop, status
            _print(start("inference") if args.action == "start" else stop("inference") if args.action == "stop" else status("inference"))
        elif args.command == "cache":
            if args.action == "sync":
                from modulos.Infinity.offline_sources import sync_all, sync_module
                _print(sync_module(args.module) if args.module else sync_all())
            elif args.action == "search":
                from modulos.Infinity.offline_cache import search_cache
                module = args.module or "chat"
                query = (args.query or "").strip()
                _print(search_cache(module, query, limit=100))
            elif args.action == "read":
                from modulos.Infinity.offline_cache import get_bytes
                if not args.module or not args.query:
                    raise ValueError("Uso: infinity cache read studio nombre-del-archivo.txt")
                print(get_bytes(args.module, "knowledge", args.query).decode("utf-8", "replace"))
            else:
                from modulos.Infinity.offline_cache import cache_status
                _print(cache_status())
        elif args.command == "protect":
            from modulos.Infinity.config_guard import lock, restore, unlock, verify
            _print(lock() if args.action == "lock" else unlock() if args.action == "unlock" else restore() if args.action == "restore" else verify())
        return 0
    except (RuntimeError, OSError, ValueError, PermissionError, FileNotFoundError) as exc:
        print(f"infinity: {exc}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
