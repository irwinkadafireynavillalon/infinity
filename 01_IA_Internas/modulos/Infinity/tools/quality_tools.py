"""Inventario y ejecución acotada de verificadores de calidad del workspace.

Los adaptadores no escriben en el repositorio. Cada resultado se guarda en la
base de auditoría de Infinity y se compara con el último resultado equivalente.
"""
from __future__ import annotations

import hashlib
import json
import os
import shlex
import shutil
import sqlite3
import subprocess
import time
from pathlib import Path
from typing import Any

from ..registry import MODULES_ROOT

STATE_DB = Path(os.getenv(
    "INFINITY_QUALITY_DB",
    Path.home() / ".local" / "share" / "infinity" / "quality-tools.sqlite3",
)).expanduser()

TOOLS: dict[str, dict[str, Any]] = {
    "ruff": {"command": "ruff", "purpose": "Análisis estático Python", "mode": "check"},
    "shellcheck": {"command": "shellcheck", "purpose": "Análisis estático Bash", "mode": "check"},
    "semgrep": {"command": "semgrep", "purpose": "Análisis de seguridad", "mode": "check"},
    "trivy": {"command": "trivy", "purpose": "Vulnerabilidades, configuración y secretos", "mode": "check"},
    "pytest": {"command": "pytest", "purpose": "Pruebas automatizadas", "mode": "execute"},
    "pre-commit": {"command": "pre-commit", "purpose": "Validación local de hooks", "mode": "validate_config"},
    "ansible": {"command": "ansible-playbook", "purpose": "Validación de sintaxis de playbooks", "mode": "syntax"},
    "prometheus": {"command": "promtool", "purpose": "Validación de configuración Prometheus", "mode": "promtool"},
}
SKIP_DIRS = {".git", ".hg", ".svn", "__pycache__", ".pytest_cache", "node_modules", ".venv", "venv", "build", "dist"}


def _connect() -> sqlite3.Connection:
    STATE_DB.parent.mkdir(parents=True, exist_ok=True)
    try:
        STATE_DB.parent.chmod(0o700)
    except OSError:
        pass
    db = sqlite3.connect(str(STATE_DB), timeout=10)
    db.execute("PRAGMA busy_timeout=5000")
    db.execute("""CREATE TABLE IF NOT EXISTS runs (
        tool TEXT NOT NULL, target TEXT NOT NULL, fingerprint TEXT NOT NULL,
        result_json TEXT NOT NULL, output_sha256 TEXT NOT NULL, status TEXT NOT NULL,
        created_at REAL NOT NULL, PRIMARY KEY(tool, target, fingerprint))""")
    return db


def _version(executable: str) -> str | None:
    try:
        result = subprocess.run([executable, "--version"], capture_output=True, text=True,
                                timeout=5, check=False, env={**os.environ, "NO_COLOR": "1"})
        return (result.stdout or result.stderr).strip().splitlines()[0][:180]
    except (OSError, subprocess.TimeoutExpired, IndexError):
        return None


def inventory() -> dict[str, Any]:
    """Consulta instalación y versión; no instala ni ejecuta los analizadores."""
    records = []
    for name, spec in TOOLS.items():
        executable = shutil.which(spec["command"])
        records.append({"id": name, "purpose": spec["purpose"], "mode": spec["mode"],
                        "installed": bool(executable), "executable": executable,
                        "version": _version(executable) if executable else None,
                        "write_policy": "read_only"})
    return {"source": "Infinity.registry + local PATH", "tools": records,
            "installed_count": sum(item["installed"] for item in records),
            "policy": "No instala herramientas; no modifica archivos del workspace."}


def _target(raw: str) -> Path:
    value = str(raw or "").strip()
    if not value or "\x00" in value:
        raise ValueError("Indica una ruta relativa del workspace.")
    relative = Path(value)
    if relative.is_absolute() or any(part in {"", ".", ".."} for part in relative.parts):
        raise ValueError("La ruta debe permanecer dentro del workspace.")
    cursor = MODULES_ROOT
    for part in relative.parts:
        cursor = cursor / part
        if cursor.is_symlink():
            raise ValueError("No se permiten enlaces simbólicos en el objetivo.")
    resolved = cursor.resolve(strict=True)
    if resolved != MODULES_ROOT.resolve() and MODULES_ROOT.resolve() not in resolved.parents:
        raise ValueError("El objetivo está fuera del workspace.")
    return resolved


def _input_digest(target: Path) -> str:
    digest = hashlib.sha256()
    paths = [target] if target.is_file() else sorted(p for p in target.rglob("*") if p.is_file())
    for path in paths:
        if any(part in SKIP_DIRS for part in path.parts) or path.is_symlink():
            continue
        try:
            digest.update(path.relative_to(MODULES_ROOT).as_posix().encode("utf-8"))
            with path.open("rb") as stream:
                for chunk in iter(lambda: stream.read(1024 * 1024), b""):
                    digest.update(chunk)
        except (OSError, ValueError):
            continue
    return digest.hexdigest()


def _commands(name: str, target: Path) -> list[list[str]]:
    path = str(target)
    if name == "ruff":
        return [["ruff", "check", "--output-format", "json", path]]
    if name == "shellcheck":
        files = [str(p) for p in ([target] if target.is_file() else target.rglob("*.sh"))
                 if p.is_file() and not p.is_symlink() and not any(d in SKIP_DIRS for d in p.parts)]
        return [["shellcheck", "--format=json1", *files]] if files else []
    if name == "semgrep":
        return [["semgrep", "scan", "--json", "--metrics=off", "--config", "p/security-audit", path]]
    if name == "trivy":
        return [["trivy", "fs", "--format", "json", "--scanners", "vuln,misconfig,secret", "--skip-db-update", path]]
    if name == "pytest":
        return [["pytest", "-q", path]]
    if name == "pre-commit":
        return [["pre-commit", "validate-config", path]]
    if name == "ansible":
        if target.suffix not in {".yml", ".yaml"}:
            raise ValueError("Ansible requiere la ruta a un playbook YAML específico.")
        return [["ansible-playbook", "--syntax-check", path]]
    if name == "prometheus":
        return [["promtool", "check", "config", path]]
    raise KeyError(f"Herramienta de calidad desconocida: {name}")


def run(name: str, raw_target: str, *, approved: bool = False, force: bool = False) -> dict[str, Any]:
    """Ejecuta un chequeo allowlisted y deduplica por huella de objetivo."""
    if name not in TOOLS:
        raise KeyError(f"Herramienta de calidad desconocida: {name}")
    spec = TOOLS[name]
    if spec["mode"] == "execute" and not approved:
        return {"tool": name, "status": "awaiting_approval",
                "detail": "pytest ejecuta código de pruebas; requiere aprobación explícita.", "target": raw_target}
    target = _target(raw_target)
    executable = shutil.which(spec["command"])
    if not executable:
        return {"tool": name, "status": "unavailable", "target": raw_target,
                "detail": f"No se encontró {spec['command']} en PATH."}
    input_hash = _input_digest(target)
    version = _version(executable) or "unknown"
    fingerprint = hashlib.sha256(f"{name}\0{version}\0{input_hash}".encode()).hexdigest()
    db = _connect()
    try:
        target_id = target.relative_to(MODULES_ROOT).as_posix()
        previous = db.execute("SELECT output_sha256 FROM runs WHERE tool=? AND target=? ORDER BY created_at DESC LIMIT 1",
                              (name, target_id)).fetchone()
        if not force:
            cached = db.execute("SELECT result_json FROM runs WHERE tool=? AND target=? AND fingerprint=?",
                                (name, target_id, fingerprint)).fetchone()
            if cached:
                result = json.loads(cached[0])
                result["status"] = "skipped_unchanged"
                result["detail"] = "Se reutilizó el diagnóstico previo: huella, herramienta y versión sin cambios."
                return result
        commands = _commands(name, target)
        if not commands:
            return {"tool": name, "status": "skipped", "target": raw_target, "detail": "No hay archivos compatibles."}
        started = time.monotonic()
        outputs = []
        status = "completed"
        for argv in commands:
            try:
                result = subprocess.run(argv, cwd=MODULES_ROOT, capture_output=True, text=True,
                                        timeout=600, check=False,
                                        env={**os.environ, "NO_COLOR": "1", "PYTHONDONTWRITEBYTECODE": "1"})
                outputs.append({"command": shlex.join(argv), "exit_code": result.returncode,
                                "stdout": result.stdout[-30000:], "stderr": result.stderr[-10000:]})
                if result.returncode:
                    status = "findings" if result.returncode == 1 else "error"
            except subprocess.TimeoutExpired as exc:
                outputs.append({"command": shlex.join(argv), "exit_code": None,
                                "stdout": str(exc.stdout or "")[-10000:], "stderr": "timeout"})
                status = "timeout"
                break
            except OSError as exc:
                outputs.append({"command": shlex.join(argv), "exit_code": None, "stderr": str(exc)[:1000]})
                status = "error"
                break
        elapsed_ms = round((time.monotonic() - started) * 1000, 2)
        output_json = json.dumps(outputs, ensure_ascii=False, sort_keys=True)
        output_hash = hashlib.sha256(output_json.encode("utf-8")).hexdigest()
        previous_hash = previous[0] if previous else None
        result_data = {"tool": name, "status": status, "target": target_id, "version": version,
                       "input_sha256": input_hash, "output_sha256": output_hash,
                       "previous_output_sha256": previous_hash,
                       "changed_since_previous": previous_hash is not None and previous_hash != output_hash,
                       "elapsed_ms": elapsed_ms, "outputs": outputs, "write_policy": "read_only"}
        db.execute("INSERT OR REPLACE INTO runs VALUES(?,?,?,?,?,?,?)",
                   (name, target_id, fingerprint, json.dumps(result_data, ensure_ascii=False),
                    output_hash, status, time.time()))
        db.commit()
        try:
            os.chmod(STATE_DB, 0o600)
        except OSError:
            pass
        return result_data
    finally:
        db.close()
