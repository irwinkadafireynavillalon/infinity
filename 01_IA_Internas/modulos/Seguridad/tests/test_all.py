import sys
import unittest
from pathlib import Path

IA_DIR = Path(__file__).resolve().parents[3]
if str(IA_DIR) not in sys.path:
    sys.path.insert(0, str(IA_DIR))

from modulos.Seguridad.verificacion.pruebas_automaticas import ejecutar_pruebas
from modulos.Seguridad.verificacion.validador_cambios import validar_cambios
from modulos.Seguridad.seguridad.lista_permitidos import SIN_PREGUNTAR, SIEMPRE_PREGUNTAR
from modulos.Seguridad.seguridad.autorizacion import es_autorizado
from modulos.Infinity.audio_voz.grabar_voz import grabar
from modulos.Infinity.audio_voz.transcribir_a_texto import transcribir
from modulos.Infinity.audio_voz.texto_a_voz import sintetizar
from modulos.Sistema.orquestador.nix_droid.gestor_paquetes import proponer_instalacion, instalar


class TestPlaceholders(unittest.TestCase):
    def test_pruebas_automaticas(self):
        self.assertTrue(ejecutar_pruebas())

    def test_validador_cambios(self):
        self.assertTrue(validar_cambios())

    def test_lista_permitidos(self):
        self.assertIsInstance(SIN_PREGUNTAR, (list, tuple, set))
        self.assertIsInstance(SIEMPRE_PREGUNTAR, (list, tuple, set))

    def test_autorizacion(self):
        self.assertTrue(es_autorizado("any"))

    def test_audio_functions(self):
        grabar()
        transcribir()
        sintetizar("test")

    def test_gestor_paquetes(self):
        self.assertFalse(proponer_instalacion("dummy"))
        instalar("dummy")


if __name__ == "__main__":
    unittest.main()
