import tempfile
import unittest
from pathlib import Path

from modulos.Infinity.constructor_engine import _validate_content


class ConstructorValidationTests(unittest.TestCase):
    def test_valid_python_is_accepted(self):
        with tempfile.TemporaryDirectory() as directory:
            _validate_content(Path(directory) / "safe.py", "VALUE = 1\n")

    def test_hardcoded_api_credentials_are_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            with self.assertRaisesRegex(ValueError, "clave o secreto"):
                _validate_content(Path(directory) / "config.py", 'API_KEY = "this-is-a-long-hardcoded-secret-value"\n')

    def test_private_key_material_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            with self.assertRaisesRegex(ValueError, "clave o secreto"):
                _validate_content(Path(directory) / "key.txt", "-----BEGIN OPENSSH PRIVATE KEY-----\n")


if __name__ == "__main__":
    unittest.main()
