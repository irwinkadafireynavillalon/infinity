"""Aprendizaje operativo privado: métricas de fiabilidad por herramienta, sin guardar prompts."""
from __future__ import annotations

import os
import sqlite3
import threading
import time
from contextlib import contextmanager
from pathlib import Path

DEFAULT_DB = Path(os.getenv(
    "INFINITY_LEARNING_DB",
    Path.home() / ".local" / "share" / "infinity" / "learning.sqlite3",
)).expanduser()


class LearningStore:
    """Aprende qué adaptadores funcionan mejor guardando solo métricas, nunca prompts."""

    def __init__(self, db_path: Path | None = None):
        self.db_path = (db_path or DEFAULT_DB).expanduser().resolve()
        self.db_path.parent.mkdir(parents=True, exist_ok=True)
        self._lock = threading.RLock()
        with self._db() as db:
            db.execute("PRAGMA journal_mode=WAL")
            db.execute("""
                CREATE TABLE IF NOT EXISTS tool_runs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    tool TEXT NOT NULL,
                    status TEXT NOT NULL,
                    duration_ms REAL NOT NULL,
                    error_class TEXT,
                    created_at REAL NOT NULL
                )
            """)
        try:
            self.db_path.chmod(0o600)
        except OSError:
            pass

    def _connect(self):
        db = sqlite3.connect(str(self.db_path), timeout=10)
        db.row_factory = sqlite3.Row
        db.execute("PRAGMA busy_timeout=5000")
        return db

    @contextmanager
    def _db(self):
        connection = self._connect()
        try:
            with connection:
                yield connection
        finally:
            connection.close()

    def record(self, tool: str, status: str, duration_ms: float, error_class: str | None = None) -> None:
        safe_status = status if status in {"completed", "needs_attention", "awaiting_approval"} else "needs_attention"
        with self._lock, self._db() as db:
            db.execute(
                "INSERT INTO tool_runs(tool,status,duration_ms,error_class,created_at) VALUES(?,?,?,?,?)",
                (tool[:120], safe_status, max(0.0, float(duration_ms)), (error_class or "")[:120] or None, time.time()),
            )

    def stats(self, tool: str | None = None) -> dict:
        with self._db() as db:
            if tool:
                rows = db.execute(
                    "SELECT tool, COUNT(*) AS runs, SUM(CASE WHEN status='completed' THEN 1 ELSE 0 END) AS successes, AVG(duration_ms) AS avg_ms, MAX(created_at) AS last_run FROM tool_runs WHERE tool=? GROUP BY tool",
                    (tool,),
                ).fetchall()
            else:
                rows = db.execute(
                    "SELECT tool, COUNT(*) AS runs, SUM(CASE WHEN status='completed' THEN 1 ELSE 0 END) AS successes, AVG(duration_ms) AS avg_ms, MAX(created_at) AS last_run FROM tool_runs GROUP BY tool ORDER BY runs DESC"
                ).fetchall()
        items = []
        for row in rows:
            runs = int(row["runs"] or 0)
            successes = int(row["successes"] or 0)
            items.append({
                "tool": row["tool"],
                "runs": runs,
                "successes": successes,
                "failures_or_escalations": runs - successes,
                "success_rate": round(successes / runs, 4) if runs else 0.0,
                "average_duration_ms": round(float(row["avg_ms"] or 0), 2),
                "last_run": row["last_run"],
            })
        return {"mode": "operational_metrics_only", "stores_prompts": False, "tools": items}
