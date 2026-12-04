"""Síntesis de voz local mediante Piper o Termux:API."""
from pathlib import Path
import os
import shutil
import subprocess


def sintetizar(
    texto: str,
    salida: str | None = None,
    solo_archivo: bool = False,
) -> dict:
    """Genera un WAV reproducible cuando se solicita solo_archivo.

    Termux:API reproduce directamente en el dispositivo y no produce un
    archivo descargable; por eso no se usa como fallback para respuestas HTTP.
    """
    texto_limpio = str(texto or "").strip()
    if not texto_limpio:
        return {"ok": False, "error": "texto vacio", "ruta_audio": None}

    destino = Path(salida or (Path.home() / "infinity_audio" / "respuesta.wav")).expanduser()
    destino.parent.mkdir(parents=True, exist_ok=True)

    piper = shutil.which("piper")
    modelo = os.getenv("PIPER_MODEL", "").strip()
    if piper and modelo and Path(modelo).is_file():
        try:
            destino.unlink(missing_ok=True)
            proc = subprocess.run(
                [piper, "--model", modelo, "--output_file", str(destino)],
                input=texto_limpio,
                text=True,
                capture_output=True,
                timeout=180,
                check=False,
            )
            if proc.returncode == 0 and destino.is_file() and destino.stat().st_size > 44:
                with destino.open("rb") as audio:
                    header = audio.read(12)
                if header[:4] == b"RIFF" and header[8:12] == b"WAVE":
                    return {
                        "ok": True,
                        "texto": texto_limpio,
                        "ruta_audio": str(destino),
                        "motor": "piper",
                    }
            destino.unlink(missing_ok=True)
            return {
                "ok": False,
                "error": (proc.stderr or "Piper no generó un WAV válido")[-800:],
                "ruta_audio": None,
            }
        except Exception as exc:
            destino.unlink(missing_ok=True)
            return {"ok": False, "error": str(exc), "ruta_audio": None}

    if solo_archivo:
        return {
            "ok": False,
            "error": "Para enviar audio reproducible a la interfaz se necesita Piper y un modelo WAV configurado en PIPER_MODEL.",
            "ruta_audio": None,
        }

    termux_tts = shutil.which("termux-tts-speak")
    if termux_tts:
        try:
            proc = subprocess.run(
                [termux_tts, "-l", "es", texto_limpio],
                capture_output=True,
                text=True,
                timeout=120,
                check=False,
            )
            return {
                "ok": proc.returncode == 0,
                "texto": texto_limpio,
                "ruta_audio": None,
                "motor": "termux-tts-speak",
                "error": proc.stderr[-500:] if proc.returncode else None,
            }
        except Exception as exc:
            return {"ok": False, "error": str(exc), "ruta_audio": None}

    return {
        "ok": False,
        "error": "Instala Piper y configura PIPER_MODEL, o instala Termux:API para hablar directamente en el dispositivo.",
        "ruta_audio": None,
    }


def hablar(texto: str) -> dict:
    return sintetizar(texto)
