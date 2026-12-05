"""Motor cognitivo incremental de Infinity: inventario, grafo, memoria y seguimiento GitHub.

Solo analiza archivos de texto del repositorio. No ejecuta código descubierto ni modifica
fuentes. La sincronización GitHub indexa commits y diffs; nunca hace checkout ni pull.
"""
from __future__ import annotations

import ast
import hashlib
import json
import os
import re
import sqlite3
import subprocess
import time
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

from fastapi import APIRouter, HTTPException, Request

from modulos.Infinity.registry import MODULES_ROOT
from modulos.Infinity.integrations import get_credential, VaultUnavailable

router = APIRouter(prefix="/cognitive", tags=["Infinity Cognitive Engine"])
REPO_ROOT = MODULES_ROOT.parent.parent.resolve()
STATE_DIR = Path(os.getenv("INFINITY_STATE_DIR", Path.home() / ".cache" / "infinity")).expanduser()
DB_PATH = STATE_DIR / "cognitive_memory.sqlite3"
GITHUB_REPO = os.getenv("INFINITY_GITHUB_REPOSITORY", "irwinkadafireynavillalon/infinity")
BRANCH = os.getenv("INFINITY_GITHUB_BRANCH", "main")
SKIP_DIRS = {".git", ".venv", "venv", "node_modules", "__pycache__", ".gradle", "build", "dist", "target", "models", "modelos_gguf", "outputs", "downloads", ".idea"}
TEXT_SUFFIXES = {".py", ".js", ".mjs", ".cjs", ".ts", ".tsx", ".jsx", ".html", ".css", ".json", ".md", ".txt", ".sh", ".bash", ".yml", ".yaml", ".toml", ".xml", ".kt", ".kts", ".gradle", ".properties", ".sql"}
MAX_FILE_BYTES = 750_000
MAX_FILES = 20_000
SECRET_TEXT_PATTERNS = [
    re.compile(r"(?i)\\b(?:gh[pousr]_|github_pat_|sk-|AIza|xox[baprs]-)[A-Za-z0-9_./+-]{16,}"),
    re.compile(r"(?i)(?:api[_-]?key|access[_-]?token|client[_-]?secret|password)\\s*[:=]\\s*[^\\s,;]{8,}"),
]


def _db() -> sqlite3.Connection:
    STATE_DIR.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(DB_PATH, timeout=20)
    conn.row_factory = sqlite3.Row
    conn.executescript("""
    CREATE TABLE IF NOT EXISTS files(
      path TEXT PRIMARY KEY, sha256 TEXT NOT NULL, size INTEGER NOT NULL,
      language TEXT NOT NULL, symbols_json TEXT NOT NULL, imports_json TEXT NOT NULL,
      scanned_at REAL NOT NULL
    );
    CREATE TABLE IF NOT EXISTS relations(
      source TEXT NOT NULL, target TEXT NOT NULL, relation TEXT NOT NULL,
      PRIMARY KEY(source,target,relation)
    );
    CREATE TABLE IF NOT EXISTS decisions(
      id INTEGER PRIMARY KEY AUTOINCREMENT, created_at REAL NOT NULL,
      category TEXT NOT NULL, content TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'recorded'
    );
    CREATE TABLE IF NOT EXISTS github_state(
      repository TEXT PRIMARY KEY, branch TEXT NOT NULL, last_sha TEXT,
      last_sync REAL, last_message TEXT
    );
    CREATE TABLE IF NOT EXISTS github_changes(
      id INTEGER PRIMARY KEY AUTOINCREMENT, repository TEXT NOT NULL,
      commit_sha TEXT NOT NULL, path TEXT NOT NULL, status TEXT NOT NULL,
      additions INTEGER NOT NULL DEFAULT 0, deletions INTEGER NOT NULL DEFAULT 0,
      created_at REAL NOT NULL, UNIQUE(repository,commit_sha,path)
    );
    CREATE TABLE IF NOT EXISTS scan_runs(
      id INTEGER PRIMARY KEY AUTOINCREMENT, started_at REAL NOT NULL,
      finished_at REAL NOT NULL, files_seen INTEGER NOT NULL,
      files_indexed INTEGER NOT NULL, errors_json TEXT NOT NULL
    );
    """)
    return conn


def _language(path: Path) -> str:
    return {".py":"python", ".js":"javascript", ".mjs":"javascript", ".cjs":"javascript",
            ".ts":"typescript", ".tsx":"typescript", ".jsx":"javascript", ".sh":"shell",
            ".bash":"shell", ".kt":"kotlin", ".kts":"kotlin", ".json":"json",
            ".html":"html", ".css":"css"}.get(path.suffix.lower(), path.suffix.lstrip(".") or "text")


def _python_symbols(source: str) -> tuple[list[str], list[str]]:
    tree = ast.parse(source)
    symbols: list[str] = []
    imports: list[str] = []
    for node in ast.walk(tree):
        if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef, ast.ClassDef)):
            symbols.append(f"{type(node).__name__}:{node.name}@{node.lineno}")
        elif isinstance(node, ast.Import):
            imports.extend(alias.name for alias in node.names)
        elif isinstance(node, ast.ImportFrom) and node.module:
            imports.append(node.module)
    return sorted(set(symbols)), sorted(set(imports))


def _symbols(path: Path, source: str) -> tuple[list[str], list[str]]:
    if path.suffix.lower() == ".py":
        return _python_symbols(source)
    symbols = re.findall(r"(?m)^\s*(?:export\s+)?(?:async\s+)?(?:function|class|const|let|var|def)\s+([A-Za-z_$][\w$]*)", source)
    imports = re.findall(r"""(?m)^\s*import\s+(?:[^'"]+\s+from\s+)?['"]([^'"]+)['"]""", source)
    return sorted(set(symbols)), sorted(set(imports))


def scan_repository() -> dict[str, Any]:
    started = time.time()
    seen = indexed = 0
    errors: list[dict[str, str]] = []
    records: list[tuple] = []
    relations: list[tuple[str, str, str]] = []
    for base, dirs, names in os.walk(REPO_ROOT):
        dirs[:] = sorted(d for d in dirs if d not in SKIP_DIRS and not d.startswith("."))
        for name in sorted(names):
            path = Path(base) / name
            if path.suffix.lower() not in TEXT_SUFFIXES or path.is_symlink():
                continue
            seen += 1
            if seen > MAX_FILES:
                errors.append({"path": ".", "error": f"Se alcanzó el límite de {MAX_FILES} archivos; el escaneo se detuvo."})
                break
            try:
                size = path.stat().st_size
                if size > MAX_FILE_BYTES:
                    continue
                raw = path.read_bytes()
                source = raw.decode("utf-8")
                rel = path.relative_to(REPO_ROOT).as_posix()
                digest = hashlib.sha256(raw).hexdigest()
                symbols, imports = _symbols(path, source)
                records.append((rel, digest, size, _language(path), json.dumps(symbols), json.dumps(imports), time.time()))
                indexed += 1
                for imported in imports:
                    normalized = imported.replace(".", "/").replace("::", "/")
                    if normalized and not normalized.startswith((".", "/")):
                        relations.append((rel, normalized, "imports"))
            except (OSError, UnicodeError, SyntaxError, ValueError) as exc:
                errors.append({"path": str(path.relative_to(REPO_ROOT)), "error": f"{type(exc).__name__}: {exc}"[:500]})
        if seen > MAX_FILES:
            break
    with _db() as conn:
        conn.executemany("""INSERT INTO files(path,sha256,size,language,symbols_json,imports_json,scanned_at)
          VALUES(?,?,?,?,?,?,?) ON CONFLICT(path) DO UPDATE SET sha256=excluded.sha256,size=excluded.size,
          language=excluded.language,symbols_json=excluded.symbols_json,imports_json=excluded.imports_json,scanned_at=excluded.scanned_at""", records)
        conn.execute("DELETE FROM relations")
        conn.executemany("INSERT OR IGNORE INTO relations(source,target,relation) VALUES(?,?,?)", relations)
        conn.execute("INSERT INTO scan_runs(started_at,finished_at,files_seen,files_indexed,errors_json) VALUES(?,?,?,?,?)",
                     (started, time.time(), seen, indexed, json.dumps(errors, ensure_ascii=False)))
    return {"status": "completed_with_errors" if errors else "completed", "repository": str(REPO_ROOT),
            "files_seen": seen, "files_indexed": indexed, "relations": len(relations),
            "errors": errors[:100], "duration_seconds": round(time.time()-started, 2)}


def _github_request(url: str, token: str) -> dict:
    request = urllib.request.Request(url, headers={
        "Accept": "application/vnd.github+json", "Authorization": "Bearer " + token,
        "X-GitHub-Api-Version": "2022-11-28", "User-Agent": "Infinity-Cognitive-Engine"
    })
    try:
        with urllib.request.urlopen(request, timeout=20) as response:
            return json.loads(response.read(4 * 1024 * 1024).decode("utf-8"))
    except urllib.error.HTTPError as exc:
        detail = exc.read(2000).decode("utf-8", "replace")
        raise RuntimeError(f"GitHub API HTTP {exc.code}: {detail}") from exc


def sync_github() -> dict[str, Any]:
    try:
        token = get_credential("github_account") or os.getenv("GITHUB_TOKEN", "").strip()
    except VaultUnavailable as exc:
        token = os.getenv("GITHUB_TOKEN", "").strip()
        if not token:
            raise RuntimeError(f"Bóveda GitHub no disponible: {exc}") from exc
    if not token:
        raise RuntimeError("GitHub no está vinculado. Conecta GitHub desde Ajustes → Integraciones y autoriza acceso a repositorios.")
    latest = _github_request(f"https://api.github.com/repos/{GITHUB_REPO}/commits/{BRANCH}", token)
    sha = latest.get("sha")
    if not sha:
        raise RuntimeError("GitHub no devolvió el SHA del último commit.")
    message = str(latest.get("commit", {}).get("message", ""))[:500]
    with _db() as conn:
        previous = conn.execute("SELECT last_sha FROM github_state WHERE repository=?", (GITHUB_REPO,)).fetchone()
    old_sha = previous["last_sha"] if previous else None
    changes: list[dict] = []
    if old_sha and old_sha != sha:
        compare = _github_request(f"https://api.github.com/repos/{GITHUB_REPO}/compare/{old_sha}...{sha}", token)
        for commit in compare.get("commits", []):
            commit_sha = commit.get("sha", "")
            commit_message = str(commit.get("commit", {}).get("message", ""))[:500]
            commit_data = _github_request(f"https://api.github.com/repos/{GITHUB_REPO}/commits/{commit_sha}", token)
            for item in commit_data.get("files", []):
                changes.append({"commit": commit_sha, "message": commit_message, "path": item.get("filename", ""),
                                "status": item.get("status", "modified"), "additions": int(item.get("additions", 0)),
                                "deletions": int(item.get("deletions", 0))})
    now = time.time()
    with _db() as conn:
        conn.execute("""INSERT INTO github_state(repository,branch,last_sha,last_sync,last_message) VALUES(?,?,?,?,?)
          ON CONFLICT(repository) DO UPDATE SET branch=excluded.branch,last_sha=excluded.last_sha,
          last_sync=excluded.last_sync,last_message=excluded.last_message""", (GITHUB_REPO, BRANCH, sha, now, message))
        conn.executemany("""INSERT OR IGNORE INTO github_changes(repository,commit_sha,path,status,additions,deletions,created_at)
          VALUES(?,?,?,?,?,?,?)""", [(GITHUB_REPO, c["commit"], c["path"], c["status"], c["additions"], c["deletions"], now) for c in changes])
    return {"status": "updated" if old_sha and old_sha != sha else ("initialized" if not old_sha else "up_to_date"),
            "repository": GITHUB_REPO, "branch": BRANCH, "latest_commit": sha,
            "previous_commit": old_sha, "message": message, "changed_files": len(changes),
            "changes": changes[:300], "synced_at": now,
            "note": "Cambios indexados en la memoria cognitiva. El clon local no se modifica automáticamente."}


def sync_local_clone() -> dict[str, Any]:
    """Actualiza el clon local solo con confirmación, main, remoto esperado y árbol limpio."""
    def git(*args: str) -> str:
        proc = subprocess.run(["git", "-C", str(REPO_ROOT), *args], text=True,
                              stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                              timeout=120, check=False)
        if proc.returncode:
            raise RuntimeError(f"git {' '.join(args)} falló ({proc.returncode}): {proc.stdout[-4000:]}")
        return proc.stdout.strip()

    branch = git("branch", "--show-current")
    if branch != BRANCH:
        raise RuntimeError(f"El clon está en {branch!r}; se exige la rama {BRANCH!r}.")
    remote = git("remote", "get-url", "origin")
    if "github.com/irwinkadafireynavillalon/infinity" not in remote.casefold():
        raise RuntimeError("El remoto origin no corresponde a Infinity.")
    dirty = git("status", "--porcelain")
    if dirty:
        raise RuntimeError("El árbol local tiene cambios sin guardar. No se hará pull para protegerlos.")
    fetched = git("fetch", "origin", BRANCH)
    pulled = git("pull", "--ff-only", "origin", BRANCH)
    head = git("rev-parse", "HEAD")
    scan = scan_repository()
    return {"status": "updated", "branch": branch, "commit": head,
            "fetch_output": fetched, "pull_output": pulled, "scan": scan,
            "detail": "El clon local se actualizó en fast-forward y el inventario cognitivo se volvió a escanear."}


def record_decision(category: str, content: str) -> dict[str, Any]:
    if not category.strip() or not content.strip():
        raise ValueError("La categoría y el contenido son obligatorios.")
    safe_content = content[:12000]
    for pattern in SECRET_TEXT_PATTERNS:
        safe_content = pattern.sub("[REDACTED]", safe_content)
    with _db() as conn:
        cursor = conn.execute("INSERT INTO decisions(created_at,category,content) VALUES(?,?,?)",
                              (time.time(), category[:80], safe_content))
        return {"id": cursor.lastrowid, "status": "recorded", "redacted": safe_content != content[:12000]}


@router.get("/status")
def cognitive_status():
    with _db() as conn:
        counts = {table: conn.execute(f"SELECT COUNT(*) FROM {table}").fetchone()[0]
                  for table in ("files", "relations", "decisions", "github_changes", "scan_runs")}
        github = conn.execute("SELECT repository,branch,last_sha,last_sync,last_message FROM github_state WHERE repository=?",
                              (GITHUB_REPO,)).fetchone()
        last_scan = conn.execute("SELECT * FROM scan_runs ORDER BY id DESC LIMIT 1").fetchone()
    return {"engine": "Infinity Cognitive Engine", "mode": "read_only_analysis",
            "repository": str(REPO_ROOT), "github_repository": GITHUB_REPO,
            "counts": counts, "github": dict(github) if github else None,
            "last_scan": dict(last_scan) if last_scan else None}


@router.post("/scan")
def cognitive_scan():
    return scan_repository()


@router.post("/github/sync")
def cognitive_github_sync():
    try:
        result = sync_github()
    except RuntimeError as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc
    return result


@router.post("/github/pull")
async def cognitive_github_pull(request: Request):
    body = await request.json()
    if body.get("confirm") is not True:
        raise HTTPException(status_code=400, detail="Confirma explícitamente la actualización del clon local.")
    try:
        return await __import__("asyncio").to_thread(sync_local_clone)
    except RuntimeError as exc:
        raise HTTPException(status_code=409, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"Falló la sincronización local: {exc}") from exc


@router.get("/github/changes")
def cognitive_github_changes(limit: int = 100):
    limit = max(1, min(limit, 500))
    with _db() as conn:
        rows = conn.execute("SELECT commit_sha,path,status,additions,deletions,created_at FROM github_changes WHERE repository=? ORDER BY id DESC LIMIT ?",
                            (GITHUB_REPO, limit)).fetchall()
    return {"repository": GITHUB_REPO, "changes": [dict(row) for row in rows]}


@router.post("/memory/decision")
async def cognitive_record_decision(request: Request):
    body = await request.json()
    try:
        return record_decision(str(body.get("category", "")), str(body.get("content", "")))
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc


@router.get("/memory/decisions")
def cognitive_decisions(limit: int = 100):
    limit = max(1, min(limit, 500))
    with _db() as conn:
        rows = conn.execute("SELECT id,created_at,category,content,status FROM decisions ORDER BY id DESC LIMIT ?", (limit,)).fetchall()
    return {"decisions": [dict(row) for row in rows]}


@router.get("/graph")
def cognitive_graph(limit: int = 500):
    limit = max(1, min(limit, 2000))
    with _db() as conn:
        files = conn.execute("SELECT path,language,size,symbols_json,imports_json FROM files ORDER BY path LIMIT ?", (limit,)).fetchall()
        edges = conn.execute("SELECT source,target,relation FROM relations ORDER BY source,target LIMIT ?", (limit*4,)).fetchall()
    return {"nodes": [{"id": r["path"], "language": r["language"], "size": r["size"],
                       "symbols": json.loads(r["symbols_json"]), "imports": json.loads(r["imports_json"])} for r in files],
            "edges": [dict(r) for r in edges]}


@router.get("/github/status")
def cognitive_github_status():
    with _db() as conn:
        row = conn.execute("SELECT repository,branch,last_sha,last_sync,last_message FROM github_state WHERE repository=?", (GITHUB_REPO,)).fetchone()
    try:
        connected = bool(get_credential("github_account"))
    except VaultUnavailable:
        connected = False
    return {"connected": connected, "repository": GITHUB_REPO, "branch": BRANCH,
            "last_sync": dict(row) if row else None, "required_scope": "repo"}


@router.post("/github/webhook")
async def cognitive_github_webhook(request: Request):
    secret = os.getenv("INFINITY_GITHUB_WEBHOOK_SECRET", "")
    if not secret:
        raise HTTPException(status_code=503, detail="Configura INFINITY_GITHUB_WEBHOOK_SECRET antes de activar webhooks.")
    import hmac
    body = await request.body()
    signature = request.headers.get("X-Hub-Signature-256", "")
    expected = "sha256=" + hmac.new(secret.encode(), body, hashlib.sha256).hexdigest()
    if not hmac.compare_digest(signature, expected):
        raise HTTPException(status_code=401, detail="Firma de webhook inválida.")
    event = request.headers.get("X-GitHub-Event", "")
    payload = json.loads(body or b"{}")
    if event != "push" or payload.get("repository", {}).get("full_name", "").casefold() != GITHUB_REPO.casefold():
        return {"status": "ignored", "event": event}
    return {"status": "received", "branch": payload.get("ref", ""), "after": payload.get("after", ""),
            "message": "Notificación validada. Ejecuta /cognitive/github/sync para indexar el diff."}
