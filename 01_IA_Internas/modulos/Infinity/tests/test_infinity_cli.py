import unittest

from modulos.Infinity.cli import build_parser


class InfinityCliTests(unittest.TestCase):
    def test_backend_command_parses(self):
        args = build_parser().parse_args(["backend", "use", "llama-cli"])
        self.assertEqual((args.command, args.name), ("backend", "llama-cli"))

    def test_models_download_requires_name_and_url(self):
        args = build_parser().parse_args(["models", "download", "m.gguf", "https://example.invalid/m.gguf"])
        self.assertEqual(args.model_command, "download")
        self.assertEqual(args.name, "m.gguf")

    def test_chat_direct_flag(self):
        args = build_parser().parse_args(["chat", "hola", "--direct"])
        self.assertTrue(args.direct)
        self.assertEqual(args.prompt, ["hola"])


if __name__ == "__main__":
    unittest.main()
