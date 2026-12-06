"""Adaptador de proceso para llama-server, administrado sin exponer su API."""
from __future__ import annotations

import json
import os
import shutil
import subprocess
import time
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any, Iterator

from .base import BackendAdapter, BackendError
from ..native_engine import _cli_environment


class LlamaServerBackend(BackendAdapter):
    name = "llama-server"
    formats = ("gguf",)
    resident = True

    def __init__(self, port: int | None = None) -> None:
        self.port = int(port or os.getenv("INFINITY_LLAMA_SERVER_PORT", "4452"))
        self.process: subprocess.Popen | None = None
        self.model: Path | None = None
        self._url: str | None = None
        self._owns_process = False

    def _executable(self) -> str | None:
        configured = os.getenv("INFINITY_LLAMA_SERVER")
        if configured and Path(configured).is_file():
            return configured
        return shutil.which("llama-server")

    def _healthy_url(self) -> str | None:
        for host in ("127.0.0.1", "localhost"):
            url = f"http://{host}:{self.port}"
            try:
                with urllib.request.urlopen(url + "/health", timeout=1) as response:
                    if response.status == 200:
                        return url
            except Exception:
                continue
        return None

    def available(self) -> bool:
        return self._executable() is not None or self._healthy_url() is not None

    def _loaded_model_path(self, url: str) -> str | None:
        try:
            with urllib.request.urlopen(url + "/props", timeout=2) as response:
                data = json.loads(response.read().decode("utf-8", "replace"))
            return data.get("model_path") or data.get("model_alias")
        except Exception:
            return None

    def load(self, model: Path) -> None:
        if self.model == model and self._url and self._healthy_url():
            return
        # Reutiliza un servidor existente solo si ya tiene el modelo pedido.
        # Nunca termina ni desplaza un proceso que Infinity no inició.
        existing_url = self._healthy_url()
        if existing_url:
            loaded = self._loaded_model_path(existing_url)
            if loaded and Path(loaded).name == model.name:
                self.model = model
                self._url = existing_url
                return
            if self._owns_process:
                self.unload()
            else:
                raise BackendError(f"llama-server ya está activo con otro modelo ({Path(loaded).name if loaded else 'desconocido'}); se probará el siguiente backend")
        executable = self._executable()
        if not executable:
            raise BackendError("llama-server no está instalado")
        host = os.getenv("INFINITY_HOST", "127.0.0.1")
        context = str(max(512, int(os.getenv("INFINITY_N_CTX", "2048"))))
        threads = str(max(1, int(os.getenv("INFINITY_THREADS", str(os.cpu_count() or 2)))))
        command = [executable, "--model", str(model), "--host", host, "--port", str(self.port),
                   "--ctx-size", context, "--threads", threads]
        state_dir = Path(os.getenv("INFINITY_STATE_DIR", Path.home() / ".cache" / "infinity"))
        state_dir.mkdir(parents=True, exist_ok=True)
        log = open(state_dir / "llama-server.log", "ab", buffering=0)
        try:
            self.process = subprocess.Popen(command, stdin=subprocess.DEVNULL, stdout=log,
                                            stderr=subprocess.STDOUT, close_fds=True,
                                            start_new_session=(os.name != "nt"), env=_cli_environment())
        except OSError as exc:
            raise BackendError(f"No se pudo iniciar llama-server: {exc}") from exc
        finally:
            log.close()
        self._owns_process = True
        self.model = model
        self._url = f"http://{host}:{self.port}"
        deadline = time.monotonic() + float(os.getenv("INFINITY_BACKEND_START_TIMEOUT", "120"))
        while time.monotonic() < deadline:
            if self.process.poll() is not None:
                raise BackendError("llama-server terminó durante el arranque; revisa ~/.cache/infinity/llama-server.log")
            try:
                with urllib.request.urlopen(self._url + "/health", timeout=2) as response:
                    if response.status == 200:
                        return
            except Exception:
                time.sleep(0.4)
        self.unload()
        raise BackendError("Tiempo agotado al iniciar llama-server")

    def _request(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any], stream: bool):
        self.load(model)
        body = {key: options[key] for key in ("temperature", "max_tokens", "top_p", "stream") if key in options}
        body["messages"] = messages
        body["model"] = model.name
        body["stream"] = stream
        request = urllib.request.Request(
            self._url + "/v1/chat/completions", data=json.dumps(body).encode(),
            headers={"Content-Type": "application/json"}, method="POST",
        )
        timeout = max(30, int(options.get("timeout", os.getenv("INFINITY_INFERENCE_TIMEOUT", "600"))))
        return urllib.request.urlopen(request, timeout=timeout)

    def chat(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> dict[str, Any]:
        try:
            with self._request(model, messages, options, False) as response:
                return json.loads(response.read().decode("utf-8"))
        except (OSError, urllib.error.URLError, ValueError) as exc:
            raise BackendError(f"llama-server no pudo completar la solicitud: {exc}") from exc

    def stream(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]) -> Iterator[str]:
        try:
            with self._request(model, messages, options, True) as response:
                for raw in response:
                    line = raw.decode("utf-8", "replace").strip()
                    if not line.startswith("data:"):
                        continue
                    payload = line[5:].strip()
                    if payload == "[DONE]":
                        break
                    try:
                        item = json.loads(payload)
                        text = item.get("choices", [{}])[0].get("delta", {}).get("content")
                    except (ValueError, IndexError, AttributeError):
                        text = None
                    if text:
                        yield text
        except (OSError, urllib.error.URLError) as exc:
            raise BackendError(f"llama-server falló durante streaming: {exc}") from exc

    def unload(self) -> None:
        process = self.process
        self.process = None
        if self._owns_process and process is not None and process.poll() is None:
            process.terminate()
            try:
                process.wait(timeout=8)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait(timeout=3)
        self._owns_process = False
        self._url = None
        self.model = None

    def status(self) -> dict[str, Any]:
        data = super().status()
        url = self._healthy_url()
        loaded = self._loaded_model_path(url) if url else None
        data.update(model=self.model.name if self.model else (Path(loaded).name if loaded else None),
                    model_path=loaded, running=url is not None,
                    owns_process=self._owns_process, port=self.port)
        return data
