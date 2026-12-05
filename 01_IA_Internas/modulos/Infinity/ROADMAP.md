# Infinity · Hoja de ruta viva

Última actualización: 2026-12-05  
Rama de trabajo: `main`  
Regla: no declarar una función como verificada hasta comprobarla en el dispositivo o entorno donde se ejecuta.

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
| Archivos | 4450 | Explorador con vista previa, descarga y operaciones confirmadas dentro de una raíz permitida |
| MCP · Skills · Tools | 4451 | Catálogo de herramientas MCP y skills |
| Terminal local compartida | 4454 | Consola local con sesiones, historial, directorio persistente y detección del toolchain |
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

- `service_manager start-core`: inicia Inferencia, Chat Infinity, el catálogo MCP y la Terminal local compartida.
- `service_manager start-modules`: inicia Taller, Studio, Media, Seguridad, Sistema, Archivos, Memoria y Portal. Terminal se inicia como servicio del núcleo, no como servidor MCP.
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
- Archivos permite crear carpetas, copiar, mover, renombrar y eliminar con confirmación; permite escribir texto con respaldo antes de reemplazar. Sigue limitado a la raíz autorizada y no tiene acceso irrestricto a Android.
- Taller mantiene las operaciones de flasheo, desbloqueo y borrado deshabilitadas.
- Sistema ejecuta las automatizaciones declaradas; la limpieza de archivos requiere confirmación.
- La presencia de una interfaz o de un endpoint no significa que el servicio haya sido probado en todos los dispositivos.
- El Constructor solo puede aplicar cambios que superen sus validaciones y que el repositorio local esté en `main`, sin cambios pendientes, con el remoto esperado y SSH operativo.


## Infinity Engine autónomo · actualización 2026-12-04

- Se agregó `inference/native_engine.py`: prioridad a `llama-cpp-python` residente; segundo backend `llama-cli` nativo, sin servidor HTTP secundario ni puerto 4452; `llama-server` queda desactivado por defecto y solo puede habilitarse explícitamente con `INFINITY_ALLOW_LEGACY_LLAMA_SERVER=1`.
- La API OpenAI-compatible de Infinity permanece en 4444. El modo `llama-cli` usa plantillas de prompt para Llama 3, Qwen y Gemma, admite respuesta normal y SSE, y mantiene los GGUF en el directorio de modelos registrado.
- El modo `llama-cli` es un puente nativo controlado por Infinity, pero inicia un proceso y vuelve a cargar el modelo por petición. No se debe confundir con inferencia residente dentro del proceso Python. La meta de motor residente requiere `llama-cpp-python` compatible o un binding nativo C/C++/JNI integrado.
- El instalador Termux incluye el paquete oficial `llama-cpp` y detecta `llama-cli`; no compila una toolchain pesada automáticamente. El modelo existente no se elimina ni se vuelve a descargar si ya está presente.
- Se añadió `inference/smoke_test_termux.sh` para comprobar en el Android real el servicio 4444, la detección de GGUF y una generación efectiva por API.
- CI incluye pruebas unitarias de plantillas/comando y validación de sintaxis del motor y del smoke test.
- Estado de pruebas: los workflows disparados por estos commits siguen fallando antes de asignar runner (`runner_id=0`, `steps=[]`). Por tanto, CI no ha ejecutado las pruebas y todavía no se declara validación aprobada.
- Estado Android: no hay una sesión Android/Termux remota conectada a esta conversación; el smoke test está preparado, pero todavía debe ejecutarse en el teléfono para confirmar que `llama-cli` instalado acepta los argumentos, carga el GGUF y genera texto.
- No retirar ni borrar el binario `llama-server` del dispositivo hasta que la prueba real confirme el backend nativo alternativo.


## Nueva etapa · Inventario, caché y evidencias · 2026-12-04

- Se añadió un inventario dinámico de módulos y herramientas que inspecciona las carpetas de cada módulo sin importar ni ejecutar scripts.
- Studio (4443) y Taller (4442) exponen `/capabilities` y `/offline-cache`; Infinity central expone `/capabilities/inventory`, `/offline/cache` y `/tasks/{task_id}/evidence`.
- La caché offline usa cuotas independientes predeterminadas de 200 MiB por carpeta módulo/categoría. El almacenamiento está implementado; los gestores de modelos y recursos todavía deben conectarse a ella para precargar y administrar contenido offline.
- El supervisor registra eventos de tarea y refutación en una bitácora privada con hashes e inspección de integridad.
- El endpoint `/constructor/apply` ya ejecuta los cambios mediante el supervisor, registra hashes de los archivos cambiados y solo marca la tarea como completada si verifica rama `main`, coincidencia del commit, archivos existentes y push confirmado a GitHub. Un push pendiente o evidencia insuficiente escala a `needs_attention`.
- La autonomía genérica de todas las herramientas desde el chat sigue pendiente: este paso conecta el Constructor y las APIs de evidencia, pero no afirma que cada módulo tenga todavía un ejecutor autónomo.
- Se corrigió el workflow para validar el conjunto de capacidades requerido sin fijar un total obsoleto. No hay todavía un resultado de CI asociado al commit de esta etapa; se debe revisar la disponibilidad de runners antes de declarar la suite aprobada.


## Runtime inicial de herramientas del agente · 2026-12-04

- Se añadió `agent_runtime.py` con adaptadores allowlisted para inventario, estado de servicios, caché offline, búsqueda/lectura acotada de workspace, memoria, contexto del Constructor, entorno/proyectos/creación/compilación de Studio, diagnóstico/catálogo/detalles de Taller y listado de automatizaciones.
- Cada invocación se envuelve en el supervisor, registra evidencia SHA-256 y devuelve estado, intentos, hallazgos e integridad.
- Chat Infinity ahora detecta intenciones inequívocas de solo lectura para diagnóstico, inventario, estado de servicios, caché, entorno/proyectos, automatizaciones, búsqueda en workspace y memoria; ejecuta la herramienta y pasa su resultado real al modelo.
- API nueva: `GET /agent/tools`, `POST /agent/execute` y `GET /tasks/{task_id}/evidence`.
- No se ejecuta shell arbitrario ni scripts descubiertos. La creación/compilación Android está disponible como herramienta explícita, no se activa por coincidencias ambiguas.
- Pendiente: expandir adaptadores a todas las funciones útiles de los repositorios fuente, integrar el planificador multi-paso del modelo, conectar el runtime a WebSockets/tareas persistentes y verificar cada flujo en los entornos reales.


- Se añadieron patrones explícitos para crear un proyecto Android nuevo, compilar un proyecto nombrado, leer un archivo solicitado y preparar contexto del Constructor. No se infiere un nombre ni se dispara una escritura ante peticiones ambiguas.

- El refutador de herramientas añade comprobaciones deterministas por capacidad: integridad de lectura, catálogo/estado, estructura de proyecto Android y archivo APK real no vacío con SHA-256. La evidencia se adjunta a la misma tarea supervisada.


## Inventario completo de Estudios y Taller · 2026-12-04

- Studio `/tool-catalog` ahora enumera funciones del ViewModel Android, componentes Compose y servicio foreground, distinguiendo APIs disponibles de adaptadores pendientes y funciones restringidas.
- Taller `/tool-catalog` ahora enumera operaciones de KDF-Tools, protocolos, motores de seguridad, optimización, GSM, StressLab y licencias, con estados disponible/restringido/referencia/bloqueado.
- Se documentaron hallazgos de seguridad del código fuente: credencial IA embebida, bóveda XOR, secreto maestro por defecto, Auto-Healer con rutas/puertos fijos y ejecución arbitraria. No se trasladan a Infinity.
- Las capacidades de flasheo, bypass, alteración de IMEI, root y estrés quedan catalogadas pero no ejecutables automáticamente.


- El catálogo de Taller incluye ahora el índice de scripts KDF-Tools, además de las operaciones y motores de origen, con destino y estado explícitos.
- Se documentó el mapa de rutas de la app fuente hacia Infinity (Taller, Studio, Sistema, Seguridad, Media, Archivos, MCP, Voz y Finanzas), evitando duplicar un segundo servidor Flask.
- Se identificó una credencial de proveedor IA embebida en el repositorio público KDF-Tools; no se copió. Debe rotarse. La bóveda XOR y el secreto maestro heredado quedan bloqueados.


## Registro y selección de modelos · 2026-12-04

- Se centralizó el perfilado de GGUF en `model_registry.py`: chat general (Llama 3.2 1B), operaciones/herramientas (Qwen 2.5 1.5B), programación (Qwen Coder 1.5B), análisis/investigación (Gemma 2 2B), visión (SmolVLM + mmproj), mejora de prompts Flux y embeddings multilingües.
- El servidor de inferencia rechaza modelos de visión, embeddings, proyectores y modelos no verificados cuando se solicitan como chat.
- Gemma 3 270M se conserva pero queda en cuarentena por el error de lectura de pesos; IA-LuX queda no seleccionable hasta verificar formato/tokenizer.
- El runtime ofrece `models.catalog` y `models.recommend`; el chat detecta preguntas claras sobre modelos y pasa el inventario real al modelo.


## Cola persistente y tareas en segundo plano · 2026-12-04

- Se añadió cola SQLite persistente con worker en segundo plano, estados, resultados y recuperación segura tras reinicio. Una tarea interrumpida se marca `needs_attention` y no se repite automáticamente.
- API nueva: `POST /agent/tasks`, `GET /agent/tasks`, `GET /agent/tasks/{task_id}`, `POST /agent/tasks/{task_id}/cancel` y `GET /agent/tasks/health`.
- WebSocket `/ws/tasks` transmite cambios de estado.
- Chat Infinity encola creación de proyectos Android y compilaciones APK solicitadas explícitamente; las consultas rápidas siguen usando ejecución supervisada directa.
- Límite: el worker funciona mientras el proceso del servidor está vivo. La cola conserva el estado si Android termina Termux, pero no garantiza que la tarea siga ejecutándose; falta conectar el servicio foreground Android y el mecanismo de arranque/continuidad.


## Aprendizaje operativo · 2026-12-04

- Se añadió `learning_store.py` con métricas SQLite privadas de éxito/fallo y latencia por herramienta.
- El runtime registra el resultado de cada ejecución supervisada y ofrece `learning.stats` para consultar fiabilidad.
- No guarda prompts ni contenido de usuario, y no modifica pesos de modelos ni código automáticamente. Es aprendizaje operativo auditable, no entrenamiento de modelos.

- El runtime ya permite copiar archivos locales no sensibles a la caché offline por módulo/categoría y volver a leerlos; verifica tamaño y SHA-256. Se mantiene la cuota independiente de 200 MiB por carpeta.


- Se registraron en el núcleo de capacidades y catálogo de extensiones los nuevos subsistemas: runtime de herramientas, supervisor, evidencias, caché offline, aprendizaje operativo, cola persistente y registro de modelos. El orquestador puede descubrirlos y planificar hacia ellos.


## Media e inventario AST · 2026-12-04

- El inventario ahora extrae rutas FastAPI de `server.py` y `Servidor/ui/app.py` mediante AST sin ejecutar/importar los servidores; incluye rutas de servicios anidados como inferencia.
- Media expone `/capabilities` y `/offline-cache`, además de proveedores y perfil de aprendizaje.
- Runtime de Infinity incorpora proveedores Media, generación/edición/análisis de imagen y generación/edición de vídeo. Los archivos de salida se verifican y se registran con SHA-256.
- Chat reconoce solicitudes explícitas de generación de imagen y vídeo y las pasa al módulo Media.

- La cola persistente también recibe generación/edición/análisis de imagen y generación/edición de vídeo del módulo Media, además de proyectos Android y compilaciones APK.

- Se agregó `WS /ws/voice` para recibir audio en fragmentos de hasta 25 MiB y transcribirlo localmente; la interfaz ahora lo utiliza y conserva fallback HTTP. La reproducción TTS existente se mantiene.
- Los permisos de micrófono siguen bajo consentimiento del navegador/Android; el WebSocket no los concede ni los evita. La integración nativa de WebView y servicio foreground queda pendiente para APK.


## Endpoints comunes de módulos · 2026-12-04

- Archivos, Memoria, Seguridad y Sistema exponen inventario de capacidades/herramientas y estado de caché offline.
- Seguridad conserva su endpoint `/capabilities` de postura de seguridad y añade `/tool-inventory` para no romper el contrato existente.
- Studio, Taller y Media ya exponen catálogo de herramientas y caché. El núcleo Servidor conserva el inventario global.


## Constructor autónomo y sincronización segura · 2026-12-04

- El Constructor sincroniza `origin/main` mediante fast-forward antes de aplicar parches; si hay commits locales no publicados, divergencia o cambios sin guardar, se detiene sin mezclarlos.
- La validación de contenido rechaza secretos y asignaciones de credenciales, además de validar sintaxis.
- La interfaz de asistencia modular ya no solicita confirmación repetitiva para cada parche rutinario validado; muestra el commit y evidencia o el motivo de detención.


## Módulo Estudios desde LinguaFlow · 2026-12-04

- Se creó `Estudios` como módulo separado de Studio y Taller, con servicio dedicado en 4446.
- Tutor local conectado a Inferencia 4444; sesiones, notas y reglas persistidas en SQLite; progreso, planes, modelos y caché offline.
- Se integraron reglas de recuperación activa, repetición espaciada, ejemplos y técnica Feynman.
- Dictado y lectura de voz usan capacidades nativas del navegador; el APK/WebView aún requiere declarar y conceder permisos Android.
- La bóveda heredada y la función de camuflaje de LinguaFlow quedan restringidas/referenciales hasta auditoría; no se copia código inseguro ni se ocultan procesos.
- El orquestador y AgentToolRuntime pueden iniciar Estudios bajo demanda y ejecutar tutor, sesiones, reglas y progreso.


## Integración de fuentes Android y voz · 2026-12-04

- Sistema expone el mapa de funciones de Launcher-KDF y Laucher-LuX: asistente flotante, HUD, gestos, Termux API, watchdog, persistencia, aceleración y evolución autónoma. Las funciones nativas no se declaran portadas hasta integrarlas en APK.
- Seguridad expone DeviceShieldManager, KdfDeviceGuard y RiskScannerDialog como referencias auditables, sin fingir que el servidor puede aplicar permisos Android.
- Servidor publica `/voice/capabilities`; AgentToolRuntime incorpora `voice.capabilities` y `voice.transcribe`. Se conserva el permiso de micrófono del navegador/Android.


## Infinity como cerebro maestro y planificador multietapa · 2026-12-04

- Se establece como arquitectura canónica un único cerebro Infinity; los repositorios y proyectos anteriores son fuentes de componentes, no aplicaciones competidoras.
- AgentToolRuntime incorpora `agent.autonomous_task`: el modelo local propone un plan JSON limitado a seis pasos; el runtime valida cada herramienta y sus argumentos contra el allowlist, ejecuta cada paso con supervisor independiente y conserva evidencia por paso.
- El chat deriva encargos de construcción, integración, modificación y reparación a la cola SQLite persistente. Los estados se publican por `/ws/tasks`; las tareas interrumpidas no se repiten a ciegas.
- Se amplió el runtime para exponer el catálogo y las operaciones de lectura/escritura con respaldo de Studio, además de los inventarios y diagnósticos reales de Taller.
- KDF-Studio Android apunta a Infinity 4445 y al motor 4444, incorpora WebSockets de tareas/voz y un servicio foreground de monitorización. La APK no se declara compilada ni probada hasta ejecutar Gradle con SDK y probar en el dispositivo.


## Avance directo en main · Terminal y módulos · 2026-12-05

- Terminal local compartida registrada como servicio FastAPI en 4454. Se inicia junto al núcleo; no crea un segundo MCP y deja intacto termux-mcp externo en 8080.
- La Terminal web mantiene identificador de sesión, carpeta de trabajo e historial local; ejecuta comandos explícitos con el usuario que inició Infinity, limita el directorio de trabajo a las raíces autorizadas y detecta Python, Node, Java/Kotlin, Gradle, Android SDK, ADB/Fastboot, compiladores y multimedia. No es todavía un PTY interactivo ni conserva variables de shell entre comandos.
- El asistente flotante de los módulos incluye acceso directo a la misma Terminal local.
- Se eliminó la tabla duplicada de puertos en `Terminal/terminal.py`; el estado y los comandos de servicio usan el registro central.
- Archivos (4450) incorpora rutas de API confirmadas para crear carpetas, renombrar, copiar, mover, eliminar y escribir texto con respaldo previo. Se rechazan rutas fuera de la raíz y enlaces simbólicos en las operaciones destructivas. La UI expone crear, renombrar, copiar, mover y eliminar.
- Sistema (4449) incorpora lectura real de memoria/swap desde `/proc`, almacenamiento del usuario, batería mediante Termux:API cuando está instalada e inventario de paquetes mediante ADB autorizado. No simula métricas ni afirma listar aplicaciones cuando no hay acceso.
- Taller (4442) amplía su diagnóstico de solo lectura con comandos Termux:API para estado de batería, información de cámaras, sensores, Wi-Fi y red celular. Ubicación y grabación no se activan automáticamente.
- Seguridad (4448) añade auditoría de interfaces, rutas, DNS de Android, modo DNS privado, interfaz VPN detectada y conexión Wi-Fi cuando el sistema la expone. Sigue siendo monitor/auditor de lectura, no firewall ni garantía anti-rastreo.
- El instalador Termux incorpora JDK 21, Gradle, Android SDK, Android Tools, ADB/Fastboot, apksigner, D8, zipalign y GitHub CLI. El entorno expone ANDROID_HOME, ANDROID_SDK_ROOT, JAVA_HOME y build-tools nativos de Termux. La disponibilidad real depende del repositorio Termux, ABI, almacenamiento y permisos.
- Validación externa: GitHub Actions creó ejecuciones para estos commits, pero el job termina antes de asignar runner (`runner_id=0`, sin pasos ejecutados). No cuenta como prueba de sintaxis ni de runtime. Sigue pendiente iniciar los servicios en el teléfono y comprobar las APIs con las herramientas instaladas.


## Corrección del Centro IA / Constructor · 2026-12-05

- Se incorporó `Memoria/vector_store/store.py`: almacenamiento vectorial local SQLite, sin servidor adicional, credenciales ni configuración externa. Guarda embeddings y metadatos, permite búsqueda por similitud coseno, listado y estadísticas.
- Se añadieron pruebas unitarias de inserción, actualización, similitud, dimensiones incompatibles y validación de vectores.
- Se corrigió la causa estructural que impedía importar el vector store desde la aplicación principal: el módulo era importado por `Servidor/ui/app.py` pero no existía en el árbol rastreado de `main`.
- `/orchestrator/status` ahora devuelve un diagnóstico estructurado incluso si falla el inventario dinámico, el modelo de embeddings, la base vectorial o la memoria. Un subsistema degradado ya no debe tumbar todo el panel.
- `/rag/stats` informa por separado disponibilidad y errores de vector store y memoria.
- El panel web ahora lee el cuerpo HTTP antes de interpretarlo como JSON. Si el servidor devuelve texto como `Internal Server Error`, muestra el código y un fragmento útil en lugar del error secundario `Unexpected token`.
- Studio ya incorpora creación de proyectos web/PWA con Vite + React 19 + TypeScript + Tailwind y exportación ZIP segura. Se corrigió la expresión JSX del nombre generado y la limpieza del ZIP temporal tras descargar.
- El Constructor conserva el clon local como destino de escritura versionada en `main`; la disponibilidad de MCP 8080 es opcional para descubrir herramientas y no bloquea el contexto local.
- Pendiente de validación física: iniciar Infinity en Termux, consultar `/health`, `/orchestrator/status`, `/rag/stats`, abrir el panel y probar indexación/búsqueda. GitHub Actions no ha asignado runner a las ejecuciones recientes, por lo que no se afirma que las pruebas hayan corrido en CI.


## Studio y toolchain Termux · 2026-12-05 (continuación)

- Studio Android ya no fuerza `--offline`: Gradle puede resolver automáticamente plugins y dependencias la primera vez. En Termux se exportan las rutas JDK/SDK detectadas, se prioriza AAPT2 nativo y se limita el heap a 1536 MiB + 512 MiB de metaspace.
- El generador Android crea `gradle.properties` con `android.aapt2FromMavenOverride` cuando detecta Termux y el binario nativo. El constructor de proyectos admite objetivo APK Debug o AAB Release; el AAB queda sin firma de publicación hasta que exista una configuración de firma autorizada.
- Studio Web/PWA tiene endpoint de compilación que instala dependencias npm y ejecuta el script `build`; la interfaz expone el flujo de crear, compilar y exportar ZIP.
- El instalador y bootstrap Termux incorporan paquetes nativos `aapt`, `aapt2` y `aidl`, además de JDK 21, Gradle, SDK, ADB/Fastboot, D8, apksigner y zipalign. La Terminal y el inspector detectan también herramientas Java de firma e inspección.
- El catálogo MCP muestra disponibilidad real y permite invocar herramientas externas de termux-mcp desde su interfaz. Toda herramienta sin anotación explícita `readOnlyHint=true` requiere confirmación; el servidor externo 8080 sigue sin ser administrado por Infinity.
- La Terminal compartida 4454 mantiene sesiones, directorio de trabajo e historial persistente. Cada comando se ejecuta en un proceso shell nuevo: aún no es un PTY interactivo persistente con procesos de larga duración ni variables shell conservadas entre comandos.


## Terminal compartida · editor integrado · 2026-12-05

- Terminal 4454 añade explorador local con las mismas raíces autorizadas (workspace, HOME y almacenamiento compartido disponible), vista de texto hasta 500 KB y guardado atómico con respaldo `.bak`.
- Las operaciones de lectura/escritura verifican rutas dentro de las raíces permitidas, rechazan enlaces simbólicos como destino y exigen confirmación antes de guardar.
- La interfaz de Terminal integra consola, detección de toolchain, historial y editor rápido en una misma pantalla. Los módulos pueden abrir el mismo servicio 4454 desde el asistente contextual.


## Toolchain nativo Android · 2026-12-05 (continuación)

- El instalador también prepara `clang`, `cmake`, `ninja`, `make`, `pkg-config` y `ndk-sysroot` para compilación C/C++ y componentes nativos. La disponibilidad de NDK completo y `ndk-build` se detecta aparte; no se declara instalado si solo existe el sysroot.

## RAG y observabilidad robustos · 2026-12-05

- La memoria textual FTS5 ahora actualiza un documento por ID en lugar de insertar duplicados. Reindexar documentación o repetir una ingestión mantiene una sola entrada y refresca su contenido.
- Se añadieron pruebas para indexación idempotente, actualización del contenido y rechazo de IDs/contenidos vacíos.
- El endpoint /observability aísla fallos de métricas, modelo LLM, embeddings, vector store y memoria; devuelve estado parcial y diagnósticos en vez de convertir un fallo secundario en HTTP 500.
- /rag/query limita top_k a 1–100 y responde con error de validación cuando el parámetro no es un entero válido.
- La validación automatizada sigue pendiente de runner: las ejecuciones observadas terminan con runner_id=0 y sin pasos. No se declaran pruebas ejecutadas ni validación en el teléfono.

## Administración segura de aplicaciones · 2026-12-05

- Sistema (4449) permite desinstalar una aplicación de usuario mediante ADB autorizado, con confirmación explícita y verificación previa contra la lista `pm list packages -3` del dispositivo seleccionado.
- La operación se limita a `pm uninstall --user 0`; no ofrece desinstalación de paquetes del sistema, desactivación de componentes críticos ni ejecución sobre un dispositivo no autorizado.
- La interfaz muestra la acción junto a cada aplicación de usuario y presenta el resultado de ADB; el inventario sigue siendo de solo lectura cuando no existe conexión autorizada.

## Endurecimiento de la interfaz de Memoria · 2026-12-05

- El panel de búsqueda de memoria ahora escapa los fragmentos FTS5 antes de insertarlos en la interfaz. El contenido guardado por usuarios ya no se interpreta como HTML al mostrar resultados.

## Límites de entrada para la base vectorial · 2026-12-05

- Vector store limita embeddings a 16,384 dimensiones, textos a 500,000 caracteres, IDs a 256 caracteres y metadatos a 64 KB para evitar entradas desproporcionadas.
- Se ampliaron las pruebas unitarias para cubrir los límites de dimensiones, texto y metadatos.

## Verificación de artefactos de Studio · 2026-12-05

- Tras compilar APK/AAB, Studio comprueba que el artefacto sea un ZIP íntegro antes de presentarlo como generado.
- Para APK ejecuta apksigner verify cuando la herramienta está disponible; si no existe, el estado de firma queda como desconocido en lugar de afirmarse sin evidencia. Un APK cuya verificación de firma falla se marca como artefacto inválido.
- Studio calcula SHA-256 del APK/AAB por bloques de 1 MiB para no cargar el archivo completo en memoria.

## Confirmación de automatizaciones destructivas · 2026-12-05

- El Centro IA solicita confirmación antes de ejecutar la limpieza de archivos multimedia antiguos y envía la aprobación explícita al backend. Las tareas de consulta e indexación conservan su flujo de solo lectura/escritura acotada.

## Sistema 4449 · Administrador Android y automatización transparente · 2026-12-05

- El inventario ADB ahora muestra por defecto todas las aplicaciones, con filtros para todas, sistema, usuario y deshabilitadas. Devuelve paquete, etiqueta si Android la expone, versión y estado de sistema/deshabilitada; el detalle se limita a 200 paquetes por respuesta para no bloquear la interfaz.
- Se añadió un administrador Android separado en `Sistema/apps_admin.py`: consulta permisos solicitados/concedidos, consulta AppOps, concede/revoca permisos runtime declarados, modifica una lista permitida de AppOps y abre las pantallas nativas de Android para accesos especiales.
- Accesos especiales contemplados: superposición, uso de aplicaciones, optimización de batería, instalación de fuentes desconocidas, acceso a todos los archivos, listeners de notificaciones y accesibilidad. Android conserva la decisión final en Ajustes para los permisos que requieren aprobación del usuario.
- Acciones ADB con confirmación: forzar detención, deshabilitar, habilitar y desinstalar para el usuario actual. También exporta APK base/splits en ZIP y usa Web Share cuando el navegador Android lo admite; si no, ofrece descarga para compartir desde el dispositivo.
- Para aplicaciones preinstaladas, `pm uninstall --user 0` las retira del usuario actual, pero no elimina físicamente su APK de la partición del sistema. No se simula root ni se promete acceso que ADB no conceda.
- Se protege un conjunto de componentes esenciales de Android (SystemUI, Ajustes, instalador, permisos, telefonía, proveedores críticos) contra deshabilitación/desinstalación desde esta interfaz.
- Tamaño APK, datos y caché se consultan con `du` cuando Android permite leerlos; si el sandbox lo impide, la respuesta informa que el dato no está disponible. Las etiquetas/iconos pueden quedar como nombre de paquete cuando Android no expone el nombre legible.
- El administrador necesita un dispositivo ADB autorizado. Si el ADB inalámbrico/USB no está conectado, las acciones administrativas quedan no disponibles; no se concede root ni se evade la autorización del dispositivo.

### Automatización y mantenimiento Termux

- Cada automatización tiene ahora endpoint de previsualización `/tasks/{id}/plan`; la interfaz muestra alcance y archivos/paquetes antes de ejecutar.
- La confirmación destructiva está vinculada a un hash del plan exacto. Si cambian los archivos o paquetes desde la previsualización, la tarea se detiene y exige revisar/confirmar el plan actualizado.
- Limpieza de Media enumera nombre, ruta, antigüedad y tamaño; opera solo sobre archivos regulares directamente dentro de `Media/outputs`, sin seguir enlaces ni recorrer subdirectorios. Limita cada ejecución a los primeros 300 elementos que mostró.
- Se añadieron auditoría de toolchain Termux y mantenimiento con `pkg update`, `pkg upgrade` e instalación de dependencias requeridas. La auditoría es de solo lectura; el mantenimiento completo exige confirmación y registra cada comando, código de salida, log y comprobación posterior.
- Se corrigió la ruta base usada por la indexación RAG para que resuelva el directorio del repositorio, en lugar de depender de una variable no definida.
- Los fallos de automatización se devuelven con tipo y detalle; no se reporta éxito cuando un comando termina con código distinto de cero.

### Memoria RAG · cuotas sin borrado automático

- La memoria textual conserva su cuota predeterminada de 200 MiB, configurable con `INFINITY_MEMORY_MAX_BYTES`. Al llenarse, rechaza nuevas escrituras con un mensaje explícito y conserva todos los documentos existentes; se eliminó la poda automática de la mitad de la memoria.
- La base vectorial tiene una cuota predeterminada independiente de 200 MiB, configurable con `INFINITY_VECTOR_MAX_BYTES`. Al llenarse rechaza nuevos registros sin borrar embeddings existentes.
- Se añadieron pruebas unitarias para verificar que ambas cuotas no eliminan registros existentes. Los límites por registro de dimensiones, texto y metadatos siguen vigentes.
- Validación pendiente: las modificaciones están guardadas en GitHub `main`, pero no hay confirmación de ejecución en Termux ni CI aprobado hasta que GitHub asigne un runner y ejecute pasos.

- La interfaz Sistema ya presenta botones directos de permisos, forzar detención, deshabilitar/habilitar, desinstalar, compartir y exportar APK; el detalle incluye acciones de permisos runtime, AppOps, tamaño de APK/datos/caché cuando ADB puede leerlos y accesos especiales nativos.
- Los cambios de permisos especiales que Android exige aprobar se abren en Ajustes del sistema; Infinity no simula la aprobación ni intenta eludir el diálogo del usuario.
- La confirmación de automatización está vinculada al hash del plan mostrado. Indexar RAG también solicita aprobación porque modifica las memorias.
- El Centro IA recibe estadísticas de cuota de memoria textual y base vectorial para mostrar espacio ocupado/disponible.
- La limpieza conserva un manifiesto de archivos (ruta, tamaño, inode y mtime de alta resolución) y elimina únicamente los elementos que siguen coincidiendo con lo que el usuario revisó; si un archivo cambió, se omite y se informa.
- La reparación Termux simula actualizaciones disponibles con apt-get antes de pedir confirmación. Tras refrescar índices vuelve a simular; si cambió la lista de paquetes, se detiene antes de actualizar/instalar y solicita revisar un plan nuevo.
- Se amplió la protección de componentes esenciales para impedir también forzar detención de SystemUI, Ajustes, telefonía y launchers OEM conocidos.
- El inventario de Sistema también añade filtro de aplicaciones ocultas a partir del estado de usuario que Android expone en `dumpsys package`; si el fabricante no publica ese estado, se conserva como desconocido/no detectado en vez de inventarlo.
- El listado se optimizó para consultar el volcado de paquetes una sola vez, en lugar de lanzar un proceso ADB por cada aplicación.
- El inventario de aplicaciones incorpora paginación (200 por bloque, botón «Cargar más») para no ocultar paquetes cuando el dispositivo supera el primer lote; se amplió el buffer de ADB para no truncar listados extensos.


## Integración transversal del runtime y MCP · 2026-12-05

- AgentToolRuntime amplía el allowlist con adaptadores directos para Seguridad (snapshot, red e inventario), Sistema (tareas, previsualización con token, recursos, aplicaciones y desinstalación limitada a apps de usuario) y Archivos (explorar, leer, crear carpetas, renombrar, copiar, mover, eliminar y escribir dentro de su raíz autorizada).
- Memoria/RAG expone estadísticas, documentos, guardado confirmado y metadatos de la base vectorial. Terminal expone inventario del entorno y exploración de archivos en solo lectura; no se publica ejecución de comandos arbitrarios mediante MCP.
- Portal añade consultas de catálogo, servicios, aplicaciones publicadas y soporte. Inferencia expone estado y catálogo de modelos sin cargar un modelo ni iniciar un servidor lateral.
- El catálogo MCP ahora presenta herramientas internas de Infinity como invocables, además de las herramientas externas de termux-mcp cuando el puerto 8080 está disponible. Las operaciones que escriben, eliminan, desinstalan, generan artefactos o ejecutan automatizaciones requieren confirmación; el planificador autónomo excluye esas herramientas y los reintentos de escrituras aprobadas se limitan a una sola ejecución.
- El monitor del Portal incorpora Estudios (4446) y Terminal compartida (4454), y muestra el servicio como Inferencia Infinity.
- Se añadieron pruebas al registro del runtime para comprobar los adaptadores de Seguridad, Sistema, Archivos, Memoria, Terminal, Portal e Inferencia y sus políticas de confirmación.
- Validación pendiente: las ejecuciones recientes de GitHub Actions siguen terminando antes de asignar un runner (sin pasos ni logs). Los tests añadidos no se declaran aprobados por CI. También falta verificar los servicios y permisos en Termux/Android; el estado del backend de Inferencia dependerá de una configuración compatible disponible y no se carga ningún modelo automáticamente.


- Registro maestro y catálogo de extensiones sincronizados: Portal y Terminal ahora aparecen como módulos nativos de Infinity con capacidades y carpetas raíz declaradas. El catálogo contiene 13 módulos nativos y el registro contiene 13 servicios.
- Cruce estructural del árbol actual de GitHub: 13 servicios con puertos únicos, 13 módulos con rutas existentes y 31 capacidades con propietarios/rutas reconocidos; no se encontraron referencias faltantes en esa revisión estática. Esto no sustituye la ejecución del auditor Python ni las pruebas en Android.
