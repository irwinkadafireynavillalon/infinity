# Inventario de fuentes KDF y capa común de Infinity

Fecha de actualización: 2026-12-04. Este documento es la referencia viva de las fuentes, módulos, funciones integradas y límites conocidos. Distingue entre **integrado**, **parcial**, **referencia** y **pendiente**; no declara que un componente esté probado en el teléfono si no se ejecutó allí.

## Repositorios fuente identificados

| Repositorio | Archivos fuente inventariados | Aporte |
|---|---:|---|
| [KDF-Tools](https://github.com/irwinkadafireynavillalon/KDF-Tools) | 230 | Herramientas, UI web, catálogos, diagnóstico de dispositivos, scripts y documentación para Taller. |
| [KDF-STUDIO-TOOLS](https://github.com/irwinkadafireynavillalon/KDF-STUDIO-TOOLS) | 65 | UI Android/Compose, componentes KDF, pantallas de Studio, ViewModel y orquestación foreground. |
| [Laucher-LuX](https://github.com/irwinkadafireynavillalon/Laucher-LuX) | 94 | Gestos, asistente flotante, HUD, watchdog, persistencia, voz, aceleración y protección del dispositivo. |
| [studio-ao-imagen](https://github.com/irwinkadafireynavillalon/studio-ao-imagen) | 68 | Proveedores de imagen, gestor de modelos, caché, cola de trabajos, editor, proyectos, personajes y almacenamiento de claves. |
| [LinguaFlow](https://github.com/irwinkadafireynavillalon/LinguaFlow) | 54 | Tutor, sesiones conversacionales, voz, reglas, bóveda y aprendizaje de idiomas. |
| [Launcher-KDF](https://github.com/irwinkadafireynavillalon/Launcher-KDF) | 92 | Launcher Android, navegación, asistente, voz, gestos, seguridad, aceleración y sincronización con Termux. |

Los nombres KDF Estudios y KDF Looks se conservan como etiquetas de áreas del producto; las fuentes confirmadas son los repositorios anteriores. La lista ya está guardada aquí para no pedirla repetidamente.

## Mapa de integración por módulo

### Estudios · nuevo módulo
Fuente principal: LinguaFlow.
- **Integrado:** tutor local con selección de modelos GGUF, sesiones por materia, notas, planes de estudio, reglas, progreso, recuperación activa, repetición espaciada y técnica Feynman.
- **Integrado:** interfaz web propia, base SQLite local, consulta de modelos y caché offline.
- **Parcial:** dictado y lectura mediante SpeechRecognition/speechSynthesis del navegador.
- **Restringido:** VaultScreen hasta auditar su criptografía y manejo de secretos.
- **Referencia:** CamouflageScreen; no se implementa ocultación de identidad ni de procesos.
- Servicio dedicado: puerto 4446; consume inferencia 4444.

### Studio · creación de aplicaciones
Fuentes: KDF-STUDIO-TOOLS y partes de studio-ao-imagen.
- Catálogo de herramientas, componentes visuales, proyectos, terminal, explorador, editor, modelos, plantillas y constructor Android.
- Creación de proyectos Android y compilación APK a través de sus endpoints.
- Inventario de scripts y referencias del repositorio; no todos los scripts se ejecutan automáticamente.
- Servicio dedicado conservado en 4443.

### Taller · dispositivos y mantenimiento
Fuente: KDF-Tools.
- Inventario de scripts y herramientas, diagnóstico, ADB/Fastboot, USB/OTG, información de dispositivo, almacenamiento, batería, aplicaciones, protocolos y reportes.
- Catálogo clasificado por disponibilidad y riesgo.
- Flasheo, borrado, cambios de seguridad y operaciones destructivas no se exponen como ejecución automática sin controles específicos.
- Servicio dedicado conservado en 4442.

### Media · imagen y vídeo
Fuente: studio-ao-imagen.
- **Integrado:** catálogo de proveedores, perfil de aprendizaje, generación/edición/análisis de imágenes y generación/edición de vídeo.
- Los resultados se verifican como archivos de salida y se registran con SHA-256.
- La generación puede usar proveedores configurados o respaldo local; Veo y otros proveedores requieren credenciales propias. No se copian claves desde los repositorios fuente.
- Los servicios externos pueden tener coste; solo se invocan ante una solicitud explícita.

### Sistema, Seguridad y Voz
Fuentes: Laucher-LuX y Launcher-KDF.
- Se registran como referencias de integración: asistente flotante, gestos, HUD, watchdog, persistencia, arranque, aceleración y protección del dispositivo.
- Las funciones que requieren APIs Android nativas se reservan para la APK; Sistema y Seguridad exponen catálogos de referencia para FloatingAssistantService, HUD, gestos, watchdog, aceleración y DeviceShield/KdfDeviceGuard. El servidor web no puede conceder permisos físicos.
- El chat ya tiene TTS, transcripción HTTP, WebSocket de voz por fragmentos y WebSocket de tareas. `/voice/capabilities` publica el contrato y AgentToolRuntime expone `voice.capabilities` y `voice.transcribe`. La UI pide permiso de micrófono mediante el navegador.

### Núcleo Infinity
- Runtime de herramientas allowlisted, supervisor/refutador, bitácora de evidencias, caché offline, métricas de aprendizaje operativo, registro de modelos y cola persistente.
- El orquestador y el catálogo de extensiones conocen los módulos y sus capacidades.
- Supabase, memoria/RAG, MCP y los servicios existentes se conservan.

## Componentes comunes implementados

- `capability_inventory.py`: inventaría carpetas, scripts y rutas FastAPI mediante AST sin importar ni ejecutar servidores. Incluye rutas anidadas y WebSockets.
- `agent_runtime.py`: ejecuta herramientas registradas, valida resultados y adjunta evidencias. Su herramienta `agent.autonomous_task` pide al modelo local un plan JSON de hasta seis pasos, valida nombres y argumentos contra el allowlist, ejecuta cada paso por separado y exige evidencia íntegra para marcar la tarea completa. Inicia servicios bajo demanda.
- `task_supervisor.py`: ciclo acotado de ejecución, refutación, corrección y verificación.
- `task_queue.py`: cola SQLite persistente; retoma tareas en cola al iniciar el servidor. Las tareas interrumpidas se marcan `needs_attention` y no se repiten a ciegas. El endpoint `/chat` deriva encargos de trabajo a esta cola y publica cambios por `/ws/tasks`.
- `evidence_store.py`: bitácora JSONL, hash de eventos y archivos, redacción básica y verificación de integridad.
- `learning_store.py`: métricas de éxito/fallo y latencia por herramienta; no guarda prompts ni entrena pesos.
- `model_registry.py`: perfiles para chat, código, visión, embeddings y análisis; excluye de selección de chat modelos no aptos o dañados.
- `offline_cache.py`: cuota independiente predeterminada de 200 MiB por módulo/categoría, escritura atómica y SHA-256. Runtime ofrece guardar y recuperar recursos locales no sensibles.
- Endpoints comunes de capacidades/caché en Studio, Taller, Media, Archivos, Memoria, Seguridad y Sistema; el inventario global se expone desde Servidor.
- WebSockets: `/ws/tasks` para estados y `/ws/voice` para audio por fragmentos; la transcripción actual devuelve resultado final, no parciales en vivo.

## Puertos conservados

| Servicio | Puerto |
|---|---:|
| Inferencia local | 4444 |
| Chat / interfaz principal | 4445 |
| Estudios | 4446 |
| Taller | 4442 |
| Studio | 4443 |
| Media | 4447 |
| Seguridad | 4448 |
| Sistema | 4449 |
| Archivos | 4450 |
| MCP catálogo | 4451 |
| Memoria | 4453 |

El llama-server legado en 4452 no se elimina hasta completar la migración y verificar el motor interno. Supabase permanece intacto.

## Base Android dentro de Infinity

- El proyecto KDF-Studio bajo `Studio/apk/KDF-Ecosystem/KDF-Studio` es la base Android elegida; los demás árboles Android se conservan como fuentes de componentes hasta migrar y validar sus funciones.
- La APK conversa con `127.0.0.1:4445/chat`, consume el mismo modelo de inferencia en 4444, escucha `/ws/tasks` y envía audio por `/ws/voice`.
- Se eliminó del cliente el token maestro fijo y la dependencia de endpoints heredados 8888/4250. La firma release depende de variables seguras, no de contraseñas predeterminadas.
- Se añadió un servicio foreground con notificación y supervisión de salud de 4445/4444, además de receptor de arranque. Es un monitor; no puede iniciar ni garantizar la supervivencia del proceso Termux.
- No hay ZIP ni APK binarios en el árbol actual; los proyectos que antes se describían como paquetes están desplegados como fuentes y recursos dentro de `Studio/apk/`.

## Límites reales y pendientes

1. El inventario no certifica en el dispositivo cada script de KDF-Tools ni cada función Kotlin; las funciones de riesgo quedan etiquetadas y no se ejecutan por simple descubrimiento.
2. El caché offline está conectado a herramientas y módulos; los modelos GGUF grandes permanecen en su carpeta local de modelos y no se duplican dentro de la cuota de 200 MiB.
3. El aprendizaje actual es operativo (fiabilidad/latencia y memoria de sesiones), no entrenamiento automático de pesos GGUF.
4. La cola trabaja mientras el proceso del servidor está vivo. Si Android termina Termux, conserva estado y recupera tareas pendientes, pero no puede seguir ejecutándose sin el servicio foreground nativo y las políticas de batería.
5. La APK y la integración WebView/servicio foreground aún requieren proyecto Android final, SDK/Gradle y permisos Android concedidos por el usuario.
6. El micrófono exige permiso del navegador o de Android; ningún WebSocket puede concederlo por sí mismo.
7. GitHub Actions está configurado, pero las últimas ejecuciones terminaron en fallo sin pasos ni logs accesibles; no se puede atribuir todavía a un test concreto ni declarar CI aprobado.
8. Las pruebas automatizadas están añadidas al workflow; hasta disponer de runner o ejecución local, no se afirma que hayan pasado.
9. No se trasladan claves, tokens, contraseñas ni archivos `.env` de los repositorios fuente. El cliente Android KDF-Studio ya no incluye el token maestro heredado.
10. La conexión física USB/ADB, permisos de micrófono, notificaciones y ejecución sostenida dependen del dispositivo, Android, Termux y permisos concedidos.

## Regla de trabajo permanente

Inspeccionar los repositorios fuente y el módulo existente antes de crear duplicados; integrar primero, conservar capacidades, documentar el estado real, ejecutar refutación/evidencia y agrupar cambios coherentes en `main`. No pedir al usuario repetir la lista de repositorios ni convertirlo en probador de cada microcambio. Solicitar intervención únicamente cuando haga falta una credencial, permiso físico, una decisión irreversible o una limitación real del dispositivo.
