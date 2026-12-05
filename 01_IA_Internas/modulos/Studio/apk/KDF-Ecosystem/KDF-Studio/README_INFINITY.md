# KDF Studio integrado en Infinity

Esta carpeta contiene el proyecto Android nativo seleccionado como base de la futura APK Infinity. Los otros proyectos Android y herramientas que viven bajo `Studio/apk/` se mantienen como fuentes de componentes hasta completar su migración y validar que no quede ninguna función útil sin integrar.

## Arquitectura de conexión

- Chat local: `http://127.0.0.1:4445/chat`.
- Proveedor de cuenta ChatGPT: `provider=chatgpt_account`, administrado por el servidor Infinity; no se guarda token en la APK.
- Inferencia GGUF: servidor central de Infinity en `4444`.
- Estado de tareas: `ws://127.0.0.1:4445/ws/tasks`.
- Voz: `ws://127.0.0.1:4445/ws/voice`, configuración JSON, fragmentos binarios y resultado final.
- Servicio foreground Android: notificación persistente y comprobación de salud de 4445/4444.
- Receptor de arranque: solicita reactivar el monitor después de BOOT_COMPLETED, sujeto a las restricciones del fabricante y Android.

## Seguridad y firma

- Se retiró el token maestro fijo y los endpoints heredados 8888/4250.
- No se incluyen claves de proveedores ni contraseñas de firma.
- Para una compilación release firmada, suministrar por variables de entorno o Gradle properties: `INFINITY_RELEASE_STORE_FILE`, `INFINITY_RELEASE_STORE_PASSWORD`, `INFINITY_RELEASE_KEY_ALIAS`, `INFINITY_RELEASE_KEY_PASSWORD`.
- Sin esas cuatro variables, no se configura una firma release personalizada.

## Estado real y limitaciones

El servicio foreground supervisa el servidor local; no puede iniciar ni garantizar la supervivencia del proceso Termux. El inicio de Termux, el permiso de micrófono, notificaciones, USB y la exclusión de optimización de batería dependen de permisos y ajustes Android. Android y los fabricantes pueden detener procesos aunque exista un servicio foreground. La función VPN heredada se dejó desregistrada porque el código anterior no reenviaba paquetes y podía dejar sin conexión al dispositivo.

La compilación APK todavía debe ejecutarse en un entorno Android SDK/Gradle y validarse en el dispositivo destino. No se declara una APK compilada ni probada por el simple hecho de actualizar el proyecto fuente.
