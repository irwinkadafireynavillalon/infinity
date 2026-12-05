import sqlite3
import tempfile
import threading
import time
import unittest
from pathlib import Path

from modulos.Infinity.task_queue import PersistentTaskQueue


class FakeRuntime:
    specs = {"test.echo": {}}

    def __init__(self):
        self.called = threading.Event()

    def execute(self, tool, arguments, task_id=None):
        self.called.set()
        return {"task_id": task_id, "tool": tool, "status": "completed", "result": arguments}


class TaskQueueTests(unittest.TestCase):
    def test_persists_and_executes_task_in_background(self):
        with tempfile.TemporaryDirectory() as directory:
            runtime = FakeRuntime()
            queue = PersistentTaskQueue(runtime, Path(directory) / "tasks.sqlite3")
            task = queue.submit("test.echo", {"message": "hello"})
            self.assertEqual(task["status"], "queued")
            queue.start()
            self.assertTrue(runtime.called.wait(3))
            deadline = time.monotonic() + 3
            result = queue.get(task["task_id"])
            while result["status"] == "running" and time.monotonic() < deadline:
                time.sleep(0.01)
                result = queue.get(task["task_id"])
            self.assertEqual(result["status"], "completed")
            self.assertEqual(result["result"]["result"]["message"], "hello")
            queue.stop()

    def test_can_cancel_task_before_worker_starts(self):
        with tempfile.TemporaryDirectory() as directory:
            queue = PersistentTaskQueue(FakeRuntime(), Path(directory) / "tasks.sqlite3")
            task = queue.submit("test.echo", {})
            cancelled = queue.cancel(task["task_id"])
            self.assertEqual(cancelled["status"], "cancelled")

    def test_interrupted_running_task_is_not_replayed_after_restart(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "tasks.sqlite3"
            queue = PersistentTaskQueue(FakeRuntime(), path)
            with sqlite3.connect(path) as db:
                now = time.time()
                db.execute(
                    "INSERT INTO tasks(task_id,tool,arguments_json,status,created_at,updated_at,started_at) VALUES(?,?,?,?,?,?,?)",
                    ("interrupted", "test.echo", "{}", "running", now, now, now),
                )
            restarted = PersistentTaskQueue(FakeRuntime(), path)
            task = restarted.get("interrupted")
            self.assertEqual(task["status"], "needs_attention")
            self.assertIn("no se repitió", task["error"])

    def test_unknown_tools_are_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            queue = PersistentTaskQueue(FakeRuntime(), Path(directory) / "tasks.sqlite3")
            with self.assertRaises(KeyError):
                queue.submit("shell.anything", {})


if __name__ == "__main__":
    unittest.main()
