import tempfile
import unittest
from pathlib import Path

from modulos.Infinity.agent_runtime import AgentToolRuntime
from modulos.Infinity.evidence_store import EvidenceStore


class AgentToolRuntimeTests(unittest.TestCase):
    def test_tool_registry_exposes_core_modules(self):
        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(EvidenceStore(Path(directory)))
            names = {item["name"] for item in runtime.list_tools()}
            self.assertIn("system.capabilities", names)
            self.assertIn("studio.create_android_app", names)
            self.assertIn("studio.build_android_app", names)
            self.assertIn("taller.diagnostics", names)
            self.assertIn("memory.search", names)
            self.assertIn("models.catalog", names)
            self.assertIn("models.recommend", names)
            self.assertIn("learning.stats", names)
            self.assertIn("offline.cache_file", names)
            self.assertIn("offline.read_cached", names)

    def test_natural_language_intent_only_routes_clear_read_only_queries(self):
        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(EvidenceStore(Path(directory)))
            self.assertEqual(runtime.suggest_tool("diagnostica dispositivos conectados")["name"], "taller.diagnostics")
            self.assertEqual(runtime.suggest_tool("qué herramientas tienes")["name"], "system.capabilities")
            self.assertEqual(runtime.suggest_tool("qué modelos tienes instalados")["name"], "models.catalog")
            self.assertEqual(runtime.suggest_tool("qué modelo usar para programar Kotlin")["name"], "models.recommend")
            self.assertEqual(runtime.suggest_tool("cómo va el aprendizaje")["name"], "learning.stats")
            self.assertEqual(runtime.suggest_tool("busca en el repositorio el módulo de voz")["name"], "workspace.search")
            self.assertEqual(runtime.suggest_tool("crea un proyecto Android llamado Calculadora")["name"], "studio.create_android_app")
            self.assertEqual(runtime.suggest_tool("compila el proyecto Calculadora")["name"], "studio.build_android_app")
            self.assertIsNone(runtime.suggest_tool("borra todos los archivos del teléfono"))

    def test_registered_tool_runs_through_supervisor_and_writes_evidence(self):
        with tempfile.TemporaryDirectory() as directory:
            ledger = EvidenceStore(Path(directory))
            runtime = AgentToolRuntime(ledger)
            runtime.specs["test.echo"] = {
                "module": "Tests",
                "description": "Herramienta temporal de prueba.",
                "input": {},
                "handler": lambda args: {"ok": True, "value": "verified"},
            }
            result = runtime.execute("test.echo", {}, task_id="runtime-test")
            self.assertEqual(result["status"], "completed")
            self.assertEqual(result["result"]["value"], "verified")
            self.assertTrue(result["evidence_integrity"]["valid"])

    def test_unknown_tool_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(EvidenceStore(Path(directory)))
            with self.assertRaises(KeyError):
                runtime.execute("shell.arbitrary", {})


if __name__ == "__main__":
    unittest.main()
