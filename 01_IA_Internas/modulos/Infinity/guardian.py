#!/usr/bin/env python3
"""Infinity Guardian: diagnóstico local y recuperación conservadora.

Uso:
  python -m modulos.Infinity.guardian
  python -m modulos.Infinity.guardian --repair

No modifica código del usuario, no borra datos y nunca termina procesos
que ocupen puertos sin pertenecer a Infinity.
"""
from __future__ import annotations

import argparse
import importlib.util
import json
import os
import shutil
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path

from modulos.Infinity.registry import INFINITY_DIR, MODULES_ROOT, REGISTRY, SERVICES

ROOT = MODULES_ROOT.parent
PYTHON_PATH = str(ROOT) + (os.pathsep + os.environ["PYTHONPATH"] if os.environ.get("PYTHONPATH") else "")
ENV = {**os.environ, "PYTHONPATH": PYTHON_PATH}


def check_http(name: str, port: int, route: str = "/health") -> dict:
    url = f"http://127.0.0.1:{port}{route}"
    try:
        request = urllib.request.Request(url, headers={"User-Agent": "Infinity-Guardian/1.0"})
        with urllib.request.urlopen(request, timeout=2.5) as response:
            body = response.read(4096).decode("utf-8", "replace")
            return {"name": name, "ok": response.status == 200,
                    "status_code": response.status, "url": url, "response": body[:1000]}
    except (urllib.error.URLError, TimeoutError, OSError) as exc:
        return {"name": name, "ok": False, "url": url, "error": str(exc)}


def check_python_syntax() -> dict:
    checked, errors = 0, []
    excluded = {".git", "__pycache__", "node_modules", ".venv", "venv"}
    for path in INFINITY_DIR.rglob("*.py"):
        if any(part in excluded for part in path.parts):
            continue
        checked += 1
        try:
            source = path.read_text(encoding="utf-8")
            compile(source, str(path), "exec")
        except (OSError, UnicodeError, SyntaxError) as exc:
            errors.append({"file": str(path.relative_to(INFINITY_DIR)), "error": str(exc)})
    return {"ok": not errors, "checked": checked, "errors": errors[:100]}


def check_shell_syntax() -> dict:
    bash = shutil.which("bash")
    if not bash:
        return {"ok": False, "checked": 0, "error": "bash no está instalado"}
    checked, errors = 0, []
    excluded = {".git", "node_modules", ".venv", "venv"}
    for path in INFINITY_DIR.rglob("*.sh"):
        if any(part in excluded for part in path.parts):
            continue
        checked += 1
        result = subprocess.run([bash, "-n", str(path)], text=True,
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                check=False, timeout=10)
        if result.returncode:
            errors.append({"file": str(path.relative_to(INFINITY_DIR)), "error": result.stdout[-1500:]})
    return {"ok": not errors, "checked": checked, "errors": errors[:100]}


def check_dependencies() -> dict:
    modules = ("fastapi", "uvicorn", "httpx", "pydantic", "pypdf", "websockets", "wsproto", "multipart")
    missing = [name for name in modules if importlib.util.find_spec(name) is None]
    return {"ok": not missing, "required": list(modules), "missing": missing}


def check_services() -> list[dict]:
    checks = [
        check_http("chatbot", 4445, "/"),
        check_http("mcp", 8080, "/health"),
    ]
    for service_id, spec in SERVICES.items():
        checks.append(check_http(service_id, int(spec["port"]), spec.get("health", "/health")))
    return checks


def run_repair() -> dict:
    actions = []
    bootstrap = subprocess.run(
        [sys.executable, "-m", "modulos.Infinity.installer.bootstrap",
         "--repair", "--skip-system-packages", "--no-model-download"],
        cwd=ROOT, env=ENV, text=True, stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT, check=False, timeout=900,
    )
    actions.append({"action": "repair-python-dependencies", "ok": bootstrap.returncode == 0,
                    "exit_code": bootstrap.returncode, "output": bootstrap.stdout[-5000:]})
    if bootstrap.returncode == 0:
        services = subprocess.run(
            [sys.executable, "-m", "modulos.Infinity.service_manager", "start-core"],
            cwd=ROOT, env=ENV, text=True, stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT, check=False, timeout=90,
        )
        actions.append({"action": "recover-core-services", "ok": services.returncode == 0,
                        "exit_code": services.returncode, "output": services.stdout[-5000:]})
    return {"ok": all(item["ok"] for item in actions), "actions": actions}


def main() -> int:
    parser = argparse.ArgumentParser(description="Diagnóstico y recuperación segura de Infinity")
    parser.add_argument("--repair", action="store_true",
                        help="repara dependencias Python y solicita iniciar servicios principales")
    args = parser.parse_args()

    report = {
        "product": "Infinity Guardian",
        "mode": "repair" if args.repair else "diagnostic",
        "python": sys.version.split()[0],
        "platform": sys.platform,
        "python_syntax": check_python_syntax(),
        "shell_syntax": check_shell_syntax(),
        "dependencies": check_dependencies(),
        "services_before": check_services(),
    }
    if args.repair:
        report["repair"] = run_repair()
        report["services_after"] = check_services()

    checks = [report["python_syntax"], report["shell_syntax"], report["dependencies"]]
    # Los servicios opcionales o aún no implementados se reportan, pero no
    # invalidan la salud del núcleo. Solo estos endpoints son obligatorios.
    service_checks = report.get("services_after", report["services_before"])
    required_services = {"chatbot", "mcp", "inference", "infinity", "mcp_catalog"}
    checks.extend(item for item in service_checks if item.get("name") in required_services)
    if args.repair:
        checks.append(report["repair"])
    report["ok"] = all(item.get("ok", False) for item in checks)
    print(json.dumps(report, ensure_ascii=False, indent=2))
    return 0 if report["ok"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
