import re
import sqlite3
import threading
from pathlib import Path

DB_PATH = Path(__file__).with_name("memory.db")
MAX_SIZE_BYTES = 200 * 1024 * 1024  # 200 MB
_LOCK = threading.Lock()


def _init_db():
    with _LOCK:
        conn = sqlite3.connect(DB_PATH)
        c = conn.cursor()
        c.execute("CREATE VIRTUAL TABLE IF NOT EXISTS docs USING fts5(id UNINDEXED, content)")
        conn.commit()
        conn.close()


def _prune_if_oversize():
    if DB_PATH.exists() and DB_PATH.stat().st_size > MAX_SIZE_BYTES:
        with _LOCK:
            conn = sqlite3.connect(DB_PATH)
            c = conn.cursor()
            c.execute("SELECT rowid FROM docs ORDER BY rowid ASC LIMIT (SELECT COUNT(*)/2 FROM docs)")
            rows = c.fetchall()
            if rows:
                ids = ",".join(str(r[0]) for r in rows)
                c.execute(f"DELETE FROM docs WHERE rowid IN ({ids})")
                conn.commit()
            conn.close()


def _sanitize_fts_query(query: str) -> str:
    tokens = re.findall(r"[0-9A-Za-zÀ-ÿ_]+", query or "")
    if not tokens:
        return ""
    return " OR ".join(f'"{t}"' for t in tokens[:12])


def add_document(doc_id: str, content: str):
    """Insert a new document into the memory store."""
    _init_db()
    with _LOCK:
        conn = sqlite3.connect(DB_PATH)
        c = conn.cursor()
        c.execute("INSERT INTO docs (id, content) VALUES (?, ?)", (doc_id, content))
        conn.commit()
        conn.close()
    _prune_if_oversize()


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


_init_db()
