# Integraciones locales de Infinity

Infinity lee la configuración de `01_IA_Internas/modulos/Servidor/config/.env` al iniciar. Usa `.env.example` como plantilla y no subas el archivo `.env`.

## Supabase

El cliente interno de Infinity usa la API REST de Supabase para memoria compartida, bitácora y catálogo de herramientas. Completa `SUPABASE_URL` y `SUPABASE_SECRET_KEY` en `.env`. La clave secreta debe quedarse en el backend local; no la copies a la interfaz del navegador ni al repositorio. Reinicia Infinity para que los servicios nuevos hereden la configuración.

## ChatGPT

En **Caja de herramientas y conexiones**, elige **Continue with ChatGPT**. El vínculo usa OAuth con PKCE. Autoriza el permiso de uso del plan para usar ChatGPT desde el selector del chat. Esto no da acceso a las conversaciones de ChatGPT. Infinity guarda tokens cifrados en su bóveda local; la clave de cifrado y los tokens no se publican.

## Google

El vínculo de Google actual autentica la identidad mediante Device Flow. Configura `INFINITY_GOOGLE_CLIENT_ID` con un OAuth Client de dispositivos de entrada limitada. Este permiso no concede acceso a Drive, Gmail ni Calendar. Gemini API usa una clave distinta y requiere su propio adaptador de ejecución.

## Claves de proveedores

Las claves que se escriben en la caja de herramientas quedan cifradas localmente. Que una clave se guarde no implica que el proveedor ya esté disponible en el chat: comprueba el estado del adaptador que muestra Infinity antes de seleccionarlo.
