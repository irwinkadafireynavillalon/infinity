# HISTORIAL MAESTRO — INFINITY + DEFINITY

> **DOCUMENTO VIVO Y FUENTE DE VERDAD DEL PROYECTO.**
> Aquí se conserva la especificación acordada, las decisiones, los cambios realizados, los resultados comprobados y los acuerdos de trabajo. Cada avance futuro debe agregarse con fecha, archivos afectados, motivo, pruebas y estado. No se deben borrar entradas históricas; las correcciones se agregan como nuevas entradas.

## 1. Objetivo principal

**Infinity es el único cerebro orquestador. Infinity y Definity se fusionan en un solo sistema cuyo nombre visible y producto final es INFINITY.** Definity deja de ser un cerebro/producto paralelo; sus capacidades útiles se integran en Infinity sin duplicar motores, servicios, catálogos ni interfaces.

Infinity coordina capacidades internas y módulos especializados. No se considera terminado por tener archivos o endpoints: cada capacidad debe estar conectada, responder con lógica real, informar su estado y manejar errores de forma clara.

## 2. Capacidades obligatorias del cerebro Infinity

Estas capacidades forman parte del núcleo orquestador y deben existir como funciones integradas, reutilizando los avances que ya hay:

1. **Modelos fundacionales:** inventario, selección y enrutamiento de modelos locales y remotos.
2. **Inferencia:** ejecución de modelos, streaming, selección por tarea y gestión de contexto.
3. **Agentes:** agentes especializados, coordinación, delegación y supervisión.
4. **RAG:** ingesta, recuperación, contexto y referencias a fuentes.
5. **Embeddings:** generación, indexación y consulta semántica.
6. **MCP:** cliente/catálogo único para herramientas y servidores MCP existentes.
7. **Observabilidad:** salud, eventos, latencia, errores, modelos activos y trazabilidad.
8. **Memoria:** memoria conversacional y persistente, preferencias y recuperación controlada.
9. **Automatización:** tareas, flujos, trabajos en segundo plano y ejecución con permisos.
10. **Base vectorial:** almacenamiento, consulta, mantenimiento y estadísticas de vectores.
11. **Programación:** análisis, escritura, revisión, reparación y compilación asistida.
12. **Búsqueda e investigación:** búsqueda local y externa, análisis y síntesis con fuentes.
13. **Diseño, edición y creación de imagen o vídeo:** capacidades multimedia locales/remotas, con aprendizaje de preferencias y correcciones aprobadas.
14. **Productividad y contenido:** documentos, resúmenes, redacción, organización y herramientas de trabajo.

> Nota: el usuario enumeró 13 rubros; Productividad y contenido se conserva como el rubro adicional expresamente indicado al final. No se elimina ni se fusiona silenciosamente.

## 3. Arquitectura modular e interfaces

- **Primero:** terminar y estabilizar el cerebro Infinity: arranque, configuración, registro de capacidades, enrutamiento, permisos, comunicación entre componentes, salud, errores y chat.
- **Después:** agregar módulo por módulo. Cada módulo tendrá su propia interfaz y una integración explícita con Infinity.
- El cerebro no debe duplicar la lógica que ya pertenece a un módulo especializado; debe descubrirla, invocarla y devolver resultados.
- Cada capacidad debe indicar: disponible, degradada, no disponible o requiere autorización. No simular funciones inexistentes.
- Las operaciones destructivas, instalaciones, descargas, cambios del sistema y acciones sensibles requieren confirmación explícita del usuario.
- Los puertos de los servicios locales deben enlazarse exclusivamente a `127.0.0.1`.

## 4. Puertos definitivos acordados

| Puerto | Servicio |
|---:|---|
| 4442 | Taller |
| 4443 | Studio |
| 4444 | Llama / inferencia |
| 4445 | Infinity / chat principal y punto de entrada |
| 4447 | Media |
| 4448 | Seguridad |
| 4449 | Sistema |
| 4450 | Archivos |
| 4451 | Cliente y catálogo MCP (no crear un segundo servidor MCP) |
| 8080 | `termux-mcp` existente: **NO MODIFICAR** |

Memoria, RAG, embeddings, observabilidad y automatización son capacidades del cerebro/servicios internos y no deben conservar un puerto contradictorio con esta tabla. El antiguo uso de 4448 para Memoria debe integrarse sin apropiarse del puerto reservado a Seguridad. La API 4446 no forma parte de la asignación definitiva actual.

## 5. Reglas de trabajo y seguridad

- Trabajar directamente en `main` del repositorio principal; no crear ramas de prueba ni módulos duplicados.
- Inspeccionar antes de editar; reutilizar código existente y preservar subrepositorios, submódulos y directorios `.git`.
- No usar operaciones masivas destructivas ni borrar archivos por suposición.
- No exponer, copiar ni volver a introducir tokens, API keys o secretos en el historial. Los secretos se leen desde variables de entorno o almacenamiento seguro.
- No modificar el servicio `termux-mcp` en 8080.
- No declarar una función terminada si solo existe su archivo: comprobar integración y pruebas disponibles.
- En este dispositivo, las capacidades que requieran root o hardware/servicios no disponibles deben reportarse como **no disponible**, no simularse.
- Mantener cambios pequeños, coherentes y verificables; registrar los SHA de commits y resultados reales.
- El historial registra decisiones y resúmenes de conversación relevantes, no credenciales ni datos secretos.

## 6. Especificación funcional de módulos

### Infinity — 4445
Chat principal; historial; copiar/compartir; reproducción, pausa y continuación de voz; entrada por texto/audio; transcripción y síntesis; adjuntos de texto, fotos, vídeos y documentos (máximo 10, sin envío automático); lectura de archivos; edición y creación de imagen/vídeo; resultados dentro del chat; streaming y estado de trabajo; tareas en primer/segundo plano; internet y herramientas; caché de conocimiento de 200 MB actualizable. Cuando requiera una herramienta o permiso, debe solicitar autorización antes de actuar.

Fuentes y zonas de interés para información local: Soledad de Graciano Sánchez, Villa de Pozos, San Luis Potosí Centro / La Pila, Charcas, Ciudad Valles, Cárdenas, Rayón (SLP), Tula de Allende (Hgo), Comonfort / Escobedo (Gto). Temas: gobierno y noticias local/estatal/federal, agua (Interapas), clima (Conagua), industria (GM, Goodyear, Pemex Tula). Fuentes indicadas: gob.mx, slp.gob.mx, interapas.mx, conagua.gob.mx, pemex.com, pulsoslp.com.mx, elsoldesanluis.com.mx, planoinformativo.com, criteriohidalgo.com, periodicocorreo.com.mx.

### Studio — 4443
Fábrica de APK/AAB, PWA, web (Vite + React + TypeScript + Tailwind), híbridas y ZIP; prompt/JSON Blueprint v3.4/bocetos; SDKs configurables; editor y linter; modelos locales/nube y parámetros; inyección de código/logcat; bóveda de prompts; configuración, arquitectura, sandbox/preview y QA/diff; compilación/firma según soporte real de Termux; publicación en catálogo; evolución y auto-reparación supervisadas; temas y editor visual. Caché de herramientas de 200 MB.

### Taller — 4442
Diagnóstico de pantalla, multitouch, cámaras, audio, sensores, GPS, Bluetooth, señal, batería y conectividad; USSD/MMI y modo ingeniero cuando el dispositivo lo permita; logs; extracción/compartición APK; gestión de bloatware con avisos; reparación asistida y compilación/firma; Enpresa-O; bitácora de equipos, pruebas, fallas, refacciones y estado. Funciones no soportadas por el dispositivo deben indicarse.

### Seguridad — 4448
Protección del propio teléfono: perfiles APN; VPN; DNS seguro; alertas de cambios; privacidad/antirrastreo; monitor de red; protección Wi-Fi/Bluetooth/NFC/USB/ADB; excepciones y lista blanca; bóveda de activos; gestión de paquetes por riesgo. No prometer protecciones que Android/Termux no permita aplicar. Los códigos de diagnóstico proporcionados por el usuario se documentan, no se ejecutan automáticamente.

### Sistema — 4449
Inventario de aplicaciones y permisos; estado de RAM/heap/cache/swap/ZRAM; limpieza con vista previa; perfiles de rendimiento; alertas, sonido, vibración, accesibilidad y volcados. Las acciones que requieran privilegios se marcan no disponibles o requieren autorización.

### Archivos — 4450
Explorador del almacenamiento autorizado; workspace; crear/copiar/mover/renombrar/pegar/compartir/eliminar con confirmación; bóveda de configuraciones, modelos GGUF y APK; importación y sincronización de activos; separación de proyectos/modelos/copias/temporales; limpieza no destructiva.

### MCP, Skills y Tools — 4451
Cliente/catálogo unificado que consume el `termux-mcp` existente en 8080. Un solo catálogo, sin duplicados, con origen, estado, alcance, reglas y playbooks. Confirmación previa para instalar o ejecutar cambios.

## 7. Estado conocido del repositorio al iniciar esta etapa

Repositorio: `irwinkadafireynavillalon/infinity`, rama `main`.
SHA de árbol consultado: `4e6c698a255e42ff8dfe83fbad7e3992d27b0e3c`.

Avances identificados en el árbol y archivos consultados (no equivalen por sí solos a validación en el teléfono):
- Núcleo `01_IA_Internas/modulos/Infinity` con agentes de inferencia, embeddings, RAG y editor; modelos locales; voz; librerías de nube y enrutador.
- API/UI del servidor con endpoints de chat, voz, embeddings, RAG, memoria, investigación, MCP, observabilidad, automatización y proxy multimedia.
- Módulos existentes de Studio, Taller, Media y MCP.
- Sistema incluye automatización y gestión de workspace/archivos.
- Seguridad tiene herramientas y scripts, pero se debe confirmar una interfaz/servicio independiente.
- Se había documentado Memoria en 4448 y un catálogo MCP 4451; ambos deben alinearse a la tabla definitiva.
- Portal existente en 3333; su permanencia/función debe integrarse sin contradecir la arquitectura definitiva.
- El archivo `01_IA_Internas/ESTADO.md` registra pruebas históricas en Termux del 4 de diciembre de 2026; son antecedentes, no una comprobación del estado vivo actual.

## 8. Historial de decisiones y conversación

### 2026-12-04 — Especificación consolidada
**Decisión del usuario:** “Así debe quedar”; crear un archivo permanente en el repositorio que conserve historial de cambios, modificaciones y acuerdos de conversación, subrayando lo importante y agregando futuros avances.

**Decisión del usuario:** Infinity y Definity se fusionan y forman un solo producto llamado **Infinity**.

**Decisión del usuario:** el cerebro debe incluir los componentes enumerados en la sección 2. El usuario reconoce que ya hay avances y pide aprovecharlos.

**Decisión del usuario:** cada módulo tendrá su propia interfaz; primero debe quedar funcionando el cerebro Infinity con lógica y después se integrarán los módulos uno por uno con sus interfaces.

**Autorización:** el usuario autoriza realizar los cambios necesarios hasta terminar la configuración y funciones del cerebro orquestador Infinity.

### Acuerdos previos conservados
- El chat principal debe conectar con Llama y admitir voz a texto y texto a voz.
- Debe poder crear/editar imágenes y vídeos usando IA local, externa, skills o MCP según disponibilidad.
- Supabase sigue siendo una integración existente a preservar; no cambiar credenciales ni tablas sin una necesidad concreta y autorización.
- Revisar repositorios y herramientas existentes para reutilizar capacidades, evitando reconstruir lo que ya existe.
- El editor multimedia debe aprender de preferencias, correcciones y aprobaciones; no modificar pesos/modelos automáticamente sin control.
- No crear ramas de prueba ni pedir al usuario que repita tareas de inspección ya autorizadas.

## 9. Registro incremental de cambios

| Fecha | Cambio | Archivos | Verificación | Commit |
|---|---|---|---|---|
| 2026-12-04 | Creación del historial maestro y consolidación de la especificación vigente | `docs/HISTORIAL_INFINITY.md` | Pendiente de verificar el commit | Pendiente |

## 10. Plantilla obligatoria para cada avance futuro

### AAAA-MM-DD — Título del avance
- **Objetivo:**
- **Decisión/acuerdo relacionado:**
- **Archivos modificados:**
- **Qué cambió y por qué:**
- **Capacidades conectadas:**
- **Pruebas ejecutadas y resultado:**
- **Limitaciones/pendientes:**
- **Commit/SHA:**

> **Regla de cierre:** marcar como terminado únicamente lo que haya sido integrado y verificado. Mantener pendientes explícitos para lo demás.


### 2026-12-04 — Primera integración del cerebro y normalización de puertos

**Cambios realizados directamente en `main`:**
- Se añadió `01_IA_Internas/modulos/Infinity/orchestrator.py`: registro canónico de las 14 capacidades, comprobación de disponibilidad local y planificación de enrutamiento sin ejecutar herramientas por sorpresa.
- Se integró en `Servidor/ui/app.py`:
  - `GET /orchestrator/status`: estado de capacidades, modelo cargado, modelo de embeddings, estadísticas vectoriales y cantidad de memoria.
  - `POST /orchestrator/plan`: plan de destino para una petición sin ejecutar acciones.
  - El chat calcula la capacidad prevista y la incluye en el contexto y metadatos de respuesta; el streaming expone cabeceras de capacidad/modelo.
- Se restringió el arranque dinámico de `llama-server` a `127.0.0.1`; los clientes internos de inferencia y RAG usan loopback y tiempos de espera explícitos.
- `Infinity()` inicia ahora solo las dependencias del cerebro: Llama (4444), chat Infinity (4445) y catálogo MCP (4451). Los módulos especializados se iniciarán bajo demanda al integrarse sus controles.
- El controlador MCP ya no inicia ni detiene `termux-mcp` en 8080. El puerto 8080 es una dependencia externa de solo lectura para Infinity.
- Se retiró la escucha heredada de API 4446. Su lanzador informa que la API está integrada en 4445.
- Memoria deja de escuchar en 4448 y se conserva como capacidad interna de Infinity; 4448 queda reservado para Seguridad.
- El catálogo del portal se alineó con la tabla definitiva: 4442 Taller, 4443 Studio, 4444 Llama, 4445 Infinity, 4447 Media, 4448 Seguridad, 4449 Sistema, 4450 Archivos, 4451 MCP y 8080 termux-mcp. Se conserva 3333 como portal administrativo existente.
- Las descripciones MCP de memoria ya no anuncian 4448.

**Commits confirmados en GitHub:**
- `59a55050ffbea2a9a524f207de82e58b4528dac6` — núcleo de orquestación.
- `3db9c683f8c64612a1f322fc2472c3ca2220c08e`, `e95118d2fed6b9ddab1f5c691eb3a0948f4c6126`, `e4eb624064850a695da9ef76a6e9dad0be75a5bf` — endpoints y enrutamiento del chat.
- `6799d73e1eda60d20428a53b84690b5f2dc65d62`, `f4c36b0b7cc73c7afe2e2a774fcc2db901c882f0`, `c2cd46e645f4f134955dcbf79f7162714c38cbaa`, `dedd265ffaae31de8a97ddf5640b1909c709dd16`, `2c0902df0a8f3f60003b98f52b9d66ecaa02b484` — arranque, puertos y retirada de listeners heredados.
- `9330290dbdb71705897763cf3ce438d3ac684bb2` — 8080 de solo lectura desde el panel.
- `8bbe2442f616112002150030f799a358a7ae51e7` — catálogo de puertos del portal.
- `7446aca0e30beb80be6d5ca326ee862fe897fed0`, `6bbe5b70396d0432a2555c2ef219b60adf29ba55`, `c39f45bbd2d302b7286ddd48ba7a0d2dea2f63b6`, `1bcd2abfb9541325a191dcefaf409199b923d13b` — clientes de inferencia/RAG, catálogo MCP y limpieza del núcleo.

**Verificación y límites de esta etapa:**
- Confirmados los commits y lecturas posteriores de los archivos modificados en GitHub.
- No se ha ejecutado Termux/Android desde esta sesión; por tanto, no se afirma que los procesos estén encendidos ni que el arranque en el teléfono ya esté probado.
- El endpoint de planificación clasifica peticiones; todavía no ejecuta automáticamente herramientas externas. La ejecución de herramientas debe conectarse a permisos y confirmación antes de activar operaciones.
- Aún pendientes: integrar las interfaces de Seguridad (4448), Sistema (4449) y Archivos (4450); implementar en la interfaz 4445 los controles/botones para abrir cada módulo bajo demanda; verificar todos los servicios y el chat en el teléfono; revisar y corregir pruebas/CI existentes.
- La disponibilidad reportada por el registro del cerebro es una detección de archivos/modelos/puertos, no una certificación funcional completa.

## 11. Próxima etapa de trabajo

1. Validar el código de orquestación y el flujo de arranque en el entorno real Termux sin tocar 8080.
2. Completar el contrato de capacidades: disponibilidad, permisos, ejecución, errores, resultados y trazabilidad.
3. Terminar la interfaz del cerebro 4445 para mostrar capacidades y abrir módulos bajo demanda.
4. Solo después, construir/terminar cada módulo y su interfaz por separado, respetando los puertos definitivos.


### 2026-12-04 — Panel de capacidades del cerebro

- Se añadió al panel central de 4445 un resumen vivo de capacidades que consulta `GET /orchestrator/status`.
- La interfaz presenta modelos detectados, modelo cargado, cantidad de documentos de memoria y el estado de las 14 capacidades. Los datos se crean con APIs del DOM y texto, sin insertar contenido remoto como HTML.
- El panel se actualiza al abrir la aplicación y cada 15 segundos.
- Commits: `5d993efbab7d706922a4e8da667c300a4c17913a` (HTML), `4d1f8dff56b14a860e120b4af30396410842d039` (JS), `b3cdfdcc8005226d219f9dc8ad2c330fc389075e` (CSS).
- Se actualizó `01_IA_Internas/ESTADO.md` para señalar que la especificación vigente prevalece sobre las anotaciones históricas de puertos.


### 2026-12-04 — Confirmaciones y dependencia MCP

- La tarea automática `cleanup_outputs` ahora devuelve `confirmation_required` y no elimina archivos hasta recibir `confirm: true` explícito en la solicitud.
- El estado MCP se marca como **Parcial** si el catálogo 4451 está disponible pero el puente externo 8080 no responde. Infinity solo consulta 8080; no lo inicia, detiene ni modifica.
- La interfaz traduce ese estado parcial de forma visible.
- Commits: `82d98fd4243e5191ae6f7652348bc7f008708e34`, `45d6abf6a51e5d1bef8d4cb4c27e7a2823e62c89`, `66d64e56824e4e42ed407002dc0462b9bfee1907`, `fb08acca13af5e2ec1b0e7be473c9fd686e56a75`, `9c4477f3e9ec96cdb80ebc462c18e0b98ae9ac26`.

**Estado:** se completó la primera capa de registro, inventario de capacidades, planificación de rutas, estado visual y protección de acciones destructivas. La ejecución real de herramientas y el control de módulos por botones todavía son trabajo pendiente; no se deben marcar como terminados hasta integrar y comprobar cada uno.


### 2026-12-04 — Resultado de validación automática
- GitHub Actions, workflow `KDF-LX-AO validation`, ejecución #64 asociada al commit `1bfa48fed62123f4a372e91fbff80d1a0d8a01f5`: **failure**.
- Se reintentó el job fallido; el segundo intento también terminó en **failure**.
- GitHub reporta una anotación de fallo, pero los endpoints de logs y pasos no entregaron contenido (BlobNotFound / lista vacía). Por ello no es posible atribuir con certeza el fallo a un archivo concreto.
- La validación existente comprueba sintaxis de `Servidor/ui/app.py`, `Media/server.py`, tres módulos de voz, `static/script.js`, `bashrc_infinity.sh` y `mcp_controller.sh`. No incluye todavía todos los archivos nuevos del núcleo (`Infinity/orchestrator.py`, `Sistema/automation/engine.py` y `Servidor/portal/app.py`).
- **No se declara validación aprobada.** Próximo paso: obtener diagnóstico de CI accesible y validar también los nuevos archivos del cerebro; después comprobar arranque real en Termux.


### 2026-12-04 — Segundo ciclo: servidor propio, registro central y arranque por palabra clave

**Nueva autorización e instrucciones del usuario**
- El usuario autorizó adaptar funciones ya existentes a Infinity y eliminar scripts cuando su función ya haya sido sustituida y no aporten una capacidad independiente.
- Tecnologías solicitadas: Llama, Python, «Uvinco» (interpretado como **Uvicorn**) y «Sepabase» (interpretado como **Supabase**).
- El usuario preguntó si podemos crear un servidor propio de inferencia para no depender del proceso `llama-server`.
- El usuario pidió que todo se active con el comando **`Infinity`** y que los scripts no dependan de rutas rígidas a otros archivos; la ubicación debe resolverse desde un registro central.

**Arquitectura incorporada**
- Se creó `Infinity/registry.json` como fuente única para:
  - puertos, módulos, aplicaciones ASGI y rutas de salud;
  - capacidades y sus ubicaciones;
  - palabras clave de enrutamiento;
  - puntos de entrada de la consola;
  - configuración de Python, Uvicorn y el backend de inferencia.
- Se creó `Infinity/registry.py` para descubrir la raíz modular automáticamente o mediante `INFINITY_MODULES_ROOT`, y resolver rutas relativas a esa raíz.
- Se creó `Infinity/service_manager.py`: arranca servicios registrados con Uvicorn, guarda PID/logs fuera del repositorio, comprueba salud y solo detiene procesos que puede identificar como iniciados por Infinity. Si un puerto está ocupado por otro proceso, lo reporta y no lo mata.
- El comando `Infinity` de `Terminal/bashrc_infinity.sh` descubre el registro, inicia únicamente inferencia 4444, chat Infinity 4445 y catálogo MCP 4451, abre la interfaz web y entra a la consola. `off` detiene únicamente los procesos registrados por Infinity.
- El catálogo 4451 consulta el servicio externo `termux-mcp` 8080; el registro no incluye 8080 como servicio administrable. No se inicia, detiene ni modifica.
- Se centralizaron también las rutas de configuración, herramientas y puntos de entrada usados por la consola.
- Se conservó Supabase en `Infinity/libs/nube.py`, ahora resolviendo sus archivos de configuración desde el registro modular.

**Servidor propio de inferencia**
- Se creó `Infinity/inference/server.py`, un servidor FastAPI/Uvicorn propio en 4444 con API compatible con OpenAI:
  - `GET /health`
  - `GET /v1/models`
  - `POST /admin/load`
  - `POST /v1/chat/completions` con streaming SSE.
- El backend previsto es **`llama-cpp-python` como biblioteca**, no el proceso externo `llama-server`. El motor de ejecución GGUF sigue siendo llama.cpp; lo que cambia es que el servidor/API y la gestión de modelos pertenecen a Infinity.
- Se añadió `Servidor/config/requirements-inference.txt` como dependencia opcional. No se instala automáticamente porque compilar el backend C/C++ en Android/Termux depende de la arquitectura y toolchain.
- Se documentó la arquitectura en `Infinity/inference/README.md`.
- El chat 4445 ahora consulta la salud del servidor propio, solicita la carga del modelo por `/admin/load` y envía la conversación a la API de Infinity. No mata procesos ni inicia `llama-server`.
- Si el backend nativo falta, el chat informa la causa; no cae silenciosamente al servidor antiguo. Si el puerto 4444 está ocupado por un servidor ajeno, el administrador lo informa como conflicto y no lo termina.

**Limpieza de scripts reemplazados**
Se eliminaron los lanzadores/controladores cuyas funciones pasaron al registro y al administrador único:
- `Servidor/api/run_api.sh` (API 4446 retirada).
- `Servidor/lanzadores/run_memory.sh` (Memoria integrada como capacidad interna).
- `Servidor/llama/run_server.sh`, `Servidor/ui/run_ui.sh`.
- `Servidor/lanzadores/run_media.sh`, `run_studio.sh`, `run_taller.sh`, `run_portal.sh`, `start_all.sh`.
- `Servidor/mcp/auto_controller.sh`, `encender.sh`, `mcp_controller.sh`.
- Se conserva `Servidor/mcp/run_mcp.sh` porque corresponde al puente externo 8080; Infinity no lo invoca ni lo administra.
- Se conservan otros scripts que todavía tienen funciones independientes (por ejemplo, el lanzador legacy del orquestador de Sistema y utilidades de respaldo/validación).

**Integración de código**
- `Servidor/ui/app.py` ya usa el registro para rutas de inferencia, Media, estado y administración de servicios.
- `Infinity/orchestrator.py` carga las 14 capacidades y reglas de enrutamiento desde `registry.json`, en lugar de duplicar rutas y palabras clave.
- `Infinity/libs/orchestrator_router.py` resuelve el directorio GGUF desde el registro.
- `Terminal/terminal.py` usa el cerebro 4445 para conversar, y el registro para rutas, estado, herramientas y gestión de servicios.
- Uvicorn quedó declarado en `Servidor/config/requirements.txt`.
- El workflow de GitHub Actions se amplió para validar sintaxis Python, JavaScript, JSON, scripts shell, registro central y reglas de enrutamiento.

**Commits clave de esta etapa**
- Registro, resolución de rutas, inferencia y administrador: `280bde88cbd4dc580a4f8f0826c5ee11d07741d9`, `3dd68330949630b02615c2febc7897191018f935`, `fb23b50a7a8deceaa42efdc3ff7b98d419ab4454`, `2c84e573fdb1dc1ba311528e1a0e87805f432b7e`.
- Chat conectado al servidor propio: `2771607c5a61625ac863c6973f0473437f5b4221`, `58d87254af4fdff490f97c8dd8eb95dd377c5644`, `408a8f7ca66070288e3b733b031e5b3d3ae1c5e4`.
- Registro central de capacidades y rutas: `337a1ccff400deb9f3df07165cdde069cd73cf31`, `585438ca35e8b5ba003ccc9d216b38b73cca5151`.
- Arranque por comando `Infinity`: `11ee4c1bf53f313e8737fd107bc38e25496f1b81`, `102a6a3bd59a30480a7cf820190b5fbf29021aff`.
- Seguridad de PID/puertos: `a526be587389c850c7b4473c2dcbe466d4326b7e`, `205ed60230226faaac5fd7a6b3668f20ec89f038`, `d0b4afd8a7813d82761ba85bcdaf0180484b1e39`.
- Limpieza de lanzadores reemplazados: commits de eliminación entre `e696e81c7c82287fb6b31991c9da0e33fef1b955` y `1b68f08207718d375af215019a3377b04794888e`.
- CI ampliada: `eb6f5fa6b8c765a5df83a92dcb39391b873b117a`, ajustada tras la limpieza en `e35a45f4fa6a1bb725bff66948e8194d9923ce88`.

**Estado de validación y limitaciones**
- Los cambios se escribieron directamente en `main`; no se creó una rama de pruebas.
- GitHub confirmó los commits y lecturas posteriores de los archivos.
- El workflow se amplió, pero aún no se ha podido recuperar una ejecución asociada a los últimos commits. No se declara CI aprobada.
- No hay acceso de ejecución a la instalación Android/Termux del usuario desde esta sesión. Por tanto, no se afirma que Uvicorn, `llama-cpp-python`, el servidor propio o el comando de shell estén funcionando en el teléfono.
- `llama-cpp-python` no se instaló ni compiló. Es una dependencia nativa opcional que debe comprobarse para la arquitectura real del teléfono. Hasta que esté disponible, la API propia puede iniciar y reportará Inferencia como **Parcial**, pero no generará texto local.
- Seguridad (4448), Sistema (4449) y Archivos (4450) siguen registrados sin aplicación ASGI; se muestran como **no implementados**. No se inventaron interfaces ni se abrió ningún puerto para ellos.
- El catálogo MCP 4451 y el chat 4445 se mantienen separados: Infinity consulta herramientas, pero no ejecuta cambios externos sin permisos.
- El historial de conversación conserva las decisiones técnicas relevantes, sin almacenar claves ni secretos.

**Siguiente paso técnico**
1. Verificar en Termux la versión de Python, Uvicorn y compatibilidad/instalación de `llama-cpp-python`.
2. Comprobar arranque por `Infinity`, API 4444, chat 4445, MCP 4451 y conexión de solo lectura a 8080.
3. Resolver cualquier error de importación o compatibilidad antes de marcar el cerebro como terminado.
4. Completar el contrato de herramientas/confirmaciones y después habilitar interfaces módulo por módulo.


### 2026-12-04 — Revisión final del segundo ciclo
- El servidor de inferencia ahora valida el identificador de modelo solicitado, permite cambiar de GGUF mediante el endpoint propio y mantiene metadatos estables durante streaming.
- El administrador identifica procesos Uvicorn propios mediante PID y línea de comandos; no termina procesos ajenos. Si el puerto 4444 responde con un servidor que no declara `service: infinity_inference`, lo informa como conflicto y no lo reemplaza.
- La consola CLI usa el endpoint de chat del cerebro 4445, no llama directamente a 4444. Las rutas de configuración, herramientas y salud de módulos se consultan en el registro central.
- La comprobación del estado del portal utiliza la ruta `/` registrada; el resto de servicios usa la ruta de salud definida en `registry.json`.
- Se corrigieron referencias documentales heredadas a `llama-server` en el enrutador y el contexto del chat.
- GitHub Actions ejecución #129, commit `1a390bd97b1c45af41cbc33c3d83bece89bbff0d`: terminó en fallo; se reintentó (intento 2) y volvió a fallar. El job no devolvió pasos ni logs (BlobNotFound). No hay evidencia para atribuirlo a un error de sintaxis o a un archivo concreto. No se declara CI aprobada.
- Los commits posteriores `fd0d1acbfb3914a95b5a17f45140449448e539a1`, `5b94f9c8bb5dc1a6c885d3fe7c6d4b1e94f80be7` y `72d4c340ed419284cb886c1cc4f7211064f28df7` incorporan el ajuste final del servidor propio y limpieza de referencias.
- **Límite de ejecución:** el repositorio remoto ya contiene el código, pero esta sesión no tiene terminal conectada al Android del usuario. El comando `Infinity` y el backend nativo aún deben probarse en Termux; la dependencia `llama-cpp-python` no se ha instalado ni compilado.


- Validación adicional tras la actualización de estado: GitHub Actions ejecución #134, commit `f0b5c341101dbaa2c29519794ecdae72491f904f`, también terminó en fallo a los 2–3 segundos; el job no devolvió pasos, resumen ni logs (`BlobNotFound`). La anotación de check existe, pero su contenido no fue accesible. Esto mantiene la validación automática **sin resolver**, sin evidencia para atribuir el fallo a los cambios del código.

### 2026-12-04 — Interfaces de módulos, catálogo de aplicaciones y crecimiento multiplataforma

**Solicitud del usuario**
- Integrar botones y funciones existentes en el chatbot principal 4445.
- Unificar la navegación de cada interfaz y preparar la construcción posterior de los módulos uno por uno.
- Añadir dependencias según el dispositivo y preparar Infinity para Android, tablets y computadoras.
- Separar el catálogo de aplicaciones publicadas de los artefactos de desarrollo y añadir atención a clientes.

**Chat principal 4445**
- Se añadió un lanzador dinámico de módulos que consulta el registro en /modules/catalog, muestra el estado observado y permite iniciar servicios registrados solo tras confirmación.
- Los módulos sin servidor/interfaz se presentan como pendientes y no se abren. Los conflictos de puerto no se terminan ni se sustituyen.
- Se añadió el acceso Extensiones y cuentas IA, con sincronización de manifiestos, reasignación de capacidades, reserva de puertos y estado del dispositivo.
- Se conservaron las funciones preexistentes del hub de RAG, memoria, MCP, Media, observabilidad y automatización.
- La API del chatbot expone operaciones de módulos, extensiones, proveedores y detección de plataforma.

**Interfaces**
- Studio (4443), Taller (4442), Media (4447), MCP (4451) y Portal (3333) ya muestran navegación común de Infinity.
- Media cuenta con Media/interface.html: crear/editar/analizar imágenes, generar/editar vídeo, elegir resolución/duración, consultar motores y registrar feedback para aprendizaje. Usa las rutas existentes del servidor Media.
- El chatbot puede abrir los módulos implementados bajo demanda. Las interfaces y los servidores de Seguridad (4448), Sistema (4449) y Archivos (4450) aún no existen; permanecen marcados como pendientes, sin pantallas ficticias.

**Extensiones y puertos reservados**
- Infinity/extensions/catalog.json declara los módulos núcleo.
- Infinity/extensions/module.template.json define el formato de manifiesto para añadir futuras extensiones.
- Infinity/extension_manager.py descubre manifiestos sin importar ni ejecutar código, valida rutas relativas y permite reasignar funciones sin mover archivos.
- Se reserva 127.0.0.1:4460-4499 para servicios futuros. Asignar un puerto es una operación lógica; el socket solo se enlaza cuando se confirma y se inicia el servicio.
- service_manager.py descubre servicios de extensiones activadas y amplía la supervisión de procesos a Windows/macOS con psutil; se conserva la protección para no terminar procesos ajenos.
- El puerto 8080 continúa perteneciendo a termux-mcp, externo y sin modificaciones.

**Cuentas y proveedores**
- Se añadió catálogo de Google, GitHub, OpenAI API, Anthropic/Claude API, Gemini API, APIs compatibles y Supabase.
- Google y GitHub usan Device Flow para autorizar desde dispositivos móviles sin contraseñas. Google empieza solo con permisos de identidad; Drive/Gmail/Calendar necesitarán conectores y permisos específicos posteriores.
- Las claves API y tokens se guardan cifrados con AES-256-GCM fuera del repositorio. Si falta cryptography, Infinity rechaza almacenar secretos en lugar de guardarlos en texto plano.
- Guardar una credencial o autorizar una cuenta no significa que el adaptador de inferencia ya esté integrado al chat. Los adaptadores ejecutables para OpenAI, Claude y Gemini quedan como trabajo posterior.
- ChatGPT y API tienen facturación distinta; ciertos planes Pro/Business elegibles pueden reclamar créditos API para una organización, pero Infinity sigue necesitando la clave del proyecto y el adaptador correspondiente.

**Catálogo del servidor 3333 y atención a clientes**
- Se creó Servidor/portal/catalog/apps.json, un catálogo de publicación vacío inicialmente.
- La tienda solo muestra artefactos con published=true, status=ready, archivo real dentro del workspace y extensión de paquete permitida; si se proporciona SHA-256, debe coincidir. Los APK y builds detectados automáticamente en carpetas de trabajo ya no se presentan como aplicaciones listas.
- Se añadió guía de publicación en Servidor/portal/catalog/README.md.
- Se añadió atención a clientes: soporte técnico, ventas, cuenta, facturación, reportes, sugerencias y otros. Los folios/tickets se guardan en SQLite local fuera del repositorio y se pueden consultar por folio.
- Esta primera etapa de soporte es local. Aún no envía correo, no tiene agentes remotos ni mesa de ayuda conectada a Internet.

**Plataformas y dependencias**
- Se añadió Infinity/runtime/platform.py para detectar sistema operativo, arquitectura, Python, bibliotecas, herramientas y capacidades realmente presentes.
- Se añadieron perfiles requirements-android.txt, requirements-linux.txt, requirements-windows.txt y requirements-macos.txt, además de dependencias opcionales para inferencia, cifrado de cuentas y transcripción local.
- install_dependencies.py primero muestra el plan. Solo instala con --install y confirmación; no compila automáticamente llama.cpp ni instala modelos o aceleradores GPU/NPU.
- Android usa Termux y paquetes nativos de pkg; Windows/Linux/macOS usan Python/Uvicorn y su perfil. iPhone/iPad todavía no alojan el servidor local completo en esta versión; un cliente remoto seguro requerirá una futura pasarela HTTPS. Los puertos actuales siguen limitados a loopback.
- Se agregó psutil para inspección y administración multiplataforma de procesos.

**Validación y límites**
- El workflow de GitHub Actions ahora incorpora validación de JSON y sintaxis de los módulos, API del portal, instalador y JavaScript.
- La ejecución 47428673675 asociada al commit c1ae08b8c0376825ec236559994340ec5a3eb980 terminó en fallo inmediatamente, sin pasos del job (steps: []) ni runner asignado. No hay evidencia para atribuirlo a código o a un paso concreto.
- La ejecución 47428853168, disparada por el commit 43ec4d800ea57719783dfa148b6d830716837c80, estaba en cola al consultar GitHub. No se marca CI como aprobada.
- Esta sesión no tiene terminal conectada al Android del usuario; no se instalaron dependencias en el teléfono ni se inició ningún servicio real allí. La compatibilidad nativa de llama-cpp-python y las bibliotecas específicas por hardware siguen pendientes de verificación por dispositivo.
- Los tickets locales, las credenciales cifradas, las extensiones, las pantallas de Media y los nuevos endpoints están escritos en main, pero no se afirma que estén ejecutándose en el teléfono hasta sincronizar y verificar el dispositivo.

**Documentación incorporada**
- docs/EXTENSIBILIDAD_Y_CUENTAS_INFINITY.md
- docs/PLATAFORMAS_Y_DEPENDENCIAS_INFINITY.md
- Servidor/portal/catalog/README.md

### 2026-12-04 — Ajuste de propiedad de capacidades y estado CI

- Se completó la propiedad canónica de las 14 capacidades en registry.json y se añadió al catálogo de módulos la lista de capacidades que cada módulo núcleo declara implementar.
- extension_manager.py devuelve `implemented` por capacidad y módulo destino. Reasignar una capacidad cambia el propietario que devuelve el planificador, pero no mueve código ni crea automáticamente el adaptador que ejecuta la función.
- orchestrator.py muestra `not_implemented` si se reasigna una función a un módulo que no la declara. El panel Extensiones y cuentas presenta el estado pendiente y advierte al confirmar el movimiento.
- Se mejoró la verificación SHA-256 de los paquetes publicados para leer archivos en bloques, evitando cargar APK/AAB grandes completos en memoria.
- El workflow CI incluye comprobaciones de propiedad canónica, soporte de capacidades por módulo y estado pendiente tras reasignación.
- Las ejecuciones 47429202948 y 47429360051 terminaron con fallo sin ejecutar pasos (`steps: []`, `runner_id: 0`). La ejecución 47429364229, sobre el commit 2a466428b6dee3a7a31482ede2c8453e30c3e30e, estaba en cola al consultar GitHub. No se marca CI como aprobada ni se atribuye el fallo al código sin logs.
- No se inició ninguna instalación ni servicio en el dispositivo Android del usuario desde esta sesión.

### 2026-12-04 — Inventario e integración de repositorios externos

- Se creó `docs/INTEGRACION_REPOSITORIOS_INFINITY.md` como mapa vivo de repositorios, fusiones, bloqueos, prioridades y estados de revisión.
- Se confirmó la arquitectura vigente de 4442/4443/4444/4445/4447/4448/4449/4450/4451 y la protección del servicio externo 8080; el catálogo sigue limitado a aplicaciones listas con artefactos reales.
- Se identificaron las fuentes a conservar: Lux, KDF-STUDIO-TOOLS y KDF-Tools (Herramientas KDF). Se documentaron las fusiones Launcher-KDF + Laucher-LuX, studio-ao-imagen + LinguaFlow, Camara + infinity-cam y Guardia + Optimizacion.
- Se identificó demo-repository como ejemplo genérico y Kdf-Cloud como la aplicación Android Hyper-LuX A&O, no como un backend cloud.
- La revisión del código de Tel-fono-LuX y Mensajes-LuX encontró operaciones simuladas/locales que impiden aprobarlas como aplicaciones terminadas. Los bloqueos y rutas revisadas quedan detallados en el mapa vivo.
- Se corrigió Playbook-LuX en su rama main: TextFileExtractor ya no inventa texto de relleno cuando no puede extraer el documento y TtsConverterEngine ya no acepta segmentos de audio inválidos ni permite que un capítulo sin segmentos se guarde como audiolibro silencioso. Commits de Playbook: b3eb11514d19e409b6a96297d0f927b2dbc86aad y 7d2a726da888097b4479dedf6dfda988f60d17e8.
- La opción Loquendo de Playbook depende de un endpoint HTTP externo configurable; no se encontró un motor Loquendo autónomo incluido en la aplicación. Las pruebas de compilación y dispositivo siguen pendientes.
- No se borraron repositorios completos: la conexión GitHub disponible no expone una operación de borrado de repositorios. Los repositorios origen se conservan hasta extraer sus funciones y disponer de esa operación.

### 2026-12-04 — Primeras implementaciones reales de Studio y Taller

- Studio (4443) dejó de responder que un proyecto estaba "preparado" sin escribir archivos. Ahora inspecciona el entorno, crea un esqueleto real de proyecto Android Kotlin/Java en el workspace de usuario, lista proyectos y declara explícitamente que no está compilado/instalado. Se adaptó una interfaz web responsiva inspirada en el sistema visual de KDF-STUDIO-TOOLS/KDF-Tools.
- Taller (4442) dejó de responder `ready` a un flasheo no ejecutado. Ahora ofrece diagnóstico ADB/Fastboot/USB/red de solo lectura, estados reales de herramientas y bloquea con HTTP 501 las operaciones de escritura no implementadas.
- Nuevos archivos: `modulos/Studio/tools/inspeccionar_entorno.py`, `modulos/Taller/tools/diagnostico_dispositivos.py` y sus `__init__.py`.
- Se corrigió el selector de plantilla Java vacía en Studio para que genere MainActivity.java, en lugar de caer a Kotlin.
- El workflow `.github/workflows/kdf-validate.yml` incorpora ambos scripts auxiliares a `py_compile`.
- Commits: Studio scaffold `c50562286d5477138cef5cf9d454185901886db1`; Taller diagnostics `00f2b2ee913678d6a18aeadd801824e1ae5300a4`; selector Java `e40a85f26e793b7f6035fb15c008dff7a3d120fc`; CI utility syntax checks `0dada447b300ba7db86faba6a827195a7cf7b2c6`; roadmap `5ff3b45dcbc7479fe9849bcbabbe483bffe1ebfe`.
- Estado: código integrado en main; compilación Python/CI, arranque del servicio, generación de proyecto y diagnóstico físico aún no confirmados. No presentar estos módulos como terminados hasta ejecutar esas verificaciones.

### 2026-12-04 — Contrato de voz del chatbot 4445

- Se confirmó que el chat ya contiene Web Speech/SpeechRecognition, grabación de respaldo con MediaRecorder, transcripción por /voice/transcribe y botón de reproducción vía SpeechSynthesis.
- Se corrigió `audio_voz/texto_a_voz.py` para validar WAV RIFF/WAVE y separar la síntesis a archivo de la reproducción directa por Termux:API. Commit: `d5a41fb50dbfdc855067cb929d2aaf227dbb8256`.
- Se corrigió `Servidor/ui/app.py`: /voice/speak solo entrega WAV real generado para el navegador, usa archivo temporal único y elimina el archivo tras la respuesta; se limita /voice/transcribe a 25 MB y /voice/speak a 30.000 caracteres. Commit: `12a1a21cf49a18601cf1fa3584f165fc3aec0dc0`.
- El navegador sigue usando su propio motor de voz como primera opción; Piper es el respaldo del servidor. Termux:API puede hablar en el dispositivo servidor, pero no genera un archivo de audio descargable para el cliente web.
- Pendiente: pruebas reales con Piper, Whisper y reproducción multiplataforma. No declarar validado hasta tener audio reproducido y transcripción verificada en el dispositivo.

### 2026-12-04 — Compilación controlada desde Studio

- Se añadió POST /build a Studio: comprueba que el proyecto existe dentro del workspace generado por Studio, verifica JDK/Gradle/Android SDK y ejecuta `gradle --no-daemon --offline assembleDebug` con timeout acotado, sin shell y sin descargas automáticas.
- Solo devuelve status=built si existe un APK Debug real y no vacío; si falta Gradle/SDK/caché, muestra error o log y no declara la compilación aprobada.
- La interfaz ahora permite seleccionar un proyecto y solicitar Compilar APK Debug.
- Commit: `c0ca53978bda6311145615ea7efb1d9532658b67`.
- Pendiente: CI y compilación real en el equipo del usuario. El modo offline solo funciona cuando los plugins/dependencias ya están en caché.




### 2026-12-04 — Transparencia del resultado de vídeo en Media

- Se detectó que Media podía devolver HTTP 200 y mostrar un resultado como completado aunque Veo no estuviera configurado y el archivo fuera un vídeo procedural basado en una imagen fija.
- `POST /generate-video` y `POST /edit-video` ahora devuelven `ai_generated=true/status=ok` únicamente cuando la operación de Google Veo se completa; el respaldo procedural informa `ai_generated=false/status=fallback`.
- La interfaz Media identifica explícitamente el respaldo como «Vídeo procedural de respaldo (no IA)» y conserva la descripción de las operaciones realizadas.
- Commits: `1fe1a9c7e0088b3499bad55c8f3dd7cb95fce262` y `0a876bd6fcf0710bc4f923c0c3f667d495f0438d`.
- Pendiente: implementar/validar edición real de archivos de vídeo de entrada; el flujo actual de edición usa una imagen de referencia, no un vídeo cargado. También falta validar Veo con credenciales/proyecto/bucket reales y probar reproducción en Android y escritorio.


### 2026-12-04 — Edición de clips de vídeo cargados

- Infinity Media acepta ahora un archivo de vídeo original desde su interfaz (MP4, MOV, WEBM, MKV o AVI; límite de 80 MB) y lo envía a `POST /edit-video`.
- El servidor procesa el clip real con FFmpeg, limita la duración solicitada, conserva audio cuando existe y admite instrucciones básicas de blanco y negro, brillo y contraste. La salida se guarda como MP4 reproducible/descargable.
- El resultado se identifica como edición local FFmpeg, no como edición por IA. La ruta de imagen a vídeo con Veo continúa separada y su respaldo procedural también se identifica honestamente.
- El endpoint `/providers` expone el estado del motor local `ffmpeg_video_edit`.
- Commits: `30b0b6832ae203d371964929f57c071802598b6a`, `ff1a518c19a92c463055f8b13e698a8cf3c42080` y el registro del motor local en el siguiente commit.
- Para probarlo en Android/Termux se requiere que FFmpeg esté instalado en el mismo entorno donde corre el servidor Media. La prueba real del dispositivo y la compatibilidad de códecs siguen pendientes.
