import tempfile
import unittest
from pathlib import Path

from modulos.Infinity.learning_store import LearningStore


class LearningStoreTests(unittest.TestCase):
    def test_records_only_tool_metrics_and_calculates_reliability(self):
        with tempfile.TemporaryDirectory() as directory:
            store = LearningStore(Path(directory) / "learning.sqlite3")
            store.record("system.capabilities", "completed", 18.5)
            store.record("system.capabilities", "needs_attention", 40.0, "verification_or_execution")
            stats = store.stats("system.capabilities")
            self.assertFalse(stats["stores_prompts"])
            self.assertEqual(stats["tools"][0]["runs"], 2)
            self.assertEqual(stats["tools"][0]["successes"], 1)
            self.assertEqual(stats["tools"][0]["success_rate"], 0.5)


if __name__ == "__main__":
    unittest.main()
