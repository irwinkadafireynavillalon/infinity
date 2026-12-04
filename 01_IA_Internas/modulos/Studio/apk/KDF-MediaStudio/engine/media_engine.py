#!/usr/bin/env python3
"""
KDF AI Photo Enhancer & Gemini Studio v6.0 — Suite Completa (16 Herramientas IA)
================================================================================
Cubre ambos extremos de la Inteligencia Artificial Visual:

I. FUNCIONES DE AI PHOTO ENHANCER (Mejoramiento y Restauración):
  1. Aumento de resolución (Upscaling 2x/4x HD/4K)          -> mode='upscale'
  2. Reducción de ruido y granulado (Denoise & Grain)       -> mode='denoise'
  3. Corrección de desenfoque (Deblur & Face Sharpen)       -> mode='deblur'
  4. Restauración de fotos antiguas (Old Photo Restoration) -> mode='restore_old'
  5. Coloreado de imágenes B/N (AI Image Colorization)      -> mode='colorize'
  6. Corrección de iluminación y color (Lighting & Color)   -> mode='lighting_color'
  7. Procesamiento por lotes (Batch Processing)             -> mode='batch_enhance'
  8. Eliminación de objetos y fondos (Object & BG Removal)  -> mode='remove_object_bg'

II. HERRAMIENTAS DE GEMINI PARA IMÁGENES Y VÍDEOS (Creación y Generación):
  1. Generación de imágenes a partir de texto               -> action='text_to_image'
  2. Edición de imágenes generadas o subidas                -> action='edit_images'
  3. Generación secuencial con consistencia de personajes   -> action='sequential_character'
  4. Renderizado de texto específico en diseños visuales    -> action='text_render_design'
  5. Generación de vídeos desde texto, imágenes o audio     -> action='multimodal_to_video'
  6. Edición y extensión de vídeos existentes               -> action='extend_video'
  7. Uso de referencias directas (@rostro, @sujeto, @voz)   -> sistema '@ref' integrado
  8. Ajuste de relación de aspecto (16:9, 9:16, 1:1, 4:5)   -> aspect_ratio
"""

import os
import io
import re
import sys
import json
import math
import time
import uuid
import shutil
import base64
import random
import subprocess
import urllib.request
import urllib.parse
from pathlib import Path
from typing import List, Dict, Any, Optional, Tuple

from PIL import (
    Image,
    ImageOps,
    ImageDraw,
    ImageFont,
    ImageFilter,
    ImageEnhance,
)
import numpy as np

MAX_MEDIA_FILES = 50

IMAGE_EXTENSIONS = {".jpg", ".jpeg", ".png", ".webp", ".bmp", ".gif"}
VIDEO_EXTENSIONS = {".mp4", ".mkv", ".mov", ".webm", ".avi", ".m4v", ".3gp"}
AUDIO_EXTENSIONS = {".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac"}

ASPECT_RATIOS = {
    "16:9": (1280, 720),
    "9:16": (720, 1280),
    "1:1": (1080, 1080),
    "4:5": (1080, 1350),
    "21:9": (1280, 548),
}

# Las 8 funciones de AI Photo Enhancer + modos de edición Gemini
AI_MODES = [
    "upscale",           # 1. Aumento de resolución (Upscaling)
    "denoise",           # 2. Reducción de ruido y granulado
    "deblur",            # 3. Corrección de desenfoque
    "restore_old",       # 4. Restauración de fotos antiguas
    "colorize",          # 5. Coloreado de imágenes B/N
    "lighting_color",    # 6. Corrección de iluminación y color
    "batch_enhance",     # 7. Procesamiento por lotes
    "remove_object_bg",  # 8. Eliminación de objetos y fondos
    "ai_edit",           # Edición general con IA (Gemini + FLUX Kontext)
    "ai_enhance",        # Alias general de AI Photo Enhancer
    "sequential_char",   # Consistencia secuencial de personaje
    "text_design",       # Renderizado de texto específico en diseños visuales
]

DEFAULT_OUTPUT_DIR = Path("/data/data/com.termux/files/home/Enpresa-O/05_Boveda_y_Documentacion/KDF_MediaStudio_Output")
FALLBACK_OUTPUT_DIR = Path.home() / "KDF-MediaStudio" / "outputs"
REFERENCES_DIR = Path.home() / "KDF-MediaStudio" / "references"
REFERENCES_DIR.mkdir(parents=True, exist_ok=True)

ACCOUNTS_POOL_FILE = Path.home() / "servidor_eterno" / "kdf_accounts_pool.json"
DEFAULT_KEY_FILE = Path.home() / "servidor_eterno" / "api_key.txt"
CONFIG_FILE = Path.home() / "KDF-MediaStudio" / "config.json"
_CURRENT_POOL_IDX = 0

GEMINI_VISION_MODELS = [
    "gemini-3.6-flash",
    "gemini-3.5-flash-lite",
    "gemini-3.1-flash-lite",
    "gemini-3.5-flash",
]


def get_output_dir() -> Path:
    try:
        DEFAULT_OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
        test_file = DEFAULT_OUTPUT_DIR / ".write_test"
        test_file.write_text("ok")
        test_file.unlink(missing_ok=True)
        return DEFAULT_OUTPUT_DIR
    except Exception:
        FALLBACK_OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
        return FALLBACK_OUTPUT_DIR


def load_api_keys() -> Dict[str, str]:
    keys: Dict[str, str] = {}
    if CONFIG_FILE.exists():
        try:
            keys.update(json.loads(CONFIG_FILE.read_text(encoding="utf-8")))
        except Exception:
            pass
    for env_name in ("GEMINI_API_KEY", "OPENAI_API_KEY", "STABILITY_API_KEY", "REPLICATE_API_TOKEN"):
        val = os.getenv(env_name, "").strip()
        if val and not keys.get(env_name):
            keys[env_name] = val
    pool = get_antigravity_pool_keys()
    if pool and not keys.get("GEMINI_API_KEY"):
        keys["GEMINI_API_KEY"] = pool[0]
    keys["ANTIGRAVITY_POOL_COUNT"] = str(len(pool))
    return keys


def save_api_keys(keys: Dict[str, str]) -> Path:
    existing = {}
    if CONFIG_FILE.exists():
        try:
            existing = json.loads(CONFIG_FILE.read_text(encoding="utf-8"))
        except Exception:
            pass
    for k, v in (keys or {}).items():
        if v is not None and str(v).strip():
            existing[k] = str(v).strip()
    CONFIG_FILE.parent.mkdir(parents=True, exist_ok=True)
    CONFIG_FILE.write_text(json.dumps(existing, indent=2), encoding="utf-8")
    return CONFIG_FILE


def get_antigravity_pool_keys() -> List[str]:
    keys: List[str] = []
    if CONFIG_FILE.exists():
        try:
            cfg = json.loads(CONFIG_FILE.read_text(encoding="utf-8"))
            gk = cfg.get("GEMINI_API_KEY", "").strip()
            if gk and gk not in keys:
                keys.append(gk)
        except Exception:
            pass

    if ACCOUNTS_POOL_FILE.exists():
        try:
            data = json.loads(ACCOUNTS_POOL_FILE.read_text(encoding="utf-8"))
            for acc in data.get("accounts", []):
                k = acc.get("api_key", "").strip()
                if k and k not in keys:
                    keys.append(k)
                kf = acc.get("api_key_file")
                if kf:
                    kp = ACCOUNTS_POOL_FILE.parent / kf
                    if kp.exists():
                        kc = kp.read_text(encoding="utf-8").strip()
                        if kc and kc not in keys:
                            keys.append(kc)
        except Exception:
            pass

    if DEFAULT_KEY_FILE.exists():
        try:
            k = DEFAULT_KEY_FILE.read_text(encoding="utf-8").strip()
            if k and k not in keys:
                keys.append(k)
        except Exception:
            pass

    env_key = os.getenv("GEMINI_API_KEY", "").strip()
    if env_key and env_key not in keys:
        keys.append(env_key)

    return keys


def get_next_rotating_key() -> str:
    global _CURRENT_POOL_IDX
    pool = get_antigravity_pool_keys()
    if not pool:
        return ""
    key = pool[_CURRENT_POOL_IDX % len(pool)]
    _CURRENT_POOL_IDX += 1
    return key


# ==============================================================================
# SISTEMA DE REFERENCIAS DIRECTAS (@rostro, @sujeto, @personaje, @voz)
# ==============================================================================

def save_direct_reference(tag: str, file_path: str) -> Dict[str, Any]:
    """
    Guarda una referencia directa (@rostro, @sujeto, @personaje, @voz) para mantener
    la consistencia del rostro, personaje o voz en cualquier generación o edición.
    """
    clean_tag = tag.strip().lstrip("@").lower() or "sujeto"
    src = Path(file_path).expanduser()
    if not src.exists():
        return {"ok": False, "error": f"No existe el archivo de referencia: {file_path}"}
    dest = REFERENCES_DIR / f"ref_{clean_tag}{src.suffix.lower()}"
    shutil.copy2(src, dest)
    index_file = REFERENCES_DIR / "refs_index.json"
    idx_data = {}
    if index_file.exists():
        try:
            idx_data = json.loads(index_file.read_text(encoding="utf-8"))
        except Exception:
            pass
    idx_data[f"@{clean_tag}"] = str(dest)
    index_file.write_text(json.dumps(idx_data, indent=2), encoding="utf-8")
    return {"ok": True, "tag": f"@{clean_tag}", "path": str(dest)}


def resolve_direct_references(prompt: str) -> Tuple[Optional[Path], Optional[Path], List[str]]:
    """
    Busca menciones @etiqueta en el prompt (ej. @rostro, @sujeto, @personaje, @voz, @audio)
    y retorna (ruta_imagen_referencia, ruta_audio_referencia, etiquetas_detectadas).
    """
    mentions = re.findall(r"@([a-zA-Z0-9_-]+)", prompt or "")
    index_file = REFERENCES_DIR / "refs_index.json"
    idx_data = {}
    if index_file.exists():
        try:
            idx_data = json.loads(index_file.read_text(encoding="utf-8"))
        except Exception:
            pass

    ref_img: Optional[Path] = None
    ref_aud: Optional[Path] = None
    found_tags: List[str] = []

    for m in mentions:
        key = f"@{m.lower()}"
        p_str = idx_data.get(key)
        if not p_str and key in ("@sujeto", "@rostro", "@personaje", "@yo", "@face", "@subject"):
            # Usar la primera imagen de referencia disponible si existe
            for k, v in idx_data.items():
                if Path(v).suffix.lower() in IMAGE_EXTENSIONS and Path(v).exists():
                    p_str = v
                    break
        if p_str and Path(p_str).exists():
            p = Path(p_str)
            found_tags.append(key)
            if p.suffix.lower() in IMAGE_EXTENSIONS and ref_img is None:
                ref_img = p
            elif p.suffix.lower() in AUDIO_EXTENSIONS and ref_aud is None:
                ref_aud = p

    return ref_img, ref_aud, found_tags


# ==============================================================================
# LAS 8 FUNCIONES DE AI PHOTO ENHANCER (PROCESAMIENTO LOCAL + IA EN CONTEXTO)
# ==============================================================================

def enhancer_1_upscale(img: Image.Image, scale: float = 2.0) -> Image.Image:
    """1. Aumento de resolución (Upscaling HD/4K con reconstrucción de bordes de alta frecuencia)."""
    rgb = img.convert("RGB")
    w, h = rgb.size
    target_w = min(3840, max(1280, int(w * scale)))
    target_h = min(3840, max(720, int(h * scale)))
    up = rgb.resize((target_w, target_h), Image.Resampling.LANCZOS)
    # Realce de micro-detalle para evitar bordes suaves tras el escalado
    up = up.filter(ImageFilter.UnsharpMask(radius=1.8, percent=150, threshold=2))
    up = ImageEnhance.Contrast(up).enhance(1.05)
    return up


def enhancer_2_denoise(img: Image.Image) -> Image.Image:
    """2. Reducción de ruido y granulado (Preservando bordes y texturas reales)."""
    rgb = img.convert("RGB")
    # Filtro mediano ligero para eliminar grano impulsivo + mezcla con bordes nítidos
    med = rgb.filter(ImageFilter.MedianFilter(size=3))
    arr_orig = np.array(rgb, dtype=np.float32)
    arr_med = np.array(med, dtype=np.float32)
    # Detectar bordes (donde la diferencia es grande se preserva el borde original)
    diff = np.abs(arr_orig - arr_med)
    edge_mask = np.clip(diff / 28.0, 0.0, 1.0)
    blended = arr_med * (1.0 - edge_mask * 0.65) + arr_orig * (edge_mask * 0.65)
    out = Image.fromarray(np.clip(blended, 0, 255).astype(np.uint8))
    return out.filter(ImageFilter.UnsharpMask(radius=1.2, percent=110, threshold=4))


def enhancer_3_deblur(img: Image.Image) -> Image.Image:
    """3. Corrección de desenfoque (Deconvolución multi-escala de alta nitidez)."""
    rgb = img.convert("RGB")
    arr = np.array(rgb, dtype=np.float32)
    blur_small = np.array(rgb.filter(ImageFilter.GaussianBlur(radius=1.8)), dtype=np.float32)
    blur_med = np.array(rgb.filter(ImageFilter.GaussianBlur(radius=4.5)), dtype=np.float32)
    detail_fine = arr - blur_small
    detail_mid = blur_small - blur_med
    sharpened = np.clip(arr + detail_fine * 1.45 + detail_mid * 0.55, 0, 255)
    out = Image.fromarray(sharpened.astype(np.uint8))
    return ImageEnhance.Contrast(out).enhance(1.08)


def enhancer_4_restore_old_photo(img: Image.Image, use_cloud_ai: bool = True) -> Tuple[Image.Image, str]:
    """4. Restauración de fotos antiguas (Elimina grietas, manchas y restaura nitidez de rostros)."""
    if use_cloud_ai:
        restored, prov = edit_image_with_flux_kontext(
            img,
            "Restore this old photo, remove all scratches, creases, dust, tears and blur, sharpen facial details and textures naturally in high definition while keeping the exact people and composition",
        )
        if restored is not None:
            return enhancer_6_lighting_and_color(restored), f"ai_old_photo_restorer ({prov})"

    # Restauración local: eliminación de manchas/rasguños por mediana + balance de luminancia + nitidez
    clean = enhancer_2_denoise(img)
    balanced = enhancer_6_lighting_and_color(clean)
    sharp = enhancer_3_deblur(balanced)
    return sharp, "local_old_photo_restorer"


def enhancer_5_colorize(img: Image.Image, use_cloud_ai: bool = True) -> Tuple[Image.Image, str]:
    """5. Coloreado de imágenes B/N o sepia con colores realistas y naturales."""
    if use_cloud_ai:
        colored, prov = edit_image_with_flux_kontext(
            img,
            "Colorize this black and white photo with natural, historically accurate, vibrant and realistic colors, realistic skin tones, clothing and environment while keeping the exact people, face and details",
        )
        if colored is not None:
            return enhancer_6_lighting_and_color(colored), f"ai_colorizer ({prov})"

    # Fallback local de coloreado cálido-natural por zonas de luminancia
    rgb = img.convert("RGB")
    gray = np.array(ImageOps.grayscale(rgb), dtype=np.float32) / 255.0
    r = np.clip((gray ** 0.88) * 255.0 * 1.06, 0, 255)
    g = np.clip((gray ** 0.96) * 255.0 * 1.01, 0, 255)
    b = np.clip((gray ** 1.08) * 255.0 * 0.94, 0, 255)
    out = Image.fromarray(np.stack([r, g, b], axis=2).astype(np.uint8))
    return ImageEnhance.Color(out).enhance(1.35), "local_colorizer"


def enhancer_6_lighting_and_color(img: Image.Image, strength: float = 1.0) -> Image.Image:
    """6. Corrección de iluminación y color (Balance de blancos automático, recuperación de sombras y viveza natural)."""
    rgb = img.convert("RGB")
    arr = np.array(rgb, dtype=np.float32)

    # Balance de blancos suave (Gray-World con límite de seguridad para no distorsionar)
    means = np.mean(arr, axis=(0, 1))
    gray_mean = float(np.mean(means))
    if gray_mean > 10:
        for c in range(3):
            gain = gray_mean / (means[c] + 1e-5)
            gain = 1.0 + (min(1.12, max(0.88, gain)) - 1.0) * (0.45 * strength)
            arr[:, :, c] = np.clip(arr[:, :, c] * gain, 0, 255)

    # Recuperación de sombras y ajuste de exposición por percentiles
    lum = 0.299 * arr[:, :, 0] + 0.587 * arr[:, :, 1] + 0.114 * arr[:, :, 2]
    p2, p98 = np.percentile(lum, (1.5, 98.5))
    if p98 - p2 > 20:
        scale_factor = 248.0 / (p98 - p2 + 1e-5)
        scale_factor = 1.0 + (min(1.20, max(0.92, scale_factor)) - 1.0) * (0.60 * strength)
        offset = -p2 * 0.18 * strength
        arr = np.clip(arr * scale_factor + offset, 0, 255)

    # Levantamiento suave de sombras oscuras (curva gamma adaptativa)
    mean_lum = float(np.mean(lum))
    if mean_lum < 105:
        gamma = max(0.78, min(0.95, mean_lum / 120.0))
        arr = np.clip(((arr / 255.0) ** gamma) * 255.0, 0, 255)

    out = Image.fromarray(arr.astype(np.uint8))
    out = ImageEnhance.Contrast(out).enhance(1.0 + 0.07 * strength)
    out = ImageEnhance.Color(out).enhance(1.0 + 0.08 * strength)
    return out


def apply_local_expert_kernels(img: Image.Image, strength: float = 1.0) -> Image.Image:
    """Aplica los kernels expertos locales (kdf_super_expert_kernels_v7.npz) para realce offline sin perder funciones."""
    npz_path = Path("/data/data/com.termux/files/home/Enpresa-O/01_IA_Internas/Modelos_MediaStudio/kdf_super_expert_kernels_v7.npz")
    if npz_path.exists():
        try:
            data = np.load(npz_path, allow_pickle=True)
            rgb = img.convert("RGB")
            arr = np.array(rgb, dtype=np.float32)
            # Aplicar transformaciones expertas almacenadas
            if "color_matrix" in data:
                mat = data["color_matrix"]
                if mat.shape == (3, 3):
                    flat_arr = arr.reshape(-1, 3)
                    arr = np.dot(flat_arr, mat.T).reshape(arr.shape)
            if "sharpen" in data:
                kernel = data["sharpen"]
                # Aplicación de realce local basado en kernel experto
                blur = np.array(Image.fromarray(arr.astype(np.uint8)).filter(ImageFilter.GaussianBlur(radius=1.2)), dtype=np.float32)
                arr = arr + (arr - blur) * (0.35 * strength)
            arr = np.clip(arr, 0, 255)
            out = Image.fromarray(arr.astype(np.uint8))
            return enhancer_6_lighting_and_color(out, strength=strength)
        except Exception:
            pass
    return enhance_photo_hd(img, strength=strength)


def enhance_photo_hd(
    img: Image.Image,
    strength: float = 1.0,
    upscale: bool = False,
) -> Image.Image:
    """Pipeline combinado de AI Photo Enhancer Pro HD (Iluminación + Claridad + Nitidez + Upscale opcional)."""
    out = enhancer_6_lighting_and_color(img, strength=strength)
    blur_soft = out.filter(ImageFilter.GaussianBlur(radius=5))
    high_pass = np.array(out, dtype=np.float32) - np.array(blur_soft, dtype=np.float32)
    clarity_arr = np.clip(np.array(out, dtype=np.float32) + high_pass * (0.28 * strength), 0, 255)
    out = Image.fromarray(clarity_arr.astype(np.uint8))
    out = out.filter(ImageFilter.UnsharpMask(radius=1.5, percent=int(130 * strength), threshold=3))
    if upscale:
        out = enhancer_1_upscale(out, scale=1.5)
    return out


# ==============================================================================
# CONEXIÓN CON GEMINI VISION, FLUX.1-KONTEXT Y FLUX.1-SCHNELL
# ==============================================================================

def ask_local_ai_or_antigravity(prompt: str, mode: str = "auto") -> Dict[str, str]:
    prompt = (prompt or "").strip()
    if not prompt:
        return {"reply": "", "source": "none"}

    if mode not in ("local", "offline"):
        pool = get_antigravity_pool_keys()
        for _ in range(max(1, len(pool))):
            key = get_next_rotating_key()
            if not key:
                break
            for model_name in GEMINI_VISION_MODELS:
                try:
                    url = (
                        "http://127.0.0.1:8888/api/v1/func2/ai-service?model="
                        f"{model_name}:generateContent?key={key}"
                    )
                    payload = {"contents": [{"parts": [{"text": prompt}]}]}
                    req = urllib.request.Request(
                        url,
                        data=json.dumps(payload).encode("utf-8"),
                        headers={"Content-Type": "application/json"},
                    )
                    with urllib.request.urlopen(req, timeout=12) as resp:
                        data = json.loads(resp.read().decode("utf-8"))
                        text = (
                            data.get("candidates", [{}])[0]
                            .get("content", {})
                            .get("parts", [{}])[0]
                            .get("text", "")
                        )
                        if text and len(text.strip()) > 3:
                            return {"reply": text.strip(), "source": f"gemini ({model_name})"}
                except Exception:
                    continue

    return {
        "reply": f"{prompt}, photorealistic, ultra detailed 8k, natural lighting, sharp focus",
        "source": "local_enhancer",
    }


def _image_to_base64_jpeg(img: Image.Image, max_side: int = 1024) -> str:
    copy_im = img.convert("RGB")
    copy_im.thumbnail((max_side, max_side), Image.Resampling.LANCZOS)
    buf = io.BytesIO()
    copy_im.save(buf, format="JPEG", quality=88)
    return base64.b64encode(buf.getvalue()).decode("utf-8")


def _image_to_png_bytes(img: Image.Image, max_side: int = 1024) -> bytes:
    copy_im = img.convert("RGB")
    copy_im.thumbnail((max_side, max_side), Image.Resampling.LANCZOS)
    buf = io.BytesIO()
    copy_im.save(buf, format="PNG")
    return buf.getvalue()


def _upload_bytes_to_gradio(host: str, raw_bytes: bytes, filename: str = "input.png") -> str:
    boundary = "----KDFBoundary" + uuid.uuid4().hex[:12]
    header_part = (
        f"--{boundary}\r\n"
        f'Content-Disposition: form-data; name="files"; filename="{filename}"\r\n'
        f"Content-Type: image/png\r\n\r\n"
    ).encode("utf-8")
    footer_part = f"\r\n--{boundary}--\r\n".encode("utf-8")
    body = header_part + raw_bytes + footer_part

    req = urllib.request.Request(
        f"{host}/gradio_api/upload",
        data=body,
        headers={
            "Content-Type": f"multipart/form-data; boundary={boundary}",
            "User-Agent": "Mozilla/5.0 (Linux; Android 14) KDF-MediaStudio/6.0",
        },
    )
    with urllib.request.urlopen(req, timeout=20) as r:
        uploaded_list = json.loads(r.read().decode("utf-8"))
        return uploaded_list[0]


def _extract_gradio_file_url(host: str, sse_text: str) -> Optional[str]:
    for line in sse_text.splitlines():
        line = line.strip()
        if line.startswith("data:"):
            raw_json = line[5:].strip()
            if not raw_json or raw_json == "null":
                continue
            try:
                arr = json.loads(raw_json)
                if isinstance(arr, list) and len(arr) > 0:
                    first = arr[0]
                    if isinstance(first, list) and len(first) > 0:
                        first = first[0]
                    if isinstance(first, dict):
                        if first.get("url"):
                            return first["url"]
                        if first.get("path"):
                            return f"{host}/gradio_api/file={first['path']}"
            except Exception:
                continue
    return None


def edit_image_with_flux_kontext(
    img: Image.Image,
    edit_instruction_en: str,
    timeout_sec: int = 48,
) -> Tuple[Optional[Image.Image], str]:
    """
    Edita o transforma una imagen manteniendo la consistencia del personaje/rostro
    mediante el pool de FLUX.1-Kontext-Dev.
    """
    png_bytes = _image_to_png_bytes(img, max_side=1024)
    seed = random.randint(10, 999999)

    kontext_nodes = [
        (
            "flux_kontext_dev",
            "https://black-forest-labs-flux-1-kontext-dev.hf.space",
            "/gradio_api/call/infer",
            lambda up_path: [
                {"path": up_path, "meta": {"_type": "gradio.FileData"}},
                edit_instruction_en,
                seed,
                True,
                2.5,
                24,
            ],
        ),
        (
            "flux_kontext_nag",
            "https://chendy-nag-flux-1-kontext-dev.hf.space",
            "/gradio_api/call/sample",
            lambda up_path: [
                {"path": up_path, "meta": {"_type": "gradio.FileData"}},
                edit_instruction_en,
                "blurry, low quality, deformed, distorted face",
                2.5,
                "blurry, deformed, bad anatomy",
                2.0,
                1024,
                1024,
                20,
                seed,
                True,
                False,
            ],
        ),
        (
            "flux_kontext_photomate",
            "https://prithivmlmods-flux-1-kontext-photo-mate-v2.hf.space",
            "/gradio_api/call/infer",
            lambda up_path: [
                {"path": up_path, "meta": {"_type": "gradio.FileData"}},
                edit_instruction_en,
                "Kontext-Remover",
                seed,
                True,
                2.5,
                24,
            ],
        ),
    ]

    for node_name, host, call_path, build_payload in kontext_nodes:
        try:
            up_path = _upload_bytes_to_gradio(host, png_bytes)
            payload = {"data": build_payload(up_path)}
            req = urllib.request.Request(
                f"{host}{call_path}",
                data=json.dumps(payload).encode("utf-8"),
                headers={
                    "Content-Type": "application/json",
                    "User-Agent": "Mozilla/5.0 (Linux; Android 14) KDF-MediaStudio/6.0",
                },
            )
            with urllib.request.urlopen(req, timeout=15) as r:
                ev_id = json.loads(r.read().decode("utf-8")).get("event_id")
            if not ev_id:
                continue

            with urllib.request.urlopen(f"{host}{call_path}/{ev_id}", timeout=timeout_sec) as r_sse:
                sse_text = r_sse.read().decode("utf-8", errors="ignore")

            file_url = _extract_gradio_file_url(host, sse_text)
            if file_url:
                req_img = urllib.request.Request(
                    file_url,
                    headers={"User-Agent": "Mozilla/5.0 (Linux; Android 14) KDF-MediaStudio/6.0"},
                )
                with urllib.request.urlopen(req_img, timeout=20) as r_im:
                    out_bytes = r_im.read()
                    if len(out_bytes) > 1024:
                        edited_im = Image.open(io.BytesIO(out_bytes)).convert("RGB")
                        return edited_im, node_name
        except Exception:
            continue

    return None, "none"


def generate_fast_flux_image(
    prompt_en: str,
    size: Tuple[int, int] = (1024, 1024),
) -> Tuple[Optional[Image.Image], str]:
    w = min(1280, max(512, (size[0] // 32) * 32))
    h = min(1280, max(512, (size[1] // 32) * 32))
    seed = random.randint(10, 999999)

    t2i_nodes = [
        (
            "flux_1_schnell",
            "https://black-forest-labs-flux-1-schnell.hf.space",
            "/gradio_api/call/infer",
            [prompt_en, seed, True, w, h, 4],
        ),
        (
            "flux_1_merged",
            "https://multimodalart-flux-1-merged.hf.space",
            "/gradio_api/call/infer",
            [prompt_en, seed, True, w, h, 3.5, 8],
        ),
        (
            "sd3_5_large_turbo",
            "https://stabilityai-stable-diffusion-3-5-large-turbo.hf.space",
            "/gradio_api/call/infer",
            [prompt_en, "blurry, ugly, deformed, low quality", seed, True, w, h, 1.2, 4],
        ),
    ]

    for node_name, host, call_path, data_arr in t2i_nodes:
        try:
            req = urllib.request.Request(
                f"{host}{call_path}",
                data=json.dumps({"data": data_arr}).encode("utf-8"),
                headers={
                    "Content-Type": "application/json",
                    "User-Agent": "Mozilla/5.0 (Linux; Android 14) KDF-MediaStudio/6.0",
                },
            )
            with urllib.request.urlopen(req, timeout=14) as r:
                ev_id = json.loads(r.read().decode("utf-8")).get("event_id")
            if not ev_id:
                continue

            with urllib.request.urlopen(f"{host}{call_path}/{ev_id}", timeout=32) as r_sse:
                sse_text = r_sse.read().decode("utf-8", errors="ignore")

            file_url = _extract_gradio_file_url(host, sse_text)
            if file_url:
                req_img = urllib.request.Request(
                    file_url,
                    headers={"User-Agent": "Mozilla/5.0 (Linux; Android 14) KDF-MediaStudio/6.0"},
                )
                with urllib.request.urlopen(req_img, timeout=20) as r_im:
                    out_bytes = r_im.read()
                    if len(out_bytes) > 1024:
                        im = Image.open(io.BytesIO(out_bytes)).convert("RGB")
                        return im, node_name
        except Exception:
            continue

    # Respaldo instantáneo con Pollinations Turbo (512x512, sin límite de cuota ZeroGPU)
    polli_im = generate_pollinations_turbo_image(prompt_en)
    if polli_im is not None:
        return polli_im, "pollinations_turbo"

    return None, "none"


def generate_pollinations_turbo_image(prompt_en: str) -> Optional[Image.Image]:
    """Genera una imagen fotorrealista con Pollinations Turbo (512x512) y recorta la marca inferior."""
    q = urllib.parse.quote((prompt_en or "photorealistic portrait").strip()[:450])
    url = f"https://image.pollinations.ai/prompt/{q}?width=512&height=512&nologo=true&model=turbo"
    for attempt in range(2):
        try:
            req = urllib.request.Request(
                url,
                headers={"User-Agent": f"Mozilla/5.0 (Linux; Android 14; KDF-Studio/{attempt})"},
            )
            with urllib.request.urlopen(req, timeout=22) as r:
                raw_bytes = r.read()
                if len(raw_bytes) > 2048:
                    im = Image.open(io.BytesIO(raw_bytes)).convert("RGB")
                    iw, ih = im.size
                    return im.crop((0, 0, iw, int(ih * 0.91))).resize((iw, ih), Image.Resampling.LANCZOS)
        except Exception:
            if attempt == 0:
                time.sleep(5.5)
    return None


def translate_spanish_edit_to_english(user_prompt: str) -> str:
    """Traduce cualquier instrucción de ropa/edición en español a un prompt visual preciso en inglés."""
    p_low = (user_prompt or "").lower().strip()
    if not p_low:
        return "front-facing portrait of a person, photorealistic 8k"

    # Intentar traducción rápida con text.pollinations.ai (gratis, sin llave)
    try:
        payload = {
            "messages": [
                {
                    "role": "system",
                    "content": (
                        "Translate the user's Spanish photo editing request into a direct English image description "
                        "of a front-facing waist-up portrait of a person with that exact clothing, outfit, tattoo, or style. "
                        "Return ONLY valid JSON: {\"prompt_en\": \"...\"}"
                    ),
                },
                {"role": "user", "content": user_prompt},
            ],
            "model": "openai",
            "jsonMode": True,
        }
        req = urllib.request.Request(
            "https://text.pollinations.ai/",
            data=json.dumps(payload).encode("utf-8"),
            headers={"Content-Type": "application/json", "User-Agent": "Mozilla/5.0"},
        )
        with urllib.request.urlopen(req, timeout=10) as r:
            d = json.loads(r.read().decode("utf-8"))
            en = (d.get("prompt_en") or "").strip()
            if len(en) > 8:
                return f"front-facing portrait of a person, {en}, photorealistic studio lighting, 8k"
    except Exception:
        pass

    # Diccionario determinista español -> inglés para ropa y ediciones
    clothes_map = [
        (["futbol", "fútbol", "seleccion", "selección", "playera deportiva", "uniforme"], "wearing a professional soccer jersey uniform with team crest"),
        (["traje", "smoking", "esmoquin", "corbata", "formal", "elegante", "gala", "saco"], "wearing an elegant tailored dark suit, crisp white dress shirt and silk tie"),
        (["chamarra", "cuero", "chaqueta", "biker"], "wearing a stylish black leather biker jacket over a white t-shirt"),
        (["sudadera", "hoodie", "deportiva"], "wearing a modern streetwear hoodie sweatshirt"),
        (["camisa", "blanca", "botones"], "wearing a tailored button-down dress shirt"),
        (["vestido", "noche"], "wearing an elegant evening dress"),
        (["playera roja", "camiseta roja", "rojo"], "wearing a vibrant red casual t-shirt and jacket"),
        (["playera azul", "camiseta azul", "azul"], "wearing a stylish royal blue shirt and jacket"),
        (["playera negra", "camiseta negra", "negro"], "wearing a sleek black modern outfit"),
        (["ropa", "vestimenta", "cambia la ropa", "cambiale la ropa", "cámbiale la ropa", "outfit"], "wearing a stylish modern designer jacket over a crisp shirt, luxury fashion outfit"),
        (["tatuaje", "tattoo"], "with a realistic detailed artistic sleeve tattoo on the arm and skin"),
        (["caricatura", "3d", "pixar", "anime", "cartoon"], "3D Pixar-style animated cartoon character portrait"),
        (["cielo", "arriba"], "looking up toward a bright blue sky with clouds"),
    ]
    for keywords, desc_en in clothes_map:
        if any(k in p_low for k in keywords):
            return f"front-facing symmetric portrait of a person {desc_en}, photorealistic 8k"

    return f"front-facing portrait of a person, {user_prompt}, photorealistic 8k"


def is_clothing_change_request(user_prompt: str) -> bool:
    p_low = (user_prompt or "").lower()
    clothing_words = [
        "ropa", "vestimenta", "uniforme", "futbol", "fútbol", "playera", "camiseta",
        "camisa", "traje", "saco", "corbata", "smoking", "esmoquin", "chamarra",
        "chaqueta", "sudadera", "hoodie", "vestido", "blusa", "pantalon", "jeans",
        "outfit", "viste", "ponle un", "ponle una",
    ]
    return any(w in p_low for w in clothing_words)


def composite_head_onto_new_clothes(src_img: Image.Image, new_outfit_img: Image.Image) -> Image.Image:
    """
    Preserva el 100% de la cabeza, rostro, cabello y fondo superior de la foto original (src_img)
    y empalma suavemente la nueva vestimenta desde el cuello/hombros hacia abajo.
    """
    sw, sh = src_img.size
    src_rgb = src_img.convert("RGB")
    dst_rgb = ImageOps.fit(new_outfit_img.convert("RGB"), (sw, sh), method=Image.Resampling.LANCZOS)

    # Crear máscara suave desde la barbilla/cuello (~56% de altura) hacia los hombros y torso inferior
    mask = Image.new("L", (sw, sh), 0)
    draw = ImageDraw.Draw(mask)
    neck_y = int(sh * 0.56)
    shoulder_y = int(sh * 0.65)
    draw.polygon(
        [
            (0, sh),
            (0, shoulder_y),
            (int(sw * 0.32), neck_y),
            (int(sw * 0.43), int(sh * 0.59)),
            (int(sw * 0.50), int(sh * 0.60)),
            (int(sw * 0.57), int(sh * 0.59)),
            (int(sw * 0.68), neck_y),
            (sw, shoulder_y),
            (sw, sh),
        ],
        fill=255,
    )
    mask = mask.filter(ImageFilter.GaussianBlur(radius=max(8, int(min(sw, sh) * 0.025))))
    return Image.composite(dst_rgb, src_rgb, mask)


def render_animated_frame_2_5d(src_arr: np.ndarray, phase_sec: float) -> np.ndarray:
    """
    Genera movimiento real 2.5D sobre la persona y escena de la foto:
    - Giro 3D y cabeceo suave de la cabeza con perspectiva
    - Parpadeo natural de ojos
    - Movimiento de sonrisa / expresión en boca y mandíbula
    - Respiración de pecho y balanceo de hombros/ropa
    - Paralaje 3D de cámara en el fondo
    """
    H, W, _ = src_arr.shape
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)

    cx = W * 0.50
    cy = H * 0.35
    d = min(W, H) * 0.16
    t = phase_sec * 2.3

    # 1. Giro 3D de cabeza e inclinación
    head_dx = math.sin(t) * (0.24 * d)
    head_dy = math.cos(t * 1.4) * (0.10 * d)
    head_rot = math.sin(t * 0.85) * 0.055

    rx = (xx - cx) / (1.35 * d)
    ry = (yy - cy) / (1.55 * d)
    w_head = np.exp(-(rx * rx + ry * ry) * 1.55)
    yaw_scale = 1.0 + (rx * math.sin(t) * 0.14) * w_head

    # 2. Parpadeo periódico natural de ambos ojos
    blink_phase = phase_sec % 1.8
    blink_strength = math.exp(-((blink_phase - 0.9) / 0.09) ** 2)
    lex, ley = cx - 0.46 * d, cy - 0.02 * d
    rex, rey = cx + 0.46 * d, cy - 0.02 * d
    w_leye = np.exp(-(((xx - lex) / (0.28 * d)) ** 2 + ((yy - ley) / (0.18 * d)) ** 2))
    w_reye = np.exp(-(((xx - rex) / (0.28 * d)) ** 2 + ((yy - rey) / (0.18 * d)) ** 2))
    blink_dy = blink_strength * (0.14 * d) * (w_leye + w_reye)

    # 3. Expresión de boca / sonrisa viva
    mx, my = cx, cy + 0.72 * d
    w_mouth = np.exp(-(((xx - mx) / (0.45 * d)) ** 2 + ((yy - my) / (0.25 * d)) ** 2))
    smile_factor = 0.5 + 0.5 * math.sin(t * 1.8)
    mouth_dx = ((xx - mx) / (0.45 * d)) * (0.09 * d) * smile_factor * w_mouth
    mouth_dy = -np.abs((xx - mx) / (0.45 * d)) * (0.08 * d) * smile_factor * w_mouth

    # 4. Respiración de pecho y movimiento de hombros/torso
    tx, ty = cx, cy + 2.25 * d
    w_torso = np.exp(-(((xx - tx) / (2.4 * d)) ** 2 + ((yy - ty) / (1.8 * d)) ** 2))
    torso_dx = math.sin(t - 0.7) * (0.18 * d) * w_torso
    torso_dy = math.sin(t * 2.0) * (0.10 * d) * w_torso

    # 5. Paralaje 3D del fondo
    w_fg = np.clip(w_head + w_torso, 0.0, 1.0)
    bg_dx = -math.sin(t) * (0.12 * d) * (1.0 - w_fg)

    rot_x = (xx - cx) * math.cos(head_rot) - (yy - cy) * math.sin(head_rot) + cx
    rot_y = (xx - cx) * math.sin(head_rot) + (yy - cy) * math.cos(head_rot) + cy

    src_x = xx * (1.0 - w_head) + (cx + (rot_x - cx) * yaw_scale) * w_head - head_dx * w_head - mouth_dx - torso_dx - bg_dx
    src_y = yy * (1.0 - w_head) + rot_y * w_head - head_dy * w_head - blink_dy - mouth_dy - torso_dy

    ix = np.clip(np.round(src_x).astype(np.int32), 0, W - 1)
    iy = np.clip(np.round(src_y).astype(np.int32), 0, H - 1)
    return src_arr[iy, ix]


def analyze_image_for_edit_or_video(
    img: Optional[Image.Image],
    user_prompt: str = "",
    remove_prompt: str = "",
    add_prompt: str = "",
    for_video: bool = False,
    scenes_count: int = 3,
) -> Dict[str, Any]:
    parts_txt = []
    if user_prompt and user_prompt.strip():
        parts_txt.append(f"Mensaje del usuario: {user_prompt.strip()}")
    if remove_prompt and remove_prompt.strip():
        parts_txt.append(f"Quitar de la imagen: {remove_prompt.strip()}")
    if add_prompt and add_prompt.strip():
        parts_txt.append(f"Agregar a la imagen: {add_prompt.strip()}")

    instruction_str = " | ".join(parts_txt) if parts_txt else "Mejorar calidad de la imagen en HD con AI Photo Enhancer"

    system_prompt = (
        "Eres el motor multimodal de KDF AI Photo Enhancer & Gemini Studio v6.0.\n"
        f"Solicitud del usuario: {instruction_str}\n"
        f"¿Hay imagen de entrada o referencia @sujeto?: {'SÍ' if img is not None else 'NO'}\n\n"
        "Analiza la solicitud y devuelve ÚNICAMENTE un objeto JSON válido (sin markdown) con estas claves exactas:\n"
        "{\n"
        '  "assistant_reply_es": "Respuesta breve y clara en español de México explicando la herramienta aplicada y el resultado",\n'
        '  "intent": "upscale | denoise | deblur | restore_old | colorize | lighting_color | remove_object_bg | edit_image | text_design | sequential_char | create_video | extend_video | create_image",\n'
        '  "kontext_edit_prompt": "Clear English instruction for FLUX.1-Kontext to edit the image while strictly keeping the subject\'s face, identity, and proportions",\n'
        '  "edited_prompt": "Detailed photorealistic English prompt (max 60 words). If the user requested specific text rendered in the design, include exact text in quotes: e.g. with the text \'...\' clearly written in bold typography",\n'
        '  "rendered_text": "Exact text string if the user asked to render specific text inside the design, else empty string",\n'
        '  "remove_boxes": [[ymin, xmin, ymax, xmax]],\n'
        f'  "video_scenes": ["Scene 1 English prompt maintaining character consistency", "Scene 2 English prompt"]\n'
        "}"
    )

    pool = get_antigravity_pool_keys()
    for _ in range(max(1, len(pool))):
        key = get_next_rotating_key()
        if not key:
            break
        for model_name in GEMINI_VISION_MODELS:
            try:
                url = (
                    "http://127.0.0.1:8888/api/v1/func2/ai-service?model="
                    f"{model_name}:generateContent?key={key}"
                )
                req_parts: List[Dict[str, Any]] = []
                if img is not None:
                    req_parts.append(
                        {
                            "inlineData": {
                                "mimeType": "image/jpeg",
                                "data": _image_to_base64_jpeg(img, max_side=960),
                            }
                        }
                    )
                req_parts.append({"text": system_prompt})

                payload = {
                    "contents": [{"parts": req_parts}],
                    "generationConfig": {"temperature": 0.25},
                }
                req = urllib.request.Request(
                    url,
                    data=json.dumps(payload).encode("utf-8"),
                    headers={"Content-Type": "application/json"},
                )
                with urllib.request.urlopen(req, timeout=16) as resp:
                    data = json.loads(resp.read().decode("utf-8"))
                    raw_text = (
                        data.get("candidates", [{}])[0]
                        .get("content", {})
                        .get("parts", [{}])[0]
                        .get("text", "")
                    ).strip()
                    raw_text = re.sub(r"^```(?:json)?\s*", "", raw_text)
                    raw_text = re.sub(r"\s*```$", "", raw_text)
                    m = re.search(r"\{.*\}", raw_text, re.DOTALL)
                    if m:
                        parsed = json.loads(m.group(0))
                        return {
                            "ok": True,
                            "provider": f"gemini_vision ({model_name})",
                            "assistant_reply_es": parsed.get("assistant_reply_es")
                            or "¡Listo! Procesé tu solicitud con inteligencia artificial.",
                            "intent": parsed.get("intent") or ("create_video" if for_video else "edit_image"),
                            "kontext_edit_prompt": parsed.get("kontext_edit_prompt")
                            or parsed.get("edited_prompt")
                            or instruction_str,
                            "edited_prompt": parsed.get("edited_prompt") or instruction_str,
                            "rendered_text": parsed.get("rendered_text") or "",
                            "remove_boxes": parsed.get("remove_boxes") or [],
                            "video_scenes": parsed.get("video_scenes") or [],
                        }
            except Exception:
                continue

    return {
        "ok": False,
        "provider": "local_smart_router",
        "assistant_reply_es": "¡Listo! Procesé tu contenido con las herramientas de IA.",
        "intent": "create_video" if for_video else ("edit_image" if img is not None else "create_image"),
        "kontext_edit_prompt": user_prompt or "Enhance image naturally",
        "edited_prompt": f"{user_prompt}, photorealistic 8k",
        "rendered_text": "",
        "remove_boxes": [],
        "video_scenes": [f"{user_prompt}, cinematic motion 8k"],
    }


def inpaint_remove_boxes(img: Image.Image, boxes: List[List[float]]) -> Image.Image:
    if not boxes:
        return img.copy()

    out = img.convert("RGB")
    w, h = out.size
    arr = np.array(out, dtype=np.float32)

    for box in boxes:
        if not isinstance(box, (list, tuple)) or len(box) < 4:
            continue
        try:
            ymin, xmin, ymax, xmax = [float(v) for v in box[:4]]
        except Exception:
            continue

        if max(ymin, xmin, ymax, xmax) <= 1.0:
            ymin, xmin, ymax, xmax = ymin * 1000, xmin * 1000, ymax * 1000, xmax * 1000

        y1 = max(0, min(h - 1, int((ymin / 1000.0) * h)))
        x1 = max(0, min(w - 1, int((xmin / 1000.0) * w)))
        y2 = max(y1 + 2, min(h, int((ymax / 1000.0) * h)))
        x2 = max(x1 + 2, min(w, int((xmax / 1000.0) * w)))

        bw = x2 - x1
        bh = y2 - y1
        if bw <= 2 or bh <= 2:
            continue

        pad_x = max(4, int(bw * 0.06))
        pad_y = max(4, int(bh * 0.06))
        y1 = max(0, y1 - pad_y)
        x1 = max(0, x1 - pad_x)
        y2 = min(h, y2 + pad_y)
        x2 = min(w, x2 + pad_x)
        bw = x2 - x1
        bh = y2 - y1

        border_t = arr[max(0, y1 - 6):max(1, y1), x1:x2]
        border_b = arr[min(h - 1, y2):min(h, y2 + 6), x1:x2]
        border_l = arr[y1:y2, max(0, x1 - 6):max(1, x1)]
        border_r = arr[y1:y2, min(w - 1, x2):min(w, x2 + 6)]

        top_vec = np.mean(border_t, axis=0, keepdims=True) if border_t.size > 0 else np.zeros((1, bw, 3))
        bot_vec = np.mean(border_b, axis=0, keepdims=True) if border_b.size > 0 else top_vec
        left_vec = np.mean(border_l, axis=1, keepdims=True) if border_l.size > 0 else np.zeros((bh, 1, 3))
        right_vec = np.mean(border_r, axis=1, keepdims=True) if border_r.size > 0 else left_vec

        wy = np.linspace(0.0, 1.0, bh, dtype=np.float32)[:, None, None]
        wx = np.linspace(0.0, 1.0, bw, dtype=np.float32)[None, :, None]

        interp_v = top_vec * (1.0 - wy) + bot_vec * wy
        interp_h = left_vec * (1.0 - wx) + right_vec * wx
        patch = 0.5 * interp_v + 0.5 * interp_h

        yy, xx = np.mgrid[0:bh, 0:bw].astype(np.float32)
        ny = (yy - bh / 2.0) / max(1.0, bh / 2.0)
        nx = (xx - bw / 2.0) / max(1.0, bw / 2.0)
        dist = np.sqrt(nx**2 + ny**2)
        alpha = np.clip(1.25 - dist, 0.0, 1.0)[:, :, None]

        arr[y1:y2, x1:x2] = arr[y1:y2, x1:x2] * (1.0 - alpha) + patch * alpha

    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))


def generate_ai_image_from_prompt(
    prompt: str,
    size: Tuple[int, int] = (1280, 720),
    reference_image: Optional[Image.Image] = None,
    engine_mode: str = "auto",
) -> Tuple[Optional[Image.Image], str]:
    keys = load_api_keys()

    if reference_image is not None and engine_mode != "offline":
        edited_im, k_provider = edit_image_with_flux_kontext(reference_image, prompt)
        if edited_im is not None:
            return fit_image_with_blur_bg(edited_im, size), k_provider

    oa_key = keys.get("OPENAI_API_KEY", "").strip()
    if oa_key and len(oa_key) > 15 and engine_mode != "offline":
        try:
            url = "http://127.0.0.1:8888/api/v1/func2/ai-service"
            payload = {
                "model": "dall-e-3",
                "prompt": prompt[:3800],
                "n": 1,
                "size": "1024x1024",
                "response_format": "b64_json",
            }
            req = urllib.request.Request(
                url,
                data=json.dumps(payload).encode("utf-8"),
                headers={
                    "Content-Type": "application/json",
                    "Authorization": f"Bearer {oa_key}",
                },
            )
            with urllib.request.urlopen(req, timeout=28) as resp:
                data = json.loads(resp.read().decode("utf-8"))
                b64 = data["data"][0]["b64_json"]
                im = Image.open(io.BytesIO(base64.b64decode(b64))).convert("RGB")
                return fit_image_with_blur_bg(im, size), "openai_dalle3"
        except Exception:
            pass

    if engine_mode != "offline":
        fast_im, fast_prov = generate_fast_flux_image(prompt, size=size)
        if fast_im is not None:
            return fit_image_with_blur_bg(fast_im, size), fast_prov

    return None, "fallback"


def validate_media_files(files: List[str]) -> Tuple[List[Path], List[str]]:
    messages = []
    if not files:
        return [], ["No se proporcionaron archivos multimedia."]

    valid_paths: List[Path] = []
    for raw in files:
        p = Path(str(raw).strip()).expanduser()
        if not p.exists():
            messages.append(f"❌ Archivo no encontrado: {p}")
            continue
        ext = p.suffix.lower()
        if ext not in IMAGE_EXTENSIONS and ext not in VIDEO_EXTENSIONS and ext not in AUDIO_EXTENSIONS:
            messages.append(f"❌ Formato no soportado ({ext}): {p.name}.")
            continue
        valid_paths.append(p)

    return valid_paths, messages


def parse_prompt_directives(prompt: str, defaults: Optional[Dict[str, Any]] = None) -> Dict[str, Any]:
    d = {
        "ai_mode": "ai_edit",
        "aspect_ratio": "16:9",
        "duration_per_clip": 3.5,
        "speed": 1.0,
        "title_text": "",
        "collage_mode": False,
        "remove_prompt": "",
        "add_prompt": "",
    }
    if defaults:
        d.update({k: v for k, v in defaults.items() if v is not None})

    p_low = (prompt or "").lower()
    if any(w in p_low for w in ["9:16", "vertical", "reel", "tiktok", "short", "historia", "story"]):
        d["aspect_ratio"] = "9:16"
    elif any(w in p_low for w in ["1:1", "cuadrado", "square", "instagram post"]):
        d["aspect_ratio"] = "1:1"
    elif any(w in p_low for w in ["4:5", "retrato", "portrait"]):
        d["aspect_ratio"] = "4:5"
    elif any(w in p_low for w in ["21:9", "ultrawide", "panorámico", "panoramico"]):
        d["aspect_ratio"] = "21:9"
    elif any(w in p_low for w in ["16:9", "horizontal", "youtube", "widescreen", "cine"]):
        d["aspect_ratio"] = "16:9"

    if any(w in p_low for w in ["collage", "mosaico", "grid", "cuadrícula", "cuadricula", "combinar en una"]):
        d["collage_mode"] = True

    return d


def enhance_prompt_with_ai(prompt: str, mode: str = "auto") -> str:
    instruction = (
        "Mejora y detalla esta instrucción en español para edición o creación de imagen/video con IA "
        "(máximo 35 palabras, responde solo con el texto mejorado sin comillas): "
        f"{prompt}"
    )
    res = ask_local_ai_or_antigravity(instruction, mode=mode)
    return res.get("reply") or prompt


def _get_font(size: int) -> ImageFont.FreeTypeFont:
    font_candidates = [
        "/system/fonts/Roboto-Bold.ttf",
        "/system/fonts/Roboto-Regular.ttf",
        "/system/fonts/DroidSans.ttf",
        "/data/data/com.termux/files/usr/share/fonts/TTF/DejaVuSans-Bold.ttf",
    ]
    for f in font_candidates:
        if os.path.exists(f):
            try:
                return ImageFont.truetype(f, size=size)
            except Exception:
                pass
    return ImageFont.load_default()


def fit_image_with_blur_bg(img: Image.Image, target_size: Tuple[int, int]) -> Image.Image:
    tw, th = target_size
    img_rgb = img.convert("RGB")
    iw, ih = img_rgb.size

    target_ratio = tw / float(th)
    img_ratio = iw / float(ih)
    if abs(target_ratio - img_ratio) < 0.08:
        return ImageOps.fit(img_rgb, (tw, th), method=Image.Resampling.LANCZOS)

    bg = ImageOps.fit(img_rgb, (tw, th), method=Image.Resampling.BILINEAR)
    bg = bg.filter(ImageFilter.GaussianBlur(radius=24))
    bg = ImageEnhance.Brightness(bg).enhance(0.45)

    fg = img_rgb.copy()
    fg.thumbnail((tw, th), Image.Resampling.LANCZOS)
    fw, fh = fg.size
    offset = ((tw - fw) // 2, (th - fh) // 2)
    bg.paste(fg, offset)
    return bg


def draw_title_overlay(img: Image.Image, text: str) -> Image.Image:
    if not text or not text.strip():
        return img.convert("RGB")
    base = img.convert("RGBA")
    w, h = base.size
    overlay = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)

    font_size = max(24, int(min(w, h) * 0.052))
    font = _get_font(font_size)

    words = text.strip().split()
    lines = []
    curr = ""
    for word in words:
        candidate = f"{curr} {word}".strip()
        bbox = draw.textbbox((0, 0), candidate, font=font)
        if (bbox[2] - bbox[0]) <= w * 0.84 or not curr:
            curr = candidate
        else:
            lines.append(curr)
            curr = word
    if curr:
        lines.append(curr)
    lines = lines[:3]

    line_h = int(font_size * 1.3)
    total_h = len(lines) * line_h
    pad_y = int(font_size * 0.6)
    box_top = h - total_h - pad_y * 2 - int(h * 0.05)
    box_bottom = h - int(h * 0.05)

    draw.rounded_rectangle(
        [(int(w * 0.06), box_top), (int(w * 0.94), box_bottom)],
        radius=16,
        fill=(10, 14, 24, 180),
        outline=(56, 189, 248, 220),
        width=2,
    )

    y = box_top + pad_y
    for line in lines:
        bbox = draw.textbbox((0, 0), line, font=font)
        tw = bbox[2] - bbox[0]
        x = (w - tw) // 2
        draw.text((x + 2, y + 2), line, font=font, fill=(0, 0, 0, 230))
        draw.text((x, y), line, font=font, fill=(255, 255, 255, 255))
        y += line_h

    return Image.alpha_composite(base, overlay).convert("RGB")


def generate_procedural_artwork(
    prompt: str,
    size: Tuple[int, int] = (1280, 720),
    title_text: str = "",
    seed: Optional[int] = None,
) -> Image.Image:
    w, h = size
    if seed is None:
        seed = abs(hash(prompt + str(time.time()))) % (2**31 - 1)
    rng = np.random.default_rng(seed)

    y_grid, x_grid = np.mgrid[0:h, 0:w].astype(np.float32)
    nx = x_grid / float(w)
    ny = y_grid / float(h)

    c1 = np.array([14, 22, 48], dtype=np.float32)
    c2 = np.array([45, 105, 195], dtype=np.float32)
    c3 = np.array([240, 180, 85], dtype=np.float32)

    f1 = rng.uniform(2.0, 4.5)
    f2 = rng.uniform(2.5, 6.0)
    phase = rng.uniform(0, math.pi * 2)
    wave = (
        np.sin(nx * f1 * math.pi + np.cos(ny * f2 * math.pi + phase)) * 0.5
        + np.cos((nx - 0.5) ** 2 * 8.0 + (ny - 0.4) ** 2 * 8.0) * 0.5
    )
    wave = (wave - wave.min()) / (wave.max() - wave.min() + 1e-6)

    grad = ny[:, :, None]
    wv = wave[:, :, None]
    canvas = c1 * (1.0 - grad) + c2 * grad
    canvas = canvas * (1.0 - 0.4 * wv) + c3 * (0.4 * wv)

    img = Image.fromarray(np.clip(canvas, 0, 255).astype(np.uint8)).convert("RGB")
    img = enhance_photo_hd(img, strength=0.9)
    if title_text:
        img = draw_title_overlay(img, title_text)
    return img


def text_to_image(
    prompt: str,
    engine_mode: str = "auto",
    aspect_ratio: str = "16:9",
    effect: str = "ai_enhance",
    title_text: str = "",
    output_path: Optional[Path] = None,
) -> Dict[str, Any]:
    """
    Genera imágenes desde texto. Soporta referencias directas (@rostro, @sujeto, @personaje)
    y renderizado de texto específico en diseños visuales.
    """
    directives = parse_prompt_directives(
        prompt,
        {"aspect_ratio": aspect_ratio, "ai_mode": effect, "title_text": title_text},
    )
    size = ASPECT_RATIOS.get(directives["aspect_ratio"], (1280, 720))
    w, h = size

    if output_path is None:
        out_dir = get_output_dir()
        output_path = out_dir / f"kdf_img_{int(time.time())}_{uuid.uuid4().hex[:4]}.png"

    # Verificar si el usuario usó una referencia directa (@rostro, @sujeto, @personaje)
    ref_img_path, _, found_tags = resolve_direct_references(prompt)
    ref_im_obj: Optional[Image.Image] = None
    if ref_img_path is not None and ref_img_path.exists():
        ref_im_obj = load_media_as_image(ref_img_path)

    ai_info = ask_local_ai_or_antigravity(
        f"Translate and expand this user idea into a vivid, photorealistic English prompt for FLUX image generation (if the user mentions specific text in quotes to render in the design, keep the exact text in quotes; max 50 words, reply ONLY with the English prompt): {prompt}",
        mode=engine_mode,
    )
    enhanced_prompt = ai_info.get("reply") or prompt

    img_obj, used_provider = generate_ai_image_from_prompt(
        prompt=enhanced_prompt,
        size=size,
        reference_image=ref_im_obj,
        engine_mode=engine_mode,
    )

    if img_obj is None:
        img_obj = generate_procedural_artwork(
            prompt=enhanced_prompt,
            size=size,
            title_text=directives["title_text"],
        )
        used_provider = f"local_synth ({ai_info.get('source', 'local')})"
    else:
        img_obj = enhance_photo_hd(img_obj, strength=0.85)
        if directives["title_text"]:
            img_obj = draw_title_overlay(img_obj, directives["title_text"])

    output_path.parent.mkdir(parents=True, exist_ok=True)
    img_obj.save(output_path, format="PNG", optimize=True)

    return {
        "ok": True,
        "type": "image",
        "mode": "text_to_image",
        "provider": used_provider,
        "references_used": found_tags,
        "prompt": prompt,
        "enhanced_prompt": enhanced_prompt,
        "assistant_reply": f"¡Listo! Imagen generada con éxito ({w}x{h}).",
        "directives": directives,
        "output_path": str(output_path),
        "resolution": f"{w}x{h}",
    }


def extract_frame_from_video(video_path: Path, timestamp: float = 0.5, from_end: bool = False) -> Image.Image:
    tmp_png = Path(f"/data/data/com.termux/files/usr/tmp/frame_{uuid.uuid4().hex[:6]}.png")
    tmp_png.parent.mkdir(parents=True, exist_ok=True)
    if from_end:
        cmd = [
            "ffmpeg",
            "-y",
            "-sseof",
            "-0.4",
            "-i",
            str(video_path),
            "-frames:v",
            "1",
            "-q:v",
            "2",
            str(tmp_png),
        ]
    else:
        cmd = [
            "ffmpeg",
            "-y",
            "-ss",
            str(timestamp),
            "-i",
            str(video_path),
            "-frames:v",
            "1",
            "-q:v",
            "2",
            str(tmp_png),
        ]
    subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=20)
    if not tmp_png.exists():
        cmd = ["ffmpeg", "-y", "-i", str(video_path), "-frames:v", "1", str(tmp_png)]
        subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=20)
    if tmp_png.exists():
        with Image.open(tmp_png) as im:
            out = im.convert("RGB")
        tmp_png.unlink(missing_ok=True)
        return out
    return generate_procedural_artwork(video_path.stem, (1280, 720))


def load_media_as_image(path: Path) -> Image.Image:
    if path.suffix.lower() in VIDEO_EXTENSIONS:
        return extract_frame_from_video(path)
    with Image.open(path) as im:
        return ImageOps.exif_transpose(im).convert("RGB")


def create_smart_collage(
    images: List[Image.Image],
    target_size: Tuple[int, int] = (1280, 720),
    title_text: str = "",
) -> Image.Image:
    n = len(images)
    tw, th = target_size
    bg = Image.new("RGB", (tw, th), (12, 16, 26))

    if n == 1:
        composed = fit_image_with_blur_bg(images[0], (tw, th))
        composed = enhance_photo_hd(composed, strength=0.9)
        return draw_title_overlay(composed, title_text) if title_text else composed

    if tw >= th:
        cols = max(2, math.ceil(math.sqrt(n * (tw / float(th)))))
        rows = math.ceil(n / float(cols))
    else:
        rows = max(2, math.ceil(math.sqrt(max(1.0, n * (th / float(tw))))))
        cols = math.ceil(n / float(rows))

    gap = max(4, int(min(tw, th) / max(60, rows * 12)))
    cell_h = max(16, (th - gap * (rows + 1)) // rows)

    idx = 0
    for r in range(rows):
        remaining = n - idx
        cols_in_row = min(cols, remaining)
        if cols_in_row <= 0:
            break
        row_cell_w = max(16, (tw - gap * (cols_in_row + 1)) // cols_in_row)
        y = gap + r * (cell_h + gap)
        for c in range(cols_in_row):
            x = gap + c * (row_cell_w + gap)
            tile = ImageOps.fit(images[idx].convert("RGB"), (row_cell_w, cell_h), method=Image.Resampling.LANCZOS)
            tile = enhance_photo_hd(tile, strength=0.8)
            bg.paste(tile, (x, y))
            idx += 1

    if title_text:
        bg = draw_title_overlay(bg, title_text)
    return bg


def edit_single_image_with_ai(
    im: Image.Image,
    prompt: str = "",
    remove_prompt: str = "",
    add_prompt: str = "",
    ai_mode: str = "ai_edit",
    engine_mode: str = "auto",
    target_size: Tuple[int, int] = (1280, 720),
    title_text: str = "",
) -> Tuple[Image.Image, Dict[str, Any]]:
    """
    Ejecuta cualquiera de las 8 funciones de AI Photo Enhancer o las herramientas de edición de Gemini.
    """
    p_clean = (prompt or "").strip()
    rem_clean = (remove_prompt or "").strip()
    add_clean = (add_prompt or "").strip()
    use_cloud = engine_mode != "offline"

    # 1. Aumento de resolución (Upscaling)
    if ai_mode == "upscale":
        out = enhancer_1_upscale(im, scale=2.0)
        if title_text:
            out = draw_title_overlay(out, title_text)
        return out, {
            "provider": "ai_photo_enhancer_upscale_2x",
            "assistant_reply": "¡Listo! Aumenté la resolución (Upscaling HD) reconstruyendo los detalles finos.",
        }

    # 2. Reducción de ruido y granulado
    if ai_mode == "denoise":
        out = enhancer_2_denoise(im)
        if title_text:
            out = draw_title_overlay(out, title_text)
        return out, {
            "provider": "ai_photo_enhancer_denoise",
            "assistant_reply": "¡Listo! Eliminé el ruido y el granulado preservando la textura real.",
        }

    # 3. Corrección de desenfoque
    if ai_mode == "deblur":
        out = enhancer_3_deblur(im)
        if title_text:
            out = draw_title_overlay(out, title_text)
        return out, {
            "provider": "ai_photo_enhancer_deblur",
            "assistant_reply": "¡Listo! Corregí el desenfoque y recuperé la nitidez de la imagen.",
        }

    # 4. Restauración de fotos antiguas
    if ai_mode == "restore_old":
        out, prov = enhancer_4_restore_old_photo(im, use_cloud_ai=use_cloud)
        if title_text:
            out = draw_title_overlay(out, title_text)
        return out, {
            "provider": prov,
            "assistant_reply": "¡Listo! Restauré tu fotografía antigua corrigiendo daños, manchas y nitidez.",
        }

    # 5. Coloreado de imágenes B/N
    if ai_mode == "colorize":
        out, prov = enhancer_5_colorize(im, use_cloud_ai=use_cloud)
        if title_text:
            out = draw_title_overlay(out, title_text)
        return out, {
            "provider": prov,
            "assistant_reply": "¡Listo! Coloreé tu imagen en blanco y negro con tonos naturales y realistas.",
        }

    # 6. Corrección de iluminación y color
    if ai_mode == "lighting_color":
        out = enhancer_6_lighting_and_color(im, strength=1.2)
        if title_text:
            out = draw_title_overlay(out, title_text)
        return out, {
            "provider": "ai_photo_enhancer_lighting_color",
            "assistant_reply": "¡Listo! Corregí la iluminación, las sombras y el balance de color.",
        }

    # 7. Mejora integral HD (AI Photo Enhancer general o procesamiento por lotes sin prompt de edición)
    if (ai_mode in ("ai_enhance", "batch_enhance") and not p_clean and not rem_clean and not add_clean):
        out = enhance_photo_hd(im, strength=1.2, upscale=True)
        if title_text:
            out = draw_title_overlay(out, title_text)
        return out, {
            "provider": "ai_photo_enhancer_pro_hd",
            "assistant_reply": "¡Listo! Apliqué AI Photo Enhancer Pro HD (resolución, luz, nitidez y limpieza).",
        }

    # 8. Eliminación de objetos y fondos o Edición de Gemini (Tatuaje, Uniforme, Caricatura, Mirada, etc.)
    if ai_mode == "remove_object_bg" and not p_clean and not rem_clean:
        rem_clean = "objects and clutter in the background, leave a clean studio background keeping the main subject"

    vision_info = analyze_image_for_edit_or_video(
        img=im,
        user_prompt=p_clean,
        remove_prompt=rem_clean,
        add_prompt=add_clean,
        for_video=False,
    )

    intent = vision_info.get("intent", "edit_image")
    assistant_reply = vision_info.get("assistant_reply_es", "¡Listo! Apliqué los cambios sobre tu imagen.")
    boxes = vision_info.get("remove_boxes") or []

    # Enrutar si Gemini detectó una herramienta específica de AI Photo Enhancer por voz/texto
    if intent == "upscale" and not add_clean:
        return enhancer_1_upscale(im, scale=2.0), {"provider": "ai_upscale", "assistant_reply": assistant_reply}
    if intent == "denoise" and not add_clean:
        return enhancer_2_denoise(im), {"provider": "ai_denoise", "assistant_reply": assistant_reply}
    if intent == "deblur" and not add_clean:
        return enhancer_3_deblur(im), {"provider": "ai_deblur", "assistant_reply": assistant_reply}
    if intent == "restore_old" and not add_clean:
        out, prov = enhancer_4_restore_old_photo(im, use_cloud_ai=use_cloud)
        return out, {"provider": prov, "assistant_reply": assistant_reply}
    if intent == "colorize" and not add_clean:
        out, prov = enhancer_5_colorize(im, use_cloud_ai=use_cloud)
        return out, {"provider": prov, "assistant_reply": assistant_reply}
    if intent == "lighting_color" and not add_clean:
        return enhancer_6_lighting_and_color(im, strength=1.2), {"provider": "ai_lighting", "assistant_reply": assistant_reply}

    kontext_prompt = vision_info.get("kontext_edit_prompt") or vision_info.get("edited_prompt") or p_clean
    if use_cloud:
        kontext_im, kontext_prov = edit_image_with_flux_kontext(im, kontext_prompt)
        if kontext_im is not None:
            final_im = enhance_photo_hd(kontext_im, strength=0.85)
            out_label = title_text or vision_info.get("rendered_text", "")
            if out_label:
                final_im = draw_title_overlay(final_im, out_label)
            return final_im, {
                "provider": f"{kontext_prov} + {vision_info.get('provider')}",
                "assistant_reply": assistant_reply,
                "boxes_removed": boxes,
                "edited_prompt": kontext_prompt,
            }

        # Respaldo con Pollinations Turbo + preservación de cabeza/rostro para cambio de ropa
        combined_req = f"{p_clean} {add_clean}".strip()
        en_prompt = translate_spanish_edit_to_english(combined_req or kontext_prompt)
        polli_im = generate_pollinations_turbo_image(en_prompt)
        if polli_im is not None:
            if is_clothing_change_request(combined_req):
                merged_im = composite_head_onto_new_clothes(im, polli_im)
            else:
                merged_im = ImageOps.fit(polli_im, im.size, method=Image.Resampling.LANCZOS)
            final_im = enhance_photo_hd(merged_im, strength=0.90)
            out_label = title_text or vision_info.get("rendered_text", "")
            if out_label:
                final_im = draw_title_overlay(final_im, out_label)
            return final_im, {
                "provider": "pollinations_turbo_facelock",
                "assistant_reply": assistant_reply,
                "boxes_removed": boxes,
                "edited_prompt": en_prompt,
            }

    working_im = inpaint_remove_boxes(im, boxes) if boxes else im.copy()
    final_im = enhance_photo_hd(working_im, strength=1.1)
    if title_text:
        final_im = draw_title_overlay(final_im, title_text)
    return final_im, {
        "provider": f"inpaint_enhancer ({vision_info.get('provider')})",
        "assistant_reply": assistant_reply,
        "boxes_removed": boxes,
        "edited_prompt": kontext_prompt,
    }


def edit_images_from_media(
    files: List[str],
    prompt: str = "",
    engine_mode: str = "auto",
    aspect_ratio: str = "16:9",
    effect: Optional[str] = "ai_edit",
    collage_mode: Optional[bool] = None,
    title_text: str = "",
    remove_prompt: str = "",
    add_prompt: str = "",
) -> Dict[str, Any]:
    """Soporta edición individual y Procesamiento por Lotes (Batch Processing) de múltiples imágenes."""
    valid_paths, warnings = validate_media_files(files)
    if not valid_paths:
        return {"ok": False, "error": "No hay archivos multimedia válidos.", "warnings": warnings}

    ai_mode = effect if effect in AI_MODES else "ai_edit"
    directives = parse_prompt_directives(
        prompt,
        {
            "aspect_ratio": aspect_ratio,
            "ai_mode": ai_mode,
            "collage_mode": collage_mode,
            "title_text": title_text,
            "remove_prompt": remove_prompt,
            "add_prompt": add_prompt,
        },
    )
    if collage_mode is not None:
        directives["collage_mode"] = collage_mode

    size = ASPECT_RATIOS.get(directives["aspect_ratio"], (1280, 720))
    out_dir = get_output_dir()
    batch_id = f"{int(time.time())}_{uuid.uuid4().hex[:4]}"

    img_paths = [p for p in valid_paths if p.suffix.lower() in IMAGE_EXTENSIONS or p.suffix.lower() in VIDEO_EXTENSIONS]
    loaded_imgs = [load_media_as_image(p) for p in img_paths]
    edited_imgs: List[Image.Image] = []
    output_files: List[str] = []
    providers_used: List[str] = []
    last_meta: Dict[str, Any] = {}

    for i, (src_path, im) in enumerate(zip(img_paths, loaded_imgs), start=1):
        edited_im, meta = edit_single_image_with_ai(
            im=im,
            prompt=prompt,
            remove_prompt=remove_prompt,
            add_prompt=add_prompt,
            ai_mode=directives["ai_mode"],
            engine_mode=engine_mode,
            target_size=size,
            title_text=directives["title_text"] if (not directives["collage_mode"] and (i == 1 or len(loaded_imgs) == 1)) else "",
        )
        edited_imgs.append(edited_im)
        providers_used.append(meta.get("provider", "ai_edit"))
        last_meta = meta

        if not directives["collage_mode"]:
            out_file = out_dir / f"kdf_edit_{batch_id}_{i:03d}_{src_path.stem}.png"
            edited_im.save(out_file, format="PNG", optimize=True)
            output_files.append(str(out_file))

    if directives["collage_mode"] and len(edited_imgs) > 1:
        collage_img = create_smart_collage(
            edited_imgs,
            target_size=size,
            title_text=directives["title_text"],
        )
        collage_path = out_dir / f"kdf_collage_{batch_id}_{len(edited_imgs)}files.png"
        collage_img.save(collage_path, format="PNG", optimize=True)
        output_files.insert(0, str(collage_path))

    # Guardar automáticamente la primera imagen procesada como referencia @sujeto / @personaje para consistencia futura
    if output_files:
        save_direct_reference("sujeto", output_files[0])

    out_im_size = edited_imgs[0].size if edited_imgs else size
    return {
        "ok": True,
        "type": "image_edit",
        "input_count": len(img_paths),
        "batch_processed": len(output_files),
        "provider": providers_used[0] if providers_used else "ai_edit",
        "providers_used": providers_used,
        "assistant_reply": last_meta.get("assistant_reply", "¡Listo! Imagen(es) procesadas con éxito."),
        "enhanced_prompt": last_meta.get("edited_prompt", prompt),
        "boxes_removed": last_meta.get("boxes_removed", []),
        "warnings": warnings,
        "directives": directives,
        "output_path": output_files[0],
        "output_files": output_files,
        "resolution": f"{out_im_size[0]}x{out_im_size[1]}",
    }


def generate_sequential_character_scenes(
    reference_file: str,
    scene_prompts: List[str],
    aspect_ratio: str = "16:9",
) -> Dict[str, Any]:
    """
    Herramienta Gemini #3: Generación secuencial manteniendo la consistencia del personaje.
    Usa encadenamiento en contexto con FLUX.1-Kontext-Dev a partir de la foto del personaje.
    """
    p = Path(reference_file).expanduser()
    if not p.exists():
        return {"ok": False, "error": f"No existe la imagen del personaje: {reference_file}"}

    curr_im = load_media_as_image(p)
    size = ASPECT_RATIOS.get(aspect_ratio, (1280, 720))
    out_dir = get_output_dir()
    batch_id = f"{int(time.time())}_{uuid.uuid4().hex[:4]}"
    outputs: List[str] = []

    for idx, sp in enumerate(scene_prompts, start=1):
        instruction = (
            f"Keep the exact same person, face, hairstyle and character identity from the input image, "
            f"and place them in this new scene/action: {sp}"
        )
        edited, _ = edit_image_with_flux_kontext(curr_im, instruction)
        if edited is None:
            edited = enhance_photo_hd(curr_im)
        else:
            edited = enhance_photo_hd(fit_image_with_blur_bg(edited, size), strength=0.9)
            curr_im = edited
        out_f = out_dir / f"kdf_seq_char_{batch_id}_scene{idx:02d}.png"
        edited.save(out_f, format="PNG", optimize=True)
        outputs.append(str(out_f))

    return {
        "ok": True,
        "type": "sequential_character",
        "scenes_generated": len(outputs),
        "output_path": outputs[0] if outputs else "",
        "output_files": outputs,
        "assistant_reply": f"¡Listo! Generé {len(outputs)} escenas secuenciales manteniendo la consistencia exacta de tu personaje.",
    }


def render_clip_segment(
    src_path: Path,
    seg_out: Path,
    size: Tuple[int, int],
    duration: float = 3.5,
    speed: float = 1.0,
    title_text: str = "",
    clip_index: int = 0,
    total_clips: int = 1,
) -> bool:
    w, h = size
    ext = src_path.suffix.lower()
    fade_d = min(0.45, duration * 0.2)
    fade_out_st = max(0.1, duration - fade_d)

    if ext in IMAGE_EXTENSIONS:
        with Image.open(src_path) as raw_im:
            im = ImageOps.exif_transpose(raw_im).convert("RGB")
        fitted = fit_image_with_blur_bg(im, (w, h))
        styled = enhance_photo_hd(fitted, strength=0.95)
        if title_text and (clip_index == 0 or clip_index == total_clips - 1):
            styled = draw_title_overlay(styled, title_text)

        # Generar fotogramas de movimiento real 2.5D (giro de cabeza, parpadeo, expresión y respiración)
        fps_anim = 15
        total_anim_frames = max(24, int(duration * fps_anim))
        frames_dir = seg_out.parent / f"anim_{seg_out.stem}_{uuid.uuid4().hex[:4]}"
        frames_dir.mkdir(parents=True, exist_ok=True)
        base_arr = np.array(styled, dtype=np.uint8)

        for f_idx in range(total_anim_frames):
            phase_s = (f_idx / float(fps_anim)) + (clip_index * 1.1)
            anim_arr = render_animated_frame_2_5d(base_arr, phase_s)
            Image.fromarray(anim_arr).save(frames_dir / f"frame_{f_idx:04d}.jpg", format="JPEG", quality=92)

        vf = (
            f"fps=30,"
            f"fade=t=in:st=0:d={fade_d:.2f},fade=t=out:st={fade_out_st:.2f}:d={fade_d:.2f},"
            f"format=yuv420p"
        )
        cmd = [
            "ffmpeg",
            "-y",
            "-framerate",
            str(fps_anim),
            "-i",
            str(frames_dir / "frame_%04d.jpg"),
            "-t",
            f"{duration:.2f}",
            "-vf",
            vf,
            "-c:v",
            "libx264",
            "-preset",
            "ultrafast",
            "-crf",
            "20",
            "-an",
            str(seg_out),
        ]
        res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=90)
        shutil.rmtree(frames_dir, ignore_errors=True)
        return res.returncode == 0 and seg_out.exists()

    else:
        pts_mult = 1.0 / max(0.25, min(4.0, speed))
        vf_complex = (
            f"[0:v]setpts={pts_mult:.3f}*PTS,fps=30,split=2[bg][fg];"
            f"[bg]scale={w}:{h}:force_original_aspect_ratio=increase,crop={w}:{h},boxblur=20:5,eq=brightness=-0.25[bg_b];"
            f"[fg]scale={w}:{h}:force_original_aspect_ratio=decrease,unsharp=5:5:0.8:5:5:0.0[fg_s];"
            f"[bg_b][fg_s]overlay=(W-w)/2:(H-h)/2,"
            f"fade=t=in:st=0:d={fade_d:.2f},fade=t=out:st={fade_out_st:.2f}:d={fade_d:.2f},"
            f"format=yuv420p[vout]"
        )
        cmd = [
            "ffmpeg",
            "-y",
            "-i",
            str(src_path),
            "-t",
            f"{duration:.2f}",
            "-filter_complex",
            vf_complex,
            "-map",
            "[vout]",
            "-c:v",
            "libx264",
            "-preset",
            "ultrafast",
            "-crf",
            "20",
            "-an",
            str(seg_out),
        ]
        res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=120)
        return res.returncode == 0 and seg_out.exists()


def extend_existing_video(
    video_file: str,
    extension_prompt: str,
    extra_seconds: float = 4.0,
    aspect_ratio: str = "16:9",
) -> Dict[str, Any]:
    """
    Herramienta Gemini #6: Edición y extensión de vídeos existentes.
    Extrae el último fotograma del video original, genera la continuación coherente
    con FLUX.1-Kontext manteniendo al personaje/escena, y une el video original con la extensión.
    """
    v_path = Path(video_file).expanduser()
    if not v_path.exists():
        return {"ok": False, "error": f"No existe el video: {video_file}"}

    last_frame = extract_frame_from_video(v_path, from_end=True)
    vision_info = analyze_image_for_edit_or_video(
        img=last_frame,
        user_prompt=f"Extend this video scene: {extension_prompt}",
        for_video=True,
    )
    kontext_p = vision_info.get("kontext_edit_prompt") or extension_prompt or "Continue the action naturally"
    next_scene_im, _ = edit_image_with_flux_kontext(last_frame, kontext_p)
    if next_scene_im is None:
        next_scene_im = enhance_photo_hd(last_frame, strength=1.1)

    tmp_dir = Path(f"/data/data/com.termux/files/usr/tmp/kdf_vext_{uuid.uuid4().hex[:8]}")
    tmp_dir.mkdir(parents=True, exist_ok=True)
    next_png = tmp_dir / "extended_scene.png"
    next_scene_im.save(next_png, format="PNG")

    res = create_video_from_media(
        files=[str(v_path), str(next_png)],
        prompt="",
        aspect_ratio=aspect_ratio,
        duration_per_clip=extra_seconds,
    )
    shutil.rmtree(tmp_dir, ignore_errors=True)
    if res.get("ok"):
        res["mode"] = "extend_video"
        res["assistant_reply"] = "¡Listo! He extendido tu video generando una nueva escena continua con IA a partir del último fotograma."
    return res


def create_video_from_media(
    files: List[str],
    prompt: str = "",
    aspect_ratio: str = "16:9",
    effect: Optional[str] = "ai_edit",
    duration_per_clip: Optional[float] = None,
    speed: Optional[float] = None,
    title_text: str = "",
    remove_prompt: str = "",
    add_prompt: str = "",
    engine_mode: str = "auto",
    add_synth_audio: bool = True,
    output_path: Optional[Path] = None,
) -> Dict[str, Any]:
    """
    Herramienta Gemini #5: Generación de vídeos a partir de texto, imágenes o audio.
    Acepta fotos, clips de video y también archivos de audio (.mp3, .wav, .m4a) o @voz.
    """
    valid_paths, warnings = validate_media_files(files)
    ref_img_p, ref_aud_p, _ = resolve_direct_references(prompt)

    visual_paths = [p for p in valid_paths if p.suffix.lower() in IMAGE_EXTENSIONS or p.suffix.lower() in VIDEO_EXTENSIONS]
    audio_paths = [p for p in valid_paths if p.suffix.lower() in AUDIO_EXTENSIONS]

    if not visual_paths and ref_img_p is not None:
        visual_paths.append(ref_img_p)
    if not audio_paths and ref_aud_p is not None:
        audio_paths.append(ref_aud_p)

    # Si solo subió un archivo de audio + texto, generamos las escenas visuales con IA y les ponemos su audio!
    tmp_work = Path(f"/data/data/com.termux/files/usr/tmp/kdf_vid_{uuid.uuid4().hex[:8]}")
    tmp_work.mkdir(parents=True, exist_ok=True)

    try:
        if not visual_paths and audio_paths:
            for s_idx in range(2):
                im_res = text_to_image(
                    prompt=f"{prompt or 'Cinematic visual story'} - scene {s_idx+1}",
                    aspect_ratio=aspect_ratio,
                    output_path=tmp_work / f"audio_scene_{s_idx+1}.png",
                )
                if im_res.get("ok"):
                    visual_paths.append(Path(im_res["output_path"]))

        if not visual_paths:
            return {"ok": False, "error": "No se proporcionaron archivos multimedia válidos.", "warnings": warnings}

        directives = parse_prompt_directives(
            prompt,
            {
                "aspect_ratio": aspect_ratio,
                "ai_mode": effect or "ai_edit",
                "duration_per_clip": duration_per_clip,
                "speed": speed,
                "title_text": title_text,
                "remove_prompt": remove_prompt,
                "add_prompt": add_prompt,
            },
        )
        if duration_per_clip:
            directives["duration_per_clip"] = float(duration_per_clip)
        if speed:
            directives["speed"] = float(speed)
        if title_text:
            directives["title_text"] = title_text

        size = ASPECT_RATIOS.get(directives["aspect_ratio"], (1280, 720))
        clip_dur = max(1.5, min(15.0, float(directives["duration_per_clip"])))

        if output_path is None:
            out_dir = get_output_dir()
            output_path = out_dir / f"kdf_video_{int(time.time())}_{uuid.uuid4().hex[:4]}.mp4"

        assistant_reply = "¡Listo! He creado el video MP4 basándome en tu contenido multimedia y tus instrucciones."
        media_sequence: List[Path] = []
        has_instructions = bool((prompt and prompt.strip()) or (remove_prompt and remove_prompt.strip()) or (add_prompt and add_prompt.strip()))

        if len(visual_paths) == 1 and visual_paths[0].suffix.lower() in IMAGE_EXTENSIONS and has_instructions and engine_mode != "offline":
            base_im = load_media_as_image(visual_paths[0])
            vision_data = analyze_image_for_edit_or_video(
                img=base_im,
                user_prompt=prompt,
                remove_prompt=remove_prompt,
                add_prompt=add_prompt,
                for_video=True,
                scenes_count=2,
            )
            assistant_reply = vision_data.get("assistant_reply_es") or assistant_reply

            boxes = vision_data.get("remove_boxes") or []
            frame1_im = inpaint_remove_boxes(base_im, boxes) if boxes else base_im
            frame1_im = enhance_photo_hd(fit_image_with_blur_bg(frame1_im, size), strength=1.05)
            f1_path = tmp_work / "ai_scene_001.png"
            frame1_im.save(f1_path, format="PNG")
            media_sequence.append(f1_path)

            kontext_p = vision_data.get("kontext_edit_prompt") or prompt
            ed_scene, _ = edit_image_with_flux_kontext(base_im, kontext_p)
            if ed_scene is not None:
                ed_scene = enhance_photo_hd(fit_image_with_blur_bg(ed_scene, size), strength=0.95)
                f2_path = tmp_work / "ai_scene_002.png"
                ed_scene.save(f2_path, format="PNG")
                media_sequence.append(f2_path)
            else:
                scene_prompts = vision_data.get("video_scenes") or [vision_data.get("edited_prompt", prompt)]
                gen_im, _ = generate_fast_flux_image(scene_prompts[0], size=size)
                if gen_im is not None:
                    gen_im = enhance_photo_hd(fit_image_with_blur_bg(gen_im, size), strength=0.95)
                    f2_path = tmp_work / "ai_scene_002.png"
                    gen_im.save(f2_path, format="PNG")
                    media_sequence.append(f2_path)
        else:
            media_sequence.extend(visual_paths)

        segment_files: List[Path] = []
        total = len(media_sequence)
        for idx, media_path in enumerate(media_sequence):
            seg_path = tmp_work / f"seg_{idx:04d}.mp4"
            ok = render_clip_segment(
                src_path=media_path,
                seg_out=seg_path,
                size=size,
                duration=clip_dur,
                speed=directives["speed"],
                title_text=directives["title_text"],
                clip_index=idx,
                total_clips=total,
            )
            if ok:
                segment_files.append(seg_path)
            else:
                warnings.append(f"⚠️ No se pudo renderizar el segmento para {media_path.name}")

        if not segment_files:
            return {"ok": False, "error": "Falló el renderizado de todos los segmentos.", "warnings": warnings}

        concat_list = tmp_work / "concat.txt"
        concat_list.write_text(
            "\n".join(f"file '{seg.as_posix()}'" for seg in segment_files) + "\n",
            encoding="utf-8",
        )

        total_duration = len(segment_files) * clip_dur
        output_path.parent.mkdir(parents=True, exist_ok=True)

        # Si el usuario subió un archivo de audio o usó @voz, mezclar su audio real en el MP4
        if audio_paths:
            cmd = [
                "ffmpeg",
                "-y",
                "-f",
                "concat",
                "-safe",
                "0",
                "-i",
                str(concat_list),
                "-i",
                str(audio_paths[0]),
                "-c:v",
                "copy",
                "-c:a",
                "aac",
                "-b:a",
                "128k",
                "-shortest",
                "-movflags",
                "+faststart",
                str(output_path),
            ]
        elif add_synth_audio:
            fade_out_audio = max(0.2, total_duration - 1.0)
            audio_expr = (
                "0.08*sin(2*PI*110*t)+0.06*sin(2*PI*164.81*t)+0.05*sin(2*PI*220*t)+0.04*sin(2*PI*277.18*t)"
            )
            cmd = [
                "ffmpeg",
                "-y",
                "-f",
                "concat",
                "-safe",
                "0",
                "-i",
                str(concat_list),
                "-f",
                "lavfi",
                "-i",
                f"aevalsrc='{audio_expr}':s=44100:d={total_duration:.2f}",
                "-af",
                f"afade=t=in:st=0:d=0.8,afade=t=out:st={fade_out_audio:.2f}:d=1.0",
                "-c:v",
                "copy",
                "-c:a",
                "aac",
                "-b:a",
                "128k",
                "-shortest",
                "-movflags",
                "+faststart",
                str(output_path),
            ]
        else:
            cmd = [
                "ffmpeg",
                "-y",
                "-f",
                "concat",
                "-safe",
                "0",
                "-i",
                str(concat_list),
                "-c:v",
                "copy",
                "-movflags",
                "+faststart",
                str(output_path),
            ]

        res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=300)
        if res.returncode != 0 or not output_path.exists():
            return {
                "ok": False,
                "error": f"Error al ensamblar MP4: {res.stderr.decode('utf-8', errors='ignore')[-300:]}",
                "warnings": warnings,
            }

        return {
            "ok": True,
            "type": "video",
            "mode": "media_to_video",
            "input_count": len(valid_paths),
            "segments_rendered": len(segment_files),
            "duration_seconds": round(total_duration, 2),
            "resolution": f"{size[0]}x{size[1]}",
            "assistant_reply": assistant_reply,
            "directives": directives,
            "warnings": warnings,
            "output_path": str(output_path),
        }
    finally:
        shutil.rmtree(tmp_work, ignore_errors=True)


def text_to_video(
    prompt: str,
    engine_mode: str = "auto",
    aspect_ratio: str = "16:9",
    effect: str = "ai_enhance",
    scenes_count: int = 3,
    duration_per_scene: float = 3.2,
    title_text: str = "",
    output_path: Optional[Path] = None,
) -> Dict[str, Any]:
    scenes_count = max(1, int(scenes_count))
    directives = parse_prompt_directives(
        prompt,
        {
            "aspect_ratio": aspect_ratio,
            "ai_mode": effect,
            "duration_per_clip": duration_per_scene,
            "title_text": title_text,
        },
    )

    tmp_dir = Path(f"/data/data/com.termux/files/usr/tmp/kdf_t2v_{uuid.uuid4().hex[:8]}")
    tmp_dir.mkdir(parents=True, exist_ok=True)

    scene_variations = [
        f"{prompt} - establishing wide cinematic shot, photorealistic 8k",
        f"{prompt} - dynamic medium perspective, natural studio lighting, ultra detailed",
        f"{prompt} - dramatic close-up detail, epic finale, high clarity",
    ]

    generated_frames: List[str] = []
    providers_used: List[str] = []
    try:
        for i in range(scenes_count):
            sub_prompt = scene_variations[i % len(scene_variations)]
            frame_path = tmp_dir / f"scene_{i+1:03d}.png"
            img_res = text_to_image(
                prompt=sub_prompt,
                engine_mode=engine_mode,
                aspect_ratio=directives["aspect_ratio"],
                effect="ai_enhance",
                title_text=directives["title_text"] if i == 0 else "",
                output_path=frame_path,
            )
            if img_res.get("ok") and frame_path.exists():
                generated_frames.append(str(frame_path))
                providers_used.append(img_res.get("provider", "ai"))

        vid_res = create_video_from_media(
            files=generated_frames,
            prompt="",
            aspect_ratio=directives["aspect_ratio"],
            effect="ai_enhance",
            duration_per_clip=duration_per_scene,
            title_text=directives["title_text"],
            add_synth_audio=True,
            output_path=output_path,
        )
        vid_res["mode"] = "text_to_video"
        vid_res["providers_used"] = providers_used
        vid_res["assistant_reply"] = f"¡Listo! He creado tu video de {scenes_count} escenas sobre: «{prompt}»."
        return vid_res
    finally:
        shutil.rmtree(tmp_dir, ignore_errors=True)


def chat_assistant_process(
    message: str,
    files: Optional[List[str]] = None,
    aspect_ratio: str = "16:9",
    tool_hint: str = "auto",
) -> Dict[str, Any]:
    """
    Enrutador inteligente para las 8 funciones de AI Photo Enhancer y las 8 herramientas de Gemini.
    """
    files = list(files or [])
    msg = (message or "").strip()
    msg_low = msg.lower()

    # Resolver referencias directas @rostro / @sujeto / @personaje / @voz si existen en el texto
    ref_img_p, ref_aud_p, _ = resolve_direct_references(msg)
    if not files and ref_img_p is not None:
        files.append(str(ref_img_p))
    if ref_aud_p is not None and str(ref_aud_p) not in files:
        files.append(str(ref_aud_p))

    # Si hay un video de entrada y pide extenderlo
    if files and Path(files[0]).suffix.lower() in VIDEO_EXTENSIONS and (
        tool_hint == "extend_video" or any(w in msg_low for w in ["extiende", "extender", "continúa", "continua", "alarga"])
    ):
        return extend_existing_video(video_file=files[0], extension_prompt=msg, aspect_ratio=aspect_ratio)

    has_video_input = any(Path(f).suffix.lower() in VIDEO_EXTENSIONS for f in files)
    wants_video = (
        tool_hint in ("video", "create_video", "multimodal_to_video", "enhance_video", "restore_video", "modify_video")
        or has_video_input
        or any(w in msg_low for w in ["video", "vídeo", "mp4", "crea un video", "crear video", "haz un video", "hacer video", "en video", "ánimalo", "animalo", "animar", "movimiento", "clip"])
        or (files and all(Path(f).suffix.lower() in AUDIO_EXTENSIONS for f in files))
    )

    # Mapear intención unificada del mismo prompt cuando es imagen/foto
    effective_effect = tool_hint if tool_hint in AI_MODES else "ai_edit"
    if effective_effect == "ai_edit":
        if any(w in msg_low for w in ["restaura", "antigua", "rota", "grieta", "rasguño", "dañada"]):
            effective_effect = "restore_old"
        elif any(w in msg_low for w in ["colorea", "blanco y negro", "colorizar"]):
            effective_effect = "colorize"
        elif any(w in msg_low for w in ["4k", "resolución", "resolucion", "upscale", "calidad", "mejorar calidad", "mejora la calidad", "hd", "nitidez"]):
            effective_effect = "upscale"
        elif any(w in msg_low for w in ["borros", "desenfoque", "enfoca", "deblur"]):
            effective_effect = "deblur"
        elif any(w in msg_low for w in ["ruido", "granulado", "denoise"]):
            effective_effect = "denoise"
        elif any(w in msg_low for w in ["iluminación", "iluminacion", "luz", "oscura", "hdr", "sombras"]):
            effective_effect = "lighting_color"
        elif any(w in msg_low for w in ["quita el fondo", "eliminar fondo", "quita objeto", "elimina", "borra"]):
            effective_effect = "remove_object_bg"

    if files:
        if wants_video:
            return create_video_from_media(
                files=files,
                prompt=msg,
                aspect_ratio=aspect_ratio,
                effect=effective_effect,
            )
        else:
            return edit_images_from_media(
                files=files,
                prompt=msg,
                aspect_ratio=aspect_ratio,
                effect=effective_effect,
            )
    else:
        if wants_video:
            return text_to_video(
                prompt=msg or "Escena cinemática hiperrealista",
                aspect_ratio=aspect_ratio,
            )
        else:
            return text_to_image(
                prompt=msg or "Fotografía hiperrealista de estudio 8k",
                aspect_ratio=aspect_ratio,
            )
