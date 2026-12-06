"""Infinity Engine: selección de modelo/backend, recursos, sesiones y caché.

La API y los módulos consumen esta interfaz; ningún consumidor necesita conocer
llama.cpp, GGUF u otro proveedor concreto.
"""
from __future__ import annotations

import hashlib
import json
import os
import platform
import threading
import time
import uuid
from collections import OrderedDict
from pathlib import Path
from typing import Any, Iterator

from modulos.Infinity.model_registry import CHAT_PRIORITY, MODEL_PROFILES, select_model_for_prompt
from .backends.base import BackendAdapter, BackendError
from .backends.llama_cpp_python import LlamaCppPythonBackend
from .backends.llama_cli import LlamaCliBackend
from .backends.llama_server import LlamaServerBackend
from .backends.onnxruntime_genai import OnnxRuntimeGenAIBackend
from .native_engine import openai_response


class SessionStore:
    """Sesiones volátiles con límites para evitar crecimiento sin control."""
    def __init__(self, max_sessions: int = 128, ttl_seconds: int = 86400) -> None:
        self.max_sessions = max_sessions
        self.ttl_seconds = ttl_seconds
        self._items: OrderedDict[str, dict[str, Any]] = OrderedDict()
        self._lock = threading.RLock()

    def create(self, system: str | None = None) -> dict[str, Any]:
        session_id = "sess_" + uuid.uuid4().hex
        messages = ([{"role": "system", "content": system}] if system else [])
        item = {"id": session_id, "messages": messages, "created": time.time(), "updated": time.time()}
        with self._lock:
            self._prune()
            self._items[session_id] = item
            while len(self._items) > self.max_sessions:
                self._items.popitem(last=False)
        return {"id": session_id, "created": item["created"]}

    def get(self, session_id: str) -> dict[str, Any] | None:
        with self._lock:
            self._prune()
            item = self._items.get(session_id)
            if item:
                item["updated"] = time.time()
                self._items.move_to_end(session_id)
                return {**item, "messages": list(item["messages"])}
            return None

    def replace_messages(self, session_id: str, messages: list[dict[str, Any]]) -> bool:
        with self._lock:
            item = self._items.get(session_id)
            if not item:
                return False
            item["messages"] = list(messages)
            item["updated"] = time.time()
            self._items.move_to_end(session_id)
            return True

    def append(self, session_id: str, *messages: dict[str, Any]) -> bool:
        with self._lock:
            item = self._items.get(session_id)
            if not item:
                return False
            item["messages"].extend(messages)
            item["updated"] = time.time()
            self._items.move_to_end(session_id)
            return True

    def delete(self, session_id: str) -> bool:
        with self._lock:
            return self._items.pop(session_id, None) is not None

    def list(self) -> list[dict[str, Any]]:
        with self._lock:
            self._prune()
            return [{"id": item["id"], "created": item["created"], "updated": item["updated"],
                     "message_count": len(item["messages"])} for item in self._items.values()]

    def _prune(self) -> None:
        cutoff = time.time() - self.ttl_seconds
        for session_id in list(self._items):
            if self._items[session_id]["updated"] < cutoff:
                self._items.pop(session_id, None)


class ResponseCache:
    """Caché LRU en memoria; no crea ni modifica bases de datos."""
    def __init__(self, capacity: int = 64) -> None:
        self.capacity = capacity
        self._items: OrderedDict[str, dict[str, Any]] = OrderedDict()
        self._lock = threading.RLock()

    @staticmethod
    def key(model: str, backend: str, messages: list[dict[str, Any]], options: dict[str, Any]) -> str:
        payload = json.dumps([model, backend, messages, options], ensure_ascii=False, sort_keys=True, default=str)
        return hashlib.sha256(payload.encode()).hexdigest()

    def get(self, key: str) -> dict[str, Any] | None:
        with self._lock:
            result = self._items.get(key)
            if result is not None:
                self._items.move_to_end(key)
                return json.loads(json.dumps(result, ensure_ascii=False))
            return None

    def put(self, key: str, value: dict[str, Any]) -> None:
        with self._lock:
            self._items[key] = json.loads(json.dumps(value, ensure_ascii=False))
            self._items.move_to_end(key)
            while len(self._items) > self.capacity:
                self._items.popitem(last=False)

    def clear(self) -> int:
        with self._lock:
            count = len(self._items)
            self._items.clear()
            return count

    def status(self) -> dict[str, int]:
        with self._lock:
            return {"entries": len(self._items), "capacity": self.capacity}


def resource_snapshot() -> dict[str, Any]:
    available = None
    try:
        for line in Path("/proc/meminfo").read_text().splitlines():
            if line.startswith("MemAvailable:"):
                available = int(line.split()[1]) * 1024
                break
    except OSError:
        try:
            available = os.sysconf("SC_AVPHYS_PAGES") * os.sysconf("SC_PAGE_SIZE")
        except (ValueError, OSError, AttributeError):
            pass
    return {"platform": platform.platform(), "system": platform.system(),
            "machine": platform.machine(), "cpu_cores": os.cpu_count() or 1,
            "memory_available_bytes": available,
            "accelerators": [name for name in ("CUDA_VISIBLE_DEVICES", "ANDROID_GPU", "QNN_VISIBLE_DEVICES")
                             if os.getenv(name)]}


class InfinityEngine:
    """Administración central del ciclo de inferencia local."""
    BACKEND_ORDER = ("llama-server", "llama-cpp-python", "llama-cli", "onnxruntime-genai")
    def __init__(self, model_dir: Path | None = None, adapters: list[BackendAdapter] | None = None) -> None:
        from modulos.Infinity.model_registry import MODELS_DIR
        self.model_dir = model_dir or MODELS_DIR
        self.adapters = {adapter.name: adapter for adapter in (adapters or [
            LlamaServerBackend(), LlamaCppPythonBackend(), LlamaCliBackend(), OnnxRuntimeGenAIBackend()
        ])}
        self.sessions = SessionStore()
        self.cache = ResponseCache()
        self._lock = threading.RLock()
        self._active_model: Path | None = None
        self._active_backend: str | None = None
        self._last_route: dict[str, Any] = {}
        self._backend_latency_ms: dict[str, float] = {}
        self.preferred_backend = os.getenv("INFINITY_BACKEND", "auto").strip() or "auto"

    def available_models(self) -> list[dict[str, Any]]:
        data = []
        if not self.model_dir.is_dir():
            return data
        for path in self.model_dir.iterdir():
            if path.is_file() and path.suffix.lower() == ".gguf" and path.stat().st_size > 1024 * 1024:
                profile = MODEL_PROFILES.get(path.name, {})
                data.append({"id": path.name, "path": str(path), "format": "gguf",
                             "size_bytes": path.stat().st_size, "role": profile.get("role", "unclassified"),
                             "tasks": profile.get("tasks", []), "status": profile.get("status", "unverified"),
                             "selectable_for_chat": path.name in CHAT_PRIORITY})
            elif path.is_dir() and (path / "genai_config.json").is_file():
                data.append({"id": path.name, "path": str(path), "format": "onnx-genai-directory",
                             "size_bytes": None, "role": "chat", "tasks": ["general"],
                             "status": "supported", "selectable_for_chat": True})
        return sorted(data, key=lambda item: item["id"])

    def _resolve_model(self, requested: str | None, prompt: str = "") -> tuple[Path, str]:
        models = {Path(item["path"]).name: Path(item["path"]) for item in self.available_models()
                  if item.get("selectable_for_chat")}
        if requested and requested not in ("auto", "default"):
            name = Path(requested).name
            if name not in models:
                raise FileNotFoundError(f"No se encontró un modelo de chat compatible llamado {name} en {self.model_dir}")
            return models[name], "modelo solicitado explícitamente"
        if prompt and any(marker in prompt.casefold() for marker in ("usa una herramienta", "usa herramientas", "ejecuta una herramienta", "llama a la herramienta", "use a tool", "call the tool")):
            for name, profile in MODEL_PROFILES.items():
                candidate = models.get(name)
                if candidate and "tools" in profile.get("tasks", []):
                    memory = resource_snapshot()["memory_available_bytes"]
                    if memory is None or candidate.stat().st_size * 1.3 <= memory:
                        return candidate, "la consulta requiere herramientas; modelo con perfil tools"
        if prompt:
            try:
                routed_name, reason = select_model_for_prompt(prompt, self.model_dir)
                routed_path = models.get(routed_name)
                if routed_path:
                    profile = MODEL_PROFILES.get(routed_name, {})
                    estimate = routed_path.stat().st_size * 1.3
                    memory = resource_snapshot()["memory_available_bytes"]
                    fits = memory is None or memory >= estimate or profile.get("tasks", [""])[0] == "fast_chat_candidate"
                    # El enrutador sube a un modelo mayor para consultas de análisis largas;
                    # especializaciones de código y herramientas conservan sus reglas existentes.
                    complexity = self._complexity_score(prompt)
                    if complexity >= 2 and profile.get("tasks", [""])[0] not in {"code", "taller"}:
                        for larger_name in ("qwen2.5-1.5b-instruct-q4_k_m.gguf", "gemma-2-2b-it-Q4_K_M.gguf"):
                            larger = models.get(larger_name)
                            if larger and (memory is None or larger.stat().st_size * 1.3 <= memory):
                                return larger, f"consulta compleja (nivel {complexity}); {reason}"
                    if fits:
                        return routed_path, reason
            except FileNotFoundError:
                pass
        # Selección por defecto: menor modelo compatible que quepa en memoria.
        candidates = [models[name] for name in CHAT_PRIORITY if name in models]
        if not candidates:
            onnx = next((Path(item["path"]) for item in self.available_models()
                         if item.get("format") == "onnx-genai-directory"), None)
            if onnx:
                return onnx, "modelo ONNX Runtime GenAI disponible"
            raise FileNotFoundError(f"No hay modelos de chat en {self.model_dir}")
        memory = resource_snapshot()["memory_available_bytes"]
        fitting = [path for path in candidates if memory is None or path.stat().st_size * 1.3 <= memory]
        selected = (fitting or candidates)[0]
        return selected, "modelo general más ligero disponible" if selected.name == candidates[0].name else "fallback de modelos compatibles"

    def _backend_candidates(self, model: Path) -> list[BackendAdapter]:
        preferred = self.preferred_backend
        if preferred != "auto":
            adapter = self.adapters.get(preferred)
            if adapter is None:
                raise ValueError(f"Backend desconocido: {preferred}")
            candidates = [adapter]
            candidates.extend(self.adapters[name] for name in self.BACKEND_ORDER
                              if name != preferred and name in self.adapters)
        else:
            candidates = [self.adapters[name] for name in self.BACKEND_ORDER if name in self.adapters]
        extension = "onnx-genai-directory" if model.is_dir() and (model / "genai_config.json").is_file() else model.suffix.lower().lstrip(".")
        compatible = [adapter for adapter in candidates if extension in adapter.formats and adapter.available()]
        if preferred == "auto":
            order = {adapter.name: index for index, adapter in enumerate(compatible)}
            compatible.sort(key=lambda adapter: (self._backend_latency_ms.get(adapter.name, float("inf")), order[adapter.name]))
        return compatible

    def _record_latency(self, backend: str, latency_ms: float) -> None:
        with self._lock:
            previous = self._backend_latency_ms.get(backend)
            self._backend_latency_ms[backend] = latency_ms if previous is None else previous * 0.75 + latency_ms * 0.25

    @staticmethod
    def _requested_modalities(messages: list[dict[str, Any]]) -> set[str]:
        modalities = {"text"}
        for message in messages:
            content = message.get("content")
            if isinstance(content, list) and any(isinstance(part, dict) and part.get("type") in {"image_url", "input_image"} for part in content):
                modalities.add("image")
        return modalities

    def set_backend(self, name: str) -> dict[str, Any]:
        if name != "auto" and name not in self.adapters:
            raise ValueError(f"Backend desconocido: {name}")
        if name != "auto" and not self.adapters[name].available():
            raise RuntimeError(f"Backend no disponible: {name}")
        with self._lock:
            self.preferred_backend = name
        return {"preferred_backend": name, "effective_order": self.backend_order()}

    def backend_order(self) -> list[str]:
        preferred = self.preferred_backend
        names = ([preferred] if preferred != "auto" else []) + [name for name in self.BACKEND_ORDER if name != preferred]
        return [name for name in names if name in self.adapters and self.adapters[name].available()]

    def load_model(self, requested: str | None = None) -> dict[str, Any]:
        model, reason = self._resolve_model(requested)
        failures = []
        for adapter in self._backend_candidates(model):
            try:
                adapter.load(model)
                with self._lock:
                    self._active_model, self._active_backend = model, adapter.name
                    self._last_route = {"model": model.name, "backend": adapter.name, "reason": reason}
                return {"model": model.name, "backend": adapter.name, "status": "loaded" if adapter.resident else "selected",
                        "route_reason": reason}
            except Exception as exc:
                failures.append(f"{adapter.name}: {exc}")
        raise RuntimeError("No se pudo preparar un backend compatible. " + ("; ".join(failures) or "No hay backends disponibles."))

    @staticmethod
    def _prompt(messages: list[dict[str, Any]]) -> str:
        return "\n".join(str(item.get("content", "")) for item in messages if item.get("role") == "user")

    @staticmethod
    def _complexity_score(prompt: str) -> int:
        text = (prompt or "").casefold()
        score = int(len(text) > 700) + int(len(text) > 1800)
        markers = ("compara", "arquitectura", "paso a paso", "varias alternativas", "tradeoff",
                   "razonamiento", "causa raíz", "analiza", "diseña", "planifica", "integra")
        score += sum(marker in text for marker in markers)
        score += max(0, text.count("?") - 1)
        return min(score, 5)

    @staticmethod
    def fit_context(messages: list[dict[str, Any]], options: dict[str, Any]) -> tuple[list[dict[str, Any]], dict[str, Any]]:
        """Preserva instrucciones y turnos recientes con un presupuesto aproximado de tokens."""
        context = max(512, int(options.get("n_ctx", os.getenv("INFINITY_N_CTX", "2048"))))
        reserve = min(max(32, int(options.get("max_tokens", 512))), context // 2)
        budget_chars = max(512, (context - reserve) * 4)
        system = [item for item in messages if item.get("role") == "system"]
        turns = [item for item in messages if item.get("role") != "system"]
        system_chars = sum(len(str(item.get("content", ""))) for item in system)
        kept = []
        used = system_chars
        for item in reversed(turns):
            size = len(str(item.get("content", "")))
            if kept and used + size > budget_chars:
                break
            if not kept and size > budget_chars - min(system_chars, budget_chars // 2):
                content = str(item.get("content", ""))
                item = {**item, "content": content[-max(128, budget_chars - min(system_chars, budget_chars // 2)): ]}
                size = len(item["content"])
            kept.append(item)
            used += size
        result = system + list(reversed(kept))
        return result, {"context_limit": context, "estimated_chars": used,
                        "messages_dropped": len(messages) - len(result), "truncated": result != messages}

    def complete(self, messages: list[dict[str, Any]], options: dict[str, Any], model: str | None = None) -> dict[str, Any]:
        modalities = self._requested_modalities(messages)
        if "image" in modalities:
            raise BackendError("Las imágenes se detectaron, pero los backends instalados solo declaran soporte de texto; hace falta un adaptador multimodal compatible.")
        target, reason = self._resolve_model(model, self._prompt(messages))
        options = {key: options[key] for key in ("temperature", "max_tokens", "top_p", "n_ctx", "threads", "timeout") if key in options}
        options.setdefault("temperature", 0.7)
        messages, context_info = self.fit_context(messages, options)
        candidates = self._backend_candidates(target)
        failures = []
        for adapter in candidates:
            cache_key = self.cache.key(target.name, adapter.name, messages, options)
            if float(options.get("temperature", 0.7)) == 0:
                cached = self.cache.get(cache_key)
                if cached is not None:
                    cached["infinity"] = {"backend": adapter.name, "route_reason": reason, "cache_hit": True}
                    return cached
            try:
                started = time.monotonic()
                result = adapter.chat(target, messages, options)
                latency_ms = round((time.monotonic() - started) * 1000, 1)
                self._record_latency(adapter.name, latency_ms)
                with self._lock:
                    self._active_model, self._active_backend = target, adapter.name
                    self._last_route = {"model": target.name, "backend": adapter.name, "reason": reason}
                result.setdefault("model", target.name)
                result["infinity"] = {"backend": adapter.name, "route_reason": reason, "cache_hit": False,
                                      "latency_ms": latency_ms, "context": context_info,
                                      "requested_modalities": sorted(modalities), "tools_requested": "tools" in reason}
                if float(options.get("temperature", 0.7)) == 0:
                    self.cache.put(cache_key, result)
                return result
            except Exception as exc:
                failures.append(f"{adapter.name}: {exc}")
        raise BackendError("Fallaron los backends disponibles. " + ("; ".join(failures) or "No hay backends instalados."))

    def stream(self, messages: list[dict[str, Any]], options: dict[str, Any], model: str | None = None) -> tuple[str, str, Iterator[str]]:
        if "image" in self._requested_modalities(messages):
            raise BackendError("Las imágenes se detectaron, pero los backends instalados solo declaran soporte de texto; hace falta un adaptador multimodal compatible.")
        target, reason = self._resolve_model(model, self._prompt(messages))
        messages, _context_info = self.fit_context(messages, options)
        failures = []
        for adapter in self._backend_candidates(target):
            try:
                adapter.load(target)
                with self._lock:
                    self._active_model, self._active_backend = target, adapter.name
                    self._last_route = {"model": target.name, "backend": adapter.name, "reason": reason}
                return target.name, adapter.name, self._timed_stream(adapter.name, adapter.stream(target, messages, options))
            except Exception as exc:
                failures.append(f"{adapter.name}: {exc}")
        raise BackendError("No se pudo preparar streaming. " + ("; ".join(failures) or "No hay backends disponibles."))

    def _timed_stream(self, backend: str, chunks: Iterator[str]) -> Iterator[str]:
        started = time.monotonic()
        try:
            yield from chunks
        finally:
            self._record_latency(backend, (time.monotonic() - started) * 1000)

    def status(self) -> dict[str, Any]:
        backends = [adapter.status() for adapter in self.adapters.values()]
        external = next((item for item in backends if item["name"] == "llama-server" and item.get("running")), None)
        active_name = self._active_backend or ("llama-server" if external else None)
        active_adapter = self.adapters.get(active_name) if active_name else None
        active_model = self._active_model
        if active_model is None and external and external.get("model"):
            active_model = Path(external["model"])
        return {"service": "infinity_inference", "backend": active_name,
                "backend_available": any(item["available"] for item in backends),
                "model_loaded": bool((active_adapter and active_adapter.resident and active_model)
                                      or (external and external.get("running"))),
                "model_selected": active_model.name if active_model else None,
                "resident_in_process": active_name == "llama-cpp-python",
                "backend_port": getattr(active_adapter, "port", None),
                "preferred_backend": self.preferred_backend, "backends": backends,
                "backend_latency_ms": dict(self._backend_latency_ms),
                "last_route": dict(self._last_route), "resources": resource_snapshot(),
                "cache": self.cache.status(), "session_count": len(self.sessions.list())}

    def unload(self) -> None:
        for adapter in self.adapters.values():
            adapter.unload()
        self._active_model = None
        self._active_backend = None


ENGINE = InfinityEngine()
