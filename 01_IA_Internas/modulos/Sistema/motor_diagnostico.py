"""Motor de diagnóstico de lógica, puertos, conexiones y librerías para Infinity."""
import importlib
import json
import py_compile
import socket
import urllib.error
import urllib.request
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent.parent

PORTS = {
    4442: "taller",
    4443: "studio",
    4444: "llama",
    4445: "ui",
    4446: "api",
    4447: "media",
    4448: "memory",
    4451: "mcp_catalog",
    8080: "termux-mcp",
}

REQUIRED_LIBS = ["fastapi", "uvicorn", "httpx", "PIL", "pydantic"]

CORE_SCRIPTS = [
    BASE_DIR / "modulos/Terminal/terminal.py",
    BASE_DIR / "modulos/Servidor/ui/app.py",
    BASE_DIR / "modulos/Media/server.py",
    BASE_DIR / "modulos/Memoria/api.py",
    BASE_DIR / "modulos/MCP/server.py",
]


def check_port(port: int) -> tuple[bool, str]:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.settimeout(1.0)
        if s.connect_ex(("127.0.0.1", port)) != 0:
            return False, "OFFLINE"
    url = f"http://127.0.0.1:{port}/health"
    try:
        with urllib.request.urlopen(url, timeout=2) as r:
            return True, f"ONLINE (HTTP {r.status})"
    except urllib.error.HTTPError as e:
        if port == 8080 and e.code == 401:
            return True, "ONLINE (HTTP 401 Auth)"
        return True, f"ONLINE (HTTP {e.code})"
    except Exception as e:
        return True, f"ONLINE (sin /health: {e})"


def run_diagnostics() -> dict:
    report = {"libs": {}, "scripts": {}, "ports": {}, "ok": True}

    for lib in REQUIRED_LIBS:
        try:
            importlib.import_module(lib)
            report["libs"][lib] = "OK"
        except Exception as e:
            report["libs"][lib] = f"ERROR: {e}"
            report["ok"] = False

    for script in CORE_SCRIPTS:
        rel = str(script.relative_to(BASE_DIR))
        if not script.exists():
            report["scripts"][rel] = "MISSING"
            report["ok"] = False
            continue
        try:
            py_compile.compile(str(script), doraise=True)
            report["scripts"][rel] = "OK"
        except Exception as e:
            report["scripts"][rel] = f"SYNTAX ERROR: {e}"
            report["ok"] = False

    for port, name in PORTS.items():
        up, detail = check_port(port)
        report["ports"][f"{port} ({name})"] = detail

    return report


if __name__ == "__main__":
    res = run_diagnostics()
    print("=== MOTOR DE DIAGNÓSTICO INFINITY ===")
    print("\n[Librerías]")
    for k, v in res["libs"].items():
        print(f"  {'✅' if v == 'OK' else '❌'} {k}: {v}")
    print("\n[Scripts]")
    for k, v in res["scripts"].items():
        print(f"  {'✅' if v == 'OK' else '❌'} {k}: {v}")
    print("\n[Puertos 127.0.0.1]")
    for k, v in res["ports"].items():
        print(f"  {'✅' if v.startswith('ONLINE') else '❌'} {k}: {v}")
