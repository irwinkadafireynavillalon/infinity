# Inventario de fuentes KDF y capa común de Infinity

Fecha: 2026-12-04. Este documento distingue entre repositorios encontrados, estructura inventariada y funciones ya integradas. No declara que todo el código de origen esté probado.

## Repositorios fuente identificados en la cuenta

| Repositorio | Archivos fuente inventariados | Aporte que debe aprovechar Infinity |
|---|---:|---|
| [KDF-Tools](https://github.com/irwinkadafireynavillalon/KDF-Tools) | 230 | Herramientas, web UI, catálogos, configuración de dispositivos, scripts y documentación técnica para Taller/Tools y servicios relacionados. |
| [KDF-STUDIO-TOOLS](https://github.com/irwinkadafireynavillalon/KDF-STUDIO-TOOLS) | 65 | UI Android/Compose, componentes premium, pantallas de Studio, ViewModel y servicio de orquestación en primer plano. |
| [Laucher-LuX](https://github.com/irwinkadafireynavillalon/Laucher-LuX) | 94 | Gestos, asistente flotante, HUD, watchdog, persistencia, voz, aceleración y protección del dispositivo. |
| [studio-ao-imagen](https://github.com/irwinkadafireynavillalon/studio-ao-imagen) | 68 | Proveedores multi-motor de imagen, gestor de modelos, caché, cola de trabajos, editor, proyectos, personajes y almacenamiento seguro de claves. |
| [LinguaFlow](https://github.com/irwinkadafireynavillalon/LinguaFlow) | 54 | Tutor profundo, sesiones conversacionales, voz, reglas, bóveda y aprendizaje de idiomas. |
| [Launcher-KDF](https://github.com/irwinkadafireynavillalon/Launcher-KDF) | 92 | Launcher Android, navegación, asistente, voz, gestos, seguridad, aceleración y sincronización con Termux. |

Los nombres KDF Estudios y KDF Looks se tratan como etiquetas de áreas solicitadas, no como repositorios confirmados con esos nombres exactos. Las fuentes identificadas arriba y el mapa vivo de integración son la referencia para evitar pedir de nuevo la lista.

## Funciones y componentes que se deben rescatar

### Studio / Estudios
- UI Compose y componentes visuales KDF de KDF-STUDIO-TOOLS.
- Creación y edición de proyectos, terminal, explorador de archivos, visor/editor de código, resaltado de sintaxis, paneles de modelos y orquestación.
- Motores y herramientas de compilación Android: Kotlin, Java, Gradle, SDK, ADB, construcción y verificación de APK.
- Proveedores de imagen y proyectos creativos de studio-ao-imagen, conectados al módulo Media cuando sean funciones multimedia y no al flujo de creación de apps.
- Tutor y voz de LinguaFlow como herramientas auxiliares de aprendizaje, no como segundo cerebro.
- Servicio foreground y notificaciones solo en la aplicación Android, sujetos a las reglas de Android y permisos concedidos.

### Taller / Tools
- Diagnóstico de hardware y software, ADB/Fastboot, USB/OTG, inventario, información de dispositivo, almacenamiento, batería y aplicaciones.
- Catálogo de protocolos y referencias por fabricante/modelo, documentación, casos, lotes, reportes y pruebas.
- Diagnóstico de PC, medios de arranque, recuperación oficial y herramientas de mantenimiento autorizadas.
- Scripts de origen clasificados antes de exponerlos. El inventario no convierte scripts en acciones ejecutables: cualquier escritura, borrado, flasheo o cambio de seguridad necesita controles separados y evidencia.

### Núcleo compartido
- Un único orquestador, memoria, modelos, MCP/Tools, permisos y supervisor.
- Servicios y tareas persistentes, estado de primer/segundo plano y canales WebSocket donde el runtime y la plataforma los soporten.
- Interfaces propias por módulo, coordinadas desde Chat Infinity.

## Cambios de infraestructura incorporados en esta etapa

- `capability_inventory.py`: recorre todas las carpetas de módulos y sus directorios `tools`, `herramientas`, `scripts` y `suite`; descubre archivos sin importarlos ni ejecutarlos. Los endpoints `/capabilities` de Studio y Taller exponen sus inventarios.
- `offline_cache.py`: caché por módulo/categoría con cuota independiente predeterminada de 200 MiB por carpeta, almacenamiento atómico, SHA-256 y consulta de uso. Studio y Taller exponen `/offline-cache`.
- `evidence_store.py`: bitácora JSONL privada, hash de cada evento, redacción básica de credenciales, huella SHA-256 de archivos y verificación de integridad.
- Pruebas unitarias para inventario, cuotas, aislamiento de carpetas, traversal, evidencias y redacción.
- CI: la validación de capacidades ya no exige un total fijo obsoleto; comprueba que el conjunto mínimo requerido permanezca presente.

## Límites de esta entrega

1. El inventario descubre archivos y metadatos; no certifica que cada herramienta funcione en el dispositivo.
2. El caché ofrece almacenamiento local y cuotas; cada gestor de modelos/proveedores debe conectarlo a descargas oficiales y verificadas.
3. El almacén de evidencias está creado y probado por pruebas automatizadas en CI pendiente; el runtime del agente debe registrar cada ejecución y cada refutación para que exista trazabilidad completa de tareas.
4. El refutador aún necesita conectarse al ejecutor genérico de herramientas y a la API/UI del chat. No se declara terminada la autonomía de Infinity.
5. La compatibilidad de USB, ADB, micrófono, notificaciones y segundo plano depende del dispositivo, versión de Android, permisos y servicios del sistema.
6. No se trasladan claves, tokens ni archivos `.env` de los repositorios fuente al repositorio Infinity.
