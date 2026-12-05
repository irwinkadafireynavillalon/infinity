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
from modulos.Infinity.extension_manager import service_definitions

STATE_ROOT = Path(os.getenv("INFINITY_STATE_DIR", Path.home() / ".cache" / "infinity"))
PID_DIR = STATE_ROOT / "pids"
LOG_DIR = STATE_ROOT / "logs"
HOST = REGISTRY["runtime"].get("host", "127.0.0.1")
PYTHON_ROOT = MODULES_ROOT.parent


def _services() -> dict:
    current = dict(SERVICES)
    current.update(service_definitions())
    return current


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


def _managed_pid(service_id: str) -> int | None:
    pid = _read_pid(service_id)
    if not _alive(pid):
        return None
    expected = str(_services()[service_id].get("app") or "")
    if not expected:
        return None
    try:
        proc_cmd = Path(f"/proc/{pid}/cmdline")
        if proc_cmd.is_file():
            command = proc_cmd.read_bytes().replace(bytes([0]), b" ").decode("utf-8", "ignore")
        else:
            import psutil
            command = " ".join(psutil.Process(pid).cmdline())
        if "uvicorn" not in command or expected not in command:
            return None
    except Exception:
        return None
    return pid

def status(service_id: str) -> dict:
    spec = _services()[service_id]
    port = int(spec["port"])
    listening = False
    health_ok = False
    health_data: dict = {}
    try:
        with socket.create_connection((HOST, port), timeout=0.35):
            listening = True
    except OSError:
        pass
    if listening:
        try:
            request = urllib.request.Request(f"http://{HOST}:{port}{spec.get('health', '/health')}")
            with urllib.request.urlopen(request, timeout=1.0) as response:
                health_ok = response.status == 200
                if "json" in response.headers.get("Content-Type", ""):
                    import json
                    health_data = json.loads(response.read().decode("utf-8"))
        except Exception:
            pass
    managed_pid = _managed_pid(service_id)
    if not spec.get("app"):
        current_status = "port_conflict" if listening else "not_implemented"
    elif health_ok:
        if service_id == "inference" and health_data.get("service") != "infinity_inference":
            current_status = "port_conflict"
        elif service_id == "inference" and not health_data.get("backend_available"):
            current_status = "degraded"
        else:
            current_status = "available"
    elif listening:
        current_status = "port_conflict"
    else:
        current_status = "offline"
    return {
        "id": service_id,
        "label": spec["label"],
        "port": port,
        "listening": listening,
        "managed_by_infinity": managed_pid is not None,
        "pid": managed_pid,
        "configured": bool(spec.get("app")),
        "status": current_status,
        "backend_available": health_data.get("backend_available") if service_id == "inference" else None,
        "model_loaded": health_data.get("model_loaded") if service_id == "inference" else None,
    }


def start(service_id: str) -> dict:
    if service_id not in _services():
        raise KeyError(f"Servicio desconocido: {service_id}")
    spec = _services()[service_id]
    if not spec.get("app"):
        return {"status": "not_implemented", "service": service_id, "detail": "El servicio está registrado pero todavía no tiene interfaz implementada."}
    current = status(service_id)
    if current["status"] in ("available", "degraded"):
        return {"status": "already_running", **current}
    if current["status"] == "port_conflict":
        return {"status": "port_conflict", "service": service_id, "port": spec["port"], "detail": "El puerto está ocupado por un proceso que no corresponde al servicio registrado; Infinity no lo terminará."}
    PID_DIR.mkdir(parents=True, exist_ok=True)
    LOG_DIR.mkdir(parents=True, exist_ok=True)
    env = os.environ.copy()
    if os.getenv("TERMUX_VERSION") or os.getenv("ANDROID_ROOT"):
        termux_lib = str(Path(sys.prefix) / "lib")
        inherited_lib = env.get("LD_LIBRARY_PATH", "")
        env["LD_LIBRARY_PATH"] = termux_lib + (os.pathsep + inherited_lib if inherited_lib else "")
    env["INFINITY_MODULES_ROOT"] = str(MODULES_ROOT)
    env["PYTHONPATH"] = str(PYTHON_ROOT) + (os.pathsep + env["PYTHONPATH"] if env.get("PYTHONPATH") else "")
    log = open(LOG_DIR / f"{service_id}.log", "ab", buffering=0)
    command = [
        sys.executable, "-m", "uvicorn", spec["app"],
        "--host", HOST, "--port", str(int(spec["port"])),
    ]
    process_options = {
        "cwd": str(PYTHON_ROOT),
        "env": env,
        "stdin": subprocess.DEVNULL,
        "stdout": log,
        "stderr": subprocess.STDOUT,
        "close_fds": True,
    }
    if os.name == "nt":
        process_options["creationflags"] = getattr(subprocess, "CREATE_NEW_PROCESS_GROUP", 0)
    else:
        process_options["start_new_session"] = True
    process = subprocess.Popen(command, **process_options)
    log.close()
    _pid_path(service_id).write_text(str(process.pid), encoding="ascii")
    deadline = time.monotonic() + float(os.getenv("INFINITY_SERVICE_START_TIMEOUT", "12"))
    while time.monotonic() < deadline:
        if process.poll() is not None:
            _pid_path(service_id).unlink(missing_ok=True)
            return {"status": "failed", "service": service_id, "pid": process.pid, "log": str(LOG_DIR / f"{service_id}.log")}
        current_status = status(service_id)
        if current_status["status"] in ("available", "degraded"):
            return {"status": "started", "service": service_id, "pid": process.pid, "port": spec["port"], "health": current_status["status"]}
        time.sleep(0.25)
    return {"status": "starting", "service": service_id, "pid": process.pid, "port": spec["port"], "log": str(LOG_DIR / f"{service_id}.log")}


def stop(service_id: str) -> dict:
    if service_id not in _services():
        raise KeyError(f"Servicio desconocido: {service_id}")
    pid = _managed_pid(service_id)
    if not pid:
        _pid_path(service_id).unlink(missing_ok=True)
        return {"status": "not_managed_or_stopped", "service": service_id}
    try:
        if os.name == "nt":
            try:
                import psutil
                process = psutil.Process(pid)
                for child in process.children(recursive=True):
                    child.terminate()
                process.terminate()
            except ImportError:
                os.kill(pid, signal.SIGTERM)
        else:
            os.killpg(pid, signal.SIGTERM)
    except (ProcessLookupError, PermissionError):
        pass
    _pid_path(service_id).unlink(missing_ok=True)
    return {"status": "stopped", "service": service_id, "pid": pid}


def start_core() -> list[dict]:
    # 8080 nunca aparece en registry.services y no se gestiona aquí.
    return [start(service_id) for service_id in ("inference", "infinity", "mcp_catalog")]


def start_modules() -> list[dict]:
    """Inicia los módulos de usuario sin duplicar los servicios núcleo."""
    module_ids = ("taller", "studio", "estudios", "media", "security", "system", "files", "alpha", "memory", "portal")
    return [start(service_id) for service_id in module_ids if service_id in _services()]


def stop_modules() -> list[dict]:
    module_ids = ("taller", "studio", "estudios", "media", "security", "system", "files", "alpha", "memory", "portal")
    return [stop(service_id) for service_id in module_ids if service_id in _services()]


def stop_managed() -> list[dict]:
    return [stop(service_id) for service_id in _services() if _read_pid(service_id)]


def all_status() -> list[dict]:
    return [status(service_id) for service_id in _services()]


def main(argv: list[str] | None = None) -> int:
    args = list(argv or sys.argv[1:])
    action = args[0] if args else "status"
    if action == "start-core":
        result = start_core()
    elif action == "start-modules":
        result = start_modules()
    elif action == "stop-modules":
        result = stop_modules()
    elif action == "start" and len(args) > 1:
        result = start(args[1])
    elif action == "stop" and len(args) > 1:
        result = stop(args[1])
    elif action == "stop-managed":
        result = stop_managed()
    elif action == "status":
        result = all_status()
    else:
        print("Uso: service_manager.py start-core|start-modules|stop-modules|start ID|stop ID|stop-managed|status")
        return 2
    import json
    print(json.dumps(result, ensure_ascii=False, indent=2))
    if isinstance(result, list) and any(item.get("status") in ("failed", "port_conflict") for item in result):
        return 1
    if isinstance(result, dict) and result.get("status") in ("failed", "port_conflict"):
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
