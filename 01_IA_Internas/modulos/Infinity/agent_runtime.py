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
from dataclasses import asdict
from pathlib import Path
from typing import Any, Callable

import httpx

from .capability_inventory import module_inventory
from .evidence_store import EvidenceStore, redact
from .offline_cache import cache_status, get_bytes, put_bytes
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


def _read_workspace_file(relative: str) -> dict:
    raw = str(relative or "").strip()
    if not raw or "\x00" in raw:
        raise ValueError("Ruta de archivo vacía o no válida.")
    candidate = MODULES_ROOT / raw
    if candidate.is_symlink():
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
        "offline.cache_file": {
            "module": "Infinity", "description": "Guarda una copia local de un archivo no sensible en una carpeta offline con cuota independiente de 200 MiB.",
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
        "studio.create_android_app": {
            "module": "Studio", "description": "Crea un proyecto Android nuevo sin sobrescribir proyectos existentes.",
            "input": {"name": "nombre", "package": "com.ejemplo.app", "kotlin_code": "código Kotlin opcional"},
            "handler": lambda args: _post_json("studio", "/create-android-app", {
                key: args[key] for key in ("name", "package", "kotlin_code", "java_code") if key in args
            }),
        },
        "studio.build_android_app": {
            "module": "Studio", "description": "Compila un proyecto Studio existente y devuelve el estado real del APK.",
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
            "input": {"prompt": "descripción", "width": "opcional", "height": "opcional", "model": "opcional"},
            "handler": lambda args: _post_json("media", "/generate-image", {key: args[key] for key in ("prompt", "width", "height", "model") if key in args}, timeout=600),
        },
        "media.edit_image": {
            "module": "Media", "description": "Edita una imagen aportada por el usuario.",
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
            "input": {"prompt": "descripción", "duration": "segundos", "image_base64": "referencia opcional"},
            "handler": lambda args: _post_json("media", "/generate-video", {key: args[key] for key in ("prompt", "duration", "image_base64", "width", "height") if key in args}, timeout=900),
        },
        "media.edit_video": {
            "module": "Media", "description": "Edita vídeo cargado o genera una variante desde imagen de referencia.",
            "input": {"prompt": "instrucción", "video_base64": "vídeo codificado", "video_filename": "nombre", "duration": "segundos"},
            "handler": lambda args: _post_json("media", "/edit-video", {key: args[key] for key in ("prompt", "video_base64", "video_filename", "duration", "image_base64", "width", "height") if key in args}, timeout=900),
        },
        "estudios.sessions": {
            "module": "Estudios", "description": "Lista sesiones de aprendizaje guardadas localmente.",
            "input": {}, "handler": lambda args: _get_json("estudios", "/sessions"),
        },
        "estudios.create_session": {
            "module": "Estudios", "description": "Crea una sesión académica con materia y objetivo.",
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
            "input": {"session_id": "id", "content": "apunte", "role": "tipo"},
            "handler": lambda args: _post_json("estudios", "/sessions/" + str(args.get("session_id") or "") + "/notes", {key: args[key] for key in ("content", "role") if key in args}),
        },
        "estudios.complete_session": {
            "module": "Estudios", "description": "Marca una sesión académica como completada.",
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
        "automation.list": {
            "module": "Sistema", "description": "Lista automatizaciones disponibles sin ejecutarlas.",
            "input": {}, "handler": lambda args: _automation_list(),
        },
    }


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
             "input": spec["input"], "approval_required": False, "execution": "supervised"}
            for name, spec in self.specs.items()
        ]

    def suggest_tool(self, prompt: str) -> dict[str, Any] | None:
        """Reconoce consultas claras de solo lectura; no adivina acciones de escritura."""
        text = str(prompt or "").casefold()
        rules = [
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
            ("system.capabilities", ("qué herramientas tienes", "que herramientas tienes", "lista tus herramientas",
                                     "inventario de módulos", "inventario de modulos", "capacidades disponibles")),
            ("system.offline_cache", ("caché offline", "cache offline", "caché sin conexión", "cache sin conexion",
                                      "espacio de caché", "espacio de cache")),
            ("studio.environment", ("entorno de desarrollo", "herramientas de desarrollo", "android sdk instalado",
                                    "estado de studio")),
            ("studio.projects", ("lista proyectos de studio", "proyectos de studio", "proyectos creados en studio")),
            ("automation.list", ("automatizaciones disponibles", "lista de automatizaciones", "tareas automatizadas")),
        ]
        for name, phrases in rules:
            if any(phrase in text for phrase in phrases):
                return {"name": name, "arguments": {}}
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
        build_match = re.search(r"\b(?:compila|construye)\s+(?:el\s+)?proyecto\s+([a-z0-9_-]{2,64})\b", text)
        if build_match:
            return {"name": "studio.build_android_app", "arguments": {"project": build_match.group(1)}}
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
            output = spec["handler"](arguments or {})
            if not isinstance(output, dict):
                raise TypeError("La herramienta debe devolver un objeto.")
            output_holder["value"] = output
            return output

        def verify(_description: str, output: Any, _attempt: int) -> Verification:
            if not isinstance(output, dict):
                return Verification(False, ["La salida no es un objeto verificable."])
            findings: list[str] = []
            evidence: list[str] = []
            if output.get("status") in {"error", "failed", "build_failed", "not_implemented"}:
                findings.append(str(output.get("detail") or output.get("hint") or output.get("status")))
            if name == "system.capabilities":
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
            elif name == "automation.list":
                if not isinstance(output.get("tasks"), list):
                    findings.append("El catálogo de automatizaciones no es una lista.")
            canonical = json.dumps(output, ensure_ascii=False, sort_keys=True, default=str)
            digest = hashlib.sha256(canonical.encode("utf-8")).hexdigest()
            evidence.extend([f"tool={name}", f"module={spec['module']}", f"result_sha256={digest}"])
            return Verification(not findings, findings, [], evidence)

        supervised = run_supervised(
            f"Ejecutar herramienta local {name}",
            run,
            verify,
            max_attempts=1 if name in {
                "studio.create_android_app", "studio.build_android_app",
                "media.generate_image", "media.edit_image", "media.generate_video", "media.edit_video",
                "estudios.create_session", "estudios.add_note", "estudios.add_rule",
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
