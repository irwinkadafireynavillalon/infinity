# Revisión de capacidades y seguridad de repositorios KDF

Fecha: 2026-12-04. Inventario basado en el árbol y los archivos fuente de `KDF-Tools` y `KDF-STUDIO-TOOLS`.

## KDF-STUDIO-TOOLS · Estudios

El ViewModel de Android contiene funciones que deben preservarse al llevar la experiencia a Infinity APK: preferencias, escaneo de entorno, detección/selección de endpoints, selección de modelos locales, consulta del orquestador, cinco grupos funcionales, agentes ANC Relay, bitácora, compilación en Termux, observabilidad, RAG vectorial, TTS, adjuntos, telemetría, temas, categorías, marcas, procesadores, modos de conexión, visor de scripts, edición YAML, exportación ZIP, compartir logs y preflight de permisos.

También existe `KdfForegroundOrchestratorService`, con notificación persistente. El servicio es código Android de referencia; no se declara integrado en el servidor web ni habilitado en un APK final.

Studio muestra estas capacidades en `/tool-catalog` y distingue APIs ya disponibles, funciones parciales, referencias Android, adaptadores pendientes y funciones restringidas.

## KDF-Tools · Taller y módulos relacionados

El catálogo de Taller ahora enumera las operaciones heredadas: conectividad ADB/OTG/Wi-Fi, diagnóstico de bajo nivel, respaldos, limpieza, administración de aplicaciones, modo seguro, creación de USB booteable, reinicio, recuperación de bootloop, flasheo Moto G24/Stock/AOSP, EDL/BROM, diagnóstico Xiaomi/ARB, desbloqueo de bootloader, PayJoy, iCloud, IMEI y Root.

También registra las capacidades de la aplicación de origen: taxonomía universal, índice de firmware, URL Sanitizer, Optimizer, Auto-Healer, Security Guard, GSM/AT, StressLab, licencias/cuotas y panel comercial. Cada entrada tiene estado de integración o restricción; no se presenta como implementada por el solo hecho de existir en el repositorio fuente.

## Hallazgos de seguridad que impiden copiar código tal cual

1. El `app.py` de origen contiene una credencial de proveedor IA embebida en el código. No se copió a Infinity. Al estar en un repositorio público, debe tratarse como expuesta y rotarse en el panel del proveedor; retirar el texto del último commit no basta si permanece en el historial.
2. El motor heredado de bóveda de KDF-Tools utiliza XOR y material de clave estático. No es cifrado adecuado para guardar credenciales. Se marca bloqueado hasta sustituirlo por una bóveda autenticada con claves protegidas por el sistema.
3. El motor comercial contiene un secreto maestro por defecto. No se migra ni se habilita licenciamiento/facturación con ese valor.
4. El Auto-Healer heredado contiene rutas y puertos fijos y puede terminar procesos. No se conecta al guardián de Infinity.
5. `/api/execute` y comandos personalizados permiten ejecución amplia. No se incorporan al runtime allowlisted.
6. Los scripts de bypass financiero/activación, modificación de IMEI, desbloqueos no autorizados, flasheo genérico y carga de loaders se conservan como referencia bloqueada, no como acciones ejecutables.
7. StressLab puede saturar CPU, RAM, almacenamiento y red. Solo podrá integrarse con sandbox, límites de duración/temperatura/espacio y consentimiento explícito.

## Criterio de integración

- **Disponible:** existe una API de Infinity que realiza la operación indicada y puede devolver resultado observable.
- **Parcial:** parte del flujo existe, pero depende de Android, permisos, herramientas o proveedor.
- **Referencia:** se identificó la función de origen, pero falta un adaptador de Infinity.
- **Restringida:** requiere revisión manual, permisos o confirmación específica por impacto.
- **Bloqueada:** el comportamiento de origen no se ejecutará por riesgo de elusión, alteración de identificadores, credenciales inseguras o ejecución arbitraria.

La meta es conservar el mapa completo de capacidades sin confundir catálogo con implementación. Cada adaptación deberá tener contrato, permisos, pruebas, verificador y evidencia.
