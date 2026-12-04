"""Panel central de proyectos, repositorios, aplicaciones y servicios Infinity."""
from __future__ import annotations

import os
import subprocess
from urllib.parse import urlsplit
from pathlib import Path
from typing import Any

from fastapi import FastAPI, Query
from fastapi.responses import HTMLResponse
from fastapi.staticfiles import StaticFiles

PORTAL_DIR = Path(__file__).resolve().parent
SERVER_DIR = PORTAL_DIR.parent
MODULES_DIR = SERVER_DIR.parent
IA_DIR = MODULES_DIR.parent
WORKSPACE = IA_DIR.parent
STATIC_DIR = PORTAL_DIR / "static"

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
    {"name": "Taller", "port": 4442, "url": "http://127.0.0.1:4442"},
    {"name": "Studio", "port": 4443, "url": "http://127.0.0.1:4443"},
    {"name": "Llama / Inferencia", "port": 4444, "url": "http://127.0.0.1:4444"},
    {"name": "Infinity / Cerebro", "port": 4445, "url": "http://127.0.0.1:4445"},
    {"name": "Media", "port": 4447, "url": "http://127.0.0.1:4447"},
    {"name": "Seguridad", "port": 4448, "url": "http://127.0.0.1:4448"},
    {"name": "Sistema", "port": 4449, "url": "http://127.0.0.1:4449"},
    {"name": "Archivos", "port": 4450, "url": "http://127.0.0.1:4450"},
    {"name": "Cliente / Catálogo MCP", "port": 4451, "url": "http://127.0.0.1:4451"},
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
        "applications": applications,
        "services": PORTS,
        "counts": {
            "repositories": len(repositories),
            "projects": len(projects),
            "applications": len(applications),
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


@app.get("/api/catalog")
def catalog(q: str = Query(default="", max_length=120)):
    data = _scan()
    needle = q.strip().lower()
    if needle:
        for key in ("repositories", "projects", "applications"):
            data[key] = [
                item for item in data[key]
                if needle in item["name"].lower() or needle in item["path"].lower()
            ]
        data["counts"] = {key: len(data[key]) for key in ("repositories", "projects", "applications")}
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
