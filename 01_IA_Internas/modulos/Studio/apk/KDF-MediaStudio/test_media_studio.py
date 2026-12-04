#!/usr/bin/env python3
"""
Test script for KDF-MediaStudio local expert kernels and media engine functionality.
"""

import sys
import os
from pathlib import Path
from PIL import Image

project_root = Path(__file__).parent
sys.path.insert(0, str(project_root))

from engine.media_engine import (
    edit_images_from_media,
    apply_local_expert_kernels,
    get_output_dir,
)

def test_local_expert_processing():
    print("[*] Probando procesamiento local con kernels expertos (.npz)...")
    
    test_img_path = project_root / "test_local_sample.png"
    im = Image.new("RGB", (640, 480), color=(100, 150, 200))
    im.save(test_img_path, format="PNG")
    
    # Probar aplicación de kernels expertos locales
    processed_im = apply_local_expert_kernels(im, strength=1.0)
    assert processed_im is not None, "El procesamiento con kernels expertos falló"
    
    out_path = get_output_dir() / "local_expert_test_out.png"
    processed_im.save(out_path, format="PNG")
    assert out_path.exists(), "No se pudo guardar la imagen procesada localmente"
    
    print(f"[SUCCESS] ¡Procesamiento con modelo local super-expert exitoso! Guardado en: {out_path}")
    test_img_path.unlink(missing_ok=True)

if __name__ == "__main__":
    test_local_expert_processing()
