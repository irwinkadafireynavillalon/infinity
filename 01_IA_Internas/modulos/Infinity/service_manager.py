"""Administrador de servicios: la fuente de verdad es registry.json."""
from __future__ import annotations

import os
import signal
import socket
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

from modulos.Infinity.registry import MODULES_ROOT, REGISTRY, SERVICES

STATE_ROOT = Path(os.getenv("INFINITY_STATE_DIR", Path.home() / ".cache" / "infinity"))
PID_DIR = STATE_ROOT / "pids"
LOG_DIR = STATE_ROOT / "logs"
HOST = REGISTRY["runtime"].get("host", "127.0.0.1")
PYTHON_ROOT = MODULES_ROOT.parent


def _pid_path(service_id: str) -> Path:
    return PID_DIR / f"{service_id}.pid"


def _read_pid(service_id: str) -> int | None:
    try:
        return int(_pid_path(service_id).read_text().strip())
    except (OSError, ValueError):
        return None


def _alive(pid: int | None) -> bool:
    if not pid:
        return False
    try:
        os.kill(pid, 0)
        return True
    except OSError:
        return False


def status(service_id: str) -> dict:
    spec = SERVICES[service_id]
    port = int(spec["port"])
    try:
        with socket.create_connection((HOST, port), timeout=0.35):
            listening = True
    except OSError:
        listening = False
    pid = _read_pid(service_id)
    return {
        "id": service_id,
        "label": spec["label"],
        "port": port,
        "listening": listening,
        "managed_by_infinity": _alive(pid),
        "pid": pid if _alive(pid) else None,
        "configured": bool(spec.get("app")),
        "status": "available" if listening else ("not_implemented" if not spec.get("app") else "offline"),
    }


def start(service_id: str) -> dict:
    if service_id not in SERVICES:
        raise KeyError(f"Servicio desconocido: {service_id}")
    spec = SERVICES[service_id]
    if not spec.get("app"):
        return {"status": "not_implemented", "service": service_id, "detail": "El servicio está registrado pero todavía no tiene interfaz implementada."}
    current = status(service_id)
    if current["listening"]:
        return {"status": "already_running", **current}
    PID_DIR.mkdir(parents=True, exist_ok=True)
    LOG_DIR.mkdir(parents=True, exist_ok=True)
    env = os.environ.copy()
    env["INFINITY_MODULES_ROOT"] = str(MODULES_ROOT)
    env["PYTHONPATH"] = str(PYTHON_ROOT) + (os.pathsep + env["PYTHONPATH"] if env.get("PYTHONPATH") else "")
    log = open(LOG_DIR / f"{service_id}.log", "ab", buffering=0)
    command = [
        sys.executable, "-m", "uvicorn", spec["app"],
        "--host", HOST, "--port", str(int(spec["port"])),
    ]
    process = subprocess.Popen(
        command,
        cwd=str(PYTHON_ROOT),
        env=env,
        stdin=subprocess.DEVNULL,
        stdout=log,
        stderr=subprocess.STDOUT,
        start_new_session=True,
        close_fds=True,
    )
    _pid_path(service_id).write_text(str(process.pid), encoding="ascii")
    deadline = time.monotonic() + float(os.getenv("INFINITY_SERVICE_START_TIMEOUT", "12"))
    while time.monotonic() < deadline:
        if process.poll() is not None:
            _pid_path(service_id).unlink(missing_ok=True)
            return {"status": "failed", "service": service_id, "pid": process.pid, "log": str(LOG_DIR / f"{service_id}.log")}
        if status(service_id)["listening"]:
            return {"status": "started", "service": service_id, "pid": process.pid, "port": spec["port"]}
        time.sleep(0.25)
    return {"status": "starting", "service": service_id, "pid": process.pid, "port": spec["port"], "log": str(LOG_DIR / f"{service_id}.log")}


def stop(service_id: str) -> dict:
    if service_id not in SERVICES:
        raise KeyError(f"Servicio desconocido: {service_id}")
    pid = _read_pid(service_id)
    if not _alive(pid):
        _pid_path(service_id).unlink(missing_ok=True)
        return {"status": "not_managed_or_stopped", "service": service_id}
    try:
        os.killpg(pid, signal.SIGTERM)
    except ProcessLookupError:
        pass
    _pid_path(service_id).unlink(missing_ok=True)
    return {"status": "stopped", "service": service_id, "pid": pid}


def start_core() -> list[dict]:
    # 8080 nunca aparece en registry.services y no se gestiona aquí.
    return [start(service_id) for service_id in ("inference", "infinity", "mcp_catalog")]


def stop_managed() -> list[dict]:
    return [stop(service_id) for service_id in SERVICES if _read_pid(service_id)]


def all_status() -> list[dict]:
    return [status(service_id) for service_id in SERVICES]


def main(argv: list[str] | None = None) -> int:
    args = list(argv or sys.argv[1:])
    action = args[0] if args else "status"
    if action == "start-core":
        result = start_core()
    elif action == "start" and len(args) > 1:
        result = start(args[1])
    elif action == "stop" and len(args) > 1:
        result = stop(args[1])
    elif action == "stop-managed":
        result = stop_managed()
    elif action == "status":
        result = all_status()
    else:
        print("Uso: service_manager.py start-core|start ID|stop ID|stop-managed|status")
        return 2
    import json
    print(json.dumps(result, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
