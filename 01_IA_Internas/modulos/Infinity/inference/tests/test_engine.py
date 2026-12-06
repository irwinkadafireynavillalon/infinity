import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from typing import Any

from modulos.Infinity.inference.backends.base import BackendAdapter, BackendError
from modulos.Infinity.inference.engine import InfinityEngine, ResponseCache, SessionStore
from modulos.Infinity.inference.model_manager import ModelManager


class FakeBackend(BackendAdapter):
    name = "llama-cli"
    formats = ("gguf",)
    resident = False

    def __init__(self):
        self.calls = 0

    def available(self):
        return True

    def load(self, model):
        pass

    def chat(self, model: Path, messages: list[dict[str, Any]], options: dict[str, Any]):
        self.calls += 1
        return {"id": "test", "object": "chat.completion", "choices": [
            {"index": 0, "message": {"role": "assistant", "content": "OK"}, "finish_reason": "stop"}
        ]}


class FailingServer(FakeBackend):
    name = "llama-server"

    def chat(self, model, messages, options):
        raise RuntimeError("backend simulado no disponible")


class EngineTests(unittest.TestCase):
    def test_model_router_selects_task_model(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for name in ("gemma-3-270m-it-Q4_K_M.gguf", "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf"):
                (root / name).write_bytes(b"x" * 1_100_000)
            engine = InfinityEngine(root, adapters=[FakeBackend()])
            model, reason = engine._resolve_model("auto", "Corrige este error de Python")
            self.assertEqual(model.name, "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf")
            self.assertTrue(reason)

    def test_completion_uses_backend_and_caches_deterministic_result(self):
        with tempfile.TemporaryDirectory() as tmp:
            model = Path(tmp) / "gemma-3-270m-it-Q4_K_M.gguf"
            model.write_bytes(b"x" * 1_100_000)
            backend = FakeBackend()
            engine = InfinityEngine(Path(tmp), adapters=[backend])
            messages = [{"role": "user", "content": "hola"}]
            first = engine.complete(messages, {"temperature": 0}, None)
            second = engine.complete(messages, {"temperature": 0}, None)
            self.assertEqual(first["choices"][0]["message"]["content"], "OK")
            self.assertFalse(first["infinity"]["cache_hit"])
            self.assertTrue(second["infinity"]["cache_hit"])
            self.assertEqual(backend.calls, 1)

    def test_explicit_model_is_confined_to_registered_directory(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "gemma-3-270m-it-Q4_K_M.gguf").write_bytes(b"x" * 1_100_000)
            engine = InfinityEngine(root, adapters=[FakeBackend()])
            with self.assertRaises(FileNotFoundError):
                engine._resolve_model("../../outside.gguf")

    def test_backend_switch_is_validated(self):
        engine = InfinityEngine(adapters=[FakeBackend()])
        self.assertEqual(engine.set_backend("llama-cli")["preferred_backend"], "llama-cli")
        with self.assertRaises(ValueError):
            engine.set_backend("unknown")

    def test_falls_back_when_preferred_server_errors(self):
        with tempfile.TemporaryDirectory() as tmp:
            model = Path(tmp) / "gemma-3-270m-it-Q4_K_M.gguf"
            model.write_bytes(b"x" * 1_100_000)
            fallback = FakeBackend()
            engine = InfinityEngine(Path(tmp), adapters=[FailingServer(), fallback])
            result = engine.complete([{"role": "user", "content": "hola"}], {}, None)
            self.assertEqual(result["infinity"]["backend"], "llama-cli")
            self.assertEqual(fallback.calls, 1)

    def test_auto_backend_order_uses_measured_latency(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "gemma-3-270m-it-Q4_K_M.gguf").write_bytes(b"x" * 1_100_000)
            fast, slow = FakeBackend(), FailingServer()
            engine = InfinityEngine(root, adapters=[slow, fast])
            engine._record_latency("llama-server", 150)
            engine._record_latency("llama-cli", 30)
            self.assertEqual([item.name for item in engine._backend_candidates(root / "gemma-3-270m-it-Q4_K_M.gguf")], ["llama-cli", "llama-server"])

    def test_tool_request_routes_to_tool_capable_model(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "qwen2.5-1.5b-instruct-q4_k_m.gguf").write_bytes(b"x" * 1_100_000)
            engine = InfinityEngine(root, adapters=[FakeBackend()])
            model, reason = engine._resolve_model("auto", "Usa una herramienta para comprobar el servicio")
            self.assertEqual(model.name, "qwen2.5-1.5b-instruct-q4_k_m.gguf")
            self.assertIn("tools", reason)

    def test_image_requests_fail_with_clear_capability_error(self):
        engine = InfinityEngine(adapters=[FakeBackend()])
        with self.assertRaisesRegex(BackendError, "imágenes se detectaron"):
            engine.complete([{"role": "user", "content": [{"type": "input_image", "image_url": "data:image/png;base64,x"}]}], {}, None)

    def test_context_manager_keeps_system_and_recent_turns(self):
        messages = [{"role": "system", "content": "S"}] + [
            {"role": "user", "content": str(index) * 3000} for index in range(8)
        ]
        fitted, metadata = InfinityEngine.fit_context(messages, {"n_ctx": 512, "max_tokens": 128})
        self.assertEqual(fitted[0]["role"], "system")
        self.assertTrue(metadata["truncated"])
        self.assertLessEqual(metadata["estimated_chars"], 1800)


class SessionAndCacheTests(unittest.TestCase):
    def test_session_lifecycle_and_message_isolation(self):
        sessions = SessionStore(max_sessions=2)
        first = sessions.create("system")
        sessions.append(first["id"], {"role": "user", "content": "hello"})
        self.assertEqual(len(sessions.get(first["id"])["messages"]), 2)
        self.assertTrue(sessions.delete(first["id"]))
        self.assertIsNone(sessions.get(first["id"]))

    def test_cache_evicts_oldest(self):
        cache = ResponseCache(capacity=1)
        cache.put("a", {"value": 1})
        cache.put("b", {"value": 2})
        self.assertIsNone(cache.get("a"))
        self.assertEqual(cache.get("b"), {"value": 2})


class ModelManagerTests(unittest.TestCase):
    def test_download_requires_explicit_confirmation(self):
        with tempfile.TemporaryDirectory() as tmp:
            manager = ModelManager(Path(tmp))
            with self.assertRaises(PermissionError):
                manager.download("gemma-3-270m-it-Q4_K_M.gguf", "https://example.invalid/model", confirm=False)

    def test_download_rejects_unregistered_and_path_names(self):
        with tempfile.TemporaryDirectory() as tmp:
            manager = ModelManager(Path(tmp))
            with self.assertRaises(ValueError):
                manager.download("../model.gguf", "https://example.invalid/model", confirm=True)

    def test_download_validates_gguf_and_atomically_creates_file(self):
        class Response:
            def __init__(self):
                self.payload = b"GGUF" + b"x" * (1_100_000 - 4)
            def __enter__(self): return self
            def __exit__(self, *args): return False
            def geturl(self): return "https://models.example/model.gguf"
            def read(self, size=-1):
                if not self.payload: return b""
                result, self.payload = self.payload[:size], self.payload[size:]
                return result
        with tempfile.TemporaryDirectory() as tmp:
            manager = ModelManager(Path(tmp))
            with patch("modulos.Infinity.inference.model_manager.urllib.request.urlopen", return_value=Response()):
                result = manager.download("gemma-3-270m-it-Q4_K_M.gguf", "https://models.example/model.gguf", confirm=True)
            self.assertEqual(result["status"], "downloaded")
            self.assertTrue((Path(tmp) / result["name"]).read_bytes().startswith(b"GGUF"))


if __name__ == "__main__":
    unittest.main()
