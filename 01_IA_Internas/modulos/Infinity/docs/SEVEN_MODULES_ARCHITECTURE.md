# Infinity — arquitectura funcional de siete módulos

Estado: blueprint de integración; no declara implementadas las funciones que aún requieren adaptadores Android, permisos, hardware o servicios externos.

## Puertos y límites

| Módulo | Puerto | Función |
|---|---:|---|
| INFINITY | 4445 | Chat, agente, voz, multimedia, historial y contexto local |
| TALLER | 4442 | Diagnóstico, pruebas, bitácora y reparación autorizada |
| STUDIO | 4443 | Creación, edición, QA y compilación de aplicaciones |
| SEGURIDAD | 4448 | Privacidad, red, alertas y auditoría del propio dispositivo |
| SISTEMA | 4449 | Aplicaciones, permisos, recursos y estado Android |
| ARCHIVOS | 4450 | Workspace, explorador, bóvedas e importación |
| MCP / SKILLS / TOOLS | 4451 | Catálogo único, playbooks y cliente del MCP existente |

La Terminal local es un servicio transversal compartido por Studio y Taller (y accesible desde los demás módulos), no un segundo servidor MCP ni otro catálogo paralelo. El puerto 8080 continúa reservado al termux-mcp existente.

## Contratos comunes

- Los módulos se registran en el manifiesto central y exponen health/status antes de habilitar acciones.
- Cada acción declara: identificador, módulo, descripción, requisitos, permisos, riesgo, modo de ejecución y si requiere confirmación.
- Las acciones de lectura pueden ejecutarse sin confirmación cuando el permiso ya existe. Toda escritura, instalación, flasheo, cambio de red, desinstalación o modificación del dispositivo exige confirmación explícita.
- Los resultados incluyen estado, hora, duración, evidencia/log y errores accionables.
- El caché es por módulo y cuota lógica de 200 MiB; el administrador compartido impone límites, TTL, SHA-256 y limpieza LRU. La cuota no garantiza 200 MiB físicos libres.
- Los procesos largos deben poder cancelarse y reportar progreso; los trabajos en segundo plano guardan estado recuperable.
- Los adaptadores deben detectar capacidades reales del dispositivo. Nunca presentar como disponible una acción que Android, el fabricante, el hardware o los permisos no permitan.

## INFINITY — 4445

Chat con historial y marcas de tiempo; copiar/compartir/reproducir; pausar/continuar; adjuntos de hasta diez elementos en cola sin envío automático; texto, imagen, vídeo y documentos; audio a texto y texto a audio; lector y editor multimedia; resultados dentro del chat; estados de pensamiento/progreso; trabajos foreground/background; conectividad y fuentes; solicitud de herramientas con aprobación. Caché geográfica/temática de 200 MiB para las zonas y fuentes definidas por el propietario, con actualización, fecha de captura, caducidad y atribución de fuente.

## STUDIO — 4443

Generación APK/AAB, PWA, web Vite + React 19 + TypeScript + Tailwind, híbridas Capacitor/WebView y ZIP. Entradas prompt técnico, Blueprint JSON v3.4 y referencias visuales. SDKs seleccionables: Compose Material 3, Room, Retrofit/Ktor, Firebase/Supabase, Gemini, CameraX y sensores. Editor con lint/format/diagnóstico Kotlin, TS, HTML, CSS y JSON. Selector de modelo local/nube y parámetros validados; bóveda de prompts; etapas de configuración, arquitectura, sandbox, QA y diff. Toolchain detectable: JDK, Gradle/AGP, Android SDK, platform-tools, build-tools, AAPT2, D8/R8, NDK, CMake, Clang, bundletool, zipalign y apksigner. Firma V2/V3 sólo si la versión instalada lo soporta. Caché de 200 MiB para artefactos y paquetes. Publicación en catálogo requiere revisión y confirmación.

## TALLER — 4442

Pruebas de pantalla/táctil, cámaras, audio, sensores, GPS, Bluetooth, radio celular cuando Android exponga esos datos, batería y registros. Identificación ADB/Fastboot/Recovery/Download/EDL/BROM; extracción de APKs; análisis de bloatware con riesgo; bitácora de reparación y refacciones; compilación/firma de utilidades; acceso autorizado a Enpresa-O. Firmware: catálogo por modelo/región/variante, hashes, respaldo, compatibilidad y guía verificable antes de escribir. Recovery/TWRP sólo con imagen compatible y procedencia comprobada. Las operaciones de desbloqueo y flasheo requieren propiedad/autorización, advertencia de borrado, verificación del dispositivo y confirmación final. No implementar bypass de cuentas, FRP, MDM, ni alteración de IMEI/identificadores. Caché de 200 MiB con limpieza selectiva.

ChimeraTool y otras cajas comerciales se integran como proveedores externos sólo mediante sus interfaces/licencias oficiales; no redistribuir binarios, credenciales o mecanismos propietarios. Medición eléctrica real requiere instrumento externo compatible; sensores del teléfono no sustituyen un multímetro.

## SEGURIDAD — 4448

Inventario y alertas de APN/VPN/DNS/USB; perfiles APN documentados; WireGuard/OpenVPN/IKEv2 sólo mediante APIs/paquetes oficiales y credenciales del usuario; DNS privado DoT/DoH; monitor de red; estado de Bluetooth/NFC/P2P/Wi-Fi/ADB; auditoría de permisos y paquetes; protección anti-phishing/anti-tracking en componentes propios; bóveda de activos y excepciones explícitas. MAC aleatoria y restricciones de identificadores dependen de Android/OEM y no se fuerzan. No prometer protección contra evil twin/ARP/BADUSB sin sensores y controles reales. Códigos USSD/MMI se muestran como accesos manuales, con aviso y sin ejecutarlos automáticamente.

## SISTEMA — 4449

Inventario de apps (paquete, versión, origen, tamaño disponible, permisos); exportar APK cuando Android lo permita; deshabilitar/desinstalar sólo con permiso y advertencia; métricas disponibles de RAM/heap/storage/batería; perfiles de rendimiento como recomendaciones salvo API privilegiada; lista blanca de procesos y wakelocks sólo con soporte real. No prometer control GPU/NPU, swap/ZRAM o procesos protegidos sin root/API del fabricante.

## ARCHIVOS — 4450

SAF/Storage Access Framework como vía primaria; explorar ubicaciones autorizadas; crear/copiar/mover/renombrar/compartir/eliminar con confirmación; Workspace; bóvedas Vault/files/shared_apks; importación de GGUF, JSON, scripts, parches y ZIP; separación de proyectos/modelos/backups/temporales; limpieza no destructiva. No asumir acceso irrestricto a /data ni a todo /storage/emulated/0.

## MCP / SKILLS / TOOLS — 4451

Cliente del termux-mcp existente en 8080; no crear otro servidor MCP. Catálogo deduplicado con origen, estado, alcance, permisos, riesgo y política de aprobación. Skills y playbooks versionados; contexto local indexado (archivos, esquemas, documentación y cachés). Confirmar antes de instalar, ejecutar comandos con efectos o modificar archivos. Aislar secretos y no registrar tokens en logs.

## Terminal local compartida

Entorno privado administrado por Infinity, con sesiones, historial, editor, explorador y perfiles de herramientas. Debe detectar ABI/Android, instalar dependencias compatibles en espacio privado, verificar checksums, mantener inventario y exponer APIs limitadas a Studio/Taller. No se presenta como reemplazo completo de Termux hasta que sus comandos, almacenamiento, permisos y compatibilidad estén implementados y probados. Android no permite instalar paquetes del sistema ni elevar privilegios silenciosamente.

## Orden de implementación y aceptación

1. Inventario de endpoints, pantallas, scripts y permisos existentes; evitar duplicados.
2. Registro común, health checks, caché y cola de trabajos.
3. Terminal privada y contratos de ejecución/confirmación.
4. Studio y Taller, reutilizando interfaces existentes.
5. Seguridad, Sistema y Archivos con APIs Android disponibles.
6. INFINITY y MCP integrados con chat, adjuntos, skills y fuentes.
7. Pruebas automatizadas, pruebas en dispositivo y matriz de funciones disponibles/no disponibles.

Una función sólo se marca **implementada** cuando existe UI + backend/adaptador + control de permisos + prueba o evidencia. Un botón o una descripción no constituyen implementación.
