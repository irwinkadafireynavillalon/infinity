import json
import tempfile
import unittest
from pathlib import Path

from modulos.Infinity.evidence_store import EvidenceStore
from modulos.Infinity.task_supervisor import (
    Verification, classify_risk, load_task, run_supervised,
)


class TaskSupervisorTests(unittest.TestCase):
    def test_routine_task_runs_without_user_confirmation(self):
        result = run_supervised(
            "Revisa y documenta los módulos",
            lambda task, repairs: {"changed": True},
            lambda task, output, attempt: Verification(True, evidence=["unit tests passed"]),
        )
        self.assertEqual(result.status, "completed")
        self.assertFalse(result.requires_approval)
        self.assertEqual(result.attempts, 1)

    def test_refuter_rejects_then_automatic_repair_passes(self):
        calls = []
        def execute(task, repairs):
            calls.append(list(repairs))
            return {"iteration": len(calls)}
        def verify(task, output, attempt):
            if attempt == 1:
                return Verification(False, ["falta una prueba"], ["añade la prueba"])
            return Verification(True, evidence=["test suite green"])
        result = run_supervised("Añade una prueba", execute, verify, max_attempts=3)
        self.assertEqual(result.status, "completed")
        self.assertEqual(result.attempts, 2)
        self.assertEqual(calls[1], ["añade la prueba"])

    def test_unresolved_task_is_not_marked_complete(self):
        result = run_supervised(
            "Implementa función",
            lambda task, repairs: "draft",
            lambda task, output, attempt: Verification(False, ["sigue fallando"], ["corrige"]),
            max_attempts=2,
        )
        self.assertEqual(result.status, "needs_attention")
        self.assertEqual(result.attempts, 2)

    def test_irreversible_and_external_actions_require_approval(self):
        for request in ("Elimina la base de datos", "Publicar en producción", "Compra el dominio"):
            result = run_supervised(request, lambda *_: self.fail("must not execute"),
                                    lambda *_: Verification(True))
            self.assertEqual(result.status, "awaiting_approval")
            self.assertTrue(result.requires_approval)

    def test_explicit_approval_allows_execution(self):
        result = run_supervised(
            "Publicar en producción",
            lambda *_: "published",
            lambda *_: Verification(True),
            approval_granted=True,
        )
        self.assertEqual(result.status, "completed")

    def test_supervisor_writes_verifiable_evidence(self):
        with tempfile.TemporaryDirectory() as directory:
            ledger = EvidenceStore(Path(directory))
            result = run_supervised(
                "Verifica el inventario",
                lambda *_: {"ok": True},
                lambda *_: Verification(True, evidence=["inventory checked"]),
                evidence_store=ledger,
                task_id="evidence-task",
            )
            self.assertEqual(result.status, "completed")
            report = ledger.verify("evidence-task")
            self.assertTrue(report["valid"])
            self.assertGreaterEqual(report["events"], 4)

    def test_state_is_atomically_persisted(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "task.json"
            result = run_supervised(
                "Analiza el catálogo",
                lambda *_: {"ok": True},
                lambda *_: Verification(True, evidence=["catalog checked"]),
                state_path=path,
                task_id="test-task",
            )
            saved = load_task(path)
            self.assertEqual(saved["task_id"], result.task_id)
            self.assertEqual(saved["status"], "completed")
            self.assertTrue(json.loads(path.read_text())["history"])


if __name__ == "__main__":
    unittest.main()
