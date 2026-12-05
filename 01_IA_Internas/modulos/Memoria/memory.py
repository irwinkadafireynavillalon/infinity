import os
import re
import sqlite3
import threading
from pathlib import Path

DB_PATH = Path(__file__).with_name("memory.db")
MAX_SIZE_BYTES = max(1, int(os.getenv("INFINITY_MEMORY_MAX_BYTES", str(200 * 1024 * 1024))))  # 200 MiB por defecto
_LOCK = threading.Lock()


def _init_db():
    with _LOCK:
        conn = sqlite3.connect(DB_PATH)
        c = conn.cursor()
        c.execute("CREATE VIRTUAL TABLE IF NOT EXISTS docs USING fts5(id UNINDEXED, content)")
        conn.commit()
        conn.close()


def _current_store_size() -> int:
    """Incluye DB y WAL para no sobrepasar la cuota con escrituras pendientes."""
    return sum(path.stat().st_size for path in (
        DB_PATH, DB_PATH.with_name(DB_PATH.name + "-wal"),
        DB_PATH.with_name(DB_PATH.name + "-shm")
    ) if path.exists())


def _sanitize_fts_query(query: str) -> str:
    tokens = re.findall(r"[0-9A-Za-zÀ-ÿ_]+", query or "")
    if not tokens:
        return ""
    return " OR ".join(f'"{t}"' for t in tokens[:12])


def add_document(doc_id: str, content: str):
    """Insert or refresh a document without creating duplicate RAG entries."""
    key = str(doc_id or "").strip()
    text = str(content or "")
    if not key:
        raise ValueError("El ID del documento es obligatorio.")
    if not text.strip():
        raise ValueError("El contenido del documento no puede estar vacío.")
    _init_db()
    incoming_bytes = len(text.encode("utf-8"))
    with _LOCK:
        # No se purgan documentos antiguos automáticamente: se rechaza la nueva
        # escritura si no cabe y se conserva íntegra la memoria existente.
        if _current_store_size() + incoming_bytes + 16384 > MAX_SIZE_BYTES:
            raise ValueError(
                f"Memoria textual llena: la cuota es {MAX_SIZE_BYTES} bytes. "
                "No se borró ningún documento; libera espacio de forma manual o aumenta INFINITY_MEMORY_MAX_BYTES."
            )
        conn = sqlite3.connect(DB_PATH)
        try:
            conn.execute("DELETE FROM docs WHERE id = ?", (key,))
            conn.execute("INSERT INTO docs (id, content) VALUES (?, ?)", (key, text))
            conn.commit()
        except Exception:
            conn.rollback()
            raise
        finally:
            conn.close()


def search(query: str, limit: int = 10):
    """Full-text search over stored documents."""
    _init_db()
    fts_q = _sanitize_fts_query(query)
    if not fts_q:
        return []
    with _LOCK:
        conn = sqlite3.connect(DB_PATH)
        c = conn.cursor()
        c.execute(
            "SELECT id, snippet(docs, 1, '<b>', '</b>', '...', 32) AS snippet, content "
            "FROM docs WHERE docs MATCH ? ORDER BY bm25(docs) LIMIT ?",
            (fts_q, limit),
        )
        results = [{"id": row[0], "snippet": row[1], "content": row[2]} for row in c.fetchall()]
        conn.close()
    return results


def list_documents(limit: int = 20):
    _init_db()
    with _LOCK:
        conn = sqlite3.connect(DB_PATH)
        c = conn.cursor()
        c.execute("SELECT rowid, id, content FROM docs ORDER BY rowid DESC LIMIT ?", (limit,))
        rows = [{"rowid": r[0], "id": r[1], "content": r[2]} for r in c.fetchall()]
        conn.close()
    return rows


def count_documents() -> int:
    _init_db()
    with _LOCK:
        conn = sqlite3.connect(DB_PATH)
        c = conn.cursor()
        c.execute("SELECT COUNT(*) FROM docs")
        count = int(c.fetchone()[0])
        conn.close()
    return count


def stats() -> dict:
    _init_db()
    with _LOCK:
        conn = sqlite3.connect(DB_PATH)
        try:
            count = int(conn.execute("SELECT COUNT(*) FROM docs").fetchone()[0])
        finally:
            conn.close()
        size = _current_store_size()
    return {
        "documents": count,
        "size_bytes": size,
        "max_size_bytes": MAX_SIZE_BYTES,
        "remaining_bytes": max(0, MAX_SIZE_BYTES - size),
        "available": size < MAX_SIZE_BYTES,
    }


_init_db()
