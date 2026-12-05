import tempfile
import unittest
from pathlib import Path

from modulos.Infinity.model_registry import (
    CHAT_PRIORITY, EMBEDDING_MODELS, chat_models, model_inventory, select_model_for_prompt,
)


class ModelRegistryTests(unittest.TestCase):
    def make_model(self, root: Path, name: str):
        path = root / name
        path.write_bytes(b"0" * (1024 * 1024 + 1))
        return path

    def test_coder_model_selected_for_studio_work(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            self.make_model(root, "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf")
            selected, reason = select_model_for_prompt("programa una app Kotlin", root)
            self.assertEqual(selected, "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf")
            self.assertIn("Programación", reason)

    def test_embedding_and_vision_models_are_not_chat_models(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            self.make_model(root, EMBEDDING_MODELS[0])
            self.make_model(root, "SmolVLM-256M-Instruct-Q8_0.gguf")
            self.assertEqual(chat_models(root), {})
            with self.assertRaises(FileNotFoundError):
                select_model_for_prompt("hola", root)

    def test_corrupt_gemma3_is_quarantined_not_selected_or_deleted(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            path = self.make_model(root, "gemma-3-270m.Q8_0.gguf")
            inventory = model_inventory(root)
            entry = next(item for item in inventory["models"] if item["name"] == path.name)
            self.assertEqual(entry["status"], "quarantined")
            self.assertFalse(entry["selectable_for_chat"])
            self.assertTrue(path.is_file())

    def test_only_supported_priority_models_are_chat_candidates(self):
        self.assertNotIn("gemma-3-270m.Q8_0.gguf", CHAT_PRIORITY)
        self.assertNotIn("SmolVLM-256M-Instruct-Q8_0.gguf", CHAT_PRIORITY)
        self.assertNotIn(EMBEDDING_MODELS[0], CHAT_PRIORITY)


if __name__ == "__main__":
    unittest.main()
