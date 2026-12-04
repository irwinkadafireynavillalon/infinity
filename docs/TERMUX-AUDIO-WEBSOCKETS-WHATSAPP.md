# Termux, audio, WebSockets y conectores de Infinity

## Runtime de Termux

El instalador prepara Python y Node.js/npm. Python ejecuta la API FastAPI y los servicios ASGI; Node.js queda disponible para adaptadores y herramientas JavaScript/MCP que lo requieran. No se instala un paquete npm global sin que un módulo lo necesite.

Paquetes nativos previstos: `python`, `python-pip`, `python-numpy`, `python-pillow`, `nodejs-lts`, `ffmpeg`, `sox`, `libsndfile`, `git`, `openssl`, `curl`, `wget`, `openssh`, `termux-api`, `termux-services`, `jq` y `ripgrep`. Python instala FastAPI, Uvicorn, HTTPX, Pydantic, pypdf, websockets, wsproto y python-multipart.

## Audio en Android

- La interfaz web usa `getUserMedia()` + `MediaRecorder` cuando el navegador lo soporta. Android muestra su propio diálogo de permiso de micrófono; el usuario debe aceptarlo.
- El reconocimiento de voz del navegador (`SpeechRecognition`) depende del navegador y del servicio de voz del dispositivo; no está garantizado sin conexión.
- Termux:API requiere dos partes: el paquete `termux-api` dentro de Termux y la aplicación Android Termux:API instalada desde la misma fuente/firma compatible que Termux.
- Para grabar/reproducir desde procesos Termux, Android debe conceder permisos a Termux:API. Para almacenamiento compartido, el usuario puede ejecutar `termux-setup-storage` y aceptar el permiso.
- La salida de audio de navegador/Termux utiliza la ruta de audio que Android tenga seleccionada: bocina, cable o Bluetooth. Infinity no puede forzar permisos ni enrutar el audio saltándose Android.
- No se activa el micrófono en segundo plano ni se graba sin acción explícita del usuario.

## WebSockets

La interfaz usa `/ws/status` (mismo origen) para latidos de estado en tiempo real. La voz del navegador se captura con las APIs multimedia y se envía por el flujo HTTP de transcripción existente; instalar WebSockets no concede permisos de audio ni sustituye `getUserMedia()`. Los módulos podrán añadir canales WebSocket tipados cuando exista un caso de uso concreto.

## WhatsApp

No hay que confundir WhatsApp con WebSockets. La integración oficial recomendada es WhatsApp Business Platform / Cloud API: requiere una aplicación Meta, número habilitado, token guardado en el almacén seguro de Infinity y un webhook HTTPS público verificable. No se deben poner tokens en GitHub ni en el frontend. No se automatizará una cuenta personal mediante extracción de sesiones, QR almacenados o librerías no oficiales. El conector de WhatsApp queda como integración pendiente hasta configurar las credenciales y el webhook de forma autorizada.

## Seguridad

Los servicios locales deben enlazarse a `127.0.0.1` salvo que una función de red local requiera explícitamente otra interfaz. No abrir puertos del teléfono a Internet. Los permisos Android se conceden desde el sistema operativo, no mediante un comando de instalación silencioso.
