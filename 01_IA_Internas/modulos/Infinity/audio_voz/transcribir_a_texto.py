"""Transcripción local opcional con faster-whisper o whisper CLI."""
from pathlib import Path
import os
import shutil
import subprocess


def transcribir(ruta_audio: str | None = None, idioma: str = "es") -> dict:
    if not ruta_audio:
        return {"ok": False, "motivo": "Indica la ruta del archivo de audio."}
    audio = Path(ruta_audio).expanduser()
    if not audio.is_file():
        return {"ok": False, "motivo": f"No existe el audio: {audio}"}
    try:
        from faster_whisper import WhisperModel
        model_name = os.getenv("WHISPER_MODEL", "tiny")
        model = WhisperModel(model_name, device=os.getenv("WHISPER_DEVICE", "cpu"), compute_type=os.getenv("WHISPER_COMPUTE_TYPE", "int8"))
        segments, info = model.transcribe(str(audio), language=idioma)
        texto = " ".join(segment.text.strip() for segment in segments).strip()
        return {"ok": bool(texto), "texto": texto, "idioma": info.language, "modelo": model_name}
    except ImportError:
        pass
    whisper = shutil.which("whisper")
    if whisper:
        proc = subprocess.run([whisper, str(audio), "--language", idioma, "--task", "transcribe", "--output_format", "txt", "--output_dir", str(audio.parent)], capture_output=True, text=True, timeout=300, check=False)
        txt = audio.with_suffix(".txt")
        if proc.returncode == 0 and txt.is_file():
            return {"ok": True, "texto": txt.read_text(encoding="utf-8", errors="replace").strip(), "modelo": "whisper-cli"}
        return {"ok": False, "motivo": (proc.stderr or proc.stdout or "Whisper no pudo transcribir").strip()[-800:]}
    return {"ok": False, "motivo": "No hay motor local. Instala faster-whisper o whisper. En la interfaz web puedes usar el reconocimiento de voz del navegador."}
