"""Runtime de herramientas locales para el cerebro de Infinity.

Los adaptadores son explícitos y allowlisted. No ejecuta shell arbitrario ni
importa scripts descubiertos por el inventario. Cada invocación pasa por el
supervisor y deja evidencia verificable.
"""
from __future__ import annotations

import hashlib
import json
import os
import re
import time
from urllib.parse import quote
from dataclasses import asdict
from pathlib import Path
from typing import Any, Callable

import httpx

from .capability_inventory import module_inventory
from .evidence_store import EvidenceStore, redact
from .offline_cache import CACHE_ROOT, cache_status, get_bytes, put_bytes
from .tools.cache_inventory import inventory as inventory_cache
from .registry import MODULES_ROOT, service_url
from .task_supervisor import Verification, run_supervised
from .service_manager import all_status, start as start_service, status as service_status
from .learning_store import LearningStore
from .model_registry import model_inventory, select_model_for_prompt


def _ensure_service(service_id: str) -> dict:
    current = service_status(service_id)
    if current.get("status") in {"available", "degraded", "starting"}:
        return current
    started = start_service(service_id)
    if started.get("status") not in {"started", "already_running", "starting"}:
        raise RuntimeError(started.get("detail") or f"No se pudo iniciar el servicio {service_id}: {started.get('status')}")
    return started


def _get_json(service_id: str, path: str, *, timeout: float = 15.0) -> dict:
    _ensure_service(service_id)
    response = httpx.get(service_url(service_id, path), timeout=timeout)
    response.raise_for_status()
    data = response.json()
    if not isinstance(data, dict):
        raise ValueError(f"{service_id}{path} no devolvió un objeto JSON.")
    return data


def _post_json(service_id: str, path: str, payload: dict, *, timeout: float = 300.0) -> dict:
    _ensure_service(service_id)
    response = httpx.post(service_url(service_id, path), json=payload, timeout=timeout)
    response.raise_for_status()
    data = response.json()
    if not isinstance(data, dict):
        raise ValueError(f"{service_id}{path} no devolvió un objeto JSON.")
    return data


def _workspace_search(query: str, limit: int = 8) -> list[dict]:
    terms = [part.casefold() for part in re.findall(r"[\w.-]{3,}", query)[:8]]
    if not terms:
        return []
    hits = []
    scanned = 0
    for suffix in ("*.md", "*.py", "*.sh", "*.json", "*.js", "*.html"):
        for path in MODULES_ROOT.rglob(suffix):
            if any(part in path.parts for part in (".git", "__pycache__", "node_modules", "build", "outputs", "logs")):
                continue
            if path.is_symlink() or not path.is_file() or path.stat().st_size > 750_000:
                continue
            scanned += 1
            if scanned > 1800:
                break
            try:
                content = path.read_text(encoding="utf-8", errors="ignore")
            except OSError:
                continue
            lowered = content.casefold()
            score = sum(lowered.count(term) for term in terms)
            if score:
                position = min((lowered.find(term) for term in terms if lowered.find(term) >= 0), default=0)
                hits.append({
                    "path": path.relative_to(MODULES_ROOT).as_posix(),
                    "score": score,
                    "snippet": content[max(0, position - 100):position + 280].replace("\n", " "),
                })
        if scanned > 1800:
            break
    hits.sort(key=lambda item: item["score"], reverse=True)
    return hits[:max(1, min(int(limit), 20))]


def _inspect_apk_file(raw_path: str) -> dict:
    """Lee metadatos APK reales usando aapt en Taller; nunca instala ni ejecuta el paquete."""
    raw = str(raw_path or "").strip()
    if not raw or "\x00" in raw:
        raise ValueError("Indica una ruta APK válida.")
    candidate = Path(raw).expanduser()
    resolved = candidate.resolve(strict=True)
    if not resolved.is_file() or resolved.suffix.casefold() != ".apk":
        raise ValueError("La ruta debe apuntar a un archivo .apk.")
    allowed = [MODULES_ROOT.resolve()]
    shared_download = Path.home() / "storage" / "shared" / "Download"
    if shared_download.exists():
        allowed.append(shared_download.resolve())
    if not any(resolved == root or root in resolved.parents for root in allowed):
        raise PermissionError("La APK debe estar en el workspace o en Download compartido.")
    size = resolved.stat().st_size
    if size <= 0 or size > 256 * 1024 * 1024:
        raise ValueError("La APK debe medir entre 1 byte y 256 MiB.")
    _ensure_service("taller")
    with resolved.open("rb") as stream:
        response = httpx.post(
            service_url("taller", "/apk/inspect"),
            files={"apk": (resolved.name, stream, "application/vnd.android.package-archive")},
            timeout=90.0,
        )
    response.raise_for_status()
    result = response.json()
    if not isinstance(result, dict) or not result.get("package") or not re.fullmatch(r"[a-f0-9]{64}", str(result.get("sha256", ""))):
        raise ValueError("Taller no devolvió metadatos y SHA-256 válidos.")
    return result


def _read_workspace_file(relative: str) -> dict:
    raw = str(relative or "").strip()
    if not raw or "\x00" in raw:
        raise ValueError("Ruta de archivo vacía o no válida.")
    candidate = MODULES_ROOT / raw
    cursor = MODULES_ROOT
    for part in Path(raw).parts:
        cursor = cursor / part
        if cursor.is_symlink():
            raise ValueError("No se permiten enlaces simbólicos.")
    resolved = candidate.resolve()
    if MODULES_ROOT.resolve() not in resolved.parents or not resolved.is_file():
        raise FileNotFoundError("El archivo no existe dentro del workspace de Infinity.")
    if (resolved.name.casefold().startswith(".env") or any(token in resolved.name.casefold() for token in ("secret", "credential", "token", "private_key")) or resolved.suffix.casefold() in {".pem", ".key", ".p12", ".pfx"} or resolved.name.casefold() in {"id_rsa", "id_ed25519"}):
        raise PermissionError("Este tipo de archivo sensible no se expone al runtime.")
    if resolved.stat().st_size > 250_000:
        raise ValueError("El archivo supera el límite de lectura de 250 KiB.")
    content = redact(resolved.read_text(encoding="utf-8"))
    return {
        "path": resolved.relative_to(MODULES_ROOT).as_posix(),
        "content": content,
        "size_bytes": len(content.encode("utf-8")),
        "sha256": hashlib.sha256(content.encode("utf-8")).hexdigest(),
    }


def _verify_workspace_sha256(relative: str, expected: str, root: str = "workspace") -> dict:
    """Calcula y compara SHA-256 dentro del workspace o del almacenamiento compartido autorizado."""
    raw = str(relative or "").strip()
    wanted = str(expected or "").strip().lower()
    root_id = str(root or "workspace").strip().lower()
    if not raw or "\x00" in raw:
        raise ValueError("Ruta de archivo vacía o no válida.")
    if not re.fullmatch(r"[a-f0-9]{64}", wanted):
        raise ValueError("El SHA-256 esperado debe contener exactamente 64 caracteres hexadecimales.")
    if root_id == "workspace":
        allowed_root = MODULES_ROOT.resolve()
    elif root_id == "shared":
        allowed_root = (Path.home() / "storage" / "shared").resolve()
        if not allowed_root.is_dir():
            raise FileNotFoundError("El almacenamiento compartido de Android no está disponible.")
    else:
        raise ValueError("La raíz debe ser workspace o shared.")
    relative_path = Path(raw)
    if relative_path.is_absolute() or any(part in {"", ".", ".."} for part in relative_path.parts):
        raise ValueError("La ruta debe ser relativa y no puede subir fuera de su raíz.")
    candidate = allowed_root / relative_path
    cursor = allowed_root
    for part in relative_path.parts:
        cursor = cursor / part
        if cursor.is_symlink():
            raise ValueError("No se permiten enlaces simbólicos dentro de la ruta.")
    resolved = candidate.resolve()
    if allowed_root not in resolved.parents or not resolved.is_file():
        raise FileNotFoundError("El archivo no existe dentro de la raíz autorizada.")
    lowered_parts = [part.casefold() for part in resolved.relative_to(allowed_root).parts]
    if any(part.startswith(".env") or any(word in part for word in ("secret", "credential", "token", "private_key")) for part in lowered_parts) or resolved.suffix.casefold() in {".pem", ".key", ".p12", ".pfx"}:
        raise PermissionError("Este tipo de archivo sensible no se expone al runtime.")
    if resolved.stat().st_size > 2 * 1024 * 1024 * 1024:
        raise ValueError("El archivo supera el límite de verificación de 2 GiB.")
    digest = hashlib.sha256()
    size = 0
    with resolved.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            size += len(chunk)
            digest.update(chunk)
    actual = digest.hexdigest()
    return {
        "root": root_id,
        "path": resolved.relative_to(allowed_root).as_posix(),
        "size_bytes": size,
        "sha256": actual,
        "expected_sha256": wanted,
        "matches": actual == wanted,
        "status": "verified" if actual == wanted else "mismatch",
    }


def _cache_workspace_file(arguments: dict) -> dict:
    relative = str(arguments.get("path") or "").strip()
    if not relative or "\x00" in relative:
        raise ValueError("Ruta de origen no válida.")
    source = MODULES_ROOT / relative
    if source.is_symlink():
        raise ValueError("No se permiten enlaces simbólicos.")
    resolved = source.resolve()
    if MODULES_ROOT.resolve() not in resolved.parents or not resolved.is_file():
        raise FileNotFoundError("El archivo no existe dentro del workspace.")
    lowered = resolved.name.casefold()
    if lowered.startswith(".env") or any(word in lowered for word in ("secret", "credential", "token", "private_key")):
        raise PermissionError("No se almacenan archivos de credenciales.")
    module = str(arguments.get("module") or "infinity")
    category = str(arguments.get("category") or "documents")
    name = str(arguments.get("name") or resolved.name)
    if resolved.stat().st_size > 25 * 1024 * 1024:
        raise ValueError("La herramienta de caché acepta recursos de hasta 25 MiB por archivo; los modelos GGUF permanecen en su carpeta local.")
    content = resolved.read_bytes()
    return put_bytes(module, category, name, content)


def _read_cached_resource(arguments: dict) -> dict:
    module = str(arguments.get("module") or "infinity")
    category = str(arguments.get("category") or "documents")
    name = str(arguments.get("name") or "")
    content = get_bytes(module, category, name)
    digest = hashlib.sha256(content).hexdigest()
    result = {"module": module, "category": category, "name": name,
              "size_bytes": len(content), "sha256": digest, "content_available": False}
    if len(content) <= 200_000:
        try:
            result["content"] = content.decode("utf-8")
            result["content_available"] = True
        except UnicodeDecodeError:
            pass
    return result


def _memory_search(query: str, limit: int = 5) -> dict:
    from modulos.Memoria.memory import search
    return {"results": search(str(query), limit=max(1, min(int(limit), 20)))}


def _memory_vector_stats() -> dict:
    from modulos.Memoria.vector_store.store import stats
    return stats()


def _memory_vector_list(limit: int = 50) -> list[dict]:
    from modulos.Memoria.vector_store.store import list_vectors
    return list_vectors(max(1, min(int(limit), 500)))


def _constructor_context(prompt: str) -> dict:
    from .constructor_engine import build_constructor_context
    return build_constructor_context(str(prompt))


def _tool_specs(learning_store: LearningStore) -> dict[str, dict[str, Any]]:
    return {
        "system.capabilities": {
            "module": "Infinity", "description": "Inventario real de módulos y herramientas locales.",
            "input": {}, "handler": lambda args: module_inventory(),
        },
        "system.services": {
            "module": "Infinity", "description": "Estado observado de todos los servicios y puertos registrados.",
            "input": {}, "handler": lambda args: {"services": all_status()},
        },
        "quality.inventory": {
            "module": "Infinity", "description": "Inventario central de Ruff, ShellCheck, Semgrep, Trivy, Pytest, pre-commit, Ansible y Prometheus.",
            "input": {}, "handler": lambda args: __import__("modulos.Infinity.tools.quality_tools", fromlist=["inventory"]).inventory(),
        },
        "quality.run": {
            "module": "Infinity", "description": "Ejecuta un chequeo de calidad allowlisted, registra evidencia y reutiliza resultados sin cambios.",
            "approval_required": True,
            "input": {"tool": "id de herramienta", "path": "ruta relativa dentro del workspace", "approved": "confirmación explícita para pytest", "force": "repetir chequeo aunque exista resultado equivalente"},
            "handler": lambda args: __import__("modulos.Infinity.tools.quality_tools", fromlist=["run"]).run(
                str(args.get("tool", "")), str(args.get("path", "")),
                approved=bool(args.get("approved", False)), force=bool(args.get("force", False))),
        },
        "offline.cache_file": {
            "module": "Infinity", "description": "Guarda una copia local de un archivo no sensible en una carpeta offline con cuota independiente de 200 MiB.",
            "approval_required": True,
            "input": {"path": "ruta relativa", "module": "id del módulo", "category": "categoría", "name": "nombre opcional"},
            "handler": lambda args: _cache_workspace_file(args),
        },
        "offline.read_cached": {
            "module": "Infinity", "description": "Recupera metadatos y texto pequeño de un recurso previamente almacenado offline.",
            "input": {"module": "id del módulo", "category": "categoría", "name": "nombre"},
            "handler": lambda args: _read_cached_resource(args),
        },
        "system.offline_cache": {
            "module": "Infinity", "description": "Uso y cuota de caché offline por módulo/categoría.",
            "input": {}, "handler": lambda args: cache_status(),
        },
        "system.cache_inventory": {
            "module": "Infinity", "description": "Resume archivos de la caché offline registrada (extensiones/tamaños, máximo 20000); nunca lee contenido ni extrae archivos.",
            "input": {}, "handler": lambda args: _offline_cache_inventory(),
        },
        "workspace.search": {
            "module": "Archivos", "description": "Busca texto y código en el workspace local.",
            "input": {"query": "string", "limit": "integer opcional"},
            "handler": lambda args: {"results": _workspace_search(str(args.get("query", "")), args.get("limit", 8))},
        },
        "workspace.read_file": {
            "module": "Archivos", "description": "Lee un archivo no sensible dentro del workspace, con límite de tamaño.",
            "input": {"path": "ruta relativa"},
            "handler": lambda args: _read_workspace_file(str(args.get("path", ""))),
        },
        "files.verify_sha256": {
            "module": "Archivos", "description": "Calcula SHA-256 y lo compara con el valor esperado para un archivo del workspace, con evidencia local.",
            "input": {"path": "ruta relativa", "root": "workspace o shared", "expected_sha256": "64 caracteres hexadecimales"},
            "handler": lambda args: _verify_workspace_sha256(
                str(args.get("path", "")), str(args.get("expected_sha256", "")), str(args.get("root", "workspace"))
            ),
        },
        "memory.search": {
            "module": "Memoria", "description": "Busca recuerdos y documentos indexados localmente.",
            "input": {"query": "string", "limit": "integer opcional"},
            "handler": lambda args: _memory_search(str(args.get("query", "")), args.get("limit", 5)),
        },
        "constructor.context": {
            "module": "Studio", "description": "Prepara contexto del repositorio, archivos y herramientas para una tarea de construcción.",
            "input": {"prompt": "descripción de la tarea"},
            "handler": lambda args: _constructor_context(str(args.get("prompt", ""))),
        },
        "studio.environment": {
            "module": "Studio", "description": "Detecta JDK, Kotlin, Gradle, Android SDK y herramientas instaladas.",
            "input": {}, "handler": lambda args: _get_json("studio", "/tools"),
        },
        "studio.projects": {
            "module": "Studio", "description": "Lista proyectos existentes en el workspace de Studio.",
            "input": {}, "handler": lambda args: _get_json("studio", "/projects"),
        },
        "studio.validate_project": {
            "module": "Studio", "description": "Valida archivos compatibles de un proyecto Studio, incluido XML Android, sin modificarlo.",
            "input": {"project": "nombre o slug del proyecto"},
            "handler": lambda args: _post_json("studio", "/tasks/run", {"task": "validate_project", "project": args.get("project", "")}),
        },
        "studio.git_status": {
            "module": "Studio", "description": "Consulta el estado Git local de un proyecto Studio sin modificar ni publicar cambios.",
            "input": {"project": "nombre o slug del proyecto"},
            "handler": lambda args: _post_json("studio", "/tasks/run", {"task": "git_status", "project": args.get("project", "")}),
        },
        "studio.create_android_app": {
            "module": "Studio", "description": "Crea un proyecto Android nuevo sin sobrescribir proyectos existentes.",
            "approval_required": True,
            "input": {"name": "nombre", "package": "com.ejemplo.app", "kotlin_code": "código Kotlin opcional"},
            "handler": lambda args: _post_json("studio", "/create-android-app", {
                key: args[key] for key in ("name", "package", "kotlin_code", "java_code") if key in args
            }),
        },
        "studio.build_android_app": {
            "module": "Studio", "description": "Compila un proyecto Studio existente y devuelve el estado real del APK.",
            "approval_required": True,
            "input": {"project": "nombre del proyecto", "timeout_seconds": "entero opcional"},
            "handler": lambda args: _post_json("studio", "/build", {
                "project": args.get("project", ""),
                "timeout_seconds": args.get("timeout_seconds", 300),
            }),
        },
        "taller.diagnostics": {
            "module": "Taller", "description": "Ejecuta diagnóstico de solo lectura de herramientas, USB, ADB y Fastboot.",
            "input": {}, "handler": lambda args: _get_json("taller", "/diagnostics"),
        },
        "taller.catalog": {
            "module": "Taller", "description": "Consulta el catálogo de herramientas y protocolos de reparación.",
            "input": {}, "handler": lambda args: _get_json("taller", "/tool-catalog"),
        },
        "taller.inspect_apk": {
            "module": "Taller", "description": "Extrae nombre, paquete, permisos y SHA-256 reales de una APK local; no la instala ni ejecuta.",
            "input": {"path": "ruta a .apk dentro del workspace o Download compartido"},
            "handler": lambda args: _inspect_apk_file(str(args.get("path", ""))),
        },
        "taller.device_details": {
            "module": "Taller", "description": "Consulta modelo, versión Android, batería y almacenamiento vía ADB autorizado.",
            "input": {"device_id": "auto o serial ADB"},
            "handler": lambda args: _get_json("taller", "/device-details?device_id=" + str(args.get("device_id", "auto"))),
        },
        "taller.device_apps": {
            "module": "Taller", "description": "Lista aplicaciones instaladas por el usuario vía ADB, sin modificarlas.",
            "input": {"device_id": "auto o serial ADB"},
            "handler": lambda args: _get_json("taller", "/device-apps?device_id=" + str(args.get("device_id", "auto"))),
        },
        "learning.stats": {
            "module": "Infinity", "description": "Métricas de fiabilidad de herramientas sin almacenar prompts.",
            "input": {"tool": "nombre opcional"}, "handler": lambda args: learning_store.stats(args.get("tool")),
        },
        "models.catalog": {
            "module": "Inferencia", "description": "Modelos GGUF instalados, roles, tamaños y compatibilidad.",
            "input": {}, "handler": lambda args: model_inventory(),
        },
        "models.recommend": {
            "module": "Inferencia", "description": "Recomienda un modelo local compatible según la tarea.",
            "input": {"prompt": "descripción de tarea"}, "handler": lambda args: _model_recommend(str(args.get("prompt", ""))),
        },
        "media.providers": {
            "module": "Media", "description": "Estado de proveedores multimedia sin revelar claves.",
            "input": {}, "handler": lambda args: _get_json("media", "/providers"),
        },
        "media.learning_profile": {
            "module": "Media", "description": "Consulta el perfil de aprendizaje del editor multimedia.",
            "input": {}, "handler": lambda args: _get_json("media", "/learning/profile"),
        },
        "media.generate_image": {
            "module": "Media", "description": "Genera una imagen con proveedores configurados o respaldo local.",
            "approval_required": True,
            "input": {"prompt": "descripción", "width": "opcional", "height": "opcional", "model": "opcional"},
            "handler": lambda args: _post_json("media", "/generate-image", {key: args[key] for key in ("prompt", "width", "height", "model") if key in args}, timeout=600),
        },
        "media.edit_image": {
            "module": "Media", "description": "Edita una imagen aportada por el usuario.",
            "approval_required": True,
            "input": {"prompt": "instrucción", "image_base64": "imagen codificada", "width": "opcional", "height": "opcional"},
            "handler": lambda args: _post_json("media", "/edit-image", {key: args[key] for key in ("prompt", "image_base64", "width", "height", "model") if key in args}, timeout=600),
        },
        "media.analyze_image": {
            "module": "Media", "description": "Analiza imagen con SmolVLM local si están disponibles modelo y proyector.",
            "input": {"prompt": "pregunta", "image_base64": "imagen codificada"},
            "handler": lambda args: _post_json("media", "/analyze-image", {key: args[key] for key in ("prompt", "image_base64") if key in args}, timeout=180),
        },
        "media.generate_video": {
            "module": "Media", "description": "Genera vídeo con Veo si está configurado o respaldo local.",
            "approval_required": True,
            "input": {"prompt": "descripción", "duration": "segundos", "image_base64": "referencia opcional"},
            "handler": lambda args: _post_json("media", "/generate-video", {key: args[key] for key in ("prompt", "duration", "image_base64", "width", "height") if key in args}, timeout=900),
        },
        "media.edit_video": {
            "module": "Media", "description": "Edita vídeo cargado o genera una variante desde imagen de referencia.",
            "approval_required": True,
            "input": {"prompt": "instrucción", "video_base64": "vídeo codificado", "video_filename": "nombre", "duration": "segundos"},
            "handler": lambda args: _post_json("media", "/edit-video", {key: args[key] for key in ("prompt", "video_base64", "video_filename", "duration", "image_base64", "width", "height") if key in args}, timeout=900),
        },
        "estudios.sessions": {
            "module": "Estudios", "description": "Lista sesiones de aprendizaje guardadas localmente.",
            "input": {}, "handler": lambda args: _get_json("estudios", "/sessions"),
        },
        "estudios.create_session": {
            "module": "Estudios", "description": "Crea una sesión académica con materia y objetivo.",
            "approval_required": True,
            "input": {"title": "título", "subject": "materia", "goal": "objetivo"},
            "handler": lambda args: _post_json("estudios", "/sessions", {key: args[key] for key in ("title", "subject", "goal") if key in args}),
        },
        "estudios.session_detail": {
            "module": "Estudios", "description": "Recupera notas y detalle de una sesión.",
            "input": {"session_id": "id de sesión"},
            "handler": lambda args: _get_json("estudios", "/sessions/" + str(args.get("session_id") or "")),
        },
        "estudios.add_note": {
            "module": "Estudios", "description": "Guarda un apunte en una sesión.",
            "approval_required": True,
            "input": {"session_id": "id", "content": "apunte", "role": "tipo"},
            "handler": lambda args: _post_json("estudios", "/sessions/" + str(args.get("session_id") or "") + "/notes", {key: args[key] for key in ("content", "role") if key in args}),
        },
        "estudios.complete_session": {
            "module": "Estudios", "description": "Marca una sesión académica como completada.",
            "approval_required": True,
            "input": {"session_id": "id"},
            "handler": lambda args: _post_json("estudios", "/sessions/" + str(args.get("session_id") or "") + "/complete", {}),
        },
        "estudios.tutor_ask": {
            "module": "Estudios", "description": "Consulta al tutor IA local con reglas de aprendizaje.",
            "input": {"question": "pregunta", "session_id": "id opcional", "context": "contexto opcional", "model": "auto o modelo GGUF"},
            "handler": lambda args: _post_json("estudios", "/tutor/ask", {key: args[key] for key in ("question", "session_id", "context", "model") if key in args}, timeout=180),
        },
        "estudios.tutor_plan": {
            "module": "Estudios", "description": "Genera un plan de estudio con el modelo local.",
            "input": {"question": "materia/objetivo", "session_id": "id opcional", "context": "contexto opcional"},
            "handler": lambda args: _post_json("estudios", "/tutor/plan", {key: args[key] for key in ("question", "session_id", "context", "model") if key in args}, timeout=180),
        },
        "estudios.progress": {
            "module": "Estudios", "description": "Consulta sesiones, materias y apuntes acumulados.",
            "input": {}, "handler": lambda args: _get_json("estudios", "/progress"),
        },
        "estudios.rules": {
            "module": "Estudios", "description": "Lista reglas de aprendizaje activas.",
            "input": {}, "handler": lambda args: _get_json("estudios", "/rules"),
        },
        "estudios.add_rule": {
            "module": "Estudios", "description": "Añade una regla personal de estudio.",
            "approval_required": True,
            "input": {"title": "título", "body": "instrucción"},
            "handler": lambda args: _post_json("estudios", "/rules", {key: args[key] for key in ("title", "body") if key in args}),
        },
        "estudios.models": {
            "module": "Estudios", "description": "Lista modelos locales disponibles para estudiar.",
            "input": {}, "handler": lambda args: _get_json("estudios", "/models"),
        },
        "estudios.offline_cache": {
            "module": "Estudios", "description": "Consulta caché offline y cuota por módulo/categoría.",
            "input": {}, "handler": lambda args: _get_json("estudios", "/offline-cache"),
        },
        "voice.capabilities": {
            "module": "Voz", "description": "Consulta contratos de transcripción, WebSocket y síntesis de voz.",
            "input": {}, "handler": lambda args: _get_json("infinity", "/voice/capabilities"),
        },
        "voice.transcribe": {
            "module": "Voz", "description": "Transcribe audio aportado por el usuario mediante el servicio principal.",
            "input": {"audio_base64": "audio codificado", "extension": "formato", "language": "idioma"},
            "handler": lambda args: _post_json("infinity", "/voice/transcribe", {key: args[key] for key in ("audio_base64", "extension", "language") if key in args}, timeout=180),
        },
        "agent.autonomous_task": {
            "module": "Infinity", "description": "Planifica y ejecuta tareas de varios pasos con herramientas registradas y evidencia por paso.",
            "input": {"goal": "objetivo completo del usuario"},
            "handler": lambda args: {"status": "error", "detail": "El planificador requiere AgentToolRuntime."},
        },
        "studio.tools": {
            "module": "Studio", "description": "Comprueba las herramientas de desarrollo realmente instaladas.",
            "input": {}, "handler": lambda args: _get_json("studio", "/tools"),
        },
        "studio.tool_catalog": {
            "module": "Studio", "description": "Inventario completo de herramientas y fuentes KDF disponibles en Studio.",
            "input": {}, "handler": lambda args: _get_json("studio", "/tool-catalog"),
        },
        "studio.project_files": {
            "module": "Studio", "description": "Lista los archivos de un proyecto creado en Studio.",
            "input": {"project": "nombre o slug del proyecto"},
            "handler": lambda args: _get_json("studio", "/project-files/" + quote(str(args.get("project") or ""), safe="")),
        },
        "studio.read_project_file": {
            "module": "Studio", "description": "Lee un archivo de un proyecto Studio respetando sus rutas permitidas.",
            "input": {"project": "nombre o slug", "path": "ruta relativa del archivo"},
            "handler": lambda args: _get_json("studio", "/project-file/" + quote(str(args.get("project") or ""), safe="") + "?path=" + quote(str(args.get("path") or ""), safe="/")),
        },
        "studio.write_project_file": {
            "module": "Studio", "description": "Escribe un archivo dentro de un proyecto Studio; el servidor valida sintaxis y crea copia de seguridad.",
            "approval_required": True,
            "input": {"project": "nombre o slug", "path": "ruta relativa", "content": "contenido UTF-8"},
            "handler": lambda args: _post_json("studio", "/project-file", {
                "project": args.get("project"), "path": args.get("path"),
                "content": args.get("content"), "confirm": True,
            }),
        },
        "taller.inspect_payload": {
            "module": "Taller", "description": "Inspecciona en modo de solo lectura el encabezado CrAU de un payload.bin o ZIP OTA sin extraer particiones.",
            "input": {"path": "ruta relativa", "root": "workspace o shared"},
            "handler": lambda args: _inspect_ota_payload(str(args.get("path", "")), str(args.get("root", "workspace"))),
        },
        "taller.cache_preview": {
            "module": "Taller", "description": "Mide el tamaño de cachés conocidas de Termux sin borrar archivos.",
            "input": {}, "handler": lambda args: _get_json("taller", "/maintenance/preview?action=clean"),
        },
        "taller.trim_status": {
            "module": "Taller", "description": "Comprueba si existe la herramienta TRIM pero no la ejecuta ni modifica almacenamiento.",
            "input": {}, "handler": lambda args: _get_json("taller", "/maintenance/preview?action=trim"),
        },
        "taller.memory_status": {
            "module": "Taller", "description": "Consulta MemAvailable y swap de /proc/meminfo; no termina procesos.",
            "input": {}, "handler": lambda args: _get_json("taller", "/maintenance/preview?action=boost"),
        },
        "taller.tools": {
            "module": "Taller", "description": "Comprueba disponibilidad real de ADB, Fastboot, USB, Python y herramientas multimedia.",
            "input": {}, "handler": lambda args: _get_json("taller", "/tools"),
        },
        "taller.devices": {
            "module": "Taller", "description": "Ejecuta inventario de dispositivos conectados en modo de solo lectura.",
            "input": {}, "handler": lambda args: _get_json("taller", "/devices"),
        },
        "automation.list": {
            "module": "Sistema", "description": "Lista automatizaciones disponibles sin ejecutarlas.",
            "input": {}, "handler": lambda args: _automation_list(),
        },
        "security.snapshot": {
            "module": "Seguridad", "description": "Consulta métricas, eventos y postura de observabilidad en modo de solo lectura.",
            "input": {}, "handler": lambda args: _get_json("security", "/snapshot"),
        },
        "security.network": {
            "module": "Seguridad", "description": "Audita interfaces, rutas, DNS, VPN y Wi-Fi en modo de solo lectura.",
            "input": {}, "handler": lambda args: _get_json("security", "/network"),
        },
        "security.audit_url": {
            "module": "Seguridad", "description": "Analiza localmente una URL HTTP/HTTPS, normaliza parámetros de seguimiento y marca señales visibles. No abre el destino ni consulta la red.",
            "input": {"url": "URL HTTP o HTTPS"},
            "handler": lambda args: _post_json("security", "/url/audit", {"url": args.get("url", "")}),
        },
        "security.tool_inventory": {
            "module": "Seguridad", "description": "Consulta el inventario y las referencias de herramientas de Seguridad.",
            "input": {}, "handler": lambda args: _get_json("security", "/tool-inventory"),
        },
        "system.tasks": {
            "module": "Sistema", "description": "Lista automatizaciones disponibles en Sistema.",
            "input": {}, "handler": lambda args: _get_json("system", "/tasks"),
        },
        "system.task_plan": {
            "module": "Sistema", "description": "Previsualiza alcance y token de una automatización sin ejecutarla.",
            "input": {"task_id": "identificador exacto de la tarea"},
            "handler": lambda args: _get_json("system", "/tasks/" + quote(str(args.get("task_id") or ""), safe="") + "/plan"),
        },
        "system.run_task": {
            "module": "Sistema", "description": "Ejecuta una automatización después de revisar su plan y confirmar el token vigente.",
            "input": {"task_id": "identificador exacto", "plan_token": "token devuelto por system.task_plan"},
            "approval_required": True,
            "handler": lambda args: _post_json("system", "/tasks/" + quote(str(args.get("task_id") or ""), safe="") + "/run", {
                "confirm": True, "plan_token": args.get("plan_token"),
            }, timeout=1200),
        },
        "system.resources": {
            "module": "Sistema", "description": "Consulta memoria, almacenamiento y batería disponibles en el dispositivo.",
            "input": {}, "handler": lambda args: _get_json("system", "/resources"),
        },
        "system.apps": {
            "module": "Sistema", "description": "Lista aplicaciones Android con paginación y filtros de solo lectura.",
            "input": {"category": "all, system, user, disabled o hidden", "device_id": "auto o serial autorizado", "offset": "entero opcional", "limit": "1 a 500"},
            "handler": lambda args: _get_json("system", "/apps?category=" + quote(str(args.get("category") or "all"), safe="") +
                "&device_id=" + quote(str(args.get("device_id") or "auto"), safe="") +
                "&offset=" + str(max(0, int(args.get("offset", 0)))) +
                "&limit=" + str(max(1, min(500, int(args.get("limit", 200)))))),
        },
        "system.uninstall_user_app": {
            "module": "Sistema", "description": "Desinstala una app de usuario del dispositivo ADB autorizado; nunca paquetes del sistema.",
            "input": {"package": "identificador exacto de paquete", "device_id": "auto o serial ADB autorizado"},
            "approval_required": True,
            "handler": lambda args: _post_json("system", "/apps/uninstall", {
                "package": args.get("package", ""), "device_id": args.get("device_id", "auto"), "confirm": True,
            }, timeout=60),
        },
        "files.browse": {
            "module": "Archivos", "description": "Explora carpetas dentro de la raíz autorizada de Archivos.",
            "input": {"path": "ruta relativa opcional"},
            "handler": lambda args: _get_json("files", "/browse?path=" + quote(str(args.get("path") or ""), safe="/")),
        },
        "files.read": {
            "module": "Archivos", "description": "Lee una vista previa de texto de hasta 1 MiB dentro de la raíz autorizada.",
            "input": {"path": "ruta relativa del archivo"},
            "handler": lambda args: _get_json("files", "/read?path=" + quote(str(args.get("path") or ""), safe="/")),
        },
        "files.create_folder": {
            "module": "Archivos", "description": "Crea una carpeta dentro de la raíz autorizada.",
            "input": {"parent": "carpeta padre relativa", "name": "nuevo nombre"},
            "approval_required": True,
            "handler": lambda args: _post_json("files", "/mkdir", {
                "parent": args.get("parent", ""), "name": args.get("name", ""), "confirm": True,
            }),
        },
        "files.rename": {
            "module": "Archivos", "description": "Renombra un elemento dentro de la raíz autorizada.",
            "input": {"path": "ruta relativa actual", "new_name": "nuevo nombre"},
            "approval_required": True,
            "handler": lambda args: _post_json("files", "/rename", {
                "path": args.get("path", ""), "new_name": args.get("new_name", ""), "confirm": True,
            }),
        },
        "files.copy": {
            "module": "Archivos", "description": "Copia archivos o carpetas dentro de la raíz autorizada.",
            "input": {"source": "ruta relativa origen", "destination": "ruta relativa destino"},
            "approval_required": True,
            "handler": lambda args: _post_json("files", "/copy", {
                "source": args.get("source", ""), "destination": args.get("destination", ""), "confirm": True,
            }),
        },
        "files.move": {
            "module": "Archivos", "description": "Mueve archivos o carpetas dentro de la raíz autorizada.",
            "input": {"source": "ruta relativa origen", "destination": "ruta relativa destino"},
            "approval_required": True,
            "handler": lambda args: _post_json("files", "/move", {
                "source": args.get("source", ""), "destination": args.get("destination", ""), "confirm": True,
            }),
        },
        "files.delete": {
            "module": "Archivos", "description": "Elimina un archivo o carpeta dentro de la raíz autorizada.",
            "input": {"path": "ruta relativa", "recursive": "booleano opcional"},
            "approval_required": True,
            "handler": lambda args: _post_json("files", "/delete", {
                "path": args.get("path", ""), "recursive": bool(args.get("recursive", False)), "confirm": True,
            }),
        },
        "files.write": {
            "module": "Archivos", "description": "Escribe texto UTF-8 con respaldo cuando reemplaza un archivo.",
            "input": {"path": "ruta relativa", "content": "texto UTF-8", "overwrite": "booleano"},
            "approval_required": True,
            "handler": lambda args: _post_json("files", "/write", {
                "path": args.get("path", ""), "content": args.get("content", ""),
                "overwrite": bool(args.get("overwrite", False)), "confirm": True,
            }),
        },
        "memory.stats": {
            "module": "Memoria", "description": "Consulta el número de documentos y el motor de memoria textual.",
            "input": {}, "handler": lambda args: _get_json("memory", "/stats"),
        },
        "memory.documents": {
            "module": "Memoria", "description": "Lista documentos guardados en la memoria textual.",
            "input": {}, "handler": lambda args: _get_json("memory", "/documents"),
        },
        "memory.add_document": {
            "module": "Memoria", "description": "Guarda un documento explícito en la memoria persistente de Infinity.",
            "input": {"id": "identificador único del documento", "content": "contenido de hasta 20.000 caracteres"},
            "approval_required": True,
            "handler": lambda args: _post_json("memory", "/documents", {
                "id": args.get("id", ""), "content": args.get("content", ""),
            }),
        },
        "memory.vector_stats": {
            "module": "Memoria", "description": "Consulta dimensiones, cantidad y tamaño de la base vectorial.",
            "input": {}, "handler": lambda args: _memory_vector_stats(),
        },
        "memory.vectors": {
            "module": "Memoria", "description": "Lista metadatos de vectores guardados sin recalcular embeddings.",
            "input": {"limit": "1 a 500"},
            "handler": lambda args: {"vectors": _memory_vector_list(args.get("limit", 50))},
        },
        "inference.status": {
            "module": "Inferencia", "description": "Consulta el estado del backend de inferencia configurado, sin cargar modelos.",
            "input": {}, "handler": lambda args: _get_json("inference", "/health"),
        },
        "inference.models": {
            "module": "Inferencia", "description": "Consulta modelos visibles en la API de inferencia sin cargar ninguno.",
            "input": {}, "handler": lambda args: _get_json("inference", "/v1/models"),
        },
        "terminal.environment": {
            "module": "Terminal", "description": "Consulta entorno y herramientas detectadas en la Terminal compartida; no ejecuta comandos.",
            "input": {}, "handler": lambda args: _get_json("terminal", "/api/environment"),
        },
        "terminal.files": {
            "module": "Terminal", "description": "Explora archivos dentro de las raíces permitidas de Terminal, en modo de solo lectura.",
            "input": {"path": "directorio permitido opcional"},
            "handler": lambda args: _get_json("terminal", "/api/files?path=" + quote(str(args.get("path") or ""), safe="/")),
        },
        "portal.catalog": {
            "module": "Portal", "description": "Consulta el catálogo de repositorios, proyectos y artefactos del workspace.",
            "input": {"q": "filtro opcional"},
            "handler": lambda args: _get_json("portal", "/api/catalog?q=" + quote(str(args.get("q") or ""), safe="")),
        },
        "portal.services": {
            "module": "Portal", "description": "Consulta disponibilidad TCP de los servicios locales registrados en el Portal.",
            "input": {}, "handler": lambda args: _get_json("portal", "/api/services"),
        },
        "portal.apps": {
            "module": "Portal", "description": "Lista únicamente aplicaciones publicadas expresamente como listas para descargar.",
            "input": {}, "handler": lambda args: _get_json("portal", "/api/apps"),
        },
        "portal.support_categories": {
            "module": "Portal", "description": "Lista categorías disponibles para solicitudes de soporte.",
            "input": {}, "handler": lambda args: _get_json("portal", "/api/support/categories"),
        },
        "portal.support_ticket": {
            "module": "Portal", "description": "Consulta el estado de una solicitud de soporte por su identificador.",
            "input": {"ticket_id": "identificador de solicitud"},
            "handler": lambda args: _get_json("portal", "/api/support/tickets/" + quote(str(args.get("ticket_id") or ""), safe="")),
        },
        "portal.create_support_ticket": {
            "module": "Portal", "description": "Registra una solicitud de soporte con datos proporcionados expresamente.",
            "input": {"category": "categoría", "subject": "asunto", "message": "mensaje", "name": "nombre opcional", "contact": "medio de contacto opcional"},
            "approval_required": True,
            "handler": lambda args: _post_json("portal", "/api/support/tickets", {
                key: args[key] for key in ("category", "subject", "message", "name", "contact") if key in args
            }),
        },
    }


def _offline_cache_inventory() -> dict:
    if not CACHE_ROOT.exists():
        return {
            "root": str(CACHE_ROOT), "files_indexed": 0, "truncated": False,
            "total_bytes_indexed": 0, "extensions": [], "largest_files": [],
            "skipped_symlinks": 0, "content_read": False, "archive_extraction": False,
        }
    return inventory_cache(CACHE_ROOT, max_files=20000)


def _inspect_ota_payload(relative: str, root: str = "workspace") -> dict:
    from modulos.Taller.tools.ota_payload import inspect_payload_file
    return inspect_payload_file(relative, root)


def _model_recommend(prompt: str) -> dict:
    name, reason = select_model_for_prompt(prompt)
    return {"model": name, "reason": reason}


def _automation_list() -> dict:
    from modulos.Sistema.automation.engine import list_tasks
    return {"tasks": list_tasks()}


class AgentToolRuntime:
    """Ejecutor allowlisted con supervisión, refutación y bitácora por invocación."""

    def __init__(self, evidence_store: EvidenceStore | None = None, learning_store: LearningStore | None = None):
        self.evidence_store = evidence_store or EvidenceStore()
        self.learning_store = learning_store or LearningStore()
        self.specs = _tool_specs(self.learning_store)

    def list_tools(self) -> list[dict]:
        return [
            {"name": name, "module": spec["module"], "description": spec["description"],
             "input": spec["input"], "approval_required": bool(spec.get("approval_required", False)), "execution": "supervised"}
            for name, spec in self.specs.items()
        ]

    def suggest_tool(self, prompt: str) -> dict[str, Any] | None:
        """Reconoce consultas claras de solo lectura; no adivina acciones de escritura."""
        text = str(prompt or "").casefold()
        rules = [
            ("security.audit_url", ("audita esta url", "analiza esta url", "revisa seguridad de url")),
            ("models.catalog", ("qué modelos tienes", "que modelos tienes", "modelos instalados", "modelos locales disponibles")),
            ("learning.stats", ("cómo va el aprendizaje", "como va el aprendizaje", "estadísticas de herramientas", "estadisticas de herramientas", "fiabilidad de herramientas")),
            ("media.providers", ("qué proveedores de imagen", "que proveedores de imagen", "motores de imagen disponibles", "proveedores de video", "proveedores de vídeo")),
            ("media.learning_profile", ("perfil de aprendizaje de media", "aprendizaje de media", "historial de ediciones")),
            ("taller.diagnostics", ("diagnostica dispositivos", "diagnóstico de dispositivos", "diagnostico de dispositivos",
                                   "dispositivos conectados", "adb devices", "fastboot devices", "diagnostica mi teléfono",
                                   "diagnostica mi telefono")),
            ("taller.catalog", ("catálogo de taller", "catalogo de taller", "herramientas de reparación",
                                "herramientas de reparacion", "protocolos de reparación", "protocolos de reparacion")),
            ("system.services", ("estado de servicios", "servicios activos", "qué módulos están activos",
                                 "que modulos estan activos", "qué está funcionando", "que esta funcionando",
                                 "estado de los módulos", "estado de los modulos")),
            ("quality.inventory", ("herramientas de calidad", "inventario de herramientas de calidad", "qué analizadores están instalados", "que analizadores estan instalados")),
            ("system.capabilities", ("qué herramientas tienes", "que herramientas tienes", "lista tus herramientas",
                                     "inventario de módulos", "inventario de modulos", "capacidades disponibles")),
            ("system.cache_inventory", ("inventario de caché", "inventario de cache", "resume la caché offline", "resume la cache offline", "analiza la caché offline", "analiza la cache offline")),
            ("system.offline_cache", ("caché offline", "cache offline", "caché sin conexión", "cache sin conexion",
                                      "espacio de caché", "espacio de cache")),
            ("studio.environment", ("entorno de desarrollo", "herramientas de desarrollo", "android sdk instalado",
                                    "estado de studio")),
            ("studio.projects", ("lista proyectos de studio", "proyectos de studio", "proyectos creados en studio")),
            ("studio.validate_project", ("valida el proyecto de studio", "validar proyecto de studio", "revisa archivos del proyecto de studio")),
            ("studio.git_status", ("estado git del proyecto de studio", "git status del proyecto de studio", "cambios git en proyecto de studio")),
            ("studio.tool_catalog", ("catálogo de herramientas de studio", "catalogo de herramientas de studio", "inventario de studio")),
            ("studio.tools", ("herramientas instaladas de studio", "herramientas disponibles de studio")),
            ("taller.cache_preview", ("revisa cachés de termux", "revisa caches de termux", "previsualiza limpieza de caché", "previsualiza limpieza de cache")),
            ("taller.trim_status", ("comprueba trim", "estado de trim", "trim de almacenamiento")),
            ("taller.memory_status", ("estado de ram", "memoria disponible del dispositivo", "revisa memoria ram")),
            ("taller.tools", ("herramientas instaladas de taller", "herramientas disponibles de taller")),
            ("taller.devices", ("inventario de dispositivos", "dispositivos usb conectados", "listar dispositivos adb")),
            ("automation.list", ("automatizaciones disponibles", "lista de automatizaciones", "tareas automatizadas")),
        ]
        for name, phrases in rules:
            if any(phrase in text for phrase in phrases):
                return {"name": name, "arguments": {}}
        if any(phrase in text for phrase in ("ayúdame a estudiar", "ayudame a estudiar", "explícame", "explicame")):
            return {"name": "estudios.tutor_ask", "arguments": {"question": prompt}}
        session_match = re.search(r"\bcrea\s+(?:una\s+)?sesi[oó]n\s+de\s+estudio\s+de\s+([a-záéíóúñ][a-záéíóúñ 0-9_-]{1,90})", text)
        if session_match:
            subject = session_match.group(1).strip().rstrip(".!?")
            title = "Estudio de " + subject
            return {"name": "estudios.create_session", "arguments": {
                "title": title[:160], "subject": subject[:100], "goal": ("Estudiar " + subject)[:2000],
            }}
        if "plan de estudio" in text or "planificar mi estudio" in text:
            return {"name": "estudios.tutor_plan", "arguments": {"question": prompt}}
        if any(phrase in text for phrase in ("qué modelo usar para", "que modelo usar para", "recomienda un modelo para")):
            return {"name": "models.recommend", "arguments": {"prompt": prompt}}
        image_match = re.search(r"\b(?:genera|crea)\s+(?:una\s+)?imagen\s+(?:de|con)\s+(.{4,500})", text)
        if image_match:
            return {"name": "media.generate_image", "arguments": {"prompt": prompt, "width": 1024, "height": 1024}}
        video_match = re.search(r"\b(?:genera|crea)\s+(?:un\s+)?v[ií]deo\s+(?:de|con)\s+(.{4,500})", text)
        if video_match:
            return {"name": "media.generate_video", "arguments": {"prompt": prompt, "duration": 5}}
        create_match = re.search(r"\b(?:crea|créame|creame|construye|genera)\s+(?:una?\s+)?(?:app|aplicaci[oó]n|proyecto)\s+android\s+(?:llamad[oa]|con nombre)\s+([a-z0-9_-]{2,48})\b", text)
        if create_match:
            slug = re.sub(r"[^a-z0-9]+", "", create_match.group(1).casefold())[:32] or "nueva"
            return {"name": "studio.create_android_app", "arguments": {
                "name": create_match.group(1),
                "package": "com.infinity." + slug,
            }}
        validate_match = re.search(r"\b(?:valida|validar|revisa)\s+(?:el\s+)?proyecto\s+(?:de\s+)?studio\s+([a-z0-9_-]{2,64})\b", text)
        if validate_match:
            return {"name": "studio.validate_project", "arguments": {"project": validate_match.group(1)}}
        git_match = re.search(r"\b(?:estado\s+git|git\s+status)\s+(?:del\s+)?proyecto\s+(?:de\s+)?studio\s+([a-z0-9_-]{2,64})\b", text)
        if git_match:
            return {"name": "studio.git_status", "arguments": {"project": git_match.group(1)}}
        build_match = re.search(r"\b(?:compila|construye)\s+(?:el\s+)?proyecto\s+([a-z0-9_-]{2,64})\b", text)
        if build_match:
            return {"name": "studio.build_android_app", "arguments": {"project": build_match.group(1)}}
        hash_match = re.search(r"\b(?:verifica|comprueba|calcula)\s+(?:el\s+)?(?:sha[- ]?256|hash)\s+(?:(?:de|del)\s+)?(?:el\s+)?archivo\s+([a-z0-9_./-]{2,180})\s+(?:contra|con|esperado)\s+(?:(?:hash|esperado)\s+)?([a-f0-9]{64})\b", str(prompt or ""), re.I)
        if hash_match:
            file_path = hash_match.group(1)
            return {"name": "files.verify_sha256", "arguments": {
                "path": file_path, "root": "shared" if file_path.casefold().startswith("download/") else "workspace",
                "expected_sha256": hash_match.group(2),
            }}
        apk_match = re.search(r"\b(?:inspecciona|inspeccionar|analiza|revisa)\s+(?:la\s+)?apk\s+(?:de\s+|en\s+|archivo\s+)?([a-z0-9_./ -]{2,180}\.apk)", str(prompt or ""), re.I)
        if apk_match:
            return {"name": "taller.inspect_apk", "arguments": {"path": apk_match.group(1).strip().strip('"\'')}}
        payload_match = re.search(r"\b(?:inspecciona|inspeccionar|analiza|revisa)\s+(?:el\s+)?(?:payload(?:\.bin)?|ota|zip\s+ota)\s+(?:de\s+|en\s+|archivo\s+)?([a-z0-9_./-]{2,180})", str(prompt or ""), re.I)
        if payload_match:
            file_path = payload_match.group(1)
            return {"name": "taller.inspect_payload", "arguments": {
                "path": file_path, "root": "shared" if file_path.casefold().startswith("download/") else "workspace",
            }}
        read_match = re.search(r"\b(?:lee|abre|muestra)\s+(?:el\s+)?archivo\s+([a-z0-9_./-]{2,180})", text)
        if read_match:
            return {"name": "workspace.read_file", "arguments": {"path": read_match.group(1)}}
        if any(phrase in text for phrase in ("prepara contexto del constructor", "analiza el repositorio para modificar", "prepara el contexto del repositorio")):
            return {"name": "constructor.context", "arguments": {"prompt": prompt}}
        if any(phrase in text for phrase in ("busca en el repositorio", "busca en el código", "busca en el codigo",
                                              "encuentra en el proyecto", "busca dentro del workspace")):
            return {"name": "workspace.search", "arguments": {"query": prompt, "limit": 8}}
        if any(phrase in text for phrase in ("busca en mi memoria", "qué recuerdas de", "que recuerdas de",
                                              "consulta mi memoria")):
            return {"name": "memory.search", "arguments": {"query": prompt, "limit": 5}}
        return None

    def _plan_autonomous(self, goal: str) -> tuple[list[dict[str, Any]], dict[str, Any]]:
        """Genera un plan con el modelo local y valida todos los pasos contra el allowlist."""
        available = [
            {"name": name, "module": spec["module"], "description": spec["description"], "input": spec["input"]}
            for name, spec in self.specs.items()
            if name != "agent.autonomous_task" and not spec.get("approval_required", False)
        ]
        system_prompt = (
            "Eres el planificador de Infinity. Devuelve solo JSON con la forma "
            '{"steps":[{"tool":"nombre.exacto","arguments":{},"purpose":"resultado esperado"}]}. '
            "Usa solo las herramientas del catálogo, máximo 6 pasos. No inventes herramientas, "
            'no incluyas shell ni acciones destructivas. Si no puedes resolverlo, devuelve {"steps":[]}.'
        )
        try:
            model_name, model_reason = select_model_for_prompt(goal)
            response = _post_json(
                "inference",
                "/v1/chat/completions",
                {
                    "model": model_name or "auto",
                    "messages": [
                        {"role": "system", "content": system_prompt},
                        {"role": "user", "content": json.dumps({"goal": goal, "available_tools": available}, ensure_ascii=False)},
                    ],
                    "temperature": 0.1,
                    "max_tokens": 1200,
                    "stream": False,
                },
                timeout=180,
            )
            content = str(response.get("choices", [{}])[0].get("message", {}).get("content", "")).strip()
            if content.startswith("```"):
                content = content.strip("`").strip()
                if content.lower().startswith("json"):
                    content = content[4:].strip()
            start, end = content.find("{"), content.rfind("}")
            if start >= 0 and end > start:
                content = content[start:end + 1]
            decoded = json.loads(content)
            raw_steps = decoded.get("steps") if isinstance(decoded, dict) else None
            if not isinstance(raw_steps, list) or not 1 <= len(raw_steps) <= 6:
                raise ValueError("El plan local no contiene entre 1 y 6 pasos.")
            plan = []
            for index, step in enumerate(raw_steps, 1):
                if not isinstance(step, dict):
                    raise ValueError(f"El paso {index} no es un objeto.")
                name = str(step.get("tool") or "")
                if name not in self.specs or name == "agent.autonomous_task":
                    raise ValueError(f"Herramienta no permitida en el paso {index}: {name or 'vacía'}.")
                spec = self.specs[name]
                if spec.get("approval_required", False):
                    raise PermissionError(f"El paso {index} requiere aprobación: {name}.")
                arguments = step.get("arguments") or {}
                if not isinstance(arguments, dict):
                    raise ValueError(f"Argumentos inválidos en el paso {index}.")
                unknown = set(arguments) - set(spec.get("input", {}))
                if unknown:
                    raise ValueError(f"Argumentos no reconocidos para {name}: {', '.join(sorted(unknown))}.")
                plan.append({
                    "tool": name,
                    "arguments": arguments,
                    "purpose": str(step.get("purpose") or spec["description"])[:500],
                })
            return plan, {"mode": "local_model", "model": model_name, "reason": model_reason}
        except Exception as exc:
            fallback = self.suggest_tool(goal)
            if fallback and fallback.get("name") in self.specs and fallback.get("name") != "agent.autonomous_task":
                return [{
                    "tool": fallback["name"],
                    "arguments": fallback.get("arguments") or {},
                    "purpose": "Respaldo por intención reconocida.",
                }], {"mode": "single_tool_fallback", "reason": f"{type(exc).__name__}: {exc}"[:500]}
            raise RuntimeError(
                "Infinity no pudo crear un plan verificable con herramientas locales: "
                f"{type(exc).__name__}: {exc}"
            ) from exc

    def _execute_autonomous(self, arguments: dict[str, Any], parent_task_id: str) -> dict:
        goal = str(arguments.get("goal") or "").strip()
        if not goal:
            raise ValueError("Falta el objetivo de la tarea.")
        if len(goal) > 6000:
            raise ValueError("El objetivo supera 6000 caracteres.")
        plan, planner = self._plan_autonomous(goal)
        results = []
        for index, step in enumerate(plan, 1):
            result = self.execute(
                step["tool"],
                step["arguments"],
                task_id=f"{parent_task_id}-s{index}",
            )
            results.append({
                "step": index,
                "tool": step["tool"],
                "purpose": step["purpose"],
                "status": result.get("status", "needs_attention"),
                "findings": result.get("findings", []),
                "evidence": result.get("evidence", []),
                "evidence_integrity": result.get("evidence_integrity", {}),
                "result": result.get("result"),
            })
            if result.get("status") != "completed":
                break
        completed = len(results) == len(plan) and all(
            item["status"] == "completed" and item["evidence_integrity"].get("valid") is True
            for item in results
        )
        return {
            "status": "completed" if completed else "needs_attention",
            "goal": goal,
            "planner": planner,
            "planned_steps": len(plan),
            "completed_steps": sum(item["status"] == "completed" for item in results),
            "steps": results,
        }

    def execute(self, name: str, arguments: dict[str, Any] | None = None, *, task_id: str | None = None) -> dict:
        if name not in self.specs:
            raise KeyError(f"Herramienta no registrada: {name}")
        if not isinstance(arguments or {}, dict):
            raise ValueError("arguments debe ser un objeto.")
        spec = self.specs[name]
        current_task_id = task_id or os.urandom(12).hex()
        started_at = time.monotonic()
        output_holder: dict[str, Any] = {}

        def run(_description: str, _repairs: list[str]) -> dict:
            output = (self._execute_autonomous(arguments or {}, current_task_id) if name == "agent.autonomous_task" else spec["handler"](arguments or {}))
            if not isinstance(output, dict):
                raise TypeError("La herramienta debe devolver un objeto.")
            output_holder["value"] = output
            return output

        def verify(_description: str, output: Any, _attempt: int) -> Verification:
            if not isinstance(output, dict):
                return Verification(False, ["La salida no es un objeto verificable."])
            findings: list[str] = []
            evidence: list[str] = []
            if output.get("status") in {
                "error", "failed", "build_failed", "not_implemented",
                "needs_attention", "confirmation_required", "plan_changed",
                "unavailable", "partial",
            }:
                findings.append(str(output.get("detail") or output.get("hint") or output.get("status")))
            if name == "quality.inventory":
                if not isinstance(output.get("tools"), list) or output.get("installed_count", -1) < 0:
                    findings.append("El inventario de calidad no devolvió el catálogo central.")
            elif name == "quality.run":
                if output.get("status") in {"findings", "error", "timeout", "unavailable", "awaiting_approval"}:
                    findings.append(str(output.get("detail") or f"{output.get('tool')} terminó con {output.get('status')}"))
                if output.get("write_policy") != "read_only" and output.get("status") not in {"awaiting_approval", "unavailable"}:
                    findings.append("El adaptador no confirmó la política de solo lectura.")
            elif name == "system.capabilities":
                if not isinstance(output.get("modules"), list) or output.get("module_count", 0) < 1:
                    findings.append("El inventario no contiene módulos comprobables.")
            elif name == "system.services":
                services = output.get("services")
                if not isinstance(services, list) or not services:
                    findings.append("No se obtuvo una lista de servicios.")
                elif any(not item.get("id") or not item.get("status") for item in services):
                    findings.append("Hay servicios sin identificador o estado.")
            elif name == "system.offline_cache":
                if output.get("quota_bytes_per_folder") != 200 * 1024 * 1024 or not isinstance(output.get("folders"), list):
                    findings.append("La cuota o el inventario de caché no coincide con el contrato.")
            elif name == "workspace.search":
                if not isinstance(output.get("results"), list):
                    findings.append("La búsqueda no devolvió una lista de resultados.")
            elif name == "workspace.read_file":
                content = output.get("content")
                digest = hashlib.sha256(str(content).encode("utf-8")).hexdigest()
                if digest != output.get("sha256") or len(str(content).encode("utf-8")) != output.get("size_bytes"):
                    findings.append("El contenido leído no coincide con su tamaño/hash.")
            elif name == "files.verify_sha256":
                if output.get("status") not in {"verified", "mismatch"} or not re.fullmatch(r"[a-f0-9]{64}", str(output.get("sha256", ""))):
                    findings.append("La verificación no devolvió un SHA-256 válido.")
                else:
                    try:
                        if output.get("root") == "workspace":
                            artifact = MODULES_ROOT / output["path"]
                            record = self.evidence_store.record_file(current_task_id, artifact, label="sha256_check")
                            if record["details"].get("sha256") != output["sha256"]:
                                findings.append("El archivo cambió durante la verificación SHA-256.")
                            evidence.append(f"sha256={record['details']['sha256']} matches={output.get('matches')}")
                        else:
                            record = self.evidence_store.append(current_task_id, "sha256_check", {
                                "root": output.get("root"), "path": output.get("path"),
                                "size_bytes": output.get("size_bytes"), "sha256": output.get("sha256"),
                                "expected_sha256": output.get("expected_sha256"), "matches": output.get("matches"),
                            })
                            evidence.append(f"event={record['event']} sha256={output['sha256']} matches={output.get('matches')}")
                    except Exception as exc:
                        findings.append(f"No se pudo registrar evidencia del hash: {type(exc).__name__}")
            elif name == "memory.search":
                if not isinstance(output.get("results"), list):
                    findings.append("La búsqueda de memoria no devolvió resultados estructurados.")
            elif name == "offline.cache_file":
                try:
                    cached = get_bytes(output["module"], output["category"], output["name"])
                    if len(cached) != output.get("size_bytes") or hashlib.sha256(cached).hexdigest() != output.get("sha256"):
                        findings.append("La copia offline no coincide con el tamaño/hash declarado.")
                except Exception as exc:
                    findings.append(f"No se pudo leer de vuelta el recurso offline: {type(exc).__name__}")
            elif name == "offline.read_cached":
                if output.get("content_available"):
                    content = str(output.get("content", "")).encode("utf-8")
                    if hashlib.sha256(content).hexdigest() != output.get("sha256"):
                        findings.append("El recurso recuperado no coincide con su SHA-256.")
            elif name == "studio.projects":
                if not isinstance(output.get("projects"), list):
                    findings.append("Studio no devolvió el catálogo de proyectos.")
            elif name == "studio.validate_project":
                files = output.get("files")
                if output.get("task") != "validate_project" or not isinstance(files, list) or output.get("checked") != len(files):
                    findings.append("Studio no devolvió resultados de validación completos.")
                elif any(item.get("valid") is not True for item in files):
                    findings.append("El proyecto contiene archivos inválidos o sin validar; revisa el detalle de cada archivo.")
            elif name == "studio.git_status":
                if output.get("task") != "git_status" or not isinstance(output.get("status"), str):
                    findings.append("Studio no devolvió el estado Git del proyecto.")
            elif name == "studio.create_android_app":
                project = Path(str(output.get("path") or "")).expanduser()
                required = (project / "infinity-project.json", project / "settings.gradle.kts",
                            project / "app" / "src" / "main" / "AndroidManifest.xml")
                if output.get("status") != "created" or not project.is_dir() or not all(path.is_file() for path in required):
                    findings.append("El proyecto Android no contiene toda la estructura mínima requerida.")
                else:
                    for path in required:
                        record = self.evidence_store.record_file(current_task_id, path, label="studio_project")
                        evidence.append(f"{path.name} sha256={record['details']['sha256']}")
            elif name == "studio.build_android_app":
                apk = Path(str(output.get("apk_path") or "")).expanduser()
                if output.get("status") != "built" or output.get("apk_created") is not True or not apk.is_file() or apk.stat().st_size <= 0:
                    findings.append(str(output.get("hint") or "No se verificó un APK compilado y no vacío."))
                else:
                    record = self.evidence_store.record_file(current_task_id, apk, label="android_apk")
                    evidence.append(f"apk_sha256={record['details']['sha256']}")
            elif name == "models.catalog":
                if not isinstance(output.get("models"), list):
                    findings.append("El registro de modelos no devolvió una lista.")
            elif name == "models.recommend":
                if not output.get("model") or not output.get("reason"):
                    findings.append("No se pudo seleccionar un modelo compatible.")
            elif name == "learning.stats":
                if output.get("stores_prompts") is not False or not isinstance(output.get("tools"), list):
                    findings.append("El almacén de aprendizaje no cumple su contrato privado.")
            elif name == "media.providers":
                if not isinstance(output.get("providers"), list):
                    findings.append("Media no devolvió una lista de proveedores.")
            elif name in {"media.generate_image", "media.edit_image", "media.generate_video", "media.edit_video"}:
                filename = Path(str(output.get("filename") or "")).name
                artifact = MODULES_ROOT / "Media" / "outputs" / filename
                if output.get("status") not in {"ok", "fallback"} or not filename or not artifact.is_file() or artifact.stat().st_size <= 0:
                    findings.append("Media no produjo un archivo de salida verificable.")
                else:
                    record = self.evidence_store.record_file(current_task_id, artifact, label="media_artifact")
                    evidence.append(f"{filename} sha256={record['details']['sha256']}")
            elif name == "media.analyze_image":
                if not str(output.get("analysis") or "").strip():
                    findings.append("El analizador visual no devolvió una descripción.")
            elif name == "estudios.sessions":
                if not isinstance(output.get("sessions"), list):
                    findings.append("Estudios no devolvió una lista de sesiones.")
            elif name == "estudios.create_session":
                if not output.get("id") or not output.get("subject"):
                    findings.append("No se verificó la creación de la sesión.")
            elif name in {"estudios.tutor_ask", "estudios.tutor_plan"}:
                if not str(output.get("answer") or "").strip() or not output.get("model"):
                    findings.append("El tutor local no devolvió respuesta y modelo.")
            elif name == "estudios.progress":
                if not all(key in output for key in ("sessions", "notes", "subjects", "active_sessions")):
                    findings.append("El progreso académico no cumple el contrato.")
            elif name == "estudios.rules":
                if not isinstance(output.get("rules"), list):
                    findings.append("El catálogo de reglas de estudio no es válido.")
            elif name == "estudios.add_rule":
                if not output.get("id"):
                    findings.append("La regla no se guardó.")
            elif name == "estudios.models":
                if not isinstance(output.get("models"), list):
                    findings.append("El registro local de modelos no es válido.")
            elif name == "estudios.offline_cache":
                if output.get("quota_bytes_per_folder") != 200 * 1024 * 1024:
                    findings.append("La cuota offline de Estudios no coincide con 200 MiB.")
            elif name == "estudios.session_detail":
                if not isinstance(output.get("notes"), list):
                    findings.append("La sesión no devolvió apuntes.")
            elif name == "estudios.add_note":
                if output.get("saved") is not True:
                    findings.append("El apunte no se guardó.")
            elif name == "estudios.complete_session":
                if output.get("status") != "completed":
                    findings.append("La sesión no quedó completada.")
            elif name == "voice.capabilities":
                if not output.get("websocket_transcription") or not output.get("text_to_speech"):
                    findings.append("El contrato de voz no expone WebSocket y TTS.")
            elif name == "voice.transcribe":
                if output.get("ok") is not True or not str(output.get("texto") or "").strip():
                    findings.append("La transcripción de voz no devolvió texto verificable.")
            elif name == "agent.autonomous_task":
                steps = output.get("steps")
                if output.get("status") != "completed" or not isinstance(steps, list) or not steps:
                    findings.append("La tarea autónoma no completó todos sus pasos.")
                elif any(
                    item.get("status") != "completed"
                    or item.get("evidence_integrity", {}).get("valid") is not True
                    for item in steps
                ):
                    findings.append("Uno o más pasos no tienen evidencia íntegra o requieren atención.")
                evidence.extend(f"step={item.get('step')}:{item.get('tool')}" for item in steps or [])
            elif name in {"taller.cache_preview", "taller.trim_status", "taller.memory_status"}:
                if output.get("status") != "preview" or output.get("mode") != "read_only" or output.get("executed") is not False:
                    findings.append("El optimizador de Taller no respetó su contrato de solo lectura.")
                elif name == "taller.cache_preview" and not isinstance(output.get("candidates"), list):
                    findings.append("La revisión de caché no devolvió candidatos medidos.")
                elif name == "taller.memory_status" and not isinstance(output.get("memory"), dict):
                    findings.append("La consulta de RAM no devolvió métricas del sistema.")
            elif name in {"studio.tools", "taller.tools"}:
                if not isinstance(output, dict) or not output:
                    findings.append("El inventario de herramientas está vacío o mal formado.")
            elif name in {"studio.tool_catalog"}:
                if not isinstance(output.get("groups"), list):
                    findings.append("El catálogo de Studio no devolvió grupos.")
            elif name in {"taller.devices"}:
                if not isinstance(output.get("checks"), dict):
                    findings.append("Taller no devolvió las comprobaciones de dispositivos.")
            elif name == "taller.inspect_apk":
                if not output.get("package") or not re.fullmatch(r"[a-f0-9]{64}", str(output.get("sha256", ""))):
                    findings.append("Taller no devolvió paquete Android y SHA-256 verificables.")
                elif output.get("mode") != "metadata_only":
                    findings.append("El inspector APK reportó un modo de operación inesperado.")
                else:
                    record = self.evidence_store.append(current_task_id, "apk_metadata_inspected", {
                        key: output.get(key) for key in ("package", "version", "label", "permissions", "size_bytes", "sha256", "mode")
                    })
                    evidence.append(f"apk_event={record['sha256']} package={output['package']}")
            elif name == "taller.inspect_payload":
                required = ("payload_version", "manifest_size_bytes", "operations_offset_bytes", "file_size_bytes")
                if output.get("status") != "inspected" or not all(isinstance(output.get(key), int) for key in required):
                    findings.append("El inspector OTA no devolvió encabezados y tamaños válidos.")
                elif output.get("partitions_extracted") is not False or output.get("operations_offset_bytes") > output.get("file_size_bytes"):
                    findings.append("La inspección OTA no respetó el contrato de solo lectura.")
                else:
                    record = self.evidence_store.append(current_task_id, "ota_payload_inspected", {
                        key: output.get(key) for key in ("root", "path", "source_kind", "file_size_bytes", "payload_version", "manifest_size_bytes", "metadata_signature_size_bytes", "operations_offset_bytes")
                    })
                    evidence.append(f"ota_header_event={record['sha256']} version={output['payload_version']}")
            elif name == "studio.project_files":
                if not isinstance(output.get("files"), list):
                    findings.append("Studio no devolvió la lista de archivos del proyecto.")
            elif name == "studio.read_project_file":
                content = str(output.get("content") or "")
                if len(content.encode("utf-8")) != output.get("size"):
                    findings.append("El archivo leído no coincide con el tamaño declarado.")
            elif name == "studio.write_project_file":
                if output.get("status") != "saved":
                    findings.append("Studio no confirmó el guardado del archivo.")
            elif name == "automation.list":
                if not isinstance(output.get("tasks"), list):
                    findings.append("El catálogo de automatizaciones no es una lista.")
            elif name == "security.snapshot":
                if not isinstance(output.get("metrics"), dict) or not isinstance(output.get("recent_events"), list):
                    findings.append("La auditoría de Seguridad no devolvió métricas y eventos estructurados.")
            elif name == "security.network":
                if not all(key in output for key in ("interfaces", "routes", "vpn_interfaces_detected")):
                    findings.append("La auditoría de red no cumple el contrato de solo lectura.")
            elif name == "security.audit_url":
                if output.get("mode") != "local_analysis_no_network" or not isinstance(output.get("risk_flags"), list) or not isinstance(output.get("safe_to_open"), bool):
                    findings.append("El análisis de URL no cumple el contrato local esperado.")
                else:
                    record = self.evidence_store.append(current_task_id, "url_audited", {
                        "host_ascii": output.get("host_ascii"), "status": output.get("status"),
                        "risk_flags": output.get("risk_flags"), "safe_to_open": output.get("safe_to_open"),
                        "mode": output.get("mode"),
                    })
                    evidence.append(f"url_audit_event={record['sha256']} status={output['status']}")
            elif name == "security.tool_inventory":
                if not isinstance(output.get("tools"), list):
                    findings.append("El inventario de Seguridad no devolvió herramientas.")
            elif name == "system.tasks":
                if not isinstance(output.get("tasks"), list):
                    findings.append("Sistema no devolvió su lista de automatizaciones.")
            elif name == "system.task_plan":
                if output.get("status") not in {"plan_ready", "unavailable"}:
                    findings.append("La previsualización de la automatización no es válida.")
                elif output.get("status") == "plan_ready" and not output.get("plan_token"):
                    findings.append("El plan no contiene un token de confirmación.")
            elif name == "system.run_task":
                if output.get("status") != "ok":
                    findings.append(str(output.get("detail") or "La automatización no terminó correctamente."))
            elif name == "system.resources":
                if not isinstance(output, dict) or not output:
                    findings.append("Sistema no devolvió métricas del dispositivo.")
            elif name == "system.apps":
                if not isinstance(output.get("apps"), list) or "count" not in output:
                    findings.append("El inventario Android no devolvió la lista paginada.")
            elif name == "system.uninstall_user_app":
                if output.get("status") != "uninstalled" or not output.get("package"):
                    findings.append("ADB no confirmó la desinstalación de la aplicación de usuario.")
            elif name == "files.browse":
                if not isinstance(output.get("entries"), list):
                    findings.append("Archivos no devolvió una lista de elementos.")
            elif name == "files.read":
                if not isinstance(output.get("content"), str):
                    findings.append("Archivos no devolvió el contenido de la vista previa.")
            elif name in {"files.create_folder", "files.rename", "files.copy", "files.move", "files.delete"}:
                expected = {
                    "files.create_folder": "created", "files.rename": "renamed",
                    "files.copy": "copied", "files.move": "moved", "files.delete": "deleted",
                }[name]
                if output.get("status") != expected:
                    findings.append(str(output.get("detail") or f"Archivos no confirmó la operación {expected}."))
            elif name == "files.write":
                if output.get("status") != "written" or not output.get("path"):
                    findings.append("Archivos no confirmó la escritura del archivo.")
            elif name == "memory.stats":
                if not isinstance(output.get("documents"), int):
                    findings.append("Memoria no devolvió el contador de documentos.")
            elif name == "memory.documents":
                if not isinstance(output.get("documents"), list):
                    findings.append("Memoria no devolvió la lista de documentos.")
            elif name == "memory.add_document":
                if output.get("status") != "saved" or not output.get("id"):
                    findings.append("Memoria no confirmó el guardado del documento.")
            elif name == "memory.vector_stats":
                if not isinstance(output, dict):
                    findings.append("La base vectorial no devolvió estadísticas.")
            elif name == "memory.vectors":
                if not isinstance(output.get("vectors"), list):
                    findings.append("La base vectorial no devolvió una lista.")
            elif name == "inference.status":
                if output.get("status") != "ok" or output.get("backend_available") is not True:
                    findings.append("No hay un backend de inferencia disponible; no se cargó ningún modelo.")
            elif name == "inference.models":
                if not isinstance(output.get("data"), list):
                    findings.append("La API de inferencia no devolvió su catálogo de modelos.")
            elif name == "terminal.environment":
                if not isinstance(output.get("tools"), dict) or not output.get("platform"):
                    findings.append("Terminal no devolvió el inventario de entorno.")
            elif name == "terminal.files":
                if not isinstance(output.get("entries"), list):
                    findings.append("Terminal no devolvió una lista de archivos.")
            elif name == "portal.catalog":
                if not all(isinstance(output.get(key), list) for key in ("repositories", "projects", "workspace_artifacts")):
                    findings.append("El Portal no devolvió su catálogo completo.")
            elif name == "portal.services":
                if not isinstance(output.get("services"), list):
                    findings.append("El Portal no devolvió los servicios locales.")
            elif name == "portal.apps":
                if not isinstance(output.get("apps"), list):
                    findings.append("El catálogo de aplicaciones publicadas no es válido.")
            elif name == "portal.support_categories":
                if not isinstance(output.get("categories"), list):
                    findings.append("El Portal no devolvió las categorías de soporte.")
            elif name == "portal.support_ticket":
                if not output.get("ticket_id"):
                    findings.append("El Portal no confirmó la solicitud de soporte.")
            elif name == "portal.create_support_ticket":
                if not output.get("ticket_id"):
                    findings.append("El Portal no confirmó la creación de la solicitud.")
            canonical = json.dumps(output, ensure_ascii=False, sort_keys=True, default=str)
            digest = hashlib.sha256(canonical.encode("utf-8")).hexdigest()
            evidence.extend([f"tool={name}", f"module={spec['module']}", f"result_sha256={digest}"])
            return Verification(not findings, findings, [], evidence)

        supervised = run_supervised(
            f"Ejecutar herramienta local {name}",
            run,
            verify,
            max_attempts=1 if spec.get("approval_required", False) or name in {
                "studio.create_android_app", "studio.build_android_app",
                "media.generate_image", "media.edit_image", "media.generate_video", "media.edit_video",
                "estudios.create_session", "estudios.add_note", "estudios.add_rule",
                "agent.autonomous_task", "quality.run",
            } else 2,
            approval_granted=True,
            task_id=current_task_id,
            evidence_store=self.evidence_store,
        )
        duration_ms = (time.monotonic() - started_at) * 1000
        learning_status = "recorded"
        try:
            self.learning_store.record(
                name,
                supervised.status,
                duration_ms,
                "verification_or_execution" if supervised.status != "completed" else None,
            )
        except Exception as exc:
            learning_status = f"unavailable: {type(exc).__name__}"
        try:
            learning_stats = self.learning_store.stats(name)
        except Exception as exc:
            learning_stats = {"mode": "unavailable", "detail": type(exc).__name__}
        return {
            "task_id": supervised.task_id,
            "tool": name,
            "module": spec["module"],
            "status": supervised.status,
            "attempts": supervised.attempts,
            "result": supervised.output,
            "findings": supervised.findings,
            "evidence": supervised.evidence,
            "evidence_integrity": self.evidence_store.verify(current_task_id),
            "learning": {**learning_stats, "write_status": learning_status},
            "history": supervised.history,
        }
