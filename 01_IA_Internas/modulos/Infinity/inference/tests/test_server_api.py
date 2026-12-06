import unittest
from unittest.mock import patch

from fastapi.testclient import TestClient
from modulos.Infinity.inference.server import app


class InferenceServerApiTests(unittest.TestCase):
    def setUp(self):
        self.client = TestClient(app)

    def test_image_facade_routes_to_existing_media_service(self):
        async def fake_proxy(service, path, payload=None, *, timeout=60):
            return {"status": "fallback", "filename": "test.png", "url": "/media-files/test.png", "service": service, "path": path}
        with patch("modulos.Infinity.inference.server._proxy_json", side_effect=fake_proxy) as proxy:
            result = self.client.post("/v1/images/generations", json={"prompt": "un círculo", "width": 64})
        self.assertEqual(result.status_code, 200)
        self.assertEqual(result.json()["service"], "media")
        self.assertEqual(result.json()["url"], "/v1/media/files/test.png")
        self.assertEqual(proxy.call_args.args[:2], ("media", "/generate-image"))

    def test_media_file_facade_rejects_path_traversal(self):
        result = self.client.get("/v1/media/files/%2e%2e%2f.env")
        self.assertIn(result.status_code, (400, 404))

    def test_edit_and_vision_facades_require_image_data(self):
        self.assertEqual(self.client.post("/v1/images/edits", json={"prompt": "sepia"}).status_code, 400)
        self.assertEqual(self.client.post("/v1/vision/analyze", json={"prompt": "describe"}).status_code, 400)

    def test_transcription_facade_routes_to_existing_voice_service(self):
        async def fake_proxy(service, path, payload=None, *, timeout=60):
            return {"ok": True, "texto": "hola", "service": service, "path": path}
        with patch("modulos.Infinity.inference.server._proxy_json", side_effect=fake_proxy) as proxy:
            result = self.client.post("/v1/audio/transcriptions", json={"audio_base64": "YQ==", "extension": "wav"})
        self.assertEqual(result.status_code, 200)
        self.assertEqual(result.json()["texto"], "hola")
        self.assertEqual(proxy.call_args.args[:2], ("infinity", "/voice/transcribe"))

    def test_health_and_model_endpoints_keep_service_contract(self):
        health = self.client.get("/health")
        self.assertEqual(health.status_code, 200)
        self.assertEqual(health.json()["service"], "infinity_inference")
        self.assertIn("backends", health.json())
        models = self.client.get("/v1/models")
        self.assertEqual(models.status_code, 200)
        self.assertEqual(models.json()["object"], "list")

    def test_sessions_create_read_and_delete(self):
        created = self.client.post("/v1/sessions", json={"system": "breve"})
        self.assertEqual(created.status_code, 200)
        session_id = created.json()["id"]
        detail = self.client.get(f"/v1/sessions/{session_id}")
        self.assertEqual(detail.json()["messages"][0]["content"], "breve")
        deleted = self.client.delete(f"/v1/sessions/{session_id}")
        self.assertTrue(deleted.json()["deleted"])

    def test_backend_admin_and_cache_clear(self):
        backends = self.client.get("/admin/backends")
        self.assertEqual(backends.status_code, 200)
        selected = self.client.post("/admin/backend", json={"backend": "auto"})
        self.assertEqual(selected.status_code, 200)
        cleared = self.client.post("/admin/cache/clear", json={})
        self.assertEqual(cleared.status_code, 200)
        self.assertIn("cache", cleared.json())

    def test_streaming_openai_chunks(self):
        def fake_stream(messages, options, model):
            return "test.gguf", "llama-cli", iter(["hola", " mundo"])
        with patch("modulos.Infinity.inference.server.ENGINE.stream", side_effect=fake_stream):
            response = self.client.post("/v1/chat/completions", json={"stream": True,
                "messages": [{"role": "user", "content": "hola"}]})
        self.assertEqual(response.status_code, 200)
        self.assertIn("data: [DONE]", response.text)
        self.assertIn("hola", response.text)

    def test_completion_uses_engine_and_persists_session(self):
        session_id = self.client.post("/v1/sessions", json={}).json()["id"]
        response = {"id": "test", "object": "chat.completion", "model": "test.gguf",
                    "choices": [{"index": 0, "message": {"role": "assistant", "content": "hola"},
                                 "finish_reason": "stop"}]}
        with patch("modulos.Infinity.inference.server.ENGINE.complete", return_value=response):
            result = self.client.post("/v1/chat/completions", json={"session_id": session_id, "input": "hola"})
        self.assertEqual(result.status_code, 200)
        self.assertEqual(result.json()["choices"][0]["message"]["content"], "hola")
        saved = self.client.get(f"/v1/sessions/{session_id}").json()["messages"]
        self.assertEqual([item["role"] for item in saved], ["user", "assistant"])
        self.client.delete(f"/v1/sessions/{session_id}")


if __name__ == "__main__":
    unittest.main()


class MCPHttpApiTests(unittest.TestCase):
    def test_mcp_transport_initialize(self):
        from modulos.MCP.server import app as mcp_app
        result = TestClient(mcp_app).post("/mcp", json={"jsonrpc": "2.0", "id": 1, "method": "initialize",
                                                        "params": {"protocolVersion": "2025-03-26"}})
        self.assertEqual(result.status_code, 200)
        self.assertEqual(result.json()["result"]["serverInfo"]["name"], "Infinity MCP")
