"""Registro local de evidencias verificables para tareas de Infinity."""
from __future__ import annotations

import hashlib
import json
import os
import re
import threading
import time
from pathlib import Path
from typing import Any

EVIDENCE_ROOT = Path(os.getenv("INFINITY_EVIDENCE_DIR", Path.home() / ".local" / "share" / "infinity" / "evidence")).expanduser()
_SECRET_PATTERNS = (
    re.compile(r"(?i)(api[_-]?key|token|secret|password|authorization)(\s*[:=]\s*)([^\s,;]+)"),
    re.compile(r"(?i)(Bearer\s+)[A-Za-z0-9._~+/-]+=*"),
)
_LOCK = threading.Lock()


def redact(value: Any) -> Any:
    if isinstance(value, dict):
        return {str(k): redact(v) for k, v in value.items()}
    if isinstance(value, list):
        return [redact(v) for v in value]
    if isinstance(value, str):
        result = value
        for pattern in _SECRET_PATTERNS:
            if pattern.groups == 3:
                result = pattern.sub(lambda m: m.group(1) + m.group(2) + "[REDACTED]", result)
            else:
                result = pattern.sub(lambda m: m.group(1) + "[REDACTED]", result)
        return result
    return value


class EvidenceStore:
    """Bitácora JSONL local; cada evento incluye ID, fecha y hash del contenido."""

    def __init__(self, root: Path | None = None):
        self.root = (root or EVIDENCE_ROOT).expanduser().resolve()
        self.root.mkdir(parents=True, exist_ok=True)
        try:
            self.root.chmod(0o700)
        except OSError:
            pass

    def append(self, task_id: str, event: str, details: dict[str, Any] | None = None) -> dict:
        if not re.fullmatch(r"[A-Za-z0-9_.-]{1,100}", task_id or ""):
            raise ValueError("task_id no válido.")
        payload = {
            "task_id": task_id,
            "event": str(event)[:100],
            "timestamp": time.time(),
            "details": redact(details or {}),
        }
        canonical = json.dumps(payload, ensure_ascii=False, sort_keys=True, separators=(",", ":"), default=str)
        payload["sha256"] = hashlib.sha256(canonical.encode("utf-8")).hexdigest()
        path = self.root / (task_id + ".jsonl")
        with _LOCK:
            with path.open("a", encoding="utf-8") as stream:
                try:
                    os.chmod(path, 0o600)
                except OSError:
                    pass
                stream.write(json.dumps(payload, ensure_ascii=False, default=str) + "\n")
                stream.flush()
                os.fsync(stream.fileno())
        return payload

    def record_file(self, task_id: str, path: Path, *, label: str = "artifact") -> dict:
        original = Path(path).expanduser()
        if original.is_symlink():
            raise ValueError("No se permiten enlaces simbólicos como evidencia.")
        source = original.resolve()
        if not source.is_file():
            raise FileNotFoundError(str(source))
        digest = hashlib.sha256()
        size = 0
        with source.open("rb") as stream:
            for chunk in iter(lambda: stream.read(1024 * 1024), b""):
                size += len(chunk)
                digest.update(chunk)
        return self.append(task_id, "file_evidence", {
            "label": label,
            "path": source.name,
            "size_bytes": size,
            "sha256": digest.hexdigest(),
        })

    def read(self, task_id: str) -> list[dict]:
        if not re.fullmatch(r"[A-Za-z0-9_.-]{1,100}", task_id or ""):
            raise ValueError("task_id no válido.")
        path = self.root / (task_id + ".jsonl")
        if not path.is_file():
            return []
        return [json.loads(line) for line in path.read_text(encoding="utf-8").splitlines() if line.strip()]

    def verify(self, task_id: str) -> dict:
        """Comprueba la integridad de cada evento almacenado."""
        events = self.read(task_id)
        valid = 0
        invalid = []
        for index, event in enumerate(events):
            supplied = event.get("sha256")
            payload = {key: value for key, value in event.items() if key != "sha256"}
            canonical = json.dumps(payload, ensure_ascii=False, sort_keys=True, separators=(",", ":"), default=str)
            expected = hashlib.sha256(canonical.encode("utf-8")).hexdigest()
            if supplied == expected:
                valid += 1
            else:
                invalid.append(index)
        return {"task_id": task_id, "valid": not invalid, "events": len(events), "verified": valid, "invalid_indices": invalid}
