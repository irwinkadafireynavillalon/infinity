import asyncio
import base64
import hashlib
import io
import json
import os
import re
import subprocess
import tempfile
import shutil
import sqlite3
import threading
import time
from pathlib import Path

import httpx
import numpy as np
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse
from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFilter, ImageOps
from pydantic import BaseModel
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status
from modulos.Infinity.inference.native_engine import _cli_environment
from modulos.Media.provider_status import used_ai_provider

app = FastAPI(title="Infinity Media Server")
app.add_middleware(CORSMiddleware, allow_origins=["*"], allow_methods=["*"], allow_headers=["*"])

MEDIA_DIR = Path(__file__).resolve().parent
IA_DIR = MEDIA_DIR.parents[1]
OUTPUT_DIR = MEDIA_DIR / "outputs"
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
LEARNING_DB = MEDIA_DIR / "media_learning.db"
_LEARNING_LOCK = threading.Lock()
MODELS_DIR = IA_DIR / "models" / "Modelos_GGUF"


def _load_env_files():
    """Carga claves locales desde .env sin sobrescribir variables ya exportadas."""
    candidates = (
        IA_DIR / "modulos" / "Servidor" / "config" / ".env",
        IA_DIR / ".env",
        IA_DIR.parent / ".env",
        Path.home() / ".env",
    )
    for env_path in candidates:
        if not env_path.is_file():
            continue
        try:
            for line in env_path.read_text(encoding="utf-8", errors="ignore").splitlines():
                line = line.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue
                key, value = line.split("=", 1)
                key = key.strip()
                value = value.strip().strip('"').strip("'")
                if key:
                    os.environ.setdefault(key, value)
        except OSError as exc:
            print(f"[media-env] no se pudo leer {env_path}: {exc}", flush=True)


_load_env_files()
VISION_MODEL = MODELS_DIR / "SmolVLM-256M-Instruct-Q8_0.gguf"
VISION_MMPROJ = MODELS_DIR / "mmproj-SmolVLM-256M-Instruct-Q8_0.gguf"


class MediaFeedback(BaseModel):
    filename: str
    rating: int
    correction: str = ""
    preferred_style: str = ""
    notes: str = ""


def _learning_init():
    with _LEARNING_LOCK:
        with sqlite3.connect(LEARNING_DB) as conn:
            conn.execute("""CREATE TABLE IF NOT EXISTS media_learning (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                filename TEXT NOT NULL,
                prompt TEXT NOT NULL DEFAULT '',
                action TEXT NOT NULL DEFAULT '',
                provider TEXT NOT NULL DEFAULT '',
                rating INTEGER,
                correction TEXT NOT NULL DEFAULT '',
                preferred_style TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT ''
            )""")
            conn.execute("CREATE INDEX IF NOT EXISTS idx_media_learning_action ON media_learning(action)")


def _learn_result(filename: str, prompt: str, action: str, operations: list[str]):
    provider = next((x for x in operations if any(k in x.lower() for k in ("gemini", "openai", "stable diffusion", "veo", "procedural", "filtros"))), "local")
    _learning_init()
    with _LEARNING_LOCK:
        with sqlite3.connect(LEARNING_DB) as conn:
            conn.execute(
                "INSERT INTO media_learning(filename,prompt,action,provider) VALUES(?,?,?,?)",
                (Path(filename).name, str(prompt)[:4000], action, provider[:200]),
            )


def _learning_context(prompt: str, action: str) -> str:
    """Aplica preferencias aprendidas sin desplazar las instrucciones explícitas del usuario."""
    profile = _learning_profile()
    styles = [name for name, count in profile["preferred_styles"] if count > 0][:3]
    corrections = profile["recent_corrections"][:3]
    if not styles and not corrections:
        return prompt
    learned = []
    if styles:
        learned.append("Estilos preferidos aprendidos: " + ", ".join(styles))
    if corrections:
        learned.append("Correcciones recurrentes aprendidas: " + " | ".join(corrections))
    return (
        prompt.rstrip()
        + "\n\nPreferencias aprendidas del usuario para "
        + action
        + ": "
        + "; ".join(learned)
        + ". Son preferencias secundarias: respeta primero la solicitud explícita actual y no inventes elementos."
    )


def _learning_profile(limit: int = 100):
    _learning_init()
    with _LEARNING_LOCK:
        with sqlite3.connect(LEARNING_DB) as conn:
            rows = conn.execute(
                "SELECT action,provider,rating,preferred_style,correction,notes,created_at FROM media_learning ORDER BY id DESC LIMIT ?",
                (max(1, min(int(limit), 500)),),
            ).fetchall()
    rated = [row for row in rows if row[2] is not None]
    styles = {}
    providers = {}
    for row in rated:
        if row[3]:
            styles[row[3]] = styles.get(row[3], 0) + 1
        providers[row[1]] = providers.get(row[1], 0) + int(row[2] >= 4)
    return {
        "feedback_count": len(rated),
        "preferred_styles": sorted(styles.items(), key=lambda x: x[1], reverse=True)[:10],
        "provider_successes": sorted(providers.items(), key=lambda x: x[1], reverse=True),
        "recent_corrections": [row[4] for row in rated if row[4]][:10],
        "recent_notes": [row[5] for row in rated if row[5]][:10],
    }


class MediaRequest(BaseModel):
    prompt: str
    width: int = 512
    height: int = 512
    duration: int = 5
    image_base64: str | None = None
    video_base64: str | None = None
    video_filename: str | None = None
    model: str | None = None


def _decode_base64_image(image_base64: str) -> Image.Image:
    raw = image_base64.strip()
    if "," in raw and raw.startswith("data:"):
        raw = raw.split(",", 1)[1]
    try:
        data = base64.b64decode(raw)
        img = Image.open(io.BytesIO(data))
        img = ImageOps.exif_transpose(img)
        return img.convert("RGB")
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Imagen base64 inválida: {exc}")


def _add_vignette(img: Image.Image, strength: float = 0.45) -> Image.Image:
    w, h = img.size
    y, x = np.ogrid[:h, :w]
    cx, cy = w / 2.0, h / 2.0
    dist = np.sqrt(((x - cx) / max(cx, 1.0)) ** 2 + ((y - cy) / max(cy, 1.0)) ** 2)
    mask = np.clip(1.0 - strength * np.clip(dist - 0.35, 0.0, 1.2), 0.25, 1.0)
    arr = np.asarray(img, dtype=np.float32)
    arr *= mask[..., None]
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))


def _apply_tint(img: Image.Image, rgb: tuple[int, int, int], alpha: float = 0.25) -> Image.Image:
    overlay = Image.new("RGB", img.size, rgb)
    return Image.blend(img, overlay, alpha)


def _apply_sepia(img: Image.Image) -> Image.Image:
    arr = np.asarray(img, dtype=np.float32)
    r = arr[..., 0] * 0.393 + arr[..., 1] * 0.769 + arr[..., 2] * 0.189
    g = arr[..., 0] * 0.349 + arr[..., 1] * 0.686 + arr[..., 2] * 0.168
    b = arr[..., 0] * 0.272 + arr[..., 1] * 0.534 + arr[..., 2] * 0.131
    sep = np.stack([r, g, b], axis=-1)
    return Image.fromarray(np.clip(sep, 0, 255).astype(np.uint8))


def _apply_bokeh_portrait(img: Image.Image) -> Image.Image:
    """Keep center sharp and smoothly blur outer background."""
    w, h = img.size
    blurred = img.filter(ImageFilter.GaussianBlur(radius=max(4, min(w, h) // 60)))
    y, x = np.ogrid[:h, :w]
    cx, cy = w / 2.0, h / 2.0
    dist = np.sqrt(((x - cx) / max(cx * 0.65, 1.0)) ** 2 + ((y - cy) / max(cy * 0.65, 1.0)) ** 2)
    alpha = np.clip((dist - 0.55) * 1.4, 0.0, 1.0)[..., None]
    sharp_arr = np.asarray(img, dtype=np.float32)
    blur_arr = np.asarray(blurred, dtype=np.float32)
    mixed = sharp_arr * (1.0 - alpha) + blur_arr * alpha
    return Image.fromarray(np.clip(mixed, 0, 255).astype(np.uint8))


def _apply_anime_style(img: Image.Image) -> Image.Image:
    smooth = img.filter(ImageFilter.MedianFilter(size=3))
    quant = ImageOps.posterize(smooth, 4)
    quant = ImageEnhance.Color(quant).enhance(1.35)
    edges = img.convert("L").filter(ImageFilter.FIND_EDGES)
    edges = ImageOps.invert(edges)
    edges = edges.point(lambda p: 255 if p > 185 else 40).convert("RGB")
    return ImageChops.multiply(quant, edges)


def _apply_studio_hdr(img: Image.Image) -> Image.Image:
    out = ImageOps.autocontrast(img, cutoff=1)
    out = ImageEnhance.Contrast(out).enhance(1.22)
    out = ImageEnhance.Color(out).enhance(1.18)
    out = out.filter(ImageFilter.UnsharpMask(radius=1.8, percent=135, threshold=3))
    return out


def _compose_from_source(img: Image.Image, prompt: str, width: int, height: int) -> Image.Image:
    """Create a stylized Canvas/Studio composition using the user's uploaded image."""
    w, h = max(512, min(width, 1024)), max(512, min(height, 1024))
    bg = img.resize((w, h), Image.Resampling.LANCZOS).filter(ImageFilter.GaussianBlur(radius=20))
    bg = ImageEnhance.Brightness(bg).enhance(0.45)
    bg = _apply_tint(bg, (46, 0, 78), 0.35)

    fg = img.copy()
    fg.thumbnail((int(w * 0.80), int(h * 0.80)), Image.Resampling.LANCZOS)
    fg = ImageOps.expand(fg, border=6, fill=(255, 215, 0))

    px = (w - fg.width) // 2
    py = (h - fg.height) // 2
    bg.paste(fg, (px, py))

    if re.search(r"\b(texto|titulo|t[ií]tulo|poster|banner|portada|canvas|flyer)\b", prompt.lower()):
        draw = ImageDraw.Draw(bg)
        caption = prompt.strip()[:44]
        draw.rectangle([0, h - 46, w, h], fill=(18, 0, 32))
        draw.text((16, h - 31), caption, fill=(255, 215, 0))
    return bg


async def _plan_ops_with_llm(prompt: str) -> list[str]:
    """Ask local llama-server (if running) to map natural prompts to editing tags."""
    try:
        async with httpx.AsyncClient(timeout=4.0) as client:
            r = await client.get("http://127.0.0.1:4444/health")
            if r.status_code != 200:
                return []
            resp = await client.post(
                "http://127.0.0.1:4444/v1/chat/completions",
                json={
                    "model": "default",
                    "max_tokens": 40,
                    "temperature": 0.1,
                    "messages": [
                        {
                            "role": "system",
                            "content": (
                                "Responde SOLO con palabras clave separadas por coma elegidas de: "
                                "brillo, oscuro, contraste, saturado, bw, sepia, negativo, espejo, "
                                "desenfoque, bokeh, anime, hdr, afterglow, morado, dorado, azul, "
                                "vineta, marco, canvas, cuadrado."
                            ),
                        },
                        {"role": "user", "content": prompt[:200]},
                    ],
                },
            )
            if resp.status_code == 200:
                txt = resp.json()["choices"][0]["message"]["content"].lower()
                return [t.strip() for t in txt.split(",") if t.strip()]
    except Exception:
        pass
    return []


def _apply_prompt_edits(
    img: Image.Image,
    prompt: str,
    mode: str = "edit",
    width: int = 512,
    height: int = 512,
    extra_tags: list[str] | None = None,
) -> tuple[Image.Image, list[str]]:
    p = f"{(prompt or '').lower()} {' '.join(extra_tags or [])}"
    ops: list[str] = []
    out = img.copy()

    if max(out.size) > 1280:
        out.thumbnail((1280, 1280), Image.Resampling.LANCZOS)

    if mode == "create" or re.search(r"\b(canvas|poster|portada|flyer|collage)\b", p):
        out = _compose_from_source(out, prompt, width, height)
        ops.append("composición Canvas/Estudio")

    if re.search(r"\b(retrato|bokeh|fondo\s+desenfocado|portrait)\b", p):
        out = _apply_bokeh_portrait(out)
        ops.append("efecto retrato/bokeh")

    if re.search(r"\b(anime|ilustraci[oó]n|dibujo|comic|caricatura|cartoon)\b", p):
        out = _apply_anime_style(out)
        ops.append("estilo anime/ilustración")

    if re.search(r"\b(hdr|estudio|hd|4k|upscale|restaura\w*|calidad)\b", p):
        out = _apply_studio_hdr(out)
        if max(out.size) < 1024 and re.search(r"\b(hd|4k|upscale)\b", p):
            out = out.resize((out.width * 2, out.height * 2), Image.Resampling.LANCZOS)
            ops.append("escalado 2x + HDR estudio")
        else:
            ops.append("mejora HDR de estudio")

    if re.search(r"\b(blanco y negro|b&n|grises|gris|grayscale|monocromo|bw)\b", p):
        out = ImageOps.grayscale(out).convert("RGB")
        ops.append("blanco y negro")

    if re.search(r"\b(sepia|vintage|retro|antigu[oa])\b", p):
        out = _apply_sepia(out)
        ops.append("tono sepia/vintage")

    if re.search(r"\b(invierte|invertir|negativo|invert)\b", p):
        out = ImageOps.invert(out)
        ops.append("negativo")

    if re.search(r"\b(espejo|voltea|voltear|mirror|flip)\b", p):
        out = ImageOps.mirror(out)
        ops.append("espejo horizontal")

    if re.search(r"\b(rota|rotar|gira|girar|90)\b", p):
        out = out.rotate(-90, expand=True)
        ops.append("rotación 90°")

    if re.search(r"\b(desenfo\w*|blur|suaviza\w*)\b", p) and "retrato" not in p and "bokeh" not in p:
        out = out.filter(ImageFilter.GaussianBlur(radius=4))
        ops.append("desenfoque")

    if re.search(r"\b(boceto|sketch|contorno)\b", p):
        out = out.filter(ImageFilter.CONTOUR)
        ops.append("efecto boceto/contorno")

    if re.search(r"\b(pixel\w*)\b", p):
        pw, ph = max(16, out.width // 16), max(16, out.height // 16)
        out = out.resize((pw, ph), Image.Resampling.NEAREST).resize(out.size, Image.Resampling.NEAREST)
        ops.append("pixelado")

    if re.search(r"\b(brill\w*|ilumin\w*|clara|claro|bright)\b", p):
        out = ImageEnhance.Brightness(out).enhance(1.32)
        ops.append("más brillo")
    elif re.search(r"\b(oscur\w*|dark|noche)\b", p):
        out = ImageEnhance.Brightness(out).enhance(0.72)
        ops.append("más oscura")

    if re.search(r"\b(contrast\w*|n[ií]tid\w*|sharp|mejor\w*|enhance|retoc\w*)\b", p):
        out = ImageEnhance.Contrast(out).enhance(1.25)
        out = ImageEnhance.Sharpness(out).enhance(1.4)
        ops.append("contraste y nitidez")

    if re.search(r"\b(satur\w*|colorid\w*|viv[oa]|vibrant|ne[oó]n|cyberpunk)\b", p):
        out = ImageEnhance.Color(out).enhance(1.45)
        ops.append("color vibrante")

    if re.search(r"\b(afterglow|atardecer|golden\s*hour|cinematogr[aá]fic[oa])\b", p):
        warm = _apply_tint(out, (255, 130, 55), 0.28)
        glow = warm.filter(ImageFilter.GaussianBlur(radius=6))
        out = Image.blend(warm, glow, 0.22)
        out = ImageEnhance.Contrast(out).enhance(1.18)
        out = ImageEnhance.Color(out).enhance(1.25)
        out = _add_vignette(out, strength=0.35)
        ops.append("estilo afterglow / atardecer cinematográfico")

    if re.search(r"\b(morad\w*|p[uú]rpura|cyberpunk|ne[oó]n)\b", p):
        out = _apply_tint(out, (140, 40, 220), 0.24)
        ops.append("filtro morado/neón")
    elif re.search(r"\b(dorad\w*|oro|gold|c[aá]lid\w*)\b", p):
        out = _apply_tint(out, (255, 195, 40), 0.22)
        ops.append("tono dorado/cálido")
    elif re.search(r"\b(azul\w*|fr[ií][oa])\b", p):
        out = _apply_tint(out, (40, 130, 240), 0.24)
        ops.append("tono azul/frío")

    if re.search(r"\b(vi[ñn]eta|vignette|vineta)\b", p):
        out = _add_vignette(out)
        ops.append("viñeta")

    if re.search(r"\b(marco|borde|frame)\b", p):
        out = ImageOps.expand(out, border=16, fill=(255, 215, 0))
        ops.append("marco dorado")

    if re.search(r"\b(recorta|cuadrad[oa]|square)\b", p):
        side = min(out.size)
        out = ImageOps.fit(out, (side, side), method=Image.Resampling.LANCZOS)
        ops.append("recorte cuadrado")

    if not ops:
        out = _apply_studio_hdr(out)
        ops.append("mejora automática de estudio (contraste, color y nitidez)")

    return out, ops


def _generate_from_scratch(prompt: str, width: int, height: int) -> Image.Image:
    w, h = max(512, min(width, 1024)), max(512, min(height, 1024))
    p = (prompt or "").lower()
    seed = int(hashlib.sha256((prompt or "infinity").encode("utf-8")).hexdigest()[:8], 16)
    rng = np.random.default_rng(seed)

    if re.search(r"\b(afterglow|atardecer|sol|dorado|fuego)\b", p):
        c1 = np.array([255, 110, 45], dtype=np.float32)
        c2 = np.array([65, 15, 95], dtype=np.float32)
    elif re.search(r"\b(espacio|galaxia|noche|cyberpunk|ne[oó]n|morado)\b", p):
        c1 = np.array([15, 5, 45], dtype=np.float32)
        c2 = np.array([155, 45, 230], dtype=np.float32)
    else:
        c1 = np.array([35 + (seed % 60), 15 + ((seed >> 4) % 40), 75 + ((seed >> 8) % 90)], dtype=np.float32)
        c2 = np.array([140 + ((seed >> 12) % 100), 60 + ((seed >> 16) % 120), 180 + ((seed >> 20) % 70)], dtype=np.float32)

    y = np.linspace(0.0, 1.0, h, dtype=np.float32)[:, None, None]
    x = np.linspace(0.0, 1.0, w, dtype=np.float32)[None, :, None]
    blend = 0.65 * y + 0.35 * x
    arr = c1 * (1.0 - blend) + c2 * blend
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8)).convert("RGB")

    draw = ImageDraw.Draw(img, "RGBA")
    for _ in range(10):
        r = int(rng.integers(28, min(w, h) // 3))
        cx = int(rng.integers(0, w))
        cy = int(rng.integers(0, h))
        col = (
            int(rng.integers(120, 255)),
            int(rng.integers(80, 230)),
            int(rng.integers(120, 255)),
            int(rng.integers(40, 105)),
        )
        draw.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)

    img = img.filter(ImageFilter.GaussianBlur(radius=3))
    img = _add_vignette(img, 0.3)
    draw = ImageDraw.Draw(img)
    draw.rectangle([10, 10, w - 10, h - 10], outline=(255, 215, 0), width=3)
    label = (prompt or "Infinity").strip()[:48]
    draw.rectangle([16, h - 46, w - 16, h - 16], fill=(16, 0, 28))
    draw.text((26, h - 38), f"Infinity: {label}", fill=(255, 215, 0))
    return img


def _google_keys() -> list:
    names = ["GEMINI_API_KEY"] + [f"GOOGLE_AQ_KEY_{i}" for i in range(1, 6)]
    seen, out = set(), []
    for n in names:
        v = os.getenv(n, "").strip()
        if v and v.lower() not in ("xxx", "local") and v not in seen:
            seen.add(v)
            out.append(v)
    return out


def _openai_key() -> str:
    for n in ("OPENAI_REAL_KEY", "OPENAI_API_KEY"):
        v = os.getenv(n, "").strip()
        if v and v.lower() not in ("xxx", "local"):
            return v
    return ""


async def _stable_diffusion_generate(prompt: str, width: int = 512, height: int = 512):
    """Local Stable Diffusion WebUI API adapter, based on KDF-Tools media integration."""
    base = os.getenv("STABLE_DIFFUSION_URL", "http://127.0.0.1:7860").rstrip("/")
    payload = {
        "prompt": prompt,
        "steps": max(1, min(int(os.getenv("SD_STEPS", "20")), 40)),
        "cfg_scale": float(os.getenv("SD_CFG_SCALE", "7")),
        "width": max(256, min(int(width), 1024)) // 8 * 8,
        "height": max(256, min(int(height), 1024)) // 8 * 8,
        "sampler_name": os.getenv("SD_SAMPLER", "Euler a"),
    }
    try:
        async with httpx.AsyncClient(timeout=float(os.getenv("SD_TIMEOUT", "180"))) as client:
            response = await client.post(base + "/sdapi/v1/txt2img", json=payload)
        if response.status_code != 200:
            print(f"[stable-diffusion] txt2img HTTP {response.status_code}: {response.text[:240]}", flush=True)
            return None
        images = response.json().get("images") or []
        if not images:
            return None
        raw = images[0].split(",", 1)[-1]
        return Image.open(io.BytesIO(base64.b64decode(raw))).convert("RGB")
    except Exception as exc:
        print(f"[stable-diffusion] txt2img no disponible: {exc}", flush=True)
        return None


async def _stable_diffusion_edit(src: Image.Image, prompt: str):
    """Local image-to-image editing through Stable Diffusion WebUI."""
    base = os.getenv("STABLE_DIFFUSION_URL", "http://127.0.0.1:7860").rstrip("/")
    image = src.copy()
    image.thumbnail((1024, 1024), Image.Resampling.LANCZOS)
    buf = io.BytesIO()
    image.save(buf, format="PNG")
    payload = {
        "init_images": [base64.b64encode(buf.getvalue()).decode("ascii")],
        "prompt": prompt,
        "steps": max(1, min(int(os.getenv("SD_STEPS", "20")), 40)),
        "cfg_scale": float(os.getenv("SD_CFG_SCALE", "7")),
        "denoising_strength": float(os.getenv("SD_DENOISING_STRENGTH", "0.55")),
        "width": image.width // 8 * 8,
        "height": image.height // 8 * 8,
        "sampler_name": os.getenv("SD_SAMPLER", "Euler a"),
    }
    try:
        async with httpx.AsyncClient(timeout=float(os.getenv("SD_TIMEOUT", "180"))) as client:
            response = await client.post(base + "/sdapi/v1/img2img", json=payload)
        if response.status_code != 200:
            print(f"[stable-diffusion] img2img HTTP {response.status_code}: {response.text[:240]}", flush=True)
            return None
        images = response.json().get("images") or []
        if not images:
            return None
        raw = images[0].split(",", 1)[-1]
        return Image.open(io.BytesIO(base64.b64decode(raw))).convert("RGB")
    except Exception as exc:
        print(f"[stable-diffusion] img2img no disponible: {exc}", flush=True)
        return None


async def _gemini_edit(src: Image.Image, prompt: str):
    keys = _google_keys()
    if not keys:
        return None
    model = os.getenv("GEMINI_IMAGE_MODEL", "gemini-2.5-flash-image")
    s = src.copy()
    s.thumbnail((1280, 1280), Image.Resampling.LANCZOS)
    buf = io.BytesIO()
    s.save(buf, format="PNG")
    body = {"contents": [{"role": "user", "parts": [
        {"text": prompt},
        {"inline_data": {"mime_type": "image/png", "data": base64.b64encode(buf.getvalue()).decode()}},
    ]}]}
    for key in keys:
        if key.startswith("AQ."):
            url = f"https://aiplatform.googleapis.com/v1/publishers/google/models/{model}:generateContent"
        else:
            url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
        try:
            async with httpx.AsyncClient(timeout=90.0) as client:
                r = await client.post(url, headers={"x-goog-api-key": key}, json=body)
            if r.status_code != 200:
                print(f"[gemini] clave {key[:4]}... HTTP {r.status_code}: {r.text[:200]}", flush=True)
                continue
            for part in r.json()["candidates"][0]["content"]["parts"]:
                d = part.get("inlineData") or part.get("inline_data")
                if d:
                    return Image.open(io.BytesIO(base64.b64decode(d["data"]))).convert("RGB")
            print(f"[gemini] clave {key[:4]}... respuesta sin imagen", flush=True)
        except Exception as exc:
            print(f"[gemini] error: {exc}", flush=True)
    return None


async def _openai_edit(src: Image.Image, prompt: str):
    key = _openai_key()
    if not key:
        return None
    model = os.getenv("OPENAI_IMAGE_MODEL", "gpt-image-1.5")
    s = src.copy()
    s.thumbnail((1280, 1280), Image.Resampling.LANCZOS)
    buf = io.BytesIO()
    s.save(buf, format="PNG")
    try:
        async with httpx.AsyncClient(timeout=120.0) as client:
            r = await client.post(
                "https://api.openai.com/v1/images/edits",
                headers={"Authorization": f"Bearer {key}"},
                data={"model": model, "prompt": prompt},
                files={"image[]": ("image.png", buf.getvalue(), "image/png")},
            )
        if r.status_code != 200:
            print(f"[openai] HTTP {r.status_code}: {r.text[:300]}", flush=True)
            return None
        b64 = r.json()["data"][0]["b64_json"]
        return Image.open(io.BytesIO(base64.b64decode(b64))).convert("RGB")
    except Exception as exc:
        print(f"[openai] error: {exc}", flush=True)
    return None



async def _gemini_generate(prompt: str):
    """Generación real de imagen con Gemini; devuelve None si no está disponible."""
    keys = _google_keys()
    if not keys:
        return None
    model = os.getenv("GEMINI_IMAGE_MODEL", "gemini-2.5-flash-image")
    body = {
        "contents": [{"role": "user", "parts": [{"text": prompt}]}],
        "generationConfig": {"responseModalities": ["IMAGE", "TEXT"]},
    }
    for key in keys:
        if key.startswith("AQ."):
            url = f"https://aiplatform.googleapis.com/v1/publishers/google/models/{model}:generateContent"
        else:
            url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
        try:
            async with httpx.AsyncClient(timeout=120.0) as client:
                response = await client.post(url, headers={"x-goog-api-key": key}, json=body)
            if response.status_code != 200:
                print(f"[gemini-image] HTTP {response.status_code}: {response.text[:240]}", flush=True)
                continue
            parts = response.json()["candidates"][0]["content"]["parts"]
            for part in parts:
                data = part.get("inlineData") or part.get("inline_data")
                if data and data.get("data"):
                    return Image.open(io.BytesIO(base64.b64decode(data["data"]))).convert("RGB")
        except Exception as exc:
            print(f"[gemini-image] error: {exc}", flush=True)
    return None


async def _openai_generate(prompt: str):
    """Generación real de imagen con OpenAI; None cuando no hay clave o falla."""
    key = _openai_key()
    if not key:
        return None
    model = os.getenv("OPENAI_IMAGE_MODEL", "gpt-image-1.5")
    try:
        async with httpx.AsyncClient(timeout=180.0) as client:
            response = await client.post(
                "https://api.openai.com/v1/images/generations",
                headers={"Authorization": f"Bearer {key}"},
                json={"model": model, "prompt": prompt, "size": "1024x1024"},
            )
        if response.status_code != 200:
            print(f"[openai-image] HTTP {response.status_code}: {response.text[:240]}", flush=True)
            return None
        item = response.json()["data"][0]
        encoded = item.get("b64_json")
        if encoded:
            return Image.open(io.BytesIO(base64.b64decode(encoded))).convert("RGB")
        print("[openai-image] respuesta sin b64_json", flush=True)
    except Exception as exc:
        print(f"[openai-image] error: {exc}", flush=True)
    return None


def _save_png(img: Image.Image, action: str) -> str:
    filename = f"{action}_{int(time.time() * 1000)}.png"
    out_path = OUTPUT_DIR / filename
    img.save(out_path, format="PNG", optimize=True)
    return filename


@app.post("/generate-image")
async def generate_image(req: MediaRequest):
    ops: list[str] = []
    effective_prompt = _learning_context(req.prompt, "imagen")
    if req.image_base64:
        src = _decode_base64_image(req.image_base64)
        img = await _gemini_edit(src, effective_prompt)
        if img is not None:
            ops.append("generación/transformación con IA Gemini")
        else:
            img = await _openai_edit(src, effective_prompt)
            if img is not None:
                ops.append("generación/transformación con IA OpenAI")
            else:
                img = await _stable_diffusion_edit(src, effective_prompt)
                if img is not None:
                    ops.append("edición IA local Stable Diffusion (img2img)")
                else:
                    extra = await _plan_ops_with_llm(effective_prompt)
                    img, ops = _apply_prompt_edits(src, req.prompt, mode="create", width=req.width, height=req.height, extra_tags=extra)
                    ops.append("respaldo local por filtros; no se ejecutó generación IA")
    else:
        img = await _gemini_generate(effective_prompt)
        if img is not None:
            ops.append("generación IA Gemini")
        else:
            img = await _openai_generate(effective_prompt)
            if img is not None:
                ops.append("generación IA OpenAI")
            else:
                img = await _stable_diffusion_generate(effective_prompt, req.width, req.height)
                if img is not None:
                    ops.append("generación IA local Stable Diffusion (txt2img)")
                else:
                    img = _generate_from_scratch(effective_prompt, req.width, height=req.height)
                    ops.append("respaldo procedural local; configura Gemini, OpenAI o Stable Diffusion para generación IA")

    filename = _save_png(img, "gen_img")
    _learn_result(filename, req.prompt, "generate_image", ops)
    ai_generated = used_ai_provider(ops)
    return {
        "status": "ok" if ai_generated else "fallback",
        "ai_generated": ai_generated,
        "type": "image",
        "filename": filename,
        "url": f"/media-files/{filename}",
        "prompt": req.prompt,
        "has_source_image": bool(req.image_base64),
        "operations": ops,
        "mode": os.getenv("KDF_AI_MODE", "offline"),
    }


@app.post("/edit-image")
async def edit_image(req: MediaRequest):
    effective_prompt = _learning_context(req.prompt, "edición de imagen")
    if not req.image_base64:
        raise HTTPException(status_code=400, detail="Falta image_base64: envía la imagen a editar")
    if req.image_base64:
        src = _decode_base64_image(req.image_base64)
        img = await _gemini_edit(src, req.prompt)
        if img is not None:
            ops = ["edición IA (Gemini)"]
        else:
            img = await _openai_edit(src, req.prompt)
            if img is not None:
                ops = ["edición IA (OpenAI)"]
            else:
                img = await _stable_diffusion_edit(src, req.prompt)
                if img is not None:
                    ops = ["edición IA local Stable Diffusion (img2img)"]
                else:
                    extra = await _plan_ops_with_llm(req.prompt)
                    img, ops = _apply_prompt_edits(src, req.prompt, mode="edit", width=req.width, height=req.height, extra_tags=extra)
                    ops.append("respaldo local por filtros; ninguna API de IA completó la edición")
    else:
        img = _generate_from_scratch(req.prompt, req.width, req.height)
        ops = ["generación sin imagen base"]

    filename = _save_png(img, "edit_img")
    _learn_result(filename, req.prompt, "edit_image", ops)
    ai_generated = used_ai_provider(ops)
    return {
        "status": "ok" if ai_generated else "fallback",
        "ai_generated": ai_generated,
        "type": "image",
        "filename": filename,
        "url": f"/media-files/{filename}",
        "prompt": req.prompt,
        "has_source_image": bool(req.image_base64),
        "operations": ops,
        "mode": os.getenv("KDF_AI_MODE", "offline"),
    }


def _render_mp4_from_image(base_img: Image.Image, action: str, duration: int = 3, fps: int = 12) -> str:
    w, h = 512, 512
    dur = max(2, min(duration, 8))
    total_frames = dur * fps
    src = ImageOps.fit(base_img.convert("RGB"), (w + 96, h + 96), method=Image.Resampling.LANCZOS)
    filename = f"{action}_{int(time.time() * 1000)}.mp4"
    out_path = OUTPUT_DIR / filename

    with tempfile.TemporaryDirectory() as tmpdir:
        tmp = Path(tmpdir)
        for i in range(total_frames):
            t = i / max(1, total_frames - 1)
            margin = int(48 * (1.0 - t))
            crop = src.crop((margin, margin, src.width - margin, src.height - margin))
            frame = crop.resize((w, h), Image.Resampling.BILINEAR)
            frame.save(tmp / f"frame_{i:04d}.png", format="PNG")

        cmd = [
            "ffmpeg", "-y",
            "-framerate", str(fps),
            "-i", str(tmp / "frame_%04d.png"),
            "-c:v", "libx264",
            "-pix_fmt", "yuv420p",
            "-movflags", "+faststart",
            str(out_path),
        ]
        proc = subprocess.run(cmd, capture_output=True, text=True, timeout=60, check=False)
        if proc.returncode != 0 or not out_path.is_file():
            raise HTTPException(status_code=500, detail=f"Error generando MP4 con ffmpeg: {proc.stderr[-200:]}")
    return filename


@app.post("/analyze-image")
async def analyze_image(req: MediaRequest):
    if not req.image_base64:
        raise HTTPException(status_code=400, detail="Se requiere image_base64 para analizar")
    if not VISION_MODEL.is_file() or not VISION_MMPROJ.is_file():
        raise HTTPException(status_code=503, detail="Modelo de visión SmolVLM no encontrado en models/Modelos_GGUF")

    img = _decode_base64_image(req.image_base64)
    if max(img.size) > 768:
        img.thumbnail((768, 768), Image.Resampling.LANCZOS)

    with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as tf:
        tmp_img = Path(tf.name)
    try:
        img.save(tmp_img, format="PNG")
        question = req.prompt or "Describe detalladamente qué aparece en esta imagen en español."
        # El template multimodal de SmolVLM espera los turnos User/Assistant;
        # un prompt plano puede finalizar sin generar texto aunque el proceso salga 0.
        prompt = f"User: {question.strip()}\nAssistant:"
        proc = subprocess.run(
            [
                "llama-mtmd-cli",
                "-m", str(VISION_MODEL),
                "--mmproj", str(VISION_MMPROJ),
                "--image", str(tmp_img),
                "-p", prompt,
                "-n", "160",
                "-t", "4",
                "--log-disable",
            ],
            capture_output=True,
            text=True,
            timeout=90,
            check=False,
            env=_cli_environment(),
        )
        answer = (proc.stdout or "").strip()
        if proc.returncode != 0:
            detail = (proc.stderr or proc.stdout or "llama-mtmd-cli terminó sin diagnóstico.").strip()[-800:]
            raise HTTPException(status_code=503, detail=f"Falló el backend local de visión: {detail}")
        if not answer:
            raise HTTPException(status_code=502, detail="El backend local de visión terminó sin devolver texto.")
        return {
            "status": "ok",
            "type": "vision",
            "model": VISION_MODEL.name,
            "analysis": answer,
        }
    finally:
        tmp_img.unlink(missing_ok=True)



async def _veo_generate(prompt: str, image: Image.Image | None = None):
    """Genera video con Veo en Vertex AI si proyecto, bucket y gcloud están configurados."""
    project = os.getenv("GOOGLE_CLOUD_PROJECT", "").strip()
    bucket = os.getenv("GOOGLE_CLOUD_STORAGE_BUCKET", "").strip()
    model = os.getenv("VEO_MODEL", "veo-3.1-fast-generate-001").strip()
    gcloud = shutil.which("gcloud")
    if not project or not bucket or not gcloud:
        return None, "Veo requiere GOOGLE_CLOUD_PROJECT, GOOGLE_CLOUD_STORAGE_BUCKET y gcloud autenticado."
    try:
        token_proc = await asyncio.to_thread(
            subprocess.run, [gcloud, "auth", "print-access-token"],
            capture_output=True, text=True, timeout=20, check=False
        )
        token = (token_proc.stdout or "").strip()
        if token_proc.returncode != 0 or not token:
            return None, "No hay sesión de Google Cloud activa; ejecuta gcloud auth login en el entorno."
        instance = {"prompt": prompt}
        if image is not None:
            buf = io.BytesIO()
            image.thumbnail((1280, 1280), Image.Resampling.LANCZOS)
            image.save(buf, format="PNG")
            instance["image"] = {
                "bytesBase64Encoded": base64.b64encode(buf.getvalue()).decode("ascii"),
                "mimeType": "image/png",
            }
        base_url = f"https://us-central1-aiplatform.googleapis.com/v1/projects/{project}/locations/us-central1/publishers/google/models/{model}"
        headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json"}
        payload = {
            "instances": [instance],
            "parameters": {"storageUri": f"gs://{bucket.rstrip('/')}/infinity-generated/", "sampleCount": 1, "aspectRatio": "16:9"},
        }
        async with httpx.AsyncClient(timeout=60.0) as client:
            response = await client.post(base_url + ":predictLongRunning", headers=headers, json=payload)
            if response.status_code >= 400:
                return None, f"Veo HTTP {response.status_code}: {response.text[:500]}"
            operation = response.json().get("name")
            if not operation:
                return None, "Veo no devolvió el nombre de operación."
            deadline = time.monotonic() + 900
            while time.monotonic() < deadline:
                await asyncio.sleep(10)
                poll = await client.post(base_url + ":fetchPredictOperation", headers=headers, json={"operationName": operation})
                if poll.status_code >= 400:
                    return None, f"Error consultando Veo HTTP {poll.status_code}: {poll.text[:400]}"
                status = poll.json()
                if not status.get("done"):
                    continue
                if status.get("error"):
                    return None, f"Veo terminó con error: {status['error']}"
                response_data = status.get("response") or {}
                videos = response_data.get("videos") or response_data.get("generatedVideos") or []
                uri = ""
                if videos:
                    first = videos[0]
                    uri = first.get("gcsUri") or (first.get("video") or {}).get("uri") or ""
                if not uri.startswith("gs://"):
                    return None, "Veo terminó, pero no devolvió una URI de video en Cloud Storage."
                filename = f"veo_{int(time.time() * 1000)}.mp4"
                target = OUTPUT_DIR / filename
                cp = await asyncio.to_thread(
                    subprocess.run, [gcloud, "storage", "cp", uri, str(target)],
                    capture_output=True, text=True, timeout=180, check=False
                )
                if cp.returncode != 0 or not target.is_file():
                    return None, "Veo generó el video, pero no se pudo descargar: " + (cp.stderr or "")[-400:]
                return filename, None
        return None, "Veo superó el tiempo máximo de espera de 15 minutos."
    except Exception as exc:
        return None, f"Fallo de integración Veo: {exc}"



@app.post("/generate-video")
async def generate_video(req: MediaRequest):
    effective_prompt = _learning_context(req.prompt, "vídeo")
    source = _decode_base64_image(req.image_base64) if req.image_base64 else None
    filename, veo_error = await _veo_generate(effective_prompt, source)
    if filename:
        ops = ["generación de video IA con Google Veo (Vertex AI)"]
    else:
        if source is not None:
            extra = await _plan_ops_with_llm(req.prompt)
            base_img, ops = _apply_prompt_edits(source, req.prompt, mode="create", width=req.width, height=req.height, extra_tags=extra)
        else:
            base_img = _generate_from_scratch(req.prompt, req.width, req.height)
            ops = ["generación de video procedural; Veo no disponible"]
        if veo_error:
            ops.append(veo_error)
        filename = _render_mp4_from_image(base_img, "gen_vid", duration=req.duration)
    ai_generated = any("Google Veo" in operation for operation in ops)
    _learn_result(filename, req.prompt, "generate_video", ops)
    return {
        "status": "ok" if ai_generated else "fallback",
        "ai_generated": ai_generated,
        "type": "video",
        "filename": filename,
        "url": f"/media-files/{filename}",
        "duration": req.duration,
        "operations": ops,
        "prompt": req.prompt,
        "mode": os.getenv("KDF_AI_MODE", "offline"),
    }


def _edit_uploaded_video(video_base64: str, original_name: str, prompt: str, duration: int) -> tuple[str, list[str]]:
    """Aplica una edición de vídeo real al clip recibido, conservando su pista de audio cuando existe."""
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        raise HTTPException(status_code=503, detail="Para editar un vídeo cargado se necesita FFmpeg instalado en el dispositivo.")
    raw = video_base64.strip()
    if raw.startswith("data:") and "," in raw:
        raw = raw.split(",", 1)[1]
    try:
        video_bytes = base64.b64decode(raw, validate=True)
    except Exception as exc:
        raise HTTPException(status_code=400, detail="El vídeo enviado no tiene un formato Base64 válido.") from exc
    if not video_bytes:
        raise HTTPException(status_code=400, detail="El archivo de vídeo está vacío.")
    if len(video_bytes) > 80 * 1024 * 1024:
        raise HTTPException(status_code=413, detail="El vídeo supera el límite de 80 MB.")
    ext = Path(original_name or "clip.mp4").suffix.lower()
    if ext not in {".mp4", ".mov", ".m4v", ".webm", ".mkv", ".avi"}:
        ext = ".mp4"
    filename = f"edited_video_{int(time.time() * 1000)}.mp4"
    output = OUTPUT_DIR / filename
    dur = max(1, min(int(duration or 20), 120))
    prompt_lower = (prompt or "").lower()
    filters = []
    operations = ["edición real del archivo de vídeo cargado con FFmpeg", f"duración máxima aplicada: {dur} s", "pista de audio conservada si existe"]
    if any(term in prompt_lower for term in ("blanco y negro", "blanco y negro", "escala de grises", "monocromo")):
        filters.append("hue=s=0")
        operations.append("filtro de blanco y negro")
    if any(term in prompt_lower for term in ("más brillo", "aumenta el brillo", "ilumina")):
        filters.append("eq=brightness=0.08")
        operations.append("ajuste de brillo")
    if any(term in prompt_lower for term in ("más contraste", "aumenta el contraste")):
        filters.append("eq=contrast=1.15")
        operations.append("ajuste de contraste")
    with tempfile.TemporaryDirectory() as tmpdir:
        source = Path(tmpdir) / ("input" + ext)
        source.write_bytes(video_bytes)
        cmd = [ffmpeg, "-y", "-i", str(source), "-t", str(dur)]
        if filters:
            cmd += ["-vf", ",".join(filters)]
        cmd += ["-map", "0:v:0", "-map", "0:a?", "-c:v", "libx264", "-preset", "veryfast", "-crf", "23", "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", str(output)]
        proc = subprocess.run(cmd, capture_output=True, text=True, timeout=300, check=False)
        if proc.returncode != 0 or not output.is_file() or output.stat().st_size == 0:
            detail = (proc.stderr or "FFmpeg no produjo un archivo válido.")[-1200:]
            raise HTTPException(status_code=422, detail=f"No se pudo procesar el vídeo: {detail}")
    return filename, operations


@app.post("/edit-video")
async def edit_video(req: MediaRequest):
    if req.video_base64:
        filename, ops = _edit_uploaded_video(req.video_base64, req.video_filename or "clip.mp4", req.prompt, req.duration)
        _learn_result(filename, req.prompt, "edit_video", ops)
        return {
            "status": "ok", "ai_generated": False, "type": "video", "filename": filename,
            "url": f"/media-files/{filename}", "duration": req.duration, "operations": ops,
            "prompt": req.prompt, "mode": "local-video-processing",
        }
    effective_prompt = _learning_context(req.prompt, "edición de vídeo")
    source = _decode_base64_image(req.image_base64) if req.image_base64 else None
    filename, veo_error = await _veo_generate(effective_prompt, source)
    if filename:
        ops = ["generación de video IA con imagen de referencia mediante Google Veo (Vertex AI)"]
    else:
        if source is not None:
            extra = await _plan_ops_with_llm(req.prompt)
            base_img, ops = _apply_prompt_edits(source, req.prompt, mode="edit", width=req.width, height=req.height, extra_tags=extra)
        else:
            base_img = _generate_from_scratch(req.prompt, req.width, req.height)
            ops = ["edición procedural; Veo no disponible"]
        if veo_error:
            ops.append(veo_error)
        filename = _render_mp4_from_image(base_img, "edit_vid", duration=req.duration)
    ai_generated = any("Google Veo" in operation for operation in ops)
    _learn_result(filename, req.prompt, "edit_video", ops)
    return {
        "status": "ok" if ai_generated else "fallback",
        "ai_generated": ai_generated,
        "type": "video",
        "filename": filename,
        "url": f"/media-files/{filename}",
        "duration": req.duration,
        "operations": ops,
        "prompt": req.prompt,
        "mode": os.getenv("KDF_AI_MODE", "offline"),
    }


@app.get("/files/{filename}")
@app.get("/media-files/{filename}")
def get_file(filename: str):
    path = OUTPUT_DIR / Path(filename).name
    if not path.is_file():
        raise HTTPException(status_code=404, detail="Archivo no encontrado")
    return FileResponse(path)


@app.get("/", include_in_schema=False)
def root():
    interface = MEDIA_DIR / "interface.html"
    if interface.is_file():
        return FileResponse(interface)
    from fastapi.responses import RedirectResponse
    return RedirectResponse("/docs")


@app.post("/learning/feedback")
async def learning_feedback(req: MediaFeedback):
    filename = Path(req.filename).name
    if not filename or not (OUTPUT_DIR / filename).is_file():
        raise HTTPException(status_code=404, detail="No se encontró el resultado multimedia.")
    rating = max(1, min(int(req.rating), 5))
    _learning_init()
    with _LEARNING_LOCK:
        with sqlite3.connect(LEARNING_DB) as conn:
            cur = conn.execute(
                """UPDATE media_learning SET rating=?, correction=?, preferred_style=?, notes=?
                   WHERE id=(SELECT id FROM media_learning WHERE filename=? ORDER BY id DESC LIMIT 1)""",
                (rating, req.correction[:2000], req.preferred_style[:120], req.notes[:1000], filename),
            )
            if cur.rowcount == 0:
                conn.execute(
                    "INSERT INTO media_learning(filename,rating,correction,preferred_style,notes) VALUES(?,?,?,?,?)",
                    (filename, rating, req.correction[:2000], req.preferred_style[:120], req.notes[:1000]),
                )
    # Sincronización opcional: si Supabase no está configurado, la memoria local sigue funcionando.
    try:
        from modulos.Infinity.libs.nube import recordar
        resumen = f"Feedback multimedia: {filename}; valoración {rating}/5; estilo {req.preferred_style}; corrección: {req.correction}; notas: {req.notes}"
        recordar(resumen, tipo="media_feedback", meta={"filename": filename, "rating": rating})
    except Exception:
        pass
    return {"status": "ok", "saved": True, "profile": _learning_profile()}


@app.get("/learning/profile")
def learning_profile():
    return {"status": "ok", "learning": _learning_profile()}


@app.get("/providers")
async def providers():
    """Estado de motores multimedia; nunca devuelve claves ni secretos."""
    result = [
        {"id": "gemini", "kind": "image", "configured": bool(_google_keys()), "mode": "cloud"},
        {"id": "openai", "kind": "image", "configured": bool(_openai_key()), "mode": "cloud"},
        {"id": "stable_diffusion", "kind": "image", "configured": False, "mode": "local"},
        {"id": "veo", "kind": "video", "configured": bool(os.getenv("GOOGLE_CLOUD_PROJECT") and os.getenv("GOOGLE_CLOUD_STORAGE_BUCKET") and shutil.which("gcloud")), "mode": "cloud"},
        {"id": "ffmpeg_video_edit", "kind": "video_edit", "configured": bool(shutil.which("ffmpeg")), "mode": "local", "supports_uploaded_video": True},
    ]
    base = os.getenv("STABLE_DIFFUSION_URL", "http://127.0.0.1:7860").rstrip("/")
    try:
        async with httpx.AsyncClient(timeout=2.0) as client:
            response = await client.get(base + "/sdapi/v1/sd-models")
        result[2]["configured"] = response.status_code == 200
        if response.status_code == 200:
            result[2]["models"] = [m.get("model_name", "") for m in response.json()[:20]]
    except Exception:
        pass
    return {"providers": result}


@app.get("/health")
def health():
    return {"status": "ok", "mode": os.getenv("KDF_AI_MODE", "offline")}


@app.get("/capabilities")
def capabilities():
    """Inventario de rutas y herramientas Media detectadas por AST."""
    items = module_tools("media")
    return {"module": "media", "tool_count": len(items), "tools": items,
            "source_references": [
                {"name": "AIProvider / GeminiProvider / FluxProvider / LocalProvider / MultiProviderManager / StableDiffusionServerProvider", "source": "studio-ao-imagen", "status": "integrated_or_provider_config_required"},
                {"name": "ModelDownloadManager", "source": "studio-ao-imagen", "status": "partial"},
                {"name": "ImageCacheManager", "source": "studio-ao-imagen", "status": "integrated_with_infinity_offline_cache"},
                {"name": "ImageGenerationWorker", "source": "studio-ao-imagen", "status": "integrated"},
                {"name": "CharacterRepository / ChatRepository / ImageRepository / ProjectRepository", "source": "studio-ao-imagen", "status": "reference_for_media_data_layer"},
                {"name": "ChatScreen / ImageEditorScreen / ProjectsScreen / CharacterScreen / SettingsScreen", "source": "studio-ao-imagen", "status": "reference_for_unified_ui"},
                {"name": "SecureKeyStorage", "source": "studio-ao-imagen", "status": "restricted_crypto_audit"}
            ],
            "policy": {"discovery_executes_code": False, "execution_requires_permission": True}}


@app.get("/offline-cache")
def offline_cache():
    """Uso de caché offline de Infinity."""
    return cache_status()
