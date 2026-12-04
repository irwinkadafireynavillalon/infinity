# Plan de Implementación: KDF-LuX Rebranding y Persistencia

## 1. Rebranding Total
- **Renombrado:** Actualización de `strings.xml` (app_name), `metadata.json` (nombre), y `settings.gradle.kts` (rootProject) a **KDF-LuX**.
- **Manifest:** Inclusión de permisos `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS` y `INTERNET`.

## 2. Reestructuración de la Interfaz (MainActivity)
- **Barra Superior:**
    - Icono de KDF-LuX.
    - Botón de "Live/En Vivo" con icono prominente.
    - Menú desplegable centralizado: incluirá selección de IA, historial/nuevo chat, ajustes, herramientas de hardware, temas y seguridad.
- **Limpieza:** Se eliminará la barra de idiomas, botón de IA interna (ya en menú) y botones duplicados (escudo/auto).
- **Temas:** Actualización de `ThemeStudioDialog` para soportar personalización estilo CSS (bordes, fuentes, imágenes de fondo/icono basadas en URI).

## 3. Persistencia y Funcionalidad Background
- **KdfLuxService:** Implementación de un `Foreground Service` para mantener el orquestador activo permanentemente, incluso fuera de la aplicación.
- **Overlay (Always-on-top):** Configuración de una ventana flotante (usando `WindowManager`) permitiendo acceso rápido al orquestador sobre otras apps, siguiendo el permiso `SYSTEM_ALERT_WINDOW`.

## 4. IA Avanzada y Comandos
- **Comandos de Voz:** Integración profunda del `SpeechRecognitionHelper` para disparar acciones del orquestador mediante comandos verbales.
- **Gestión de Dispositivo:** El Orquestador usará `ComputeAccelerationManager` para optimizar procesos en tiempo real según el uso de IA.

---
¿Estás de acuerdo con este plan para avanzar con los cambios de KDF-LuX?
