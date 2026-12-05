import hashlib
import json
import logging
import math
import os
import shutil
import subprocess
from pathlib import Path

from modulos.Infinity.libs.orchestrator_router import MODELS_DIR, select_embedding_model

logger = logging.getLogger(__name__)


def _fallback_embedding(text: str, dim: int = 384) -> list[float]:
    vec = [0.0] * dim
    clean = (text or "").lower().strip()
    if not clean:
        return vec
    tokens = clean.split()
    for tok in tokens:
        h = int(hashlib.sha256(tok.encode("utf-8")).hexdigest()[:8], 16)
        vec[h % dim] += 1.0
        for i in range(len(tok) - 2):
            tri = tok[i : i + 3]
            ht = int(hashlib.sha256(tri.encode("utf-8")).hexdigest()[:8], 16)
            vec[ht % dim] += 0.5
    norm = math.sqrt(sum(value * value for value in vec))
    if norm > 0:
        vec = [value / norm for value in vec]
    return vec


def embed_texts(texts: list[str], model: str | None = None) -> dict:
    model_name = model or select_embedding_model()
    if not model_name:
        logger.warning("Embeddings usando fallback-hash-384: no hay modelo de embeddings seleccionado.")
        return {
            "model": "fallback-hash-384",
            "embeddings": [_fallback_embedding(t) for t in texts],
            "is_fallback": True,
        }

    model_path = Path(MODELS_DIR) / model_name
    if not model_path.is_file():
        logger.warning("Embeddings usando fallback-hash-384: modelo no encontrado en %s.", model_path)
        return {
            "model": "fallback-hash-384",
            "embeddings": [_fallback_embedding(t) for t in texts],
            "is_fallback": True,
        }

    vectors: list[list[float]] = []
    used_model = model_name
    is_fallback = False
    child_env = os.environ.copy()
    termux_lib = Path(os.getenv("PREFIX", "/data/data/com.termux/files/usr")) / "lib"
    if termux_lib.is_dir():
        inherited_lib = child_env.get("LD_LIBRARY_PATH", "")
        child_env["LD_LIBRARY_PATH"] = str(termux_lib) + (os.pathsep + inherited_lib if inherited_lib else "")
    for txt in texts:
        try:
            proc = subprocess.run(
                [
                    shutil.which("llama-embedding") or "/data/data/com.termux/files/usr/bin/llama-embedding",
                    "-m",
                    str(model_path),
                    "-p",
                    txt[:1500],
                    "--embd-output-format",
                    "json",
                    "-t",
                    "2",
                ],
                capture_output=True,
                text=True,
                timeout=20,
                check=False,
                env=child_env,
            )
            parsed = None
            if proc.returncode == 0 and proc.stdout.strip():
                data = json.loads(proc.stdout)
                if isinstance(data, dict) and "data" in data and data["data"]:
                    parsed = data["data"][0].get("embedding")
                elif isinstance(data, list) and data:
                    first = data[0]
                    parsed = first.get("embedding") if isinstance(first, dict) else first
            if parsed and isinstance(parsed, list):
                vectors.append([float(x) for x in parsed])
            else:
                used_model = f"{model_name} (fallback)"
                is_fallback = True
                logger.warning("Embeddings usando %s: llama-embedding no devolvió un vector válido.", used_model)
                vectors.append(_fallback_embedding(txt))
        except Exception as exc:
            used_model = f"{model_name} (fallback)"
            is_fallback = True
            logger.warning("Embeddings usando %s: error ejecutando llama-embedding (%s).", used_model, exc)
            vectors.append(_fallback_embedding(txt))

    return {"model": used_model, "embeddings": vectors, "is_fallback": is_fallback}


def embed(texts: list[str], model: str | None = None) -> dict:
    return embed_texts(texts, model=model)
