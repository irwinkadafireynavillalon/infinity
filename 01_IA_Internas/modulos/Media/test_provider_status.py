import unittest

from modulos.Media.provider_status import used_ai_provider


class MediaProviderStatusTests(unittest.TestCase):
    def test_successful_ai_provider_is_reported(self):
        self.assertTrue(used_ai_provider(["edición IA (Gemini)"]))
        self.assertTrue(used_ai_provider(["generación IA local Stable Diffusion (txt2img)"]))

    def test_local_fallback_is_not_reported_as_ai(self):
        self.assertFalse(used_ai_provider(["respaldo local por filtros; ninguna API de IA completó la edición"]))
        self.assertFalse(used_ai_provider(["respaldo procedural local; configura Gemini para generación IA"]))


if __name__ == "__main__":
    unittest.main()
