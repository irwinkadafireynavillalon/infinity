"""
pruebas_descargador.py
Pruebas de COMPORTAMIENTO (no solo de sintaxis) del descargador de modelos.
Se corren con:  python3 -m unittest verificacion.pruebas_descargador -v
No usan internet: las "descargas" son de archivos locales (file://).
"""
import tempfile
import unittest
from pathlib import Path
from unittest import mock

import ia_locales.descargador_modelos as descargador

MINIMO = 1000


def hacer_archivo(carpeta, nombre, bytes_):
    ruta = Path(carpeta) / nombre
    ruta.write_bytes(b"x" * bytes_)
    return ruta


def modelo_de_prueba(url=None):
    return {
        "nombre_proyecto": "ia-prueba.gguf",
        "modelo_real": "Prueba",
        "archivos_locales_conocidos": ["prueba.gguf"],
        "url_descarga": url,
        "url_verificada": False,
        "tamano_minimo_bytes": MINIMO,
    }


class PruebasDescargador(unittest.TestCase):
    def setUp(self):
        self._temp = tempfile.TemporaryDirectory()
        self.base = Path(self._temp.name)
        self.modelos = self.base / "modelos"
        self.modelos.mkdir()
        self.origen = self.base / "origen"
        self.origen.mkdir()
        parche = mock.patch.object(descargador, "CARPETA_MODELOS", self.modelos)
        parche.start()
        self.addCleanup(parche.stop)
        self.addCleanup(self._temp.cleanup)

    def test_archivo_de_44_bytes_se_rechaza_al_descargar(self):
        pequeno = hacer_archivo(self.origen, "falso.gguf", 44)
        destino = self.modelos / "ia-prueba.gguf"
        resultado = descargador.descargar(pequeno.as_uri(), destino, MINIMO)
        self.assertFalse(resultado["ok"])
        self.assertIn("no es un modelo", resultado["motivo"])
        self.assertFalse(destino.exists())

    def test_descarga_valida_queda_en_su_lugar(self):
        bueno = hacer_archivo(self.origen, "bueno.gguf", 2000)
        destino = self.modelos / "ia-prueba.gguf"
        resultado = descargador.descargar(bueno.as_uri(), destino, MINIMO)
        self.assertTrue(resultado["ok"])
        self.assertEqual(destino.stat().st_size, 2000)

    def test_busqueda_ignora_copias_pequenas(self):
        hacer_archivo(self.origen, "prueba.gguf", 44)
        self.assertIsNone(descargador.buscar_copia_local(modelo_de_prueba(), [self.origen]))
        hacer_archivo(self.origen, "prueba.gguf", 2000)
        self.assertIsNotNone(descargador.buscar_copia_local(modelo_de_prueba(), [self.origen]))

    def test_usa_copia_local_sin_internet(self):
        hacer_archivo(self.origen, "prueba.gguf", 2000)
        resultado = descargador.preparar_modelo(
            "conversacion", modelo_de_prueba(), [self.origen])
        self.assertIn(resultado["estado"], ("enlazado", "copiado"))
        self.assertTrue(descargador.tamano_valido(self.modelos / "ia-prueba.gguf", MINIMO))

    def test_destino_invalido_se_aparta_no_se_borra(self):
        invalido = hacer_archivo(self.modelos, "ia-prueba.gguf", 44)
        hacer_archivo(self.origen, "prueba.gguf", 2000)
        descargador.preparar_modelo("conversacion", modelo_de_prueba(), [self.origen])
        self.assertTrue(descargador.tamano_valido(self.modelos / "ia-prueba.gguf", MINIMO))
        apartados = list(self.modelos.glob("ia-prueba.gguf.invalido*"))
        self.assertEqual(len(apartados), 1)
        self.assertEqual(apartados[0].stat().st_size, 44)
        self.assertTrue(invalido.name)

    def test_sin_copia_ni_confirmacion_no_descarga(self):
        bueno = hacer_archivo(self.origen, "bueno.gguf", 2000)
        resultado = descargador.preparar_modelo(
            "conversacion", modelo_de_prueba(bueno.as_uri()), [self.base / "vacia"])
        self.assertEqual(resultado["estado"], "falta")
        self.assertFalse((self.modelos / "ia-prueba.gguf").exists())

    def test_con_confirmacion_si_descarga(self):
        bueno = hacer_archivo(self.origen, "bueno.gguf", 2000)
        resultado = descargador.preparar_modelo(
            "conversacion", modelo_de_prueba(bueno.as_uri()), [self.base / "vacia"],
            confirmar_descarga=lambda m: True)
        self.assertEqual(resultado["estado"], "descargado")
        self.assertTrue(descargador.tamano_valido(self.modelos / "ia-prueba.gguf", MINIMO))

    def test_sin_url_no_inventa_descarga(self):
        resultado = descargador.preparar_modelo(
            "entender_texto", modelo_de_prueba(None), [self.base / "vacia"],
            confirmar_descarga=lambda m: True)
        self.assertEqual(resultado["estado"], "falta")


if __name__ == "__main__":
    unittest.main()
