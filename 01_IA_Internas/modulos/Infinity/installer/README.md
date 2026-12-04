# Infinity Bootstrap

Instalador y reparador multiplataforma para Android/Termux, Linux, Windows y macOS.

## Android / Termux (primer arranque recomendado)

Desde la raíz del repositorio clonado:

```bash
bash install-termux.sh
```

El script:
- actualiza los índices de paquetes de Termux;
- instala Python, pip, NumPy, Pillow, FFmpeg, Git, OpenSSL, cURL, OpenSSH y el paquete de comandos Termux:API mediante `pkg`;
- instala el núcleo Python de Infinity sin forzar compilaciones nativas de NumPy/Pillow;
- detecta arquitectura, Python, `llama-server`, FFmpeg y modelos GGUF;
- conserva modelos existentes y solo descarga el modelo de chat predeterminado cuando falta y hay espacio suficiente;
- inicia el MCP local en `127.0.0.1:8080` y los servicios principales registrados;
- muestra el estado final y las rutas de registros.

El chat queda en `http://127.0.0.1:4445/`. La inferencia local usa el motor compatible que esté instalado y disponible en el dispositivo.

## Ejecución manual

Desde `01_IA_Internas`:

```bash
python -m modulos.Infinity.installer.bootstrap
```

Reparación del núcleo:

```bash
python -m modulos.Infinity.installer.bootstrap --repair
```

Reintentar backend Python `llama-cpp-python` únicamente con wheel binaria compatible:

```bash
python -m modulos.Infinity.installer.bootstrap --install-backend
```

Impedir descargas de modelos:

```bash
python -m modulos.Infinity.installer.bootstrap --no-model-download
```


## Chat: Internet, documentos y descargas

El chatbot del servidor incorpora:
- Búsqueda web bajo demanda cuando el usuario pide buscar/investigar en Internet; los resultados se incorporan al contexto y el modelo debe citar enlaces.
- Lectura de páginas públicas con `POST /web/read`.
- Lectura de PDF con texto, DOCX, PPTX, TXT, Markdown, CSV, JSON, XML y HTML adjuntos con `POST /documents/read`.
- Descarga explícita de URL públicas con `POST /web/download`; también reconoce una petición de descarga cuando el mensaje contiene una URL. Los archivos se guardan en `Servidor/outputs/downloads` y se sirven por `/downloads/{filename}`.

Límites: adjuntos de hasta 15 MiB, texto extraído hasta 120.000 caracteres, páginas web hasta 4 MiB y descargas hasta 50 MiB. PDF escaneados como imagen requieren OCR y no se transcriben con extracción de texto normal. Los archivos binarios no compatibles se rechazan. Las URL locales/privadas se bloquean para evitar acceso a servicios internos.


## Apariencia global KDF y voz

La interfaz del chatbot integra el sistema visual compartido de KDF Studio/Lux:
- 14 temas (Oro Imperial, Platino, Oro Rosa, Esmeralda, Zafiro, Rubí, OLED Noir, Cyberpunk, Neón Violeta, Fuego, Océano, Atardecer, Púrpura Real y Menta).
- Fondos Aurora, Nebulosa, Malla tecnológica, Liso/OLED, URL HTTPS o imagen propia PNG/JPG/WEBP/GIF de hasta 3 MiB.
- Las preferencias se guardan en `Servidor/data/ui_theme.json` y se sincronizan mediante `/ui/theme` entre chat, catálogo, Media y las demás interfaces que carguen `kdf-theme.css/js`. El archivo de preferencias y el fondo local están excluidos de Git.

Voz:
- En Chrome/Android se usa el reconocimiento de voz del navegador para dictado; una segunda pulsación detiene el reconocimiento.
- Si el navegador no ofrece reconocimiento, Infinity usa MediaRecorder y el motor local Whisper configurado.
- La reproducción usa la voz del navegador; si no inicia, intenta Piper/WAV o `termux-tts-speak`.
- Para el fallback TTS del dispositivo, el instalador agrega el paquete `termux-api`; también debe estar instalada la aplicación Android Termux:API compatible con la misma distribución de Termux.
- El permiso del micrófono debe concederse al navegador. La captura desde navegador requiere un contexto seguro (HTTPS o localhost).

## Herramientas MCP locales

El MCP de Termux escucha solo en `127.0.0.1:8080`. Incluye herramientas de estado, listado y lectura acotada de archivos, búsqueda de texto, estado/historial Git y estado de servicios. No ofrece una consola shell arbitraria ni permite leer fuera del repositorio.

## Seguridad y límites

- Nunca elimina modelos, archivos del usuario ni configuraciones existentes.
- No compila llama.cpp automáticamente ni instala aceleradores sin validar soporte.
- No guarda claves privadas, tokens de servicio ni contraseñas dentro del repositorio.
- No expone el puerto MCP a Internet; el acceso remoto requiere el emparejamiento seguro del puente.
- La instalación de dependencias no significa que cada módulo o motor opcional esté disponible; el diagnóstico informa lo detectado.
- No descarga automáticamente modelos de imagen, vídeo, visión o embeddings: cada familia requiere un backend y requisitos de hardware específicos.
