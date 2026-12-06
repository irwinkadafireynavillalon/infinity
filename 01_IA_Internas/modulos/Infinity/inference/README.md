# Infinity Local AI Engine

Infinity conserva su API de inferencia en `127.0.0.1:4444` y el registro central en `Infinity/registry.json`. El engine separa selección, estado, sesiones y caché de los motores concretos. Los módulos consumen `/v1/chat/completions`; no necesitan importar adaptadores.

## Componentes reutilizados

- `inference/server.py`: servicio FastAPI existente, ampliado con API compatible con OpenAI, estado, sesiones y administración.
- `model_registry.py` y `models/Modelos_GGUF/`: inventario y reglas de selección existentes. GGUF se trata como formato.
- `service_manager.py`: único administrador de procesos y puertos; el nuevo CLI lo invoca.
- `agent_runtime.py` y `MCP/server.py`: registro y permisos de herramientas existentes; el transporte MCP estándar se expone en el servicio actual `:4451`.
- `Memoria/server.py`, `Memoria/api.py` y `Infinity/libs/nube.py`: interfaces actuales de memoria y Supabase; esta integración no modifica sus datos ni configuración.

## Infinity Engine

`inference/engine.py` contiene selección de modelos, preferencia y fallback de backends, snapshot de CPU/RAM/plataforma, sesiones volátiles con TTL y caché LRU para respuestas deterministas (`temperature=0`). El router reutiliza `select_model_for_prompt` y las reglas por tarea; no copia la lógica de la memoria ni guarda sesiones en Supabase.

Los adaptadores implementan `inference/backends/base.py`:

1. `llama-server` residente (reutiliza el servidor disponible si tiene el modelo pedido; nunca termina un proceso ajeno).
2. `llama-cpp-python` residente.
3. `llama-cli` one-shot de `llama.cpp`.
4. `onnxruntime-genai` opcional para carpetas con `genai_config.json`; requiere que esa biblioteca esté instalada manualmente en una plataforma compatible.

`INFINITY_BACKEND=auto|llama-server|llama-cpp-python|llama-cli|onnxruntime-genai` configura el preferido al arrancar. Si el backend preferido falla, se prueban los demás compatibles. No se instalan runtimes ni toolchains automáticamente. Un backend nuevo implementa `BackendAdapter`, anuncia sus formatos y se registra en `InfinityEngine`; el servidor y consumidores siguen iguales.

## APIs

- `GET /health`: backend, modelo, capacidades, CPU/RAM, ruta, caché y sesiones.
- `GET /v1/models`: modelos detectados.
- `POST /v1/chat/completions`: contrato OpenAI, SSE, selección automática y metadatos `infinity`.
- `GET /v1/capabilities`: consulta capacidades reales de texto, voz e imagen en sus módulos existentes.
- `POST /v1/audio/transcriptions`, `/v1/audio/speech`, `/v1/images/generations`, `/v1/images/edits` y `/v1/vision/analyze`: fachada única que delega a Infinity Voice y Media; conserva el estado real del proveedor (por ejemplo, `fallback` cuando la edición no fue generativa por IA).
- `POST /admin/load`: preparar un modelo.
- `GET /admin/backends`, `POST /admin/backend`: detectar y preferir un motor (`{"backend":"auto"}` para volver a selección automática).
- `GET|POST /v1/sessions`, `GET|DELETE /v1/sessions/{id}`: sesiones volátiles en memoria del proceso.
- `POST /admin/cache/clear`: limpiar la caché volátil.
- `POST /admin/unload`: liberar recursos que Infinity inició; los procesos externos se dejan en ejecución.
- `GET /admin/models`: inventario con formato y tareas.
- `POST /admin/models/download`: descarga explícita HTTPS; requiere `confirm:true`, nombre declarado en registro, firma GGUF, límite de tamaño y no sobrescribe archivos existentes.
- `POST /mcp` en el servicio existente `127.0.0.1:4451`: MCP Streamable HTTP/JSON-RPC (`initialize`, tools, resources, prompts/list y ping).

Una sesión dura en RAM del proceso, caduca al cabo de 24 horas y se limita a 128 sesiones. No se persiste a disco ni se envía a Supabase. Recursos MCP de memoria solo consultan salud/estadísticas a través de la API existente; no leen documentos.

## Infinity CLI

Desde `01_IA_Internas`:

```sh
python -m modulos.Infinity status
python -m modulos.Infinity diagnose
python -m modulos.Infinity models list
python -m modulos.Infinity models load gemma-3-270m-it-Q4_K_M.gguf
python -m modulos.Infinity backend list
python -m modulos.Infinity backend use auto
python -m modulos.Infinity backend unload
python -m modulos.Infinity chat "Hola"
python -m modulos.Infinity chat --session sess_ID
python -m modulos.Infinity run gemma-3-270m-it-Q4_K_M.gguf "Hola"   # directo, sin HTTP
python -m modulos.Infinity sessions list
python -m modulos.Infinity server status
```

Para descargar: `python -m modulos.Infinity models download <archivo.gguf> <URL-HTTPS>`; la CLI pide confirmación antes de transferir. Los servidores y backends permanecen locales y no se habilitan puertos externos.

## Memoria y Supabase

Se mantienen sin cambios sus tablas, vectores, RLS, credenciales, mecanismos de sincronización y servicio. Inferencia no lee ni escribe en memoria automáticamente; los módulos conservan sus clientes e interfaces actuales.

## Validación

Las pruebas unitarias cubren selección/routing, fallback entre adaptadores, sesiones, caché, gestión segura de modelos, CLI y JSON-RPC MCP. La prueba real de inferencia requiere que el dispositivo tenga un backend y modelos locales ya instalados; no descarga paquetes ni modelos por su cuenta.
