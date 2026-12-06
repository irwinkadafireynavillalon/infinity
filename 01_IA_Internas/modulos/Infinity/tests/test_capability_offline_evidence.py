import hashlib
import tempfile
import unittest
from pathlib import Path

from modulos.Infinity.offline_cache import DEFAULT_QUOTA_BYTES, cache_status, get_bytes, put_bytes
from modulos.Infinity.evidence_store import EvidenceStore
from modulos.Infinity.capability_inventory import module_inventory
from modulos.Infinity import capability_inventory as inventory_module


class OfflineCacheTests(unittest.TestCase):
    def test_categories_share_one_module_quota(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            payload = b"1" * 300
            put_bytes("studio", "models", "a.bin", payload, quota_bytes=512, root=root)
            with self.assertRaises(OSError):
                put_bytes("studio", "templates", "b.bin", payload, quota_bytes=512, root=root)
            put_bytes("taller", "guides", "b.bin", payload, quota_bytes=512, root=root)
            status = cache_status(root=root, quota_bytes=512)
            self.assertEqual(status["module_count"], 2)
            self.assertEqual(status["quota_bytes_per_module"], 512)
            self.assertEqual(get_bytes("studio", "models", "a.bin", root=root), payload)

    def test_cache_reports_aggregate_usage_per_module(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            put_bytes("studio", "docs", "a.txt", b"one", quota_bytes=512, root=root)
            put_bytes("studio", "commands", "b.txt", b"two", quota_bytes=512, root=root)
            status = cache_status(root=root, quota_bytes=512)
            self.assertEqual(status["module_count"], 1)
            self.assertEqual(status["modules"][0]["module"], "studio")
            self.assertEqual(status["quota_bytes_per_module"], 512)

    def test_search_reads_cached_text_without_network(self):
        from modulos.Infinity.offline_cache import search_cache
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            put_bytes("terminal", "knowledge", "python.txt", b"Termux Python build commands", root=root)
            result = search_cache("terminal", "python", root=root)
            self.assertEqual(result["module"], "terminal")
            self.assertIn("build commands", result["results"][0]["text"])

    def test_quota_rejects_overflow_without_partial_file(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            with self.assertRaises(OSError):
                put_bytes("taller", "firmware", "large.bin", b"12345", quota_bytes=4, root=root)
            self.assertFalse((root / "taller" / "firmware" / "large.bin").exists())

    def test_quota_includes_metadata_sidecar(self):
        with tempfile.TemporaryDirectory() as directory:
            with self.assertRaises(OSError):
                put_bytes("studio", "tiny", "x.bin", b"x", quota_bytes=1, root=Path(directory))

    def test_default_quota_is_200_mib(self):
        self.assertEqual(DEFAULT_QUOTA_BYTES, 200 * 1024 * 1024)

    def test_rejects_path_traversal(self):
        with tempfile.TemporaryDirectory() as directory:
            with self.assertRaises(ValueError):
                put_bytes("../outside", "models", "x.bin", b"x", root=Path(directory))


class EvidenceStoreTests(unittest.TestCase):
    def test_records_and_verifies_hash_chained_evidence(self):
        with tempfile.TemporaryDirectory() as directory:
            store = EvidenceStore(Path(directory))
            store.append("task-1", "verification", {"result": "passed"})
            result = store.verify("task-1")
            self.assertTrue(result["valid"])
            self.assertEqual(result["events"], 1)

    def test_redacts_credentials(self):
        with tempfile.TemporaryDirectory() as directory:
            store = EvidenceStore(Path(directory))
            event = store.append("task-2", "tool", {"message": "api_key=supersecret"})
            self.assertNotIn("supersecret", str(event))
            self.assertIn("[REDACTED]", str(event))

    def test_records_file_hash(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            artifact = root / "output.txt"
            artifact.write_text("evidence", encoding="utf-8")
            store = EvidenceStore(root / "evidence")
            event = store.record_file("task-3", artifact)
            self.assertEqual(event["details"]["sha256"], hashlib.sha256(b"evidence").hexdigest())


class CapabilityInventoryTests(unittest.TestCase):
    def test_inventory_discovers_fastapi_routes_by_ast_without_importing_server(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            media = root / "Media"
            media.mkdir()
            (media / "server.py").write_text(
                """from fastapi import FastAPI
app = FastAPI()
@app.get("/health")
def health():
    return {"status": "ok"}
@app.websocket("/ws/voice")
async def voice(websocket):
    return None
""",
                encoding="utf-8",
            )
            original = inventory_module.MODULES_ROOT
            inventory_module.MODULES_ROOT = root
            try:
                result = inventory_module.module_inventory()
                routes = result["modules"][0]["tools"]
                route = next(item for item in routes if item.get("route") == "/health")
                self.assertEqual(route["http_method"], "GET")
                self.assertFalse(route["executable"])
                voice = next(item for item in routes if item.get("route") == "/ws/voice")
                self.assertEqual(voice["http_method"], "WEBSOCKET")
            finally:
                inventory_module.MODULES_ROOT = original

    def test_inventory_reports_registered_modules_and_never_enables_execution(self):
        result = module_inventory()
        self.assertGreater(result["module_count"], 0)
        self.assertIn("policy", result)
        self.assertFalse(result["policy"]["discovery_executes_code"])
        self.assertTrue(all(not tool["executable"] for module in result["modules"] for tool in module["tools"]))


if __name__ == "__main__":
    unittest.main()
