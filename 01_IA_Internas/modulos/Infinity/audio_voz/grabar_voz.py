"""Grabación de audio en Android/Termux mediante termux-api."""
from pathlib import Path
import shutil
import subprocess
import time


def grabar(duracion_segundos: int = 5, salida: str | None = None) -> dict:
    duracion = max(1, min(int(duracion_segundos), 120))
    recorder = shutil.which("termux-microphone-record")
    if not recorder:
        return {"ok": False, "motivo": "Instala Termux:API y el paquete termux-api; el navegador también puede grabar desde el botón de micrófono."}
    destino = Path(salida or (Path.home() / "infinity_audio" / f"grabacion_{int(time.time())}.m4a"))
    destino.parent.mkdir(parents=True, exist_ok=True)
    try:
        subprocess.run([recorder, "-q"], capture_output=True, timeout=5, check=False)
        proc = subprocess.run(
            [recorder, "-f", str(destino), "-l", str(duracion)],
            capture_output=True, text=True, timeout=duracion + 15, check=False,
        )
        if proc.returncode != 0 or not destino.is_file() or destino.stat().st_size == 0:
            return {"ok": False, "motivo": (proc.stderr or proc.stdout or "No se creó el archivo de audio").strip()}
        return {"ok": True, "ruta_audio": str(destino), "duracion_segundos": duracion}
    except Exception as exc:
        return {"ok": False, "motivo": str(exc)}
