# 🤖 KDF AI Photo Enhancer & Gemini Studio v6.0

Suite dual de Inteligencia Artificial Visual (**APK Nativa Android** + **CLI y Servidor Web en Termux**) que integra los dos extremos de la IA visual: **AI Photo Enhancer (Mejoramiento y Restauración)** y **Herramientas de Gemini para Imágenes y Vídeos (Creación y Generación)**, junto con un **Chat Bot IA Conversacional** en español de México.

---

## 💎 Pilar 1: Funciones de AI Photo Enhancer (Mejoramiento y Restauración)

1. **🔍 Aumento de resolución (Upscaling)**:
   - Escala fotos de baja calidad hasta 2x HD (`1920px–2048px`) con máscara de enfoque de micro-contraste y realce de bordes finos (`enhancer_1_upscale`).
2. **🧹 Reducción de ruido y granulado (Noise & Grain Reduction)**:
   - Elimina el ruido digital ISO y el granulado preservando los bordes del rostro y los detalles (`enhancer_2_denoise`).
3. **🎯 Corrección de desenfoque (Blur Correction / Deblur)**:
   - Recupera la nitidez óptica de fotos borrosas o movidas mediante de-convolución multi-escala (`enhancer_3_deblur`).
4. **🕰️ Restauración de fotos antiguas (Old Photo Restoration)**:
   - Repara fotos antiguas o dañadas eliminando rasguños, grietas, manchas y restaurando facciones con `FLUX.1-Kontext-Dev` + restauración local (`enhancer_4_restore_old_photo`).
5. **🌈 Coloreado de imágenes (Image Colorization)**:
   - Convierte fotos en blanco y negro a color con tonos de piel e iluminación realistas (`enhancer_5_colorize`).
6. **☀️ Corrección de iluminación y color (Lighting & Color Correction)**:
   - Ajuste automático de balance de blancos, levantamiento de sombras, exposición y viveza natural sin filtros artificiales (`enhancer_6_lighting_and_color`).
7. **📦 Procesamiento por lotes (Batch Processing)**:
   - Procesa y mejora múltiples fotos simultáneamente en una sola operación (`batch_enhance`).
8. **🪄 Eliminación de objetos y fondos (Object & Background Removal)**:
   - Detección de cajas 2D con **Gemini 3.6 Vision** + **Borrador Mágico Inpainting** + limpieza de fondo/objetos con **FLUX.1-Kontext** (`remove_object_bg`).

---

## ✨ Pilar 2: Herramientas de Gemini para Imágenes y Vídeos (Creación y Generación)

1. **🖼️ Generación de imágenes a partir de texto (Text-to-Image)**:
   - Crea imágenes fotorrealistas o artísticas desde cero a partir de tus ideas (`text_to_image`).
2. **🎨 Edición de imágenes generadas o subidas (Editing Uploaded/Generated Images)**:
   - Sube tu foto y pide en el Chat Bot IA o con botones rápidos: *«agrégale un tatuaje»*, *«ponle vestimenta de fútbol»*, *«haz la caricatura en 3D»*, *«que mire al cielo»*, *«ponle traje elegante»*, preservando tu rostro e identidad (`edit_image_with_flux_kontext`).
3. **👥 Generación secuencial manteniendo la consistencia de personajes**:
   - Genera múltiples escenas consecutivas manteniendo exactamente al mismo personaje y su rostro (`generate_sequential_character_scenes`).
4. **🔤 Renderizado de texto específico en diseños visuales**:
   - Crea pósters, logotipos y diseños visuales renderizando con precisión el texto exacto entre comillas (`render_specific_text_on_image`).
5. **🎬 Generación de vídeos a partir de texto, imágenes o audio**:
   - Genera videos MP4 (H.264) a partir de descripciones de texto, secuencias de imágenes o archivos de audio `.mp3/.wav/.m4a` (`create_video_from_media` / `text_to_video`).
6. **⏩ Edición y extensión de vídeos existentes**:
   - Extrae el último fotograma de un video existente, genera escenas de continuación coherentes con IA y empalma el nuevo video MP4 extendido (`extend_existing_video`).
7. **🏷️ Uso de referencias directas (`@`) para mantener el rostro o voz del sujeto**:
   - Guarda cualquier foto o audio como `@rostro`, `@sujeto`, `@personaje` o `@voz` y menciónalo en tus mensajes del Chat Bot IA para mantener siempre la identidad del sujeto (`save_direct_reference` / `resolve_direct_references`).
8. **📐 Ajuste de relación de aspecto en imágenes y diseños**:
   - Soporte completo para `Original`, `16:9` (Horizontal HD), `9:16` (Vertical Reel/TikTok), `1:1` (Cuadrado), `4:5` (Retrato) y `21:9` (Cine UltraWide).

---

## 📦 Instalación y Uso

- **APK v6.0 lista para instalar en Android**:
  - `/data/data/com.termux/files/home/Enpresa-O/02_Aplicaciones_APK/KDF-MediaStudio.apk`
  - `/data/data/com.termux/files/home/KDF-MediaStudio.apk`
- **Desde Termux CLI (`kdf-media-studio`)**:
  ```bash
  # Menú interactivo con las 16 herramientas y el Chat Bot IA
  kdf-media-studio

  # Guardar tu foto como referencia @rostro
  kdf-media-studio --action save_ref --ref-name rostro --files mi_foto.jpg

  # Usar @rostro en el Chat Bot IA o cualquier modo
  kdf-media-studio --action chat --prompt "pon a @rostro con uniforme de fútbol levantando la copa"
  ```
