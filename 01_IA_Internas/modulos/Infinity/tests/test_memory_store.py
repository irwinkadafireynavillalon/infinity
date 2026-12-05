import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from modulos.Memoria import memory


class MemoryStoreTests(unittest.TestCase):
    def test_add_document_is_idempotent_and_refreshes_content(self):
        with tempfile.TemporaryDirectory() as directory:
            db = Path(directory) / "memory.db"
            with patch.object(memory, "DB_PATH", db), patch.object(memory, "MAX_SIZE_BYTES", 10**9):
                memory.add_document("doc:readme", "contenido inicial de Infinity")
                memory.add_document("doc:readme", "contenido actualizado de Infinity")
                self.assertEqual(memory.count_documents(), 1)
                rows = memory.list_documents(10)
                self.assertEqual(len(rows), 1)
                self.assertEqual(rows[0]["content"], "contenido actualizado de Infinity")
                hits = memory.search("actualizado")
                self.assertEqual([item["id"] for item in hits], ["doc:readme"])

    def test_add_document_rejects_empty_identity_or_content(self):
        with self.assertRaises(ValueError):
            memory.add_document("", "contenido")
        with self.assertRaises(ValueError):
            memory.add_document("doc:empty", "   ")


if __name__ == "__main__":
    unittest.main()
