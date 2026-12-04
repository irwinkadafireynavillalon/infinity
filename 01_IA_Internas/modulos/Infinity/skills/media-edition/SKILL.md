---
name: media-edition
description: Skill y motor MCP de edición y creación multimedia local (Canvas, HDR, Bokeh/Retrato, Anime/Ilustración, Afterglow, Upscale y Video MP4 con FFmpeg) para Infinity.
---

# Media Edition MCP / Skill

Orquesta la edición y creación de imágenes y videos en `Infinity/media/server.py` (puerto `4447`) sin modificar la interfaz web (`4445`).

## Capacidades soportadas
- **Edición inteligente con Canvas/PIL/NumPy:**
  - `hdr` / `estudio` / `hd` / `4k` / `calidad` / `restaura`: mejora de rango dinámico, nitidez y escalado 2x.
  - `retrato` / `bokeh` / `fondo desenfocado`: enfoque al centro y desenfoque radial del fondo.
  - `anime` / `ilustración` / `dibujo` / `comic`: suavizado + detección de bordes + colores vibrantes.
  - `afterglow` / `atardecer` / `golden hour` / `cinematográfico`: iluminación cálida, brillo suave (*glow*) y viñeta.
  - `canvas` / `poster` / `portada` / `diseño`: composición tipo estudio con sombra, marco y fondo ambiental.
  - `blanco y negro`, `sepia`, `negativo`, `espejo`, `rotar`, `pixelado`, `viñeta`, `marco`.
- **Video MP4 real con FFmpeg (`4447`):** `/generate-video` y `/edit-video`.
- **Visión local (`SmolVLM-256M-Instruct`):** `/analyze-image`.
