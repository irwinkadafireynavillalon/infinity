"""Síntesis de voz local mediante Piper o Termux:API."""
from pathlib import Path
import os
import shutil
import subprocess


def sintetizar(texto: str, salida: str | None = None) -> dict:
    texto_limpio = str(texto or "").strip()
    if not texto_limpio:
        return {"ok": False, "error": "texto vacio", "ruta_audio": None}
    destino = Path(salida or (Path.home() / "infinity_audio" / "respuesta.wav")).expanduser()
    destino.parent.mkdir(parents=True, exist_ok=True)
    piper = shutil.which("piper")
    modelo = os.getenv("PIPER_MODEL", "").strip()
    if piper and modelo and Path(modelo).is_file():
        try:
            proc = subprocess.run([piper, "--model", modelo, "--output_file", str(destino)], input=texto_limpio, text=True, capture_output=True, timeout=120, check=False)
            if proc.returncode == 0 and destino.is_file():
                return {"ok": True, "texto": texto_limpio, "ruta_audio": str(destino), "motor": "piper"}
            return {"ok": False, "error": (proc.stderr or "Piper no generó audio")[-800:], "ruta_audio": None}
        except Exception as exc:
            return {"ok": False, "error": str(exc), "ruta_audio": None}
    termux_tts = shutil.which("termux-tts-speak")
    if termux_tts:
        try:
            proc = subprocess.run([termux_tts, "-l", "es", texto_limpio], capture_output=True, text=True, timeout=120, check=False)
            return {"ok": proc.returncode == 0, "texto": texto_limpio, "ruta_audio": None, "motor": "termux-tts-speak", "error": proc.stderr[-500:] if proc.returncode else None}
        except Exception as exc:
            return {"ok": False, "error": str(exc), "ruta_audio": None}
    return {"ok": False, "error": "Instala Piper y configura PIPER_MODEL, o instala Termux:API para termux-tts-speak.", "ruta_audio": None}


def hablar(texto: str) -> dict:
    return sintetizar(texto)
