import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from modulos.Memoria.vector_store import store


class VectorStoreTests(unittest.TestCase):
    def test_insert_search_and_update(self):
        with tempfile.TemporaryDirectory() as directory:
            db = Path(directory) / "vectors.sqlite3"
            with patch.object(store, "DB_PATH", db):
                store.add_vector("a", "texto A", [1.0, 0.0], {"kind": "test"})
                store.add_vector("b", "texto B", [0.0, 1.0])
                results = store.search_vector([0.9, 0.1], k=2)
                self.assertEqual(results[0]["id"], "a")
                self.assertGreater(results[0]["score"], results[1]["score"])
                store.add_vector("a", "texto A actualizado", [1.0, 0.0])
                self.assertEqual(store.stats()["count"], 2)
                updated = next(item for item in store.list_vectors(10) if item["id"] == "a")
                self.assertEqual(updated["text"], "texto A actualizado")

    def test_dimension_mismatch_is_skipped(self):
        with tempfile.TemporaryDirectory() as directory:
            with patch.object(store, "DB_PATH", Path(directory) / "vectors.sqlite3"):
                store.add_vector("a", "texto", [1.0, 0.0])
                self.assertEqual(store.search_vector([1.0, 0.0, 0.0]), [])

    def test_invalid_embeddings_are_rejected(self):
        with self.assertRaises(ValueError):
            store._vector([0.0, 0.0])
        with self.assertRaises(ValueError):
            store._vector([float("nan")])

    def test_vector_dimensions_and_payload_sizes_are_bounded(self):
        with self.assertRaises(ValueError):
            store._vector([1.0] * (store.MAX_VECTOR_DIMENSIONS + 1))
        with tempfile.TemporaryDirectory() as directory:
            with patch.object(store, "DB_PATH", Path(directory) / "vectors.sqlite3"):
                with self.assertRaises(ValueError):
                    store.add_vector("a", "x" * (store.MAX_TEXT_CHARS + 1), [1.0])
                with self.assertRaises(ValueError):
                    store.add_vector("a", "texto", [1.0], {"payload": "x" * store.MAX_METADATA_BYTES})


    def test_total_quota_rejects_without_pruning_existing_vectors(self):
        with tempfile.TemporaryDirectory() as directory:
            db = Path(directory) / "vectors.sqlite3"
            with patch.object(store, "DB_PATH", db), patch.object(store, "MAX_VECTOR_STORE_BYTES", 10**9):
                store.add_vector("keep", "memoria conservada", [1.0, 0.0])
                current_size = store._db_size_bytes()
                with patch.object(store, "MAX_VECTOR_STORE_BYTES", current_size + 1):
                    with self.assertRaisesRegex(ValueError, "No se borró ningún vector"):
                        store.add_vector("new", "nuevo contenido", [0.0, 1.0])
                self.assertEqual(store.stats()["count"], 1)
                self.assertEqual(store.list_vectors(1)[0]["id"], "keep")


if __name__ == "__main__":
    unittest.main()
