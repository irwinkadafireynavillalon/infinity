import os
import unittest
from pathlib import Path
from unittest.mock import patch

from modulos.Infinity.inference import native_engine as engine


class NativeEngineTests(unittest.TestCase):
    def test_llama3_prompt_preserves_system_and_turns(self):
        prompt = engine.format_prompt([
            {"role": "system", "content": "Responde en español"},
            {"role": "user", "content": "Hola"},
            {"role": "assistant", "content": "Qué tal"},
        ], "Llama-3.2-1B-Instruct-Q4_K_M.gguf")
        self.assertIn("<|start_header_id|>system", prompt)
        self.assertIn("Responde en español", prompt)
        self.assertIn("<|start_header_id|>user", prompt)
        self.assertIn("<|start_header_id|>assistant", prompt)

    def test_qwen_and_gemma_templates(self):
        qwen = engine.format_prompt([{"role": "user", "content": "Hola"}], "qwen2.5-1.5b.gguf")
        gemma = engine.format_prompt([{"role": "user", "content": "Hola"}], "gemma-2-2b.gguf")
        self.assertIn("<|im_start|>assistant", qwen)
        self.assertIn("<start_of_turn>model", gemma)

    def test_cli_command_is_bounded_and_has_model(self):
        with patch.object(engine, "supported_cli_flags", return_value=frozenset({"--single-turn"})):
            command = engine.cli_command("llama-cli", Path("/models/test.gguf"),
                                         [{"role": "user", "content": "Hola"}],
                                         {"max_tokens": 99999, "threads": 0, "n_ctx": 1})
        self.assertEqual(command[0], "llama-cli")
        self.assertIn("/models/test.gguf", command)
        self.assertIn("8192", command)
        self.assertIn("512", command)
        self.assertIn("1", command)
        self.assertIn("--single-turn", command)
        self.assertNotIn("-no-cnv", command)

    def test_legacy_cli_flag_is_selected_when_supported(self):
        with patch.object(engine, "supported_cli_flags", return_value=frozenset({"-no-cnv"})):
            command = engine.cli_command("llama-cli", Path("/models/test.gguf"),
                                         [{"role": "user", "content": "Hola"}], {})
        self.assertIn("-no-cnv", command)
        self.assertNotIn("--single-turn", command)

    def test_unknown_cli_version_uses_no_unsupported_flag(self):
        with patch.object(engine, "supported_cli_flags", return_value=frozenset()):
            command = engine.cli_command("llama-cli", Path("/models/test.gguf"),
                                         [{"role": "user", "content": "Hola"}], {})
        self.assertNotIn("-no-cnv", command)
        self.assertNotIn("--single-turn", command)
        self.assertNotIn("--log-disable", command)

    def test_log_disable_is_added_only_when_help_reports_support(self):
        with patch.object(engine, "supported_cli_flags", return_value=frozenset({"--log-disable"})):
            command = engine.cli_command("llama-cli", Path("/models/test.gguf"),
                                         [{"role": "user", "content": "Hola"}], {})
        self.assertIn("--log-disable", command)

    def test_clean_cli_output_keeps_only_assistant_turn(self):
        output = "prompt\n<|im_start|>assistant\nrespuesta limpia\n[ Prompt: 10 tokens]"
        self.assertEqual(engine.clean_cli_output(output), "respuesta limpia")

    def test_stream_cli_emits_cleaned_text_in_chunks(self):
        with patch.object(engine, "run_cli", return_value="respuesta segura") as run:
            chunks = list(engine.stream_cli("llama-cli", Path("/models/test.gguf"), [], {}))
        self.assertEqual("".join(chunks), "respuesta segura")
        run.assert_called_once()

    @patch.object(engine.subprocess, "run")
    def test_run_cli_returns_generated_text(self, run):
        run.side_effect = [
            engine.subprocess.CompletedProcess(
                ["llama-cli", "--help"], 0, "--log-disable disable logging", ""
            ),
            engine.subprocess.CompletedProcess(
                ["llama-cli", "-m", "/models/test.gguf"], 0, "  respuesta local  ", ""
            ),
        ]
        engine.supported_cli_flags.cache_clear()
        try:
            result = engine.run_cli("llama-cli", Path("/models/test.gguf"),
                                    [{"role": "user", "content": "Hola"}], {})
        finally:
            engine.supported_cli_flags.cache_clear()
        self.assertEqual(result, "respuesta local")
        self.assertEqual(run.call_count, 2)
        self.assertEqual(run.call_args_list[0].args[0], ["llama-cli", "--help"])
        self.assertIn("--log-disable", run.call_args_list[1].args[0])

    def test_legacy_server_is_opt_in(self):
        with patch.dict(os.environ, {"INFINITY_ALLOW_LEGACY_LLAMA_SERVER": "0"}):
            self.assertFalse(engine.legacy_server_allowed())
        with patch.dict(os.environ, {"INFINITY_ALLOW_LEGACY_LLAMA_SERVER": "1"}):
            self.assertTrue(engine.legacy_server_allowed())


if __name__ == "__main__":
    unittest.main()
