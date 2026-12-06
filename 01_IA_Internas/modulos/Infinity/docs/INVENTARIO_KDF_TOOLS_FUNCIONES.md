# Inventario funcional completo de KDF-Tools para Infinity

Fecha: 2026-12-04. Este mapa evita perder capacidades del repositorio fuente al migrarlas a módulos Infinity. Los estados describen la integración en Infinity, no la existencia del código de origen.

## 1. Rutas de la aplicación KDF-Tools y destino en Infinity

| Ruta/función fuente | Destino Infinity | Estado de migración |
|---|---|---|
| `/`, `/api/status`, `/api/v1/services` | Sistema / Observabilidad | Estado y catálogo de servicios ya existen parcialmente en el núcleo. |
| `/studio` | Studio | Catálogo de funciones agregado; UI Android Compose se conserva como referencia para APK. |
| `/launcher` | Sistema / APK | Referencia Android; integrar launcher y navegación en APK. |
| `/browser`, `/api/browser/sanitize` | Web / Seguridad | UI y función web heredadas; el archivo Python de referencia está roto (contiene una ruta local en vez de código), por lo que queda pendiente un port seguro. |
| `/security`, `/api/security/guard-status` | Seguridad | Observabilidad existente; guardia heredada requiere adaptar rutas y políticas. |
| `/optimizer`, `/api/optimizer/run` | Sistema | Catálogo registrado; operaciones TRIM, limpieza y RAM requieren permiso y límites. |
| `/maps` | Mapas / Sistema | Referencia funcional; requiere proveedor, datos y permisos de ubicación. |
| `/assistant`, `/api/chat` | Infinity Chat | Reemplazado por el cerebro unificado, modelos locales y proveedor conectado opcional. |
| `/api/categories` | Taller | Taxonomía de dispositivos agregada al catálogo. |
| `/api/device_status` | Taller | Diagnóstico ADB de solo lectura disponible parcialmente. |
| `/api/ai_status` | Infinity / Inferencia | Estado de modelos y servicios disponible en el núcleo. |
| `/api/execute` | Herramientas/MCP | No se porta como ejecución arbitraria; se sustituye por runtime allowlisted. |
| `/media` | Media | Enrutamiento de generación/edición de imagen y vídeo existe en el módulo Media; funciones de imagen de KDF quedan mapeadas. |
| `/call`, `/api/ring_call` | Voz | Requiere API Android, permisos de llamada y consentimiento; no se activa en segundo plano sin permiso. |
| `/storage/<path>` | Archivos | Gestión de archivos central; se debe migrar el almacenamiento con controles de ruta. |
| `/mcp` | MCP | Catálogo y acciones MCP ya existen en Infinity. |
| `/market`, `/api/market/quotes`, `/api/market/portfolio`, `/api/market/paper/trade`, `/api/market/alerts` | Finanzas / Mercado | Funciones de mercado/paper trading separadas de Taller; requieren un módulo y conectores propios antes de integrarse. |
| `/api/security/vault` | Seguridad / Memoria | Bóveda heredada bloqueada por cifrado XOR y clave estática; sustituir antes de migrar. |
| `/api/v1/commercial/summary`, licencias | Administración | Referencia de negocio; no activar hasta reemplazar secretos predeterminados y definir el modelo comercial. |

## 2. Scripts de KDF-Tools

El catálogo de Taller enumera el índice de scripts completo y clasifica cada función:

- Diagnóstico/lectura: `diagnose_connectivity.sh` se cubre con Taller `/diagnostics`; `verify_hashes.sh` está adaptado como `files.verify_sha256` en Infinity, con ruta confinada al workspace o almacenamiento compartido Android, evidencia y métricas de aprendizaje. `payload_extractor.py` se adaptó como `taller.inspect_payload`: valida encabezado/offset OTA en solo lectura, no extrae ni flashea particiones. `low_level_diagnostic.sh` sigue como referencia.
- Mantenimiento con permiso: `backup_partitions.sh`, `clean_memory.sh`, `disable_blocker.sh`, `enter_safe_mode.sh`, `install_apk.sh`, `return_home.sh`, `create_usb_boot.sh`.
- Firmware/recuperación restringida: `download_firmware.sh`, `download_manager.sh`, `unbrick_recovery.sh`, `flash_moto_g24.sh`, `flash_aosp_gsi.sh`, `edl_flasher.sh`, `mitool_service.sh`.
- Multimedia, destino Media: `editar_imagen.sh`, `generar_imagen.sh`.
- No habilitar: `bootloader_unlock.sh`, `unlock_bootloader.sh`, `frp_universal_engine.sh`, `icloud_bypass.sh`, `imei_repair.sh`, `payjoy_unlock.sh`.
- Privilegios elevados y servicios: `nh_root_tool.sh`, `gcloud_cost_optimizer.sh`; se clasifican por separado y no se ejecutan automáticamente.

Además, `kdf_optimizer_core.py`, `kdf_security_core.py`, `kdf_url_sanitizer.py`, `kdf_monetization_engine.py`, `scripts/kdf_auto_healer.py`, `scripts/kdf_market_radar.py`, `scripts/kdf_security_guard.py`, `tools/gsm_modules/chimera_diag_engine.py` y `tools/gsm_modules/mitool_engine.py` están identificados en el mapa de capacidades. `kdf_url_sanitizer.py` resultó ser un puntero roto a una ruta Termux; su función se reconstruyó en `Seguridad/url_audit.py` como auditor local sin consultas de red, disponible en el panel y el runtime `security.audit_url`. Cada otra función requiere revisión/adaptación propia.

## 3. Integración de KDF-STUDIO-TOOLS

Se registran los grupos de funciones del ViewModel y pantallas Android: endpoints, modelos locales, cinco funciones de servicio, ANC Relay, bitácora, compilación APK, observabilidad, RAG, TTS, adjuntos, telemetría, temas, categorías, permisos, editor YAML, visor de scripts, exportación ZIP, logs, operaciones de reparación y servicio foreground.

El catálogo de Studio separa lo ya disponible de lo que requiere adaptador web o implementación APK. El código Kotlin no se ejecuta desde Python ni se copia como si fuera un servidor.

## 4. Seguridad y credenciales

- El código fuente de KDF-Tools contiene una credencial de proveedor IA embebida. No se copió a Infinity. Trátala como expuesta y rótala; el historial del repositorio puede conservarla.
- La bóveda heredada basada en XOR y el secreto maestro por defecto del motor comercial no se reutilizan.
- Los scripts de ejecución arbitraria, bypass, alteración de IMEI, flasheo y root no se conectan al ejecutor automático.
- Toda función con escritura, reinicio, instalación, flasheo, eliminación, llamada, pago o red externa debe declarar permisos, alcance, preflight, reversión cuando sea posible y evidencia.

## 5. Regla de completitud

El inventario es la lista de trabajo. Ninguna función se marca como integrada hasta que exista un adaptador Infinity, una interfaz, permisos definidos, pruebas y evidencia real. Las funciones bloqueadas siguen visibles para que no se pierda su referencia, pero no aparecen como botones ejecutables.

## 6. Integración prioritaria de módulos

- **Studio:** crear/listar proyectos, compilar cuando el SDK esté listo, editar con respaldo, validar XML/Kotlin/Java/Gradle DSL y consultar Git de solo lectura.
- **Taller:** diagnóstico, inspección APK de solo metadatos, hash y cabecera OTA; botones clean/TRIM/boost ahora muestran previsualizaciones reales de caché, disponibilidad de TRIM y RAM sin borrar/terminar; instalaciones de paquetes Termux usan grupos allowlisted y confirmación. Acciones de desbloqueo/IMEI/flasheo siguen aisladas.
- **Terminal / Infinity CLI:** consola local con sesión explícita, rutas confinadas y edición con respaldo; el CLI comparte el registro central y expone /studio, /taller, /terminal, /chatbot. No se creó ejecución shell vía chatbot.
- **Infinity Chatbot:** las herramientas allowlisted consultan los módulos; se añadieron validación de proyecto Studio y estado Git de solo lectura con evidencia y aprendizaje comunes.

## 7. Funciones APK que Infinity todavía no tiene

- Detector real de deepfakes, defensa contra toques sintéticos/overlays y protección NFC/IP/MAC: las vistas APK solo muestran mensajes o estados estáticos, sin backend que mida o bloquee esos eventos.
- Módulo de mapas/GPS: requiere integración y permisos explícitos de ubicación.
- Navegador conectado y reputación de sitios: Infinity solo analiza URL localmente; no abre la página ni consulta reputación.
- Telemetría de temperatura/voltaje/GPU/NPU y TRIM efectivo: no disponible de forma general en Termux sin APIs del fabricante o permisos privilegiados. El optimizador muestra RAM/cachés reales y no altera el dispositivo.
- Llamadas remotas: falta un servicio de señalización/llamada conectado.
- Bóveda heredada: bloqueada hasta reemplazar XOR/clave estática por criptografía adecuada.
- FRP/iCloud/PayJoy, IMEI, bootloader y flasheo EDL: permanecen bloqueados/restringidos.

## 8. Paquete descomprimido recibido

La carpeta `~/storage/shared/Download/Download` contiene recursos fusionados de varias APK; nombres como `AndroidManifest(1).xml` y `classes(8).dex` reflejan colisiones del proceso de extracción. `assets/app.py`, `assets/templates`, `assets/scripts` y `assets/lux_bridge.sh` corresponden al conjunto KDF-Tools/LuX ya inventariado. Las clases Android/Compose están mezcladas, por lo que no deben atribuirse pantallas a una APK sin separar cada paquete original.

`assets/lux_bridge.sh` es una plantilla conceptual: imprime que el servidor corre en `127.0.0.1:4250` pero no inicia un servidor. Infinity usa el registro de puertos existente; Inferencia está en 4444 e Infinity en 4445. No se añadió 4250.

La carpeta contiene además scripts bloqueados/restringidos. `disable_blocker.sh` incluye desactivación, suspensión y desinstalación de paquetes (incluidos MDM/financieros); los scripts de desbloqueo FRP/iCloud/PayJoy, alteración de IMEI, root y flasheo no se conectan al runtime. `clean_memory.sh` contiene borrado recursivo y `fastboot -w`; no se habilita como limpieza rutinaria.


## Preparación de caché grande y ahorro de contexto

Infinity integra `system.cache_inventory`, que resume la caché offline registrada con conteo, extensiones y tamaños (máximo 20 000 archivos por consulta). No lee contenido ni extrae APK/ZIP/modelos y omite enlaces simbólicos. También está disponible el CLI `python3 01_IA_Internas/modulos/Infinity/tools/cache_inventory.py RUTA --output inventario_cache.json` para revisar otra carpeta local.

Al recibir la caché de Chat, Studio y Taller, se podrá seleccionar por lotes manifests, documentación, scripts y modelos relevantes sin volcar los binarios al chat. La detección de deepfakes requiere un modelo clasificador y validación; se comprobará si la caché contiene alguno. Una transcripción o puntuación heurística no se presentará como prueba de autenticidad.

### Inspección APK desde Infinity Chatbot

Se conectó `taller.inspect_apk` al runtime supervisado. La herramienta limita las rutas a workspace/Download y usa `aapt` para obtener metadatos reales y SHA-256; no instala ni ejecuta la APK. Se ejecutó desde el runtime contra `KDF-Tools-LuX.apk` y devolvió paquete, versión, permisos y digest, con estado `completed`.

### Estado operativo de módulos prioritarios

- Chatbot: catálogo allowlisted, consulta módulos, evidencia y aprendizaje; inspección APK y herramientas Studio/Taller quedan disponibles con nombres explícitos.
- Studio: creación/edición y respaldo son operaciones reales; compilación ejecuta Gradle offline y solo funciona si el entorno tiene JDK, Gradle, Android SDK y dependencias locales. La validación estructural no sustituye una compilación.
- Taller: diagnóstico de herramientas/dispositivo y lectura APK usan datos y comandos reales; optimización reporta métricas observadas y no afirma que limpió o aceleró el equipo.
- Terminal/CLI: consultas locales a servicios con inicio administrado y rutas acotadas; el chatbot no ofrece shell arbitrario.
- Deepfakes: ausente. El árbol APK actual de 515 MiB no contiene modelo clasificador identificable; tampoco aparece entre los GGUF detectados. Se requiere el modelo y un flujo de inferencia real antes de habilitar el botón.
