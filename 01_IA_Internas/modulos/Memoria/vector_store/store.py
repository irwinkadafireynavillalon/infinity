"""Vector store SQLite local para RAG de Infinity.

No requiere servidor externo ni credenciales. Guarda embeddings como JSON y
realiza similitud coseno en Python para mantener compatibilidad con Termux.
"""
from __future__ import annotations

import json
import math
import os
import sqlite3
import threading
import time
from contextlib import contextmanager
from pathlib import Path
from typing import Any

STATE_DIR = Path(os.getenv("INFINITY_STATE_DIR", Path.home() / ".cache" / "infinity")).expanduser()
DB_PATH = Path(os.getenv("INFINITY_VECTOR_DB", STATE_DIR / "vectors.sqlite3")).expanduser()
MAX_VECTOR_DIMENSIONS = 16_384
MAX_TEXT_CHARS = 500_000
MAX_METADATA_BYTES = 64_000
MAX_VECTOR_STORE_BYTES = max(1, int(os.getenv('INFINITY_VECTOR_MAX_BYTES', str(200 * 1024 * 1024))))
_LOCK = threading.RLock()


def _db_size_bytes() -> int:
    return sum(path.stat().st_size for path in (
        DB_PATH, DB_PATH.with_name(DB_PATH.name + "-wal"),
        DB_PATH.with_name(DB_PATH.name + "-shm")
    ) if path.exists())


def _connect() -> sqlite3.Connection:
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(str(DB_PATH), timeout=20)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA journal_mode=WAL")
    conn.execute("PRAGMA busy_timeout=20000")
    conn.execute("""
        CREATE TABLE IF NOT EXISTS vectors (
            id TEXT PRIMARY KEY,
            text TEXT NOT NULL,
            embedding TEXT NOT NULL,
            dimensions INTEGER NOT NULL,
            metadata TEXT NOT NULL DEFAULT '{}',
            created_at REAL NOT NULL,
            updated_at REAL NOT NULL
        )
    """)
    conn.execute("CREATE INDEX IF NOT EXISTS idx_vectors_updated ON vectors(updated_at DESC)")
    return conn


@contextmanager
def _connection():
    conn = _connect()
    try:
        yield conn
        conn.commit()
    except Exception:
        conn.rollback()
        raise
    finally:
        conn.close()


def _vector(values: Any) -> list[float]:
    if not isinstance(values, (list, tuple)) or not values:
        raise ValueError("El embedding debe ser una lista no vacía de números.")
    result: list[float] = []
    if len(values) > MAX_VECTOR_DIMENSIONS:
        raise ValueError(f"El embedding supera el máximo de {MAX_VECTOR_DIMENSIONS} dimensiones.")
    for value in values:
        number = float(value)
        if not math.isfinite(number):
            raise ValueError("El embedding contiene un valor no finito.")
        result.append(number)
    if not any(result):
        raise ValueError("El embedding no puede ser un vector de ceros.")
    return result


def add_vector(doc_id: str, text: str, embedding: list[float], metadata: dict | None = None) -> dict:
    key = str(doc_id or "").strip()
    content = str(text or "")
    if not key:
        raise ValueError("El ID del vector es obligatorio.")
    if not content.strip():
        raise ValueError("El texto del vector no puede estar vacío.")
    if len(key) > 256:
        raise ValueError("El ID del vector supera 256 caracteres.")
    if len(content) > MAX_TEXT_CHARS:
        raise ValueError(f"El texto del vector supera {MAX_TEXT_CHARS} caracteres.")
    vector = _vector(embedding)
    meta = metadata if isinstance(metadata, dict) else {}
    encoded = json.dumps(vector, separators=(",", ":"), allow_nan=False)
    meta_json = json.dumps(meta, ensure_ascii=False, default=str)
    if len(meta_json.encode("utf-8")) > MAX_METADATA_BYTES:
        raise ValueError(f"Los metadatos superan {MAX_METADATA_BYTES} bytes.")
    estimated_bytes = len(content.encode("utf-8")) + len(encoded.encode("utf-8")) + len(meta_json.encode("utf-8")) + 16384
    with _LOCK:
        if _db_size_bytes() + estimated_bytes > MAX_VECTOR_STORE_BYTES:
            raise ValueError(
                f"Base vectorial llena: cuota de {MAX_VECTOR_STORE_BYTES} bytes. "
                "No se borró ningún vector; aumenta INFINITY_VECTOR_MAX_BYTES o libera espacio manualmente."
            )
        now = time.time()
        with _connection() as conn:
            conn.execute("""
                INSERT INTO vectors(id,text,embedding,dimensions,metadata,created_at,updated_at)
                VALUES(?,?,?,?,?,?,?)
                ON CONFLICT(id) DO UPDATE SET
                  text=excluded.text, embedding=excluded.embedding,
                  dimensions=excluded.dimensions, metadata=excluded.metadata,
                  updated_at=excluded.updated_at
            """, (key, content, encoded, len(vector), meta_json, now, now))
    return {"id": key, "dimensions": len(vector), "status": "stored"}


def _decode(row: sqlite3.Row) -> dict:
    try:
        metadata = json.loads(row["metadata"] or "{}")
    except (TypeError, json.JSONDecodeError):
        metadata = {}
    return {
        "id": row["id"],
        "text": row["text"],
        "dimensions": int(row["dimensions"]),
        "metadata": metadata,
        "created_at": float(row["created_at"]),
        "updated_at": float(row["updated_at"]),
    }


def list_vectors(limit: int = 20) -> list[dict]:
    count = max(1, min(int(limit), 500))
    with _LOCK, _connection() as conn:
        rows = conn.execute(
            "SELECT id,text,embedding,dimensions,metadata,created_at,updated_at "
            "FROM vectors ORDER BY updated_at DESC LIMIT ?", (count,)
        ).fetchall()
    return [_decode(row) for row in rows]


def _cosine(left: list[float], right: list[float]) -> float:
    if len(left) != len(right):
        return -1.0
    dot = sum(a * b for a, b in zip(left, right))
    left_norm = math.sqrt(sum(a * a for a in left))
    right_norm = math.sqrt(sum(b * b for b in right))
    if not left_norm or not right_norm:
        return -1.0
    return dot / (left_norm * right_norm)


def search_vector(query_embedding: list[float], k: int = 5) -> list[dict]:
    query = _vector(query_embedding)
    top_k = max(1, min(int(k), 100))
    with _LOCK, _connection() as conn:
        rows = conn.execute(
            "SELECT id,text,embedding,dimensions,metadata,created_at,updated_at FROM vectors"
        ).fetchall()
    matches: list[dict] = []
    for row in rows:
        if int(row["dimensions"]) != len(query):
            continue
        try:
            stored = json.loads(row["embedding"])
            score = _cosine(query, [float(value) for value in stored])
        except (TypeError, ValueError, json.JSONDecodeError):
            continue
        item = _decode(row)
        item["score"] = round(score, 8)
        matches.append(item)
    matches.sort(key=lambda item: item["score"], reverse=True)
    return matches[:top_k]


def stats() -> dict:
    with _LOCK, _connection() as conn:
        count = int(conn.execute("SELECT COUNT(*) FROM vectors").fetchone()[0])
        dimensions = [
            int(row[0]) for row in conn.execute(
                "SELECT DISTINCT dimensions FROM vectors ORDER BY dimensions"
            ).fetchall()
        ]
        size = _db_size_bytes()
    return {
        "count": count,
        "dimensions": dimensions,
        "database": str(DB_PATH),
        "size_bytes": size,
        "max_size_bytes": MAX_VECTOR_STORE_BYTES,
        "backend": "sqlite_local_cosine",
        "available": True,
    }
