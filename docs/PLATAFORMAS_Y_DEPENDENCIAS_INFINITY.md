# Infinity en teléfono, tablet y computadora

Infinity separa el cerebro, los módulos y la interfaz web. Las interfaces se diseñan para móvil, tablet y escritorio; cada servidor se ejecuta en el dispositivo anfitrión donde se instala el entorno Python.

## Perfiles disponibles

- Android: Termux, usando el gestor pkg para paquetes nativos como NumPy, Pillow y FFmpeg; después se instala el perfil Python de Android.
- Linux, Windows y macOS: Python + Uvicorn con el perfil correspondiente.
- iPhone/iPad: el servidor local completo todavía no está soportado en esta versión. Tampoco está disponible aún un cliente remoto; requerirá una pasarela HTTPS segura futura, ya que todos los servicios actuales permanecen enlazados a 127.0.0.1.
- En una computadora se podrán activar modelos y aceleradores compatibles con su hardware sin cambiar los identificadores de módulos o capacidades.

## Instalación

Consulta el plan sin instalar:

    python install_dependencies.py

Instalación con confirmación:

    python install_dependencies.py --install

El instalador selecciona el sistema operativo y solo instala dependencias base. No compila llama.cpp, no instala modelos grandes ni agrega paquetes GPU/NPU automáticamente.

## Dependencias por función

- Núcleo: FastAPI, Uvicorn, HTTPX, Pydantic, NumPy y Pillow.
- Vídeo: FFmpeg del sistema operativo.
- Inferencia GGUF: requirements-inference.txt, opcional y dependiente del hardware/toolchain.
- Cuentas externas: requirements-integrations.txt, para AES-GCM local.
- Transcripción local: requirements-voice-optional.txt; en móviles se puede usar reconocimiento del navegador o el motor disponible.
- Supabase: Infinity conserva su cliente REST existente; no necesita un segundo servidor ni credenciales en el repositorio.

Las detecciones del endpoint /platform informan qué herramientas y bibliotecas están realmente disponibles en el equipo.
