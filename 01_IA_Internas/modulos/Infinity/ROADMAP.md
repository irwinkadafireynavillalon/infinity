# Infinity · Hoja de ruta viva

Última actualización: 2026-12-04  
Rama de trabajo: `main`  
Regla: no declarar una función como verificada hasta comprobarla en el dispositivo o entorno donde se ejecuta.

## Especificación funcional vigente — 2026-12-05

La lista detallada de requisitos por pantalla es la enviada por Kadafi el 2026-12-05. Este bloque resume su alcance y prevalece sobre los registros históricos inferiores cuando haya diferencias. Los números de puerto son preferencias de configuración; se mantienen los endpoints ya funcionales. MCP debe conectarse al `termux-mcp` que ya existe y no crear un segundo servidor.

| Pantalla | Alcance solicitado | Estado del código revisado |
|---|---|---|
| Infinity / Chat | Historial, copiar/compartir/voz, pausa/continuación, adjuntar hasta 10 elementos sin envío automático, lectura y edición de medios/documentos, streaming, tareas en segundo plano, web e investigación local por zona con caché limitada a 200 MB | Hay historial, carga múltiple, voz, transcripción, streaming, lectura web/documentos y rutas de Media. Pendientes la pausa/continuación real del trabajo, verificación de adjuntos diferidos y el caché/actualización de fuentes por zonas y temas solicitados. |
| Studio | APK/AAB, PWA React 19/TS/Tailwind, híbridas y ZIP; Blueprint 3.4; SDKs; editor/linter; parámetros de modelo; prompts; etapas de preview/QA/diff; compilación/firma/publicación; temas y caché de herramientas | Hay servidor y capacidades de proyectos Android. No se ha verificado ni completado la fábrica multiplataforma, pipeline completo, catálogo de publicaciones o personalización global solicitada. |
| Taller | Diagnóstico de hardware/conectividad, consulta segura de dispositivo, extracción de APK, control de riesgo, compilación y bitácora de reparaciones | Hay interfaz y diagnósticos limitados. Quedan pendientes pruebas de sensores/GPS/radio, flujos de reparación y bitácora; acciones privilegiadas requieren soporte real y confirmación. |
| Seguridad | Estado y alertas de red/APN/VPN/DNS/USB, monitor y controles autorizados del dispositivo propio | Actualmente solo observabilidad/auditoría. No se deben etiquetar perfiles, VPN, antirrastreo ni protecciones de radio como activos hasta tener integración real del sistema y verificación en el dispositivo. |
| Sistema | Inventario/búsqueda de apps, permisos y acciones con riesgo; APK; memoria/rendimiento/alertas | Actualmente ofrece automatizaciones locales. La administración de Android y métricas solicitadas siguen pendientes de APIs/permisos compatibles. |
| Archivos | Raíz compartida Android y Workspace; navegación y operaciones de archivo; bóveda e importación por tipo; limpieza sin pérdida | Ya crea carpetas, copia, mueve, renombra, comparte desde el navegador y elimina con confirmación dentro de la raíz configurada. Faltan selector Android/Workspace, Vault e importación por tipo. |
| MCP · Skills · Tools | Un catálogo combinado con origen/estado/alcance, playbooks y ejecución confirmada mediante el `termux-mcp` existente | Existe el catálogo y cliente de solo lectura. Falta comprobar protocolo/auth con la instalación real y completar ejecución con confirmación sin duplicar el servidor. |

El estado ejecutable y la guía de validación están en [`../../ESTADO.md`](../../ESTADO.md). Marcar una fila como terminada exige implementar la función, enlazarla desde su interfaz y verificar sus resultados; una ruta declarada o una maqueta no bastan.

## Arquitectura y servicios

| Módulo | Puerto | Estado de implementación |
|---|---:|---|
| Taller | 4442 | Interfaz de diagnóstico de solo lectura |
| Studio | 4443 | Proyectos Android, estructura y compilación Gradle |
| Inferencia | 4444 | API local GGUF y nueva interfaz de selección/carga de modelos |
| Chat Infinity | 4445 | Chat principal, RAG, memoria, autoevaluación y Constructor |
| Media | 4447 | Generación/edición de imagen y vídeo, visión y aprendizaje por feedback |
| Seguridad | 4448 | Nueva interfaz de observabilidad, auditoría y estado de servicios |
| Sistema | 4449 | Nueva interfaz para automatizaciones con confirmación en tareas destructivas |
| Archivos | 4450 | Nuevo explorador, vista previa y descarga dentro de una raíz permitida |
| MCP · Skills · Tools | 4451 | Catálogo de herramientas MCP y skills |
| llama-server interno | 4452 | Backend privado del motor de inferencia cuando se usa el ejecutable nativo |
| Memoria · RAG | 4453 | Nueva interfaz para consultar, guardar y listar memoria local |
| Portal / catálogo | 3333 | Catálogo de aplicaciones; su acceso visual se mantiene desde Studio |
| Termux MCP externo | 8080 | Dependencia externa; Infinity no la administra ni la modifica |

## Integración transversal de Infinity

- Widget contextual de Infinity integrado en Studio, Taller, Media, Inferencia, Memoria, Seguridad, Sistema, Archivos, MCP, Portal y Caja de herramientas.
- El widget identifica el módulo y la página desde donde se abre.
- Para solicitudes de construcción, consulta el contexto local del Constructor.
- Los parches se presentan para revisión; la aplicación exige confirmación explícita.
- El Constructor valida rutas y tipos de archivo, analiza Python/JSON/JavaScript/Shell cuando corresponde, limita el número y tamaño de cambios, y publica en `main` si el repositorio local está limpio y la conexión SSH funciona.
- Las solicitudes de crear imágenes o vídeo no se confunden con solicitudes de construir software.

## Avance nuevo · Motor Cognitivo, Studio y Taller

- cognitive_engine.py: motor persistente SQLite con inventario de archivos, hashes, extracción de símbolos Python/JS, imports, relaciones, registro de decisiones y escaneos.
- API del motor publicada en Chat Infinity: /cognitive/status, /cognitive/scan, /cognitive/graph y /cognitive/memory/*.
- Integración GitHub preparada para irwinkadafireynavillalon/infinity/main: consulta de commits y archivos modificados, registro del último SHA y webhook opcional con firma HMAC.
- Sincronización del clon local mediante endpoint explícito y confirmación: solo main, remoto esperado, árbol limpio y git pull --ff-only; después reconstruye el índice. No hace pull automático.
- Studio consulta GitHub automáticamente cada 5 minutos mientras su interfaz permanece abierta; el pull al clon local sigue siendo una acción separada y confirmada.
- Las instrucciones del Constructor y los cambios aplicados se registran en memoria persistente con redacción de patrones de credenciales; un fallo de memoria queda indicado en la respuesta, no se oculta.
- Se corrigieron los patrones de error silenciado detectados en instaladores, utilidades y scripts heredados; los flujos destructivos de desbloqueo/flasheo se dejaron en modo diagnóstico o deshabilitados. CI incorpora un bloqueo para patrones de supresión.
- OAuth Device Flow solicita repo read:user; una autorización previa que solo tuviera read:user debe volver a autorizarse.
- `install-termux.sh`: se simplificó la detección de herramientas opcionales para evitar una asignación dentro de la condición `if`; la comprobación de sintaxis Bash local pasó.
- Studio (4443): catálogo de funciones y referencias KDF-STUDIO-TOOLS/KDF-Tools/studio-ao-imagen; creación y compilación Android; explorador de archivos y editor con confirmación, validación de sintaxis compatible y respaldo previo.
- Taller (4442): catálogo KDF-Tools, diagnóstico ADB/Fastboot/USB, consulta de modelo/Android/batería/almacenamiento y listado de aplicaciones de usuario. Las nuevas consultas son de solo lectura.
- Los scripts antiguos de desbloqueo, EDL, flasheo, borrado y deshabilitación masiva no se exponen como acciones ejecutables; algunos se convirtieron en diagnósticos de solo lectura o se deshabilitaron.
- CI ahora comprueba sintaxis Python del motor, module-assistant.js, todos los scripts Bash y patrones de errores silenciados.
- Validación pendiente: las ejecuciones recientes de GitHub Actions fallan en el job antes de publicar pasos o logs (sin runner asignado); por tanto, no constituyen una validación de código. La copia actual de `install-termux.sh` pasó `bash -n` en una comprobación local, pero no se ha ejecutado en Android/Termux. La API de Inferencia tampoco se ha validado todavía en runtime.

## Avance de Inferencia · 2026-12-04

- Se corrigió el enrutamiento duplicado de `/`: ahora sirve el panel web de Inferencia; la información JSON de la API está en `/api`.
- Se renovó el panel 4444 con diseño adaptable a móvil/escritorio, estado del motor, biblioteca GGUF, acción de carga y enlaces locales a Chat, Studio y Memoria.
- El endpoint `/health` ahora distingue backend disponible de modelo realmente cargado e informa backend activo, puerto interno, tiempo activo y estado del proceso.
- El registro declara ambos backends admitidos: `llama-server` nativo y `llama-cpp-python`; en Termux se mantiene el uso del binario nativo cuando no existe la biblioteca Python.
- Estado de verificación: cambios confirmados en GitHub `main`; falta validar sintaxis y ejecución real en Termux. No se declara el motor probado ni el rendimiento mejorado por este cambio.

## Gestión de servicios

- `service_manager start-core`: inicia Inferencia, Chat Infinity y el catálogo MCP.
- `service_manager start-modules`: inicia Taller, Studio, Media, Seguridad, Sistema, Archivos, Memoria y Portal.
- `service_manager stop-modules`: detiene los módulos administrados.
- El instalador de Termux prepara las dependencias nativas y Python, inicia los servicios principales y después intenta iniciar las interfaces de todos los módulos.
- NumPy y Pillow se conservan como paquetes nativos en Termux; en plataformas de escritorio se instalan desde Python junto con psutil.

## Pendiente de validación en el dispositivo

1. Actualizar el clon local y compilar todos los módulos Python y los scripts JavaScript.
2. Iniciar todos los servicios y confirmar sus endpoints de salud.
3. Confirmar que el motor carga un modelo conversacional GGUF y que el widget responde en cada módulo.
4. Confirmar el flujo del Constructor de extremo a extremo: contexto, parche propuesto, confirmación, validación y publicación en GitHub.
5. Verificar la selección de carpeta compartida de Android y permisos de almacenamiento para Archivos.
6. Verificar dependencias y proveedores reales de Media para imagen, vídeo y visión.
7. Verificar permisos de micrófono, WebSockets, grabación, transcripción y reproducción por bocina.
8. Validar instalación y comportamiento en Android/Termux, Windows, Linux, macOS, tabletas y teléfonos.

## Límites actuales que no deben ocultarse

- Seguridad ofrece observabilidad y auditoría; no es todavía un sistema integral de protección, antivirus o firewall.
- Archivos es de solo lectura en esta primera versión: no elimina ni sobrescribe archivos.
- Taller mantiene las operaciones de flasheo, desbloqueo y borrado deshabilitadas.
- Sistema ejecuta las automatizaciones declaradas; la limpieza de archivos requiere confirmación.
- La presencia de una interfaz o de un endpoint no significa que el servicio haya sido probado en todos los dispositivos.
- El Constructor solo puede aplicar cambios que superen sus validaciones y que el repositorio local esté en `main`, sin cambios pendientes, con el remoto esperado y SSH operativo.


## Infinity Engine autónomo · actualización 2026-12-04

- Se agregó `inference/native_engine.py`: prioridad a `llama-cpp-python` residente; segundo backend `llama-cli` nativo, sin servidor HTTP secundario ni puerto 4452; `llama-server` residente se prioriza cuando está disponible; `llama-cpp-python` y `llama-cli` quedan como alternativas automáticas.
- La API OpenAI-compatible de Infinity permanece en 4444. El modo `llama-cli` usa plantillas de prompt para Llama 3, Qwen y Gemma, admite respuesta normal y SSE, y mantiene los GGUF en el directorio de modelos registrado.
- El modo `llama-cli` es un puente nativo controlado por Infinity, pero inicia un proceso y vuelve a cargar el modelo por petición. No se debe confundir con inferencia residente dentro del proceso Python. La meta de motor residente requiere `llama-cpp-python` compatible o un binding nativo C/C++/JNI integrado.
- El instalador Termux incluye el paquete oficial `llama-cpp` y detecta `llama-cli`; no compila una toolchain pesada automáticamente. El modelo existente no se elimina ni se vuelve a descargar si ya está presente.
- Se añadió `inference/smoke_test_termux.sh` para comprobar en el Android real el servicio 4444, la detección de GGUF y una generación efectiva por API.
- CI incluye pruebas unitarias de plantillas/comando y validación de sintaxis del motor y del smoke test.
- Estado de pruebas: los workflows disparados por estos commits siguen fallando antes de asignar runner (`runner_id=0`, `steps=[]`). Por tanto, CI no ha ejecutado las pruebas y todavía no se declara validación aprobada.
- Estado Android: no hay una sesión Android/Termux remota conectada a esta conversación; el smoke test está preparado, pero todavía debe ejecutarse en el teléfono para confirmar que `llama-cli` instalado acepta los argumentos, carga el GGUF y genera texto.
- No retirar ni borrar el binario `llama-server` del dispositivo hasta que la prueba real confirme el backend nativo alternativo.
## Infinity Local AI Engine · implementación 2026-12-06

- Se conserva el servicio de inferencia registrado en 4444, el catálogo MCP 4451, el gestor de servicios y el registro actual de modelos.
- Se incorpora contrato `BackendAdapter` con adaptadores opcionales llama-server, llama-cpp-python, llama-cli y ONNX Runtime GenAI; el formato GGUF no se trata como motor.
- `InfinityEngine` selecciona modelo/backend, aplica reglas por tarea/complejidad y estimación de RAM, limita el contexto, expone recursos, sesiones volátiles y caché determinista.
- `python -m modulos.Infinity` agrega administración de servidor, modelos, backends, sesiones, descarga explícita y ejecución directa.
- El servidor 4444 conserva el contrato OpenAI y SSE y suma administración, sesiones y diagnósticos. El servicio 4451 suma JSON-RPC MCP Streamable HTTP y expone recursos de estado/modelos/memoria a través de la API ya existente.
- La API de Inferencia suma una fachada de capacidades para voz, transcripción, imágenes y visión; reutiliza los servicios Infinity Voice y Media. SmolVLM produjo respuesta local con `llama-mtmd-cli` después de aislar el `LD_LIBRARY_PATH` del entorno anfitrión y usar su template de chat.
- No se tocaron esquemas, datos ni credenciales de memoria/Supabase; tampoco se agregaron paquetes ni se inició otro servicio.
- Refutador: sintaxis aprobada para los 15 archivos Python del engine, CLI, adaptadores, API y MCP; `git diff --check` pasó. Pasaron 93 pruebas en las suites de Infinity/inferencia/MCP. Hay una advertencia de compatibilidad Starlette/httpx del entorno de pruebas, sin fallos asociados. El proceso de inferencia activo no se reinició para conservar conexiones; el código nuevo requiere una ventana de reinicio para cargarse en dicho proceso.

# Alpha CyberLab independiente

Alpha quedó desacoplado de Infinity y no forma parte de sus servicios, herramientas ni rutas.
