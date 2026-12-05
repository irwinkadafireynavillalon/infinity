# ESTADO DEL PROYECTO - 01_IA_Internas (Infinity)
Fecha de actualización: 2026-12-04

## Requisitos funcionales actuales — actualización 2026-12-05

La especificación funcional vigente es la última lista de requisitos entregada por Kadafi en la conversación. Los puertos son valores de configuración: se conserva cualquier puerto distinto que ya funcione; no se presenta un módulo como terminado solo por tener una pantalla o responder en `/health`.

### Entrada `infinity`
- `Terminal/bashrc_infinity.sh` ofrece `Infinity` y `infinity`; ambos abren la interfaz principal existente.
- `install-termux.sh` agrega el archivo de funciones a `~/.bashrc` de forma idempotente. La instalación debe ejecutarse en el dispositivo; después se abre una terminal nueva o se carga el archivo con `source`.

### Estado contrastado con los archivos actuales
- **Infinity / Chat:** la interfaz actual contiene historial local, hora por mensaje, adjuntos múltiples, grabación/transcripción, voz de respuesta, copia/compartir, pausa/reanudación de voz, streaming y rutas de lectura de documentos, web e imagen/vídeo. Falta comprobar en Android los permisos, límites de carga y comportamiento de extremo a extremo; la búsqueda local de fuentes por zona y su caché de 200 MB aún no cubren la lista completa solicitada.
- **Studio:** existe servidor e interfaz para herramientas y proyectos Android. La fábrica completa solicitada (PWA React 19/TypeScript/Tailwind, Blueprint 3.4, exportación ZIP, pipeline/QA, selector avanzado de modelos, temas y publicación) necesita revisión funcional por etapa; no se declara terminada por la presencia del servidor.
- **Plan Fusion de Studio:** `/integration-plan` sirve `Studio/fusion_plan.json` en el mismo servicio 4443. El dashboard agrupa Core, AI, Media, System, Extensions y Cloud, muestra fases/estados y enlaza servicios registrados. No incorpora cifrado, bóveda, puertos nuevos ni un servidor adicional de Infinity.
- **Taller:** existe interfaz de diagnóstico. Las operaciones de bajo nivel o reparación no se deben presentar como disponibles si Android, Shizuku o permisos no las permiten; faltan las pruebas de hardware, bitácora y flujos de reparación solicitados.
- **Seguridad:** la implementación actual es observabilidad/auditoría de solo lectura. APN, VPN, DNS y cambios del sistema no están implementados; tampoco se anuncian como protección activa.
- **Sistema:** hay automatizaciones declaradas y confirmación antes de limpieza. El inventario y administración de aplicaciones, permisos, memoria, rendimiento, wakelock y alertas del dispositivo siguen pendientes.
- **Archivos:** el explorador permite alternar entre almacenamiento compartido y Workspace, y listar, previsualizar, descargar, crear carpetas, copiar, mover, renombrar, compartir desde el navegador y borrar con confirmación dentro de la raíz elegida. Faltan la bóveda e importación por tipo; el almacenamiento compartido depende de los permisos que conceda Android.
- **MCP / Skills / Tools:** el catálogo consulta `termux-mcp` existente y combina herramientas locales sin levantar otro servidor MCP. La ejecución real depende del cliente externo y requiere confirmar las operaciones que modifican el dispositivo.
- **Alpha / CyberLab:** servicio local integrado al catálogo y con interfaz propia. Sherlock busca nombres de usuario en hasta 25 sitios públicos con confirmación; las búsquedas se reportan disponibles. Auditoría de red, seguridad web, Android, forense, contraseñas y NetHunter permanecen pendientes y desactivadas. `pandas`/`openpyxl` son opcionales para exportar XLSX, no para la API.

### Pendiente de validación real
- El cambio de instalador no se ha ejecutado en Android: no se alteró el teléfono desde esta sesión.
- Infinity en 4445 y Alpha en 4454 se iniciaron temporalmente y respondieron por HTTP; ambos se detuvieron al finalizar la comprobación. El CLI aceptó `/estado` y `/alpha`; cerrar EOF ya no crea commits ni publica a GitHub.
- En este Termux, `pkg` falla al cargar `libapt-pkg.so` por el símbolo C++ `_ZNSt6__ndk113__hash_memoryEPKvm`; por eso no se pudo instalar pandas para la exportación XLSX.
- El cliente MCP debe aceptar la respuesta JSON o SSE real del `termux-mcp` instalado, respetar su autenticación y no crear un listener duplicado.
- La lista por módulo de funciones solicitadas está registrada en `Infinity/ROADMAP.md`; el estado de cada función debe actualizarse tras implementarla y comprobarla.

## Cambios realizados
- Instalado `python-pillow` (`13.0.0`) vía `pkg`; `ffmpeg` verificado (`OK`).
- Reemplazado `Infinity_Chatbot` → `Infinity` en 8 archivos (`terminal.py`, `mapa.py`, `revisor.py`, `run_tests.py`, `test_all.py`, `configuracion_orquestador.py`, `instalar_definitivo.py`, `bashrc_infinity.sh`) con respaldos `.bak` sin sobrescribir.
- `~/.bashrc`: respaldado en `~/.bashrc.bak` y cargado `bashrc_infinity.sh` en una línea.
- `modulos/Terminal/bashrc_infinity.sh`: `off()` apaga también `4444` y `4445` de Infinity al salir.
- `modulos/Servidor/ui/static/index.html`: ocultado el botón de Media (`4447`) con `display:none` (respaldo `index.html.bak`).

## Resultado de la prueba en terminal nueva (`bash` -> `Infinity` -> `salir`)
- `✅ server (4444)`
- `✅ ui (4445)`
- `✅ api (4446)`
- `✅ memory (4448)`
- `✅ taller (4442)`
- `✅ studio (4443)`
- `✅ media (4447)`
- `❌ mcp (8080)`
- `terminal.py` abrió correctamente y al salir ejecutó `off` (`apagado`), dejando todos los puertos `4442-4448` y `8080` en `OFFLINE`.

## Punto 1: 8080 (`termux-mcp` con `TERMUX_MCP_AUTH=on`)
- `termux-mcp` arranca en `http://127.0.0.1:8080` con `Authentication: enabled`.
- `GET /health` sin token responde `HTTP/1.1 401 Unauthorized` (`{"error": "Unauthorized"}`).
- Corregido `_inf_check_health()` en `bashrc_infinity.sh` para aceptar `200` o `401` en `mcp` (8080).

## Punto 2: `POST /chat` en `4445` (`"Hola"` x2) ✅
- Causa del timeout anterior: `_ensure_model_loaded()` bloqueaba antes de llamar a `4444`.
- Solución en `modulos/Servidor/ui/app.py` (respaldo `app.py.bak`):
  - Si `127.0.0.1:4444/health` responde `200`, se usa directamente sin recargar ni reiniciar el modelo.
  - Si no responde, `_ensure_model_loaded()` tiene timeout de `15s` con error claro `503`.
  - Saludos/mensajes cortos omiten RAG; RAG tiene timeout de `3s`; historial limitado a últimos 6 turnos.
- Prueba `"Hola"` x2: ambas respondieron `200 OK` (~15s cada una, ~33s en total incluyendo `sleep 2`).

## Streaming en `/chat` e interfaz `4445` ✅
- `modulos/Servidor/ui/app.py`: añadido `StreamingResponse` cuando `stream: true` en `POST /chat`.
- `modulos/Servidor/ui/static/script.js` (respaldo `script.js.bak`): `fetch('/chat')` envía `stream: true` y va mostrando los tokens en tiempo real.
- Tiempo hasta el primer chunk en `POST /chat`: **8.18s**.

## Pruebas 4448 (Memoria) y 4447 (Media)
- `4448` (`/add`, `/search`): ✅ guardada `nota_prueba_01`, recuperada buscando `"cajon"`, y borrada solo `nota_prueba_01` de `docs`.
- `4447` (`modulos/Media/server.py`): ✅ todos los endpoints (`/generate-image`, `/edit-image`, `/analyze-image`, `/generate-video`, `/edit-video`) son 100% locales (Pillow + ffmpeg + llama 4444 opcional) sin claves externas.

## Módulo MCP (4451) ✅
- Creado `modulos/MCP/server.py` (cliente MCP hacia `127.0.0.1:8080/mcp` con token local sin exponerlo al navegador).
- Unifica herramientas de `termux` (`8080`) + skills/tools de `Infinity` sin duplicados en `GET /api/catalog` y pantalla `GET /` (nombre, origen, activa/inactiva).

## Integración `4451` en `Infinity()` y `off()` ✅
- `modulos/Servidor/mcp/mcp_controller.sh` y `modulos/Terminal/bashrc_infinity.sh`: agregado `mcp_catalog` (`4451`) para arrancar y apagar automáticamente con `Infinity` / `off`.


## Panel central del módulo Servidor — puerto 3333
- Nuevo servicio web independiente del chat 4445: `modulos/Servidor/portal`.
- Lanzador: `modulos/Servidor/lanzadores/run_portal.sh`.
- Controlador: agente `portal` en `mcp_controller.sh`; `Infinity()` lo inicia y `off()` lo detiene si fue iniciado por esa sesión.
- Catálogo local: detecta repositorios Git/remotos, proyectos por manifiestos y archivos APK del workspace; no contiene listas ficticias.
- Interfaz móvil adaptable con accesos a GitHub, Google AI Studio, Expo, MCP, Supabase y Notion, búsqueda y estado de servicios.
- URL local: `http://127.0.0.1:3333`.
- Pendiente: prueba real en Termux/Android y verificación del workflow de GitHub Actions antes de fusionar.


## Arquitectura vigente (2026-12-04) — prevalece sobre registros históricos anteriores

La especificación definitiva y el historial maestro están en [docs/HISTORIAL_INFINITY.md](../docs/HISTORIAL_INFINITY.md). **Infinity y Definity son un único producto llamado Infinity.**

- El cerebro/orquestador vive en 4445 y Llama/inferencia en 4444.
- Memoria, RAG, embeddings, agentes, observabilidad, automatización y base vectorial se integran como capacidades internas del cerebro; Memoria ya no debe abrir el puerto 4448.
- 4448 queda reservado a Seguridad; 4449 a Sistema; 4450 a Archivos; 4451 al cliente/catálogo MCP.
- 8080 es `termux-mcp` externo y no se inicia, detiene ni modifica desde Infinity.
- `Infinity()` arranca únicamente las dependencias del cerebro (4444, 4445 y 4451). Los módulos se conectarán bajo demanda desde la interfaz principal.
- Se añadió `GET /orchestrator/status` y `POST /orchestrator/plan` a la API del chat; el chat incorpora el destino de capacidad a su contexto y metadatos.
- Se retiró el listener independiente 4446. La API está integrada en 4445.
- La lista de servicios del portal se actualizó a los puertos definitivos.

**Pendiente de validar en Termux:** arranque real, salud de 4444/4445/4451, endpoint de estado/planificación, chat no-streaming/streaming y conexión de solo lectura con 8080. Las interfaces de Seguridad, Sistema y Archivos, y los botones de módulos bajo demanda, siguen pendientes. No interpretar los resultados históricos de arriba como estado vivo actual.


## Avance del cerebro Infinity — actualización 2026-12-04
- El panel de capacidades en 4445 consulta el estado real del cerebro y presenta sus 14 capacidades.
- El enrutamiento del chat conserva el system prompt existente e incorpora la capacidad prevista.
- MCP se reporta como parcial cuando 4451 está activo pero 8080 no responde.
- La automatización de limpieza de Media requiere `confirm: true`; sin confirmación no elimina archivos.
- Último historial maestro: [docs/HISTORIAL_INFINITY.md](../docs/HISTORIAL_INFINITY.md).
- La referencia vigente es la rama `main`; el historial maestro registra los SHA de cada avance.


## Validación CI
GitHub Actions #64 terminó en fallo incluso tras reintentar el job. GitHub no entregó logs ni pasos (BlobNotFound); la causa exacta sigue sin confirmarse. **No se marca la integración como validada.** Consultar el apartado de validación del historial maestro antes de dar por terminado el cerebro.


## Arquitectura del cerebro Infinity — actualización 2026-12-04
- **Entrada única:** comando `Infinity`; descubre `Infinity/registry.json`, arranca inferencia 4444, chat 4445 y catálogo MCP 4451, y abre la interfaz.
- **Registro central:** `01_IA_Internas/modulos/Infinity/registry.json` es la fuente de verdad para servicios, puertos, capacidades, rutas y puntos de entrada. `registry.py` descubre la raíz; usa `INFINITY_MODULES_ROOT` solo si la instalación está en una ubicación no detectable.
- **Servidor de inferencia propio:** `Infinity/inference/server.py`, FastAPI/Uvicorn en 4444, API OpenAI-compatible, backend `llama-cpp-python` como biblioteca. No ejecuta `llama-server`. Backend nativo todavía no instalado/verificado en Termux.
- **Chat principal:** 4445. Carga modelos llamando al servidor propio; no inicia ni mata procesos Llama por su cuenta.
- **Python + Uvicorn:** runtime de las interfaces y servicios.
- **Supabase:** integración existente conservada y sus rutas de configuración resueltas desde el registro.
- **8080:** `termux-mcp` externo, consulta de solo lectura. No es administrado por Infinity.
- **Administrador:** `Infinity/service_manager.py` registra PID y logs, comprueba endpoints de salud y no mata procesos ajenos.
- **Limpieza:** se retiraron lanzadores y controladores sustituidos por el administrador central. Se conserva `Servidor/mcp/run_mcp.sh` para la instalación externa de 8080, sin invocarlo desde Infinity.
- **Pendiente de verificación:** ejecutar en el Android/Termux real, comprobar `llama-cpp-python`, CI y el chat. Seguridad 4448, Sistema 4449 y Archivos 4450 permanecen registrados como no implementados.
- Historial completo y commits: [docs/HISTORIAL_INFINITY.md](../docs/HISTORIAL_INFINITY.md).


## Resultado del segundo ciclo
- El servidor de inferencia de Infinity ya tiene API propia FastAPI/Uvicorn y usa `llama-cpp-python` como backend opcional; no usa el proceso `llama-server`.
- Los scripts antiguos de arranque que fueron reemplazados por el registro y el administrador central se eliminaron. Se conserva el script externo `Servidor/mcp/run_mcp.sh` para no alterar la instalación de `termux-mcp` 8080.
- La consola usa el chat principal 4445. El registro central define rutas, puertos, capacidades y aplicaciones.
- **CI sin confirmar:** ejecución #129 y reintento fallaron sin entregar pasos/logs; no se declara validación aprobada.
- **Pendiente indispensable:** probar en Termux y verificar/instalar manualmente, si la arquitectura lo permite, `llama-cpp-python`. Sin ese backend la API propia inicia en modo parcial, pero no produce inferencia local.
- No se han iniciado ni modificado procesos del teléfono desde esta sesión.
- Historial actualizado: [docs/HISTORIAL_INFINITY.md](../docs/HISTORIAL_INFINITY.md).

## Actualización 2026-12-04 — Interfaces, catálogo y plataformas

- El chat 4445 incorpora lanzador dinámico de módulos, acceso a extensiones/cuentas y operaciones de inicio con confirmación.
- Studio, Taller, Media, MCP y Portal comparten navegación; Media ya tiene interfaz propia para las funciones multimedia disponibles.
- Seguridad 4448, Sistema 4449 y Archivos 4450 continúan pendientes de implementar con su servidor e interfaz reales.
- Extensiones: catálogo de manifiestos, reasignación de capacidades y puertos reservados 4460–4499 en 127.0.0.1, bajo demanda.
- Google y GitHub cuentan con flujos de autorización Device Code. OpenAI/Claude/Gemini permiten registrar credenciales cifradas; falta conectar los adaptadores de inferencia al chat.
- Catálogo 3333: solo aplicaciones publicadas y marcadas listas; los builds encontrados en proyectos ya no se consideran publicaciones. Actualmente el catálogo de releases está vacío hasta registrar artefactos terminados.
- Atención a clientes: creación y consulta de folios almacenados localmente en SQLite; aún no existe atención remota ni envío automático.
- Perfiles y detección de plataforma: Android/Termux, Linux, Windows y macOS. iOS/iPadOS todavía no aloja Infinity local en esta versión.
- El instalador de dependencias muestra primero el plan; requiere --install y confirmación para instalar. No compila llama-cpp-python automáticamente.
- termux-mcp 8080 no se modifica ni administra. Todo servicio Infinity sigue limitado a 127.0.0.1.
- GitHub Actions: validación más amplia. La ejecución 47428673675 falló antes de ejecutar pasos (sin runner/steps); 47428853168 estaba en cola al registrarse. No declarar CI aprobada.
- No se ejecutó ni instaló nada en el Android del usuario desde esta sesión; falta sincronizar y validar en Termux. El backend nativo de inferencia permanece opcional hasta comprobar compatibilidad.

Historial maestro: [docs/HISTORIAL_INFINITY.md](../docs/HISTORIAL_INFINITY.md).

## Ajuste final 2026-12-04 — Reasignación de capacidades

- Cada capacidad tiene módulo propietario canónico y los módulos núcleo declaran qué funciones implementan.
- Al reasignar una capacidad, Infinity actualiza su destino de planificación; si el módulo no declara esa capacidad, se muestra como pendiente y no como disponible.
- La reasignación no mueve código ni crea automáticamente el adaptador de ejecución del nuevo módulo; ese trabajo se completa cuando se construye el módulo destino.
- Verificación CI: los últimos jobs terminan sin runner ni pasos (`runner_id: 0`, `steps: []`); el último estaba en cola al consultar. Estado CI: sin aprobar, causa externa o indeterminada.
- El backend llama-cpp-python y las instalaciones del dispositivo siguen sin verificarse desde esta sesión.

Historial maestro: [docs/HISTORIAL_INFINITY.md](../docs/HISTORIAL_INFINITY.md).
