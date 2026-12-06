import asyncio
import json
import tempfile
import time
import unittest
from pathlib import Path
from unittest.mock import patch

from modulos.Sistema.automation import engine


class AutomationPlanTests(unittest.TestCase):
    def setUp(self):
        self.tempdir = tempfile.TemporaryDirectory()
        self.root = Path(self.tempdir.name)
        self.outputs = self.root / "outputs"
        self.outputs.mkdir()
        self.tasks_file = self.root / "tasks.json"
        self.tasks_file.write_text(json.dumps(engine.DEFAULT_TASKS), encoding="utf-8")
        self.patches = [
            patch.object(engine, "OUTPUTS_DIR", self.outputs),
            patch.object(engine, "TASKS_FILE", self.tasks_file),
            patch.object(engine, "record_event"),
        ]
        for item in self.patches:
            item.start()
        self.addCleanup(self._cleanup)

    def _cleanup(self):
        for item in reversed(self.patches):
            item.stop()
        self.tempdir.cleanup()

    def _old_file(self, name, contents="old output"):
        path = self.outputs / name
        path.write_text(contents, encoding="utf-8")
        old = time.time() - 90000
        import os
        os.utime(path, (old, old))
        return path

    def test_cleanup_deletes_only_files_in_confirmed_plan(self):
        planned = self._old_file("planned.tmp")
        plan = engine.task_plan("cleanup_outputs")
        token = engine._plan_token(plan)
        result = asyncio.run(engine.run_task("cleanup_outputs", confirm=True, plan_token=token))
        self.assertEqual(result["result"]["status"], "ok")
        self.assertFalse(planned.exists())

    def test_new_old_file_invalidates_plan_and_is_preserved(self):
        first = self._old_file("first.tmp")
        plan = engine.task_plan("cleanup_outputs")
        token = engine._plan_token(plan)
        second = self._old_file("second.tmp")
        result = asyncio.run(engine.run_task("cleanup_outputs", confirm=True, plan_token=token))
        self.assertEqual(result["status"], "plan_changed")
        self.assertTrue(first.exists())
        self.assertTrue(second.exists())

    def test_cleanup_requires_current_plan_token(self):
        planned = self._old_file("planned.tmp")
        result = asyncio.run(engine.run_task("cleanup_outputs", confirm=True))
        self.assertEqual(result["status"], "plan_changed")
        self.assertTrue(planned.exists())


if __name__ == "__main__":
    unittest.main()
