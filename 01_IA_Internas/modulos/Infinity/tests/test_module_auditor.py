import json
import tempfile
import unittest
from pathlib import Path

from modulos.Infinity.module_auditor import audit


class ModuleAuditorTests(unittest.TestCase):
    def test_valid_module_registry_and_catalog(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            (root / "Infinity").mkdir()
            (root / "Servidor" / "ui").mkdir(parents=True)
            (root / "Media").mkdir()
            (root / "Servidor" / "ui" / "app.py").write_text("app = object()")
            registry = {
                "product": "Infinity",
                "services": {
                    "infinity": {"port": 4445, "app": "modulos.Servidor.ui.app:app"},
                    "media": {"port": 4447, "app": "modulos.Media.server:app"},
                },
                "capabilities": {
                    "agents": {"owner": "infinity", "path": "Infinity"},
                    "media": {"owner": "media", "path": "Media"},
                },
            }
            (root / "Media" / "server.py").write_text("app = object()")
            catalog = {
                "product": "Infinity",
                "modules": [
                    {"id": "infinity", "root": "Infinity", "service_id": "infinity", "capabilities": ["agents"]},
                    {"id": "media", "root": "Media", "service_id": "media", "capabilities": ["media"]},
                ],
            }
            report = audit(registry, catalog, root)
            self.assertTrue(report["ok"], report["errors"])
            self.assertEqual(report["services_checked"], 2)
            self.assertEqual(report["modules_checked"], 2)

    def test_real_infinity_registry_catalog_is_structurally_consistent(self):
        modules_root = Path(__file__).resolve().parents[1].parent
        registry = json.loads((modules_root / "Infinity" / "registry.json").read_text(encoding="utf-8"))
        catalog = json.loads((modules_root / "Infinity" / "extensions" / "catalog.json").read_text(encoding="utf-8"))

        report = audit(registry, catalog, modules_root)
        self.assertTrue(report["ok"], report["errors"])
        module_ids = {item["id"] for item in catalog["modules"]}
        self.assertIn("portal", module_ids)
        self.assertIn("terminal", module_ids)
        self.assertEqual(report["services_checked"], 13)
        self.assertEqual(report["modules_checked"], 13)

    def test_detects_missing_entrypoints_duplicate_ports_and_unknown_capabilities(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            (root / "Infinity").mkdir()
            registry = {
                "product": "Infinity",
                "services": {
                    "one": {"port": 4445, "app": "modulos.Missing.server:app"},
                    "two": {"port": 4445, "app": "modulos.Missing.other:app"},
                },
                "capabilities": {},
            }
            catalog = {
                "product": "Infinity",
                "modules": [
                    {"id": "one", "root": "Infinity", "service_id": "one", "capabilities": ["unknown"]},
                ],
            }
            report = audit(registry, catalog, root)
            self.assertFalse(report["ok"])
            self.assertGreaterEqual(len(report["errors"]), 4)


if __name__ == "__main__":
    unittest.main()
