"""Panel central de proyectos, repositorios, aplicaciones y servicios Infinity."""
from __future__ import annotations

import os
import re
import json
import sqlite3
import uuid
import hashlib
import subprocess
from urllib.parse import urlsplit
from pathlib import Path
from typing import Any

from fastapi import FastAPI, Query, HTTPException, Request
from fastapi.responses import HTMLResponse, FileResponse
from fastapi.staticfiles import StaticFiles

PORTAL_DIR = Path(__file__).resolve().parent
SERVER_DIR = PORTAL_DIR.parent
MODULES_DIR = SERVER_DIR.parent
IA_DIR = MODULES_DIR.parent
WORKSPACE = IA_DIR.parent
STATIC_DIR = PORTAL_DIR / "static"
APP_CATALOG_FILE = PORTAL_DIR / "catalog" / "apps.json"
SUPPORT_DB = Path(os.getenv("INFINITY_SUPPORT_DB", Path.home() / ".cache" / "infinity" / "portal" / "support.sqlite3"))
SUPPORT_CATEGORIES = ["soporte_tecnico", "ventas", "cuenta", "facturacion", "reporte_error", "sugerencia", "otro"]

app = FastAPI(title="Infinity Server Portal", version="1.0.0")
app.mount("/static", StaticFiles(directory=str(STATIC_DIR)), name="static")

SKIP_DIRS = {
    ".git", ".gradle", ".idea", ".venv", "venv", "__pycache__", "node_modules",
    ".next", ".cache", "build", "dist", "target", ".pytest_cache", ".mypy_cache",
    "Pods", ".terraform", "vendor",
}
PROJECT_MARKERS = (
    "settings.gradle", "settings.gradle.kts", "build.gradle", "build.gradle.kts",
    "pyproject.toml", "package.json", "Cargo.toml", "go.mod", "pom.xml",
    "pubspec.yaml", "AndroidManifest.xml", "CMakeLists.txt",
)
PORTS = [
    {"name": "Taller", "port": 4442, "url": "http://127.0.0.1:4442", "implemented": True},
    {"name": "Studio", "port": 4443, "url": "http://127.0.0.1:4443", "implemented": True},
    {"name": "Inferencia Infinity", "port": 4444, "url": "http://127.0.0.1:4444", "implemented": True},
    {"name": "Infinity / Cerebro", "port": 4445, "url": "http://127.0.0.1:4445", "implemented": True},
    {"name": "Estudios", "port": 4446, "url": "http://127.0.0.1:4446", "implemented": True},
    {"name": "Media", "port": 4447, "url": "http://127.0.0.1:4447", "implemented": True},
    {"name": "Seguridad", "port": 4448, "url": "http://127.0.0.1:4448", "implemented": True},
    {"name": "Sistema", "port": 4449, "url": "http://127.0.0.1:4449", "implemented": True},
    {"name": "Archivos", "port": 4450, "url": "http://127.0.0.1:4450", "implemented": True},
    {"name": "Memoria / RAG", "port": 4453, "url": "http://127.0.0.1:4453", "implemented": True},
    {"name": "Terminal compartida", "port": 4454, "url": "http://127.0.0.1:4454", "implemented": True},
    {"name": "Cliente / Catálogo MCP", "port": 4451, "url": "http://127.0.0.1:4451", "implemented": True},
    {"name": "termux-mcp (externo, no modificar)", "port": 8080, "url": "http://127.0.0.1:8080"},
    {"name": "Portal de administración", "port": 3333, "url": "http://127.0.0.1:3333"},
]


def _run(args: list[str], cwd: Path, timeout: int = 4) -> str:
    try:
        p = subprocess.run(args, cwd=str(cwd), capture_output=True, text=True, timeout=timeout, check=False)
        return (p.stdout or "").strip() if p.returncode == 0 else ""
    except (OSError, subprocess.TimeoutExpired):
        return ""


def _git_remote(folder: Path) -> dict[str, str] | None:
    remote = _run(["git", "remote", "get-url", "origin"], folder)
    if not remote:
        return None
    clean = remote.removesuffix(".git")
    if clean.startswith("git@github.com:"):
        url = "https://github.com/" + clean.split(":", 1)[1]
    elif clean.startswith("ssh://git@github.com/"):
        url = "https://github.com/" + clean.split("github.com/", 1)[1]
    else:
        parsed = urlsplit(clean)
        if parsed.scheme and parsed.hostname:
            # Nunca exponer credenciales que pudieran estar incrustadas en una URL remota.
            url = f"{parsed.scheme}://{parsed.hostname}{parsed.path}"
        else:
            url = clean
    provider = "GitHub" if "github.com" in remote.lower() else "Git remoto"
    return {"url": url, "provider": provider}


def _walk_dirs(root: Path, max_depth: int = 7):
    if not root.exists():
        return
    base_depth = len(root.parts)
    for current, dirs, _files in os.walk(root):
        current_path = Path(current)
        depth = len(current_path.parts) - base_depth
        dirs[:] = sorted(d for d in dirs if d not in SKIP_DIRS and not d.startswith("."))
        if depth >= max_depth:
            dirs[:] = []
        yield current_path, dirs


def _scan() -> dict[str, Any]:
    repositories = []
    projects = []
    applications = []
    seen_project_roots: set[str] = set()
    scan_roots = [WORKSPACE]
    for root in scan_roots:
        for folder, dirs in _walk_dirs(root):
            if (folder / ".git").exists() or (folder / ".git").is_file():
                remote = _git_remote(folder)
                repositories.append({
                    "name": folder.name,
                    "path": str(folder.relative_to(WORKSPACE)),
                    "remote": remote,
                    "github_url": remote["url"] if remote and remote["provider"] == "GitHub" else None,
                })
            markers = [m for m in PROJECT_MARKERS if (folder / m).is_file()]
            if markers:
                rel = str(folder.relative_to(WORKSPACE))
                if not any(rel == parent or rel.startswith(parent + os.sep) for parent in seen_project_roots):
                    projects.append({
                        "name": folder.name,
                        "path": rel,
                        "type": _project_type(markers),
                        "markers": markers[:4],
                    })
                    seen_project_roots.add(rel)
    # APKs se buscan por separado para no confundir artefactos con proyectos.
    apk_skip = {".git", ".gradle", ".idea", ".venv", "venv", "__pycache__", "node_modules", ".next", ".cache", ".terraform", "Pods"}
    for current, dirs, filenames in os.walk(WORKSPACE):
        # No excluir carpetas build/outputs: ahí suelen estar los APK compilados.
        dirs[:] = [d for d in dirs if d not in apk_skip and not d.startswith(".")]
        for filename in filenames:
            if filename.lower().endswith(".apk"):
                path = Path(current) / filename
                try:
                    size = path.stat().st_size
                except OSError:
                    size = 0
                applications.append({
                    "name": filename,
                    "path": str(path.relative_to(WORKSPACE)),
                    "size_bytes": size,
                    "size": _format_size(size),
                })
    repositories.sort(key=lambda x: x["name"].lower())
    projects.sort(key=lambda x: x["name"].lower())
    applications.sort(key=lambda x: x["name"].lower())
    return {
        "workspace": str(WORKSPACE),
        "repositories": repositories,
        "projects": projects,
        "workspace_artifacts": applications,
        "services": PORTS,
        "counts": {
            "repositories": len(repositories),
            "projects": len(projects),
            "workspace_artifacts": len(applications),
        },
    }


def _project_type(markers: list[str]) -> str:
    if any("gradle" in m.lower() or m == "AndroidManifest.xml" for m in markers):
        return "Android"
    if "package.json" in markers:
        return "Web / Node"
    if "pyproject.toml" in markers:
        return "Python"
    if "Cargo.toml" in markers:
        return "Rust"
    if "go.mod" in markers:
        return "Go"
    return "Proyecto"


def _format_size(size: int) -> str:
    if size >= 1024 ** 3:
        return f"{size / (1024 ** 3):.1f} GB"
    if size >= 1024 ** 2:
        return f"{size / (1024 ** 2):.1f} MB"
    if size >= 1024:
        return f"{size / 1024:.1f} KB"
    return f"{size} B"


@app.get("/", response_class=HTMLResponse)
def home():
    return (STATIC_DIR / "index.html").read_text(encoding="utf-8")


@app.get("/health")
def health():
    return {"status": "ok", "service": "infinity_server_portal", "port": 3333}




def _sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def _published_apps() -> list[dict[str, Any]]:
    """Solo devuelve paquetes registrados y publicados expresamente como listos."""
    try:
        payload = json.loads(APP_CATALOG_FILE.read_text(encoding="utf-8"))
    except FileNotFoundError:
        return []
    except (OSError, json.JSONDecodeError):
        return []
    entries = payload.get("apps", []) if isinstance(payload, dict) else []
    result = []
    for item in entries:
        if not isinstance(item, dict) or item.get("published") is not True or item.get("status") != "ready":
            continue
        app_id = str(item.get("id", ""))
        artifact = str(item.get("artifact", ""))
        if not re.fullmatch(r"[a-z0-9][a-z0-9_-]{1,63}", app_id) or not artifact:
            continue
        path = (WORKSPACE / artifact).resolve()
        if WORKSPACE.resolve() not in path.parents or not path.is_file():
            continue
        lower = path.name.lower()
        if not any(lower.endswith(ext) for ext in (".apk", ".aab", ".zip", ".exe", ".msi", ".dmg", ".pkg", ".appimage", ".deb", ".rpm", ".tar.gz")):
            continue
        expected = str(item.get("sha256", "")).lower()
        if expected:
            digest = _sha256_file(path)
            if digest != expected:
                continue
        size = path.stat().st_size
        result.append({
            "id": app_id,
            "name": str(item.get("name") or app_id),
            "version": str(item.get("version") or "1.0.0"),
            "description": str(item.get("description") or ""),
            "platforms": item.get("platforms", []),
            "format": str(item.get("format") or path.suffix.lstrip(".").upper()),
            "size_bytes": size,
            "size": _format_size(size),
            "sha256": expected or None,
            "download_url": f"/api/apps/{app_id}/download",
        })
    return sorted(result, key=lambda item: item["name"].lower())


def _support_init() -> None:
    SUPPORT_DB.parent.mkdir(parents=True, exist_ok=True)
    try:
        SUPPORT_DB.parent.chmod(0o700)
    except OSError:
        pass
    with sqlite3.connect(SUPPORT_DB) as conn:
        conn.execute("""CREATE TABLE IF NOT EXISTS support_tickets (
            ticket_id TEXT PRIMARY KEY,
            created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
            category TEXT NOT NULL,
            subject TEXT NOT NULL,
            message TEXT NOT NULL,
            customer_name TEXT NOT NULL DEFAULT '',
            contact TEXT NOT NULL DEFAULT '',
            status TEXT NOT NULL DEFAULT 'open'
        )""")
        conn.execute("CREATE INDEX IF NOT EXISTS idx_support_status ON support_tickets(status, created_at)")


@app.get("/api/apps")
def apps_catalog():
    apps = _published_apps()
    return {"apps": apps, "total": len(apps), "source": "published_catalog_only"}


@app.get("/api/apps/{app_id}/download")
def download_app(app_id: str):
    match = next((item for item in _published_apps() if item["id"] == app_id), None)
    if not match:
        raise HTTPException(status_code=404, detail="La aplicación no está publicada como lista para descargar.")
    try:
        payload = json.loads(APP_CATALOG_FILE.read_text(encoding="utf-8"))
        entry = next(item for item in payload.get("apps", []) if item.get("id") == app_id and item.get("published") is True and item.get("status") == "ready")
        artifact = (WORKSPACE / str(entry["artifact"])).resolve()
    except Exception as exc:
        raise HTTPException(status_code=404, detail="No se encontró el paquete publicado.") from exc
    if WORKSPACE.resolve() not in artifact.parents or not artifact.is_file():
        raise HTTPException(status_code=404, detail="El paquete publicado ya no está disponible.")
    expected = str(entry.get("sha256", "")).lower()
    if expected and _sha256_file(artifact) != expected:
        raise HTTPException(status_code=409, detail="El checksum no coincide; se bloqueó la descarga.")
    return FileResponse(artifact, filename=artifact.name)


@app.get("/api/support/categories")
def support_categories():
    return {"categories": SUPPORT_CATEGORIES}


@app.post("/api/support/tickets")
async def create_support_ticket(request: Request):
    try:
        data = await request.json()
    except Exception as exc:
        raise HTTPException(status_code=400, detail="JSON inválido.") from exc
    category = str(data.get("category", "otro"))
    subject = str(data.get("subject", "")).strip()[:140]
    message = str(data.get("message", "")).strip()[:5000]
    customer_name = str(data.get("name", "")).strip()[:100]
    contact = str(data.get("contact", "")).strip()[:180]
    if category not in SUPPORT_CATEGORIES:
        raise HTTPException(status_code=400, detail="Categoría de atención no válida.")
    if len(subject) < 3 or len(message) < 10:
        raise HTTPException(status_code=400, detail="Escribe un asunto y un mensaje de al menos 10 caracteres.")
    if any(marker in (subject + message + contact).lower() for marker in ("password=", "api_key=", "token=")):
        raise HTTPException(status_code=400, detail="No envíes contraseñas, claves API ni tokens en una solicitud de soporte.")
    ticket_id = "INF-" + uuid.uuid4().hex[:10].upper()
    _support_init()
    with sqlite3.connect(SUPPORT_DB) as conn:
        conn.execute(
            "INSERT INTO support_tickets(ticket_id,category,subject,message,customer_name,contact) VALUES(?,?,?,?,?,?)",
            (ticket_id, category, subject, message, customer_name, contact),
        )
    return {"status": "created", "ticket_id": ticket_id, "ticket_status": "open",
            "message": "Solicitud guardada localmente. Este portal todavía no envía el ticket a un equipo remoto."}


@app.get("/api/support/tickets/{ticket_id}")
def get_support_ticket(ticket_id: str):
    _support_init()
    with sqlite3.connect(SUPPORT_DB) as conn:
        row = conn.execute(
            "SELECT ticket_id,created_at,category,subject,status FROM support_tickets WHERE ticket_id=?",
            (ticket_id.upper(),),
        ).fetchone()
    if not row:
        raise HTTPException(status_code=404, detail="Solicitud no encontrada.")
    return {"ticket_id": row[0], "created_at": row[1], "category": row[2], "subject": row[3], "status": row[4]}


@app.get("/api/catalog")
def catalog(q: str = Query(default="", max_length=120)):
    data = _scan()
    needle = q.strip().lower()
    if needle:
        for key in ("repositories", "projects", "workspace_artifacts"):
            data[key] = [
                item for item in data[key]
                if needle in item["name"].lower() or needle in item["path"].lower()
            ]
        data["counts"] = {key: len(data[key]) for key in ("repositories", "projects", "workspace_artifacts")}
    return data


@app.get("/api/services")
def services():
    result = []
    for service in PORTS:
        port = service["port"]
        # Check local TCP availability without relying on optional third-party libraries.
        import socket
        sock = socket.socket()
        sock.settimeout(0.35)
        try:
            online = sock.connect_ex(("127.0.0.1", port)) == 0
        finally:
            sock.close()
        result.append({**service, "status": "online" if online else "offline"})
    return {"services": result}


@app.get("/api/links")
def links():
    data = _scan()
    github = next((r["github_url"] for r in data["repositories"] if r.get("github_url")), None)
    return {
        "github": github or "https://github.com/",
        "github_settings": "https://github.com/settings/installations",
        "google_ai_studio": "https://aistudio.google.com/",
        "expo": "https://expo.dev/",
        "notion": "https://www.notion.so/",
        "mcp": "http://127.0.0.1:4451/",
    }
