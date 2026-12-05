"""Cola persistente de tareas en segundo plano para Infinity."""
from __future__ import annotations

import json
import os
import sqlite3
import threading
import time
import uuid
from contextlib import contextmanager
from pathlib import Path
from typing import Any

DEFAULT_DB = Path(os.getenv(
    "INFINITY_TASK_DB",
    Path.home() / ".local" / "share" / "infinity" / "tasks.sqlite3",
)).expanduser()


class PersistentTaskQueue:
    """Cola SQLite: sobrevive reinicios y no repite automáticamente tareas interrumpidas."""

    def __init__(self, runtime: Any, db_path: Path | None = None):
        self.runtime = runtime
        self.db_path = (db_path or DEFAULT_DB).expanduser().resolve()
        self.db_path.parent.mkdir(parents=True, exist_ok=True)
        self._wake = threading.Event()
        self._stop = threading.Event()
        self._worker: threading.Thread | None = None
        self._lock = threading.RLock()
        self._initialize()

    def _connect(self):
        connection = sqlite3.connect(str(self.db_path), timeout=10)
        connection.row_factory = sqlite3.Row
        connection.execute("PRAGMA busy_timeout=5000")
        return connection

    @contextmanager
    def _db(self):
        connection = self._connect()
        try:
            with connection:
                yield connection
        finally:
            connection.close()

    def _initialize(self) -> None:
        with self._db() as db:
            db.execute("PRAGMA journal_mode=WAL")
            db.execute("""
                CREATE TABLE IF NOT EXISTS tasks (
                    task_id TEXT PRIMARY KEY,
                    tool TEXT NOT NULL,
                    arguments_json TEXT NOT NULL,
                    status TEXT NOT NULL,
                    result_json TEXT,
                    error TEXT,
                    created_at REAL NOT NULL,
                    updated_at REAL NOT NULL,
                    started_at REAL,
                    finished_at REAL
                )
            """)
            db.execute(
                "UPDATE tasks SET status='needs_attention', error='El proceso se reinició durante la ejecución; no se repitió la acción.', updated_at=? WHERE status='running'",
                (time.time(),),
            )
        try:
            self.db_path.chmod(0o600)
        except OSError:
            pass

    def start(self) -> None:
        with self._lock:
            if self._worker and self._worker.is_alive():
                return
            self._stop.clear()
            self._worker = threading.Thread(target=self._run, name="infinity-task-worker", daemon=True)
            self._worker.start()
            self._wake.set()

    def stop(self, timeout: float = 5.0) -> None:
        self._stop.set()
        self._wake.set()
        worker = self._worker
        if worker and worker.is_alive():
            worker.join(timeout=max(0.1, timeout))

    def submit(self, tool: str, arguments: dict[str, Any] | None = None, task_id: str | None = None) -> dict:
        if tool not in self.runtime.specs:
            raise KeyError(f"Herramienta no registrada: {tool}")
        args = arguments or {}
        if not isinstance(args, dict):
            raise ValueError("arguments debe ser un objeto.")
        task_id = task_id or uuid.uuid4().hex
        if not all(ch.isalnum() or ch in "_.-" for ch in task_id) or not 1 <= len(task_id) <= 100:
            raise ValueError("task_id no válido.")
        now = time.time()
        payload = json.dumps(args, ensure_ascii=False, separators=(",", ":"), default=str)
        with self._db() as db:
            db.execute(
                "INSERT INTO tasks(task_id,tool,arguments_json,status,created_at,updated_at) VALUES(?,?,?,?,?,?)",
                (task_id, tool, payload, "queued", now, now),
            )
        self._wake.set()
        return self.get(task_id)

    def get(self, task_id: str) -> dict:
        with self._db() as db:
            row = db.execute("SELECT * FROM tasks WHERE task_id=?", (task_id,)).fetchone()
        if row is None:
            raise KeyError(f"Tarea desconocida: {task_id}")
        return self._decode(row)

    def list(self, limit: int = 30) -> list[dict]:
        limit = max(1, min(int(limit), 100))
        with self._db() as db:
            rows = db.execute("SELECT * FROM tasks ORDER BY created_at DESC LIMIT ?", (limit,)).fetchall()
        return [self._decode(row) for row in rows]

    def cancel(self, task_id: str) -> dict:
        now = time.time()
        with self._db() as db:
            cursor = db.execute(
                "UPDATE tasks SET status='cancelled', updated_at=?, finished_at=? WHERE task_id=? AND status='queued'",
                (now, now, task_id),
            )
        if cursor.rowcount:
            return self.get(task_id)
        current = self.get(task_id)
        if current["status"] == "running":
            current["cancel_supported"] = False
            current["detail"] = "La herramienta ya comenzó; esta versión no interrumpe comandos en ejecución."
        return current

    @staticmethod
    def _decode(row: sqlite3.Row) -> dict:
        item = dict(row)
        item["arguments"] = json.loads(item.pop("arguments_json"))
        item["result"] = json.loads(item.pop("result_json")) if item.get("result_json") else None
        item.pop("result_json", None)
        return item

    def _next(self) -> dict | None:
        with self._db() as db:
            row = db.execute(
                "SELECT * FROM tasks WHERE status='queued' ORDER BY created_at LIMIT 1"
            ).fetchone()
            if row is None:
                return None
            now = time.time()
            db.execute(
                "UPDATE tasks SET status='running', started_at=?, updated_at=? WHERE task_id=? AND status='queued'",
                (now, now, row["task_id"]),
            )
            return self._decode(row)

    def _finish(self, task_id: str, status: str, result: dict | None = None, error: str | None = None) -> None:
        now = time.time()
        serialized = json.dumps(result, ensure_ascii=False, default=str) if result is not None else None
        with self._db() as db:
            db.execute(
                "UPDATE tasks SET status=?, result_json=?, error=?, updated_at=?, finished_at=? WHERE task_id=?",
                (status, serialized, error, now, now, task_id),
            )

    def _run(self) -> None:
        while not self._stop.is_set():
            task = self._next()
            if task is None:
                self._wake.wait(timeout=1.0)
                self._wake.clear()
                continue
            task_id = task["task_id"]
            try:
                result = self.runtime.execute(task["tool"], task["arguments"], task_id=task_id)
                status = result.get("status", "needs_attention")
                if status not in {"completed", "needs_attention", "awaiting_approval"}:
                    status = "needs_attention"
                self._finish(task_id, status, result=result)
            except Exception as exc:
                self._finish(task_id, "needs_attention", error=f"{type(exc).__name__}: {exc}"[:2000])

    def health(self) -> dict:
        counts: dict[str, int] = {}
        with self._db() as db:
            rows = db.execute("SELECT status, COUNT(*) AS count FROM tasks GROUP BY status").fetchall()
        counts = {row["status"]: row["count"] for row in rows}
        return {
            "worker_running": bool(self._worker and self._worker.is_alive()),
            "database": str(self.db_path),
            "counts": counts,
        }
