import tempfile
import unittest
from pathlib import Path

from modulos.Infinity.agent_runtime import AgentToolRuntime
from modulos.Infinity.evidence_store import EvidenceStore
from modulos.Infinity.learning_store import LearningStore
from modulos.Infinity import offline_cache


class AgentToolRuntimeTests(unittest.TestCase):
    def test_tool_registry_exposes_core_modules(self):
        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(EvidenceStore(Path(directory) / 'evidence'), LearningStore(Path(directory) / 'learning.sqlite3'))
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
            self.assertIn("models.catalog", names)
            self.assertIn("models.recommend", names)
            self.assertIn("learning.stats", names)
            self.assertIn("media.providers", names)
            self.assertIn("media.generate_image", names)
            self.assertIn("media.generate_video", names)
            self.assertIn("estudios.tutor_ask", names)
            self.assertIn("estudios.tutor_plan", names)
            self.assertIn("estudios.create_session", names)
            self.assertIn("estudios.progress", names)
            self.assertIn("voice.capabilities", names)
            self.assertIn("voice.transcribe", names)
            self.assertIn("agent.autonomous_task", names)
            self.assertIn("studio.tool_catalog", names)
            self.assertIn("studio.write_project_file", names)
            self.assertIn("taller.tools", names)
            self.assertIn("taller.devices", names)
            self.assertIn("security.snapshot", names)
            self.assertIn("security.network", names)
            self.assertIn("system.tasks", names)
            self.assertIn("system.task_plan", names)
            self.assertIn("system.run_task", names)
            self.assertIn("system.apps", names)
            self.assertIn("system.uninstall_user_app", names)
            self.assertIn("files.browse", names)
            self.assertIn("files.read", names)
            self.assertIn("files.create_folder", names)
            self.assertIn("files.rename", names)
            self.assertIn("files.copy", names)
            self.assertIn("files.move", names)
            self.assertIn("files.delete", names)
            self.assertIn("files.write", names)
            self.assertIn("memory.stats", names)
            self.assertIn("memory.documents", names)
            self.assertIn("memory.add_document", names)
            self.assertIn("memory.vector_stats", names)
            self.assertIn("memory.vectors", names)
            self.assertIn("inference.status", names)
            self.assertIn("inference.models", names)
            self.assertIn("terminal.environment", names)
            self.assertIn("terminal.files", names)
            self.assertIn("portal.catalog", names)
            self.assertIn("portal.services", names)
            self.assertIn("portal.apps", names)
            self.assertIn("portal.support_categories", names)
            self.assertIn("portal.support_ticket", names)
            self.assertIn("portal.create_support_ticket", names)
            tools_by_name = {item["name"]: item for item in runtime.list_tools()}
            for name in (
                "system.run_task", "system.uninstall_user_app", "files.create_folder",
                "files.rename", "files.copy", "files.move", "files.delete", "files.write",
                "memory.add_document", "portal.create_support_ticket",
                "offline.cache_file", "studio.create_android_app", "studio.build_android_app",
                "studio.write_project_file", "media.generate_image", "media.edit_image",
                "media.generate_video", "media.edit_video", "estudios.create_session",
                "estudios.add_note", "estudios.complete_session", "estudios.add_rule",
            ):
                self.assertTrue(tools_by_name[name]["approval_required"], name)
            for name in (
                "security.snapshot", "security.network", "system.task_plan",
                "files.browse", "files.read", "memory.stats", "memory.documents",
                "terminal.environment", "terminal.files", "portal.catalog",
                "portal.services", "portal.apps", "portal.support_categories", "portal.support_ticket",
            ):
                self.assertFalse(tools_by_name[name]["approval_required"], name)

    def test_natural_language_intent_only_routes_clear_read_only_queries(self):
        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(EvidenceStore(Path(directory) / 'evidence'), LearningStore(Path(directory) / 'learning.sqlite3'))
            self.assertEqual(runtime.suggest_tool("diagnostica dispositivos conectados")["name"], "taller.diagnostics")
            self.assertEqual(runtime.suggest_tool("inventario de dispositivos")["name"], "taller.devices")
            self.assertEqual(runtime.suggest_tool("catálogo de herramientas de studio")["name"], "studio.tool_catalog")
            self.assertEqual(runtime.suggest_tool("qué herramientas tienes")["name"], "system.capabilities")
            self.assertEqual(runtime.suggest_tool("qué modelos tienes instalados")["name"], "models.catalog")
            self.assertEqual(runtime.suggest_tool("qué modelo usar para programar Kotlin")["name"], "models.recommend")
            self.assertEqual(runtime.suggest_tool("cómo va el aprendizaje")["name"], "learning.stats")
            self.assertEqual(runtime.suggest_tool("qué proveedores de imagen tienes")["name"], "media.providers")
            self.assertEqual(runtime.suggest_tool("crea una imagen de un castillo futurista")["name"], "media.generate_image")
            self.assertEqual(runtime.suggest_tool("ayúdame a estudiar física")["name"], "estudios.tutor_ask")
            self.assertEqual(runtime.suggest_tool("crea una sesión de estudio de matemáticas")["name"], "estudios.create_session")
            self.assertEqual(runtime.suggest_tool("hazme un plan de estudio de álgebra")["name"], "estudios.tutor_plan")
            self.assertEqual(runtime.suggest_tool("busca en el repositorio el módulo de voz")["name"], "workspace.search")
            self.assertEqual(runtime.suggest_tool("crea un proyecto Android llamado Calculadora")["name"], "studio.create_android_app")
            self.assertEqual(runtime.suggest_tool("compila el proyecto Calculadora")["name"], "studio.build_android_app")
            self.assertIsNone(runtime.suggest_tool("borra todos los archivos del teléfono"))

    def test_registered_tool_runs_through_supervisor_and_writes_evidence(self):
        with tempfile.TemporaryDirectory() as directory:
            ledger = EvidenceStore(Path(directory))
            runtime = AgentToolRuntime(ledger, LearningStore(Path(directory) / 'learning.sqlite3'))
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

    def test_offline_cache_tool_copies_and_verifies_workspace_file(self):
        with tempfile.TemporaryDirectory() as directory:
            original_root = offline_cache.CACHE_ROOT
            offline_cache.CACHE_ROOT = Path(directory) / "cache"
            try:
                runtime = AgentToolRuntime(
                    EvidenceStore(Path(directory) / "evidence"),
                    LearningStore(Path(directory) / "learning.sqlite3"),
                )
                result = runtime.execute(
                    "offline.cache_file",
                    {"path": "Infinity/registry.json", "module": "test", "category": "docs", "name": "registry.json"},
                    task_id="offline-cache-test",
                )
                self.assertEqual(result["status"], "completed")
                self.assertTrue(result["evidence_integrity"]["valid"])
            finally:
                offline_cache.CACHE_ROOT = original_root

    def test_autonomous_task_plans_only_allowlisted_tools_and_verifies_steps(self):
        from unittest.mock import patch

        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(
                EvidenceStore(Path(directory) / "evidence"),
                LearningStore(Path(directory) / "learning.sqlite3"),
            )
            runtime.specs["test.echo"] = {
                "module": "Tests",
                "description": "Herramienta local de eco.",
                "input": {"message": "texto"},
                "handler": lambda args: {"ok": True, "message": args["message"]},
            }
            planner_response = {
                "choices": [{
                    "message": {
                        "content": '{"steps":[{"tool":"test.echo","arguments":{"message":"resultado verificado"},"purpose":"probar ejecución"}]}'
                    }
                }]
            }
            with patch("modulos.Infinity.agent_runtime._post_json", return_value=planner_response):
                result = runtime.execute(
                    "agent.autonomous_task",
                    {"goal": "Ejecuta una prueba local de eco."},
                    task_id="autonomous-test",
                )
            self.assertEqual(result["status"], "completed")
            self.assertEqual(result["result"]["completed_steps"], 1)
            self.assertTrue(result["result"]["steps"][0]["evidence_integrity"]["valid"])
            self.assertTrue(result["evidence_integrity"]["valid"])

    def test_autonomous_planner_rejects_unregistered_tools(self):
        from unittest.mock import patch

        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(
                EvidenceStore(Path(directory) / "evidence"),
                LearningStore(Path(directory) / "learning.sqlite3"),
            )
            response = {
                "choices": [{
                    "message": {
                        "content": '{"steps":[{"tool":"shell.arbitrary","arguments":{},"purpose":"invalid"}]}'
                    }
                }]
            }
            with patch("modulos.Infinity.agent_runtime._post_json", return_value=response):
                with self.assertRaises(RuntimeError):
                    runtime._plan_autonomous("Haz algo no permitido.")

    def test_security_system_and_files_adapters_use_registered_services(self):
        from unittest.mock import patch

        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(
                EvidenceStore(Path(directory) / "evidence"),
                LearningStore(Path(directory) / "learning.sqlite3"),
            )
            with patch("modulos.Infinity.agent_runtime._get_json", return_value={"ok": True}) as get_json:
                runtime.specs["security.network"]["handler"]({})
                get_json.assert_called_with("security", "/network")
                runtime.specs["files.browse"]["handler"]({"path": "Documentos/proyecto"})
                get_json.assert_called_with("files", "/browse?path=Documentos/proyecto")
                runtime.specs["system.task_plan"]["handler"]({"task_id": "check_mcp_health"})
                get_json.assert_called_with("system", "/tasks/check_mcp_health/plan")

            with patch("modulos.Infinity.agent_runtime._post_json", return_value={"status": "ok"}) as post_json:
                runtime.specs["files.write"]["handler"]({
                    "path": "notas/prueba.txt", "content": "contenido", "overwrite": True,
                })
                args, kwargs = post_json.call_args
                self.assertEqual(args[0:2], ("files", "/write"))
                self.assertEqual(args[2], {
                    "path": "notas/prueba.txt", "content": "contenido",
                    "overwrite": True, "confirm": True,
                })
                runtime.specs["system.run_task"]["handler"]({
                    "task_id": "check_mcp_health", "plan_token": "token-de-prueba",
                })
                args, kwargs = post_json.call_args
                self.assertEqual(args[0:2], ("system", "/tasks/check_mcp_health/run"))
                self.assertEqual(args[2], {"confirm": True, "plan_token": "token-de-prueba"})
                self.assertEqual(kwargs.get("timeout"), 1200)

    def test_memory_portal_terminal_and_inference_adapters(self):
        from unittest.mock import patch

        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(
                EvidenceStore(Path(directory) / "evidence"),
                LearningStore(Path(directory) / "learning.sqlite3"),
            )
            with patch("modulos.Infinity.agent_runtime._get_json", return_value={"ok": True}) as get_json:
                runtime.specs["memory.documents"]["handler"]({})
                get_json.assert_called_with("memory", "/documents")
                runtime.specs["terminal.files"]["handler"]({"path": "workspace/proyecto"})
                get_json.assert_called_with("terminal", "/api/files?path=workspace/proyecto")
                runtime.specs["portal.catalog"]["handler"]({"q": "KDF Studio"})
                get_json.assert_called_with("portal", "/api/catalog?q=KDF%20Studio")
                runtime.specs["inference.status"]["handler"]({})
                get_json.assert_called_with("inference", "/health")

            with patch("modulos.Infinity.agent_runtime._post_json", return_value={"status": "saved"}) as post_json:
                runtime.specs["memory.add_document"]["handler"]({"id": "nota-1", "content": "contenido"})
                args, _kwargs = post_json.call_args
                self.assertEqual(args[0:2], ("memory", "/documents"))
                self.assertEqual(args[2], {"id": "nota-1", "content": "contenido"})
                runtime.specs["portal.create_support_ticket"]["handler"]({
                    "category": "otro", "subject": "Prueba", "message": "Solicitud",
                })
                args, _kwargs = post_json.call_args
                self.assertEqual(args[0:2], ("portal", "/api/support/tickets"))
                self.assertEqual(args[2], {
                    "category": "otro", "subject": "Prueba", "message": "Solicitud",
                })

    def test_unknown_tool_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            runtime = AgentToolRuntime(EvidenceStore(Path(directory) / 'evidence'), LearningStore(Path(directory) / 'learning.sqlite3'))
            with self.assertRaises(KeyError):
                runtime.execute("shell.arbitrary", {})


if __name__ == "__main__":
    unittest.main()
