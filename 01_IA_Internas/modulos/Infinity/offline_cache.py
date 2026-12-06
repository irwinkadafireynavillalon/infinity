"""Caché offline por módulo/categoría con cuota predeterminada de 200 MiB."""
from __future__ import annotations

import hashlib
import json
import os
import re
import tempfile
import time
from pathlib import Path

DEFAULT_QUOTA_BYTES = 200 * 1024 * 1024
KEY_RE = re.compile(r"^[A-Za-z0-9][A-Za-z0-9_.-]{0,79}$")
CACHE_ROOT = Path(os.getenv("INFINITY_CACHE_DIR", Path.home() / ".cache" / "infinity" / "offline")).expanduser()


def _key(value: str, label: str) -> str:
    value = str(value or "").strip()
    if not KEY_RE.fullmatch(value) or value in {".", ".."}:
        raise ValueError(f"{label} no válido.")
    return value


def _directory(module: str, category: str, root: Path | None = None) -> Path:
    base = (root or CACHE_ROOT).expanduser().resolve()
    target = (base / _key(module, "Módulo") / _key(category, "Categoría")).resolve()
    if base not in target.parents:
        raise ValueError("La ruta de caché sale del directorio permitido.")
    return target


def _usage(folder: Path) -> int:
    if not folder.is_dir():
        return 0
    return sum(p.stat().st_size for p in folder.rglob("*") if p.is_file() and not p.is_symlink())


def put_bytes(
    module: str,
    category: str,
    name: str,
    content: bytes,
    *,
    quota_bytes: int = DEFAULT_QUOTA_BYTES,
    root: Path | None = None,
) -> dict:
    """Guarda un recurso local de forma atómica respetando la cuota de su carpeta."""
    filename = _key(name, "Nombre de archivo")
    if not isinstance(content, bytes):
        raise TypeError("content debe ser bytes.")
    if quota_bytes <= 0:
        raise ValueError("La cuota debe ser mayor que cero.")
    module_key = _key(module, "Módulo")
    folder = _directory(module_key, category, root)
    folder.mkdir(parents=True, exist_ok=True)
    destination = folder / filename
    if destination.is_symlink():
        raise ValueError("No se permiten enlaces simbólicos en la caché.")
    module_root = folder.parent
    current = _usage(module_root)
    previous = destination.stat().st_size if destination.is_file() else 0
    metadata_path = folder / (filename + ".cache.json")
    if metadata_path.is_symlink():
        raise ValueError("No se permiten enlaces simbólicos para metadatos.")
    previous_metadata = metadata_path.stat().st_size if metadata_path.is_file() else 0
    digest = hashlib.sha256(content).hexdigest()
    metadata = {
        "name": filename,
        "size_bytes": len(content),
        "sha256": digest,
        "stored_at": time.time(),
        "module": module,
        "category": category,
    }
    metadata_text = json.dumps(metadata, ensure_ascii=False, indent=2) + "\n"
    projected = current - previous - previous_metadata + len(content) + len(metadata_text.encode("utf-8"))
    if projected > quota_bytes:
        raise OSError(f"Cuota excedida: {projected} > {quota_bytes} bytes.")
    fd, temporary = tempfile.mkstemp(prefix=filename + ".", suffix=".tmp", dir=str(folder))
    meta_fd, meta_temporary = tempfile.mkstemp(prefix=filename + ".meta.", suffix=".tmp", dir=str(folder))
    try:
        with os.fdopen(fd, "wb") as stream:
            stream.write(content)
            stream.flush()
            os.fsync(stream.fileno())
        with os.fdopen(meta_fd, "w", encoding="utf-8") as stream:
            stream.write(metadata_text)
            stream.flush()
            os.fsync(stream.fileno())
        os.replace(temporary, destination)
        os.replace(meta_temporary, metadata_path)
    finally:
        for temporary_path in (temporary, meta_temporary):
            try:
                os.unlink(temporary_path)
            except FileNotFoundError:
                pass
    return {**metadata, "used_bytes": _usage(module_root), "quota_bytes": quota_bytes}


def get_bytes(module: str, category: str, name: str, *, root: Path | None = None) -> bytes:
    filename = _key(name, "Nombre de archivo")
    path = _directory(module, category, root) / filename
    if path.is_symlink() or not path.is_file():
        raise FileNotFoundError(filename)
    return path.read_bytes()


def search_cache(module: str, query: str, *, limit: int = 40, root: Path | None = None) -> dict:
    """Busca en texto guardado localmente, sin acceso de red."""
    module_key = _key(module, "Módulo")
    term = str(query or "").strip().lower()
    if not term:
        raise ValueError("La búsqueda no puede estar vacía.")
    limit = max(1, min(int(limit), 200))
    base = (root or CACHE_ROOT).expanduser().resolve() / module_key
    results = []
    if base.is_dir() and not base.is_symlink():
        for path in sorted(base.rglob("*.txt")):
            if path.is_symlink() or not path.is_file():
                continue
            try:
                if base not in path.resolve().parents:
                    continue
                for line_no, line in enumerate(path.read_text(encoding="utf-8", errors="replace").splitlines(), 1):
                    if term in line.lower():
                        results.append({"file": path.name, "category": path.parent.name, "line": line_no, "text": line[:500]})
                        if len(results) >= limit:
                            return {"module": module_key, "query": term, "results": results}
            except OSError:
                continue
    return {"module": module_key, "query": term, "results": results}


def cache_status(*, root: Path | None = None, quota_bytes: int = DEFAULT_QUOTA_BYTES) -> dict:
    """Reporta categorías y cuota combinada por módulo."""
    base = (root or CACHE_ROOT).expanduser().resolve()
    folders = []
    modules = []
    if base.is_dir():
        for module_dir in sorted(p for p in base.iterdir() if p.is_dir() and not p.is_symlink()):
            module_used = _usage(module_dir)
            modules.append({"module": module_dir.name, "used_bytes": module_used,
                "quota_bytes": quota_bytes, "remaining_bytes": max(0, quota_bytes - module_used),
                "over_quota": module_used > quota_bytes})
            for category_dir in sorted(p for p in module_dir.iterdir() if p.is_dir() and not p.is_symlink()):
                used = _usage(category_dir)
                folders.append({"module": module_dir.name, "category": category_dir.name,
                                "used_bytes": used, "module_quota_bytes": quota_bytes})
    return {"root": str(base), "quota_bytes_per_module": quota_bytes,
        "modules": modules, "module_count": len(modules), "folders": folders,
        "folder_count": len(folders), "used_bytes": sum(item["used_bytes"] for item in modules)}
