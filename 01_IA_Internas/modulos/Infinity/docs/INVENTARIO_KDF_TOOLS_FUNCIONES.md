# Inventario funcional completo de KDF-Tools para Infinity

Fecha: 2026-12-04. Este mapa evita perder capacidades del repositorio fuente al migrarlas a módulos Infinity. Los estados describen la integración en Infinity, no la existencia del código de origen.

## 1. Rutas de la aplicación KDF-Tools y destino en Infinity

| Ruta/función fuente | Destino Infinity | Estado de migración |
|---|---|---|
| `/`, `/api/status`, `/api/v1/services` | Sistema / Observabilidad | Estado y catálogo de servicios ya existen parcialmente en el núcleo. |
| `/studio` | Studio | Catálogo de funciones agregado; UI Android Compose se conserva como referencia para APK. |
| `/launcher` | Sistema / APK | Referencia Android; integrar launcher y navegación en APK. |
| `/browser`, `/api/browser/sanitize` | Web / Seguridad | Búsqueda y lectura web existen; URL Sanitizer requiere portado y pruebas. |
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

- Diagnóstico/lectura: `diagnose_connectivity.sh`, `low_level_diagnostic.sh`, `verify_hashes.sh`, `payload_extractor.py` (parser pendiente de pruebas).
- Mantenimiento con permiso: `backup_partitions.sh`, `clean_memory.sh`, `disable_blocker.sh`, `enter_safe_mode.sh`, `install_apk.sh`, `return_home.sh`, `create_usb_boot.sh`.
- Firmware/recuperación restringida: `download_firmware.sh`, `download_manager.sh`, `unbrick_recovery.sh`, `flash_moto_g24.sh`, `flash_aosp_gsi.sh`, `edl_flasher.sh`, `mitool_service.sh`.
- Multimedia, destino Media: `editar_imagen.sh`, `generar_imagen.sh`.
- No habilitar: `bootloader_unlock.sh`, `unlock_bootloader.sh`, `frp_universal_engine.sh`, `icloud_bypass.sh`, `imei_repair.sh`, `payjoy_unlock.sh`.
- Privilegios elevados y servicios: `nh_root_tool.sh`, `gcloud_cost_optimizer.sh`; se clasifican por separado y no se ejecutan automáticamente.

Además, `kdf_optimizer_core.py`, `kdf_security_core.py`, `kdf_url_sanitizer.py`, `kdf_monetization_engine.py`, `scripts/kdf_auto_healer.py`, `scripts/kdf_market_radar.py`, `scripts/kdf_security_guard.py`, `tools/gsm_modules/chimera_diag_engine.py` y `tools/gsm_modules/mitool_engine.py` están identificados en el mapa de capacidades. Cada uno requiere revisión/adaptación propia.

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
