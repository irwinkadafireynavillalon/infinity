# Infinity: extensiones, crecimiento y cuentas vinculadas

Infinity desacopla sus capacidades de los módulos que las presentan. Los manifiestos amplían el catálogo sin reemplazar el cerebro. Una capacidad puede reasignarse a otro módulo sin reescribir el orquestador ni mover físicamente el código.

## Agregar un módulo

1. Crear Infinity/extensions/modules/<id>/.
2. Copiar Infinity/extensions/module.template.json como module.json y cambiar id, label, version, root, capacidades y rutas.
3. Para un módulo web ASGI, implementar server.py con app FastAPI y declarar su ruta importable en service.app.
4. Pulsar Sincronizar módulos. El descubrimiento solo lee JSON; no instala paquetes ni ejecuta código.
5. Asignar un puerto del bloque 4460-4499 desde la interfaz.
6. Activar el módulo y, por separado, confirmar el inicio de su servicio.

Los nuevos módulos permanecen en 127.0.0.1. Los puertos no se mantienen escuchando vacíos: solo se enlazan al iniciar el servicio. Esto evita exponer sockets sin uso y deja margen para crecer en el teléfono y después en una computadora.

## Reasignar funciones

En Extensiones y cuentas se selecciona el nuevo módulo propietario y se confirma Mover. Infinity guarda la asignación fuera del repositorio en ~/.config/infinity/extensions.json y plan_request devuelve el nuevo módulo como destino. No se mueve ni se borra el código original. El módulo destino debe declarar esa capacidad en su catálogo/manifiesto para que se marque como implementada; si no la declara, aparecerá como pendiente y no se presentará como disponible. El cambio de propietario es enrutamiento de planificación, no transfiere automáticamente el código ni crea un adaptador de ejecución: ese adaptador debe formar parte del módulo destino.

## Escalar del teléfono a una computadora

La raíz modular se resuelve con INFINITY_MODULES_ROOT y los manifiestos usan rutas relativas. Para migrar, copiar repositorio, modelos, datos y configuración, preparar el entorno Python de la computadora y mantener los contratos de manifiesto. Tamaño de modelo, hilos, aceleración y servicios se ajustan por hardware sin cambiar los identificadores. Los datos privados y credenciales se migran por separado y cifrados; nunca copiar vault.key ni credenciales a GitHub.

## Cuentas y proveedores

- Google: OAuth 2.0 Device Flow con permiso inicial de identidad (openid email profile), compatible con el teléfono sin redirección loopback. Registra un OAuth Client de tipo TVs y dispositivos de entrada limitada y configura INFINITY_GOOGLE_CLIENT_ID; INFINITY_GOOGLE_CLIENT_SECRET es opcional según el cliente. Drive, Gmail y Calendar todavía requieren conectores y permisos separados.
- GitHub: OAuth Device Flow. Registra una OAuth App, habilita Device Flow y configura INFINITY_GITHUB_CLIENT_ID. Se solicita inicialmente read:user; permisos de repositorio se añadirán solo cuando hagan falta.
- OpenAI API: usa una clave de proyecto API. ChatGPT y API tienen facturación separada. Algunas suscripciones Pro/Business elegibles pueden reclamar créditos para una organización API; Infinity sigue requiriendo una clave de proyecto para el adaptador API.
- Claude API: usa una clave de Claude Console. La suscripción Claude y su API tienen facturación separada.
- Gemini API: usa una clave de Google AI Studio, independiente del permiso OAuth de Google.
- Proveedor compatible: guarda una clave para una API compatible con OpenAI; INFINITY_CUSTOM_API_BASE_URL configura su URL base.
- Supabase: la integración existente permanece intacta.

Las claves API y tokens OAuth se cifran con AES-256-GCM en ~/.config/infinity/credentials.enc. La llave se crea localmente como ~/.config/infinity/vault.key; los archivos tienen permisos restrictivos y nunca se escriben en el repositorio. La dependencia opcional está en Servidor/config/requirements-integrations.txt. Si no está disponible, Infinity rechaza guardar secretos; nunca usa almacenamiento en texto plano. Desvincular elimina la credencial cifrada local; un token emitido puede requerir revocación en el portal del proveedor.

Vincular una identidad o guardar una clave no significa que todos los servicios del proveedor ya estén conectados al cerebro. Adaptadores para modelos, Drive/Calendar, repositorios y herramientas se incorporan como extensiones que consumen tokens con permiso mínimo. Cada integración debe pedir confirmación antes de cambios externos.

## API local

- GET /extensions/catalog y POST /extensions/sync: módulos, capacidades y sincronización segura.
- GET /extensions/ports y POST /extensions/ports/allocate: reserva de puertos.
- POST /extensions/reassign, /extensions/activate y /extensions/start: cambios que requieren confirmación.
- GET /integrations/catalog: estado de proveedores sin exponer secretos.
- POST /integrations/{provider}/credential y /disconnect: alta/baja local confirmada.
- POST /integrations/google/device/start y /integrations/google/device/poll.
- POST /integrations/github/device/start y /poll.

Todo se sirve desde 4445 en 127.0.0.1. No se crea otro MCP ni se toca termux-mcp 8080.
