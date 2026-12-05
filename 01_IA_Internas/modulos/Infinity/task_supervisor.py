"""Supervisor autónomo de tareas y refutador de Infinity.

Orquesta ciclos acotados ejecutar -> verificar/refutar -> corregir -> verificar.
No ejecuta shell ni herramientas por sí mismo: recibe un ejecutor autorizado y un
verificador independiente. Las tareas ordinarias continúan sin pedir confirmación;
las acciones irreversibles o externas quedan en espera de aprobación explícita.
"""
from __future__ import annotations

import json
import os
import re
import tempfile
import time
import uuid
from dataclasses import asdict, dataclass, field
from pathlib import Path
from typing import Any, Callable

from .evidence_store import EvidenceStore


RISK_PATTERNS = {
    "destructive": re.compile(r"\b(borrar|eliminar|formatear|wipe|destroy|drop database|rm -rf)\b", re.I),
    "external": re.compile(r"\b(publicar|enviar correo|send email|comprar|pagar|transferir|deploy|desplegar a producción|publicar en producción)\b", re.I),
    "credentials": re.compile(r"\b(cambiar contraseña|rotar claves|revocar token|secretos|credenciales)\b", re.I),
}


@dataclass
class Verification:
    passed: bool
    findings: list[str] = field(default_factory=list)
    repair_instructions: list[str] = field(default_factory=list)
    evidence: list[str] = field(default_factory=list)


@dataclass
class TaskResult:
    task_id: str
    status: str
    attempts: int
    output: Any = None
    findings: list[str] = field(default_factory=list)
    evidence: list[str] = field(default_factory=list)
    requires_approval: bool = False
    approval_reason: str | None = None
    history: list[dict[str, Any]] = field(default_factory=list)


def classify_risk(description: str) -> tuple[str, str | None]:
    """Clasificación conservadora previa a ejecutar acciones con efectos externos."""
    for category, pattern in RISK_PATTERNS.items():
        if pattern.search(description or ""):
            return category, f"La petición puede implicar una acción {category}."
    return "routine", None


def _persist(path: Path | None, result: TaskResult) -> None:
    if path is None:
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, temporary = tempfile.mkstemp(prefix=path.name + ".", suffix=".tmp", dir=str(path.parent))
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as stream:
            json.dump(asdict(result), stream, ensure_ascii=False, indent=2, default=str)
            stream.write("\n")
            stream.flush()
            os.fsync(stream.fileno())
        try:
            os.chmod(temporary, 0o600)
        except OSError:
            pass
        os.replace(temporary, path)
    finally:
        try:
            os.unlink(temporary)
        except FileNotFoundError:
            pass


def run_supervised(
    description: str,
    execute: Callable[[str, list[str]], Any],
    verify: Callable[[str, Any, int], Verification | dict[str, Any]],
    *,
    max_attempts: int = 3,
    approval_granted: bool = False,
    state_path: Path | None = None,
    task_id: str | None = None,
    evidence_store: EvidenceStore | None = None,
) -> TaskResult:
    """Ejecuta una tarea y no la declara terminada hasta que el refutador la aprueba.

    execute recibe la petición y las instrucciones de corrección de la iteración
    anterior. verify debe ser independiente del ejecutor y aportar evidencias.
    """
    risk, reason = classify_risk(description)
    ledger = evidence_store or EvidenceStore()
    result = TaskResult(
        task_id=task_id or uuid.uuid4().hex,
        status="pending",
        attempts=0,
        requires_approval=risk != "routine" and not approval_granted,
        approval_reason=reason if risk != "routine" else None,
    )
    ledger.append(result.task_id, "task_received", {"description": description, "risk": risk})
    if result.requires_approval:
        result.status = "awaiting_approval"
        result.history.append({"event": "approval_required", "risk": risk, "at": time.time()})
        ledger.append(result.task_id, "approval_required", {"reason": reason, "risk": risk})
        _persist(state_path, result)
        return result

    repair_instructions: list[str] = []
    output: Any = None
    for attempt in range(1, max(1, min(int(max_attempts), 5)) + 1):
        result.attempts = attempt
        try:
            ledger.append(result.task_id, "execution_started", {"attempt": attempt, "repair_instructions": repair_instructions})
            output = execute(description, repair_instructions)
            ledger.append(result.task_id, "execution_finished", {"attempt": attempt, "output_type": type(output).__name__})
            checked = verify(description, output, attempt)
            if isinstance(checked, dict):
                checked = Verification(**checked)
            if not isinstance(checked, Verification):
                raise TypeError("El verificador debe devolver Verification o un diccionario compatible.")
            result.history.append({
                "event": "verification",
                "attempt": attempt,
                "passed": checked.passed,
                "findings": list(checked.findings),
                "evidence": list(checked.evidence),
                "at": time.time(),
            })
            result.findings = list(checked.findings)
            result.evidence.extend(item for item in checked.evidence if item not in result.evidence)
            ledger.append(result.task_id, "refutation", {"attempt": attempt, "passed": checked.passed, "findings": checked.findings, "evidence": checked.evidence})
            if checked.passed:
                ledger.append(result.task_id, "task_completed", {"attempts": attempt, "evidence_count": len(result.evidence)})
                result.status = "completed"
                result.output = output
                _persist(state_path, result)
                return result
            repair_instructions = list(checked.repair_instructions) or list(checked.findings)
        except Exception as exc:
            result.findings = [f"Error de ejecución/verificación: {type(exc).__name__}: {exc}"]
            repair_instructions = result.findings
            result.history.append({"event": "error", "attempt": attempt, "detail": result.findings[0], "at": time.time()})
            try:
                ledger.append(result.task_id, "execution_error", {"attempt": attempt, "detail": result.findings[0]})
            except OSError as ledger_error:
                result.findings.append(f"No se pudo guardar evidencia: {ledger_error}")
        _persist(state_path, result)

    result.status = "needs_attention"
    result.output = output
    ledger.append(result.task_id, "task_needs_attention", {"attempts": result.attempts, "findings": result.findings})
    result.history.append({
        "event": "retry_limit_reached",
        "detail": "El refutador no aprobó el resultado dentro del límite automático.",
        "at": time.time(),
    })
    _persist(state_path, result)
    return result


def load_task(path: Path) -> dict[str, Any]:
    """Lee el estado persistido de una tarea para reanudarla o inspeccionarla."""
    return json.loads(path.read_text(encoding="utf-8"))
