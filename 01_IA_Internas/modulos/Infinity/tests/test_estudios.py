import tempfile
import unittest
from pathlib import Path

import httpx

from modulos.Estudios import server as estudios


class EstudiosApiTests(unittest.IsolatedAsyncioTestCase):
    async def asyncSetUp(self):
        self.temp = tempfile.TemporaryDirectory()
        estudios.DB_PATH = Path(self.temp.name) / "estudios.sqlite3"
        estudios._initialize()
        self.client = httpx.AsyncClient(
            transport=httpx.ASGITransport(app=estudios.app),
            base_url="http://test",
        )

    async def asyncTearDown(self):
        await self.client.aclose()
        self.temp.cleanup()

    async def test_session_notes_and_progress(self):
        created = await self.client.post("/sessions", json={
            "title": "Álgebra básica",
            "subject": "Matemáticas",
            "goal": "Resolver ecuaciones lineales",
        })
        self.assertEqual(created.status_code, 200)
        session_id = created.json()["id"]
        note = await self.client.post(f"/sessions/{session_id}/notes", json={
            "content": "Una ecuación lineal tiene variable de primer grado.",
            "role": "note",
        })
        self.assertEqual(note.status_code, 200)
        detail = await self.client.get(f"/sessions/{session_id}")
        self.assertEqual(len(detail.json()["notes"]), 1)
        progress = await self.client.get("/progress")
        self.assertEqual(progress.json()["sessions"], 1)
        self.assertEqual(progress.json()["notes"], 1)

    async def test_default_learning_rules_and_health(self):
        rules = await self.client.get("/rules")
        self.assertEqual(rules.status_code, 200)
        self.assertGreaterEqual(len(rules.json()["rules"]), 4)
        health = await self.client.get("/health")
        self.assertEqual(health.json()["status"], "ok")

    async def test_models_endpoint_exposes_registry(self):
        response = await self.client.get("/models")
        self.assertEqual(response.status_code, 200)
        self.assertIn("models", response.json())


if __name__ == "__main__":
    unittest.main()
