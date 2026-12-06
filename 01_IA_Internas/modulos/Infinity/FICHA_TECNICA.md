# Ficha técnica — Infinity Local AI Engine

## Identificación

- **Módulo:** Infinity
- **Ubicación:** `01_IA_Internas/modulos/Infinity/`
- **Responsabilidad:** orquestar inferencia local, modelos, backends intercambiables, sesiones y API de consumidores.
- **Servidor de inferencia existente:** FastAPI en `127.0.0.1:4444`.
- **Catálogo/servidor MCP existente:** FastAPI en `127.0.0.1:4451`.
- **Revisión:** 2026-12-06.

## Componentes reutilizados

| Componente | Uso |
|---|---|
| `registry.json`, `registry.py`, `service_manager.py` | Descubrimiento de servicios, puertos y procesos; no se crea un gestor duplicado. |
| `inference/server.py` | Servidor API existente, extendido con operaciones de backend, sesiones, modelos y streaming. |
| `model_registry.py`, `models/Modelos_GGUF/` | Perfiles, inventario y selección existentes; GGUF se representa como formato. |
| `native_engine.py` | Utilidades existentes de prompt y `llama-cli`. |
| `agent_runtime.py`, `MCP/server.py` | Registro de herramientas, aprobaciones, catálogo y puente a `termux-mcp`; se añade JSON-RPC MCP en el mismo servicio. |
| `Memoria/server.py`, `Memoria/api.py`, `Infinity/libs/nube.py` | Interfaces existentes para memoria local y Supabase. La implementación no cambió sus archivos, datos, credenciales ni esquema. |
| `Terminal/terminal.py` | CLI KDF existente. La nueva CLI `python -m modulos.Infinity` sirve a automatización de modelos y administración del motor. |

## Nuevos componentes

- `inference/engine.py`: router y coordinador, snapshot de recursos, gestión volátil de sesiones/contexto/caché, selección/fallback.
- `inference/backends/base.py`: contrato extensible independiente de proveedor y formato.
- `inference/backends/llama_server.py`: adaptador de proceso/API residente que reutiliza servidores compatibles y no termina procesos externos.
- `inference/backends/llama_cpp_python.py`: adaptador Python residente opcional.
- `inference/backends/llama_cli.py`: adaptador one-shot de binarios `llama.cpp`.
- `inference/backends/onnxruntime_genai.py`: adaptador opcional para carpetas de modelos ONNX Runtime GenAI; no confunde ONNX Runtime base con generación de texto.
- `inference/model_manager.py`: lista y descarga modelos declarados con consentimiento, HTTPS, firma GGUF, límite de tamaño y sin sobrescritura.
- `cli.py` y `__main__.py`: CLI para servidor, inferencia, modelos, backends, diagnósticos, sesiones y caché.
- Transporte `/mcp` en `MCP/server.py`: JSON-RPC sobre Streamable HTTP, tools/resources/prompts, permisos de herramientas y acceso al puente externo existente.

## API disponible

En `http://127.0.0.1:4444`:

- `GET /health`
- `GET /v1/models`
- `POST /v1/chat/completions` (OpenAI compatible y SSE)
- `GET /admin/models`, `POST /admin/models/download`, `POST /admin/load`
- `GET /admin/backends`, `POST /admin/backend`, `POST /admin/unload`
- `POST /admin/cache/clear`
- `GET|POST /v1/sessions`, `GET|DELETE /v1/sessions/{id}`

En el catálogo ya registrado `http://127.0.0.1:4451`:

- `POST /mcp`: MCP JSON-RPC Streamable HTTP (`initialize`, `ping`, `tools/list`, `tools/call`, `resources/list`, `resources/read`, `prompts/list`).
- Recursos de estado, modelos y estado/contadores de Memoria leídos por su API actual.

## CLI

Ejemplos, desde `01_IA_Internas/`:

```sh
python -m modulos.Infinity status
python -m modulos.Infinity diagnose
python -m modulos.Infinity models list
python -m modulos.Infinity models load gemma-3-270m-it-Q4_K_M.gguf
python -m modulos.Infinity models download <modelo-registrado.gguf> <URL-HTTPS>
python -m modulos.Infinity backend list
python -m modulos.Infinity backend use auto
python -m modulos.Infinity backend unload
python -m modulos.Infinity chat "Hola"
python -m modulos.Infinity run gemma-3-270m-it-Q4_K_M.gguf "Hola"
python -m modulos.Infinity sessions list
python -m modulos.Infinity server status
```

## Dependencias

No se agregaron ni instalaron dependencias. El servicio mantiene FastAPI/Pydantic existentes. `llama-server`, `llama-cli`/paquete `llama.cpp`, `llama-cpp-python` y `onnxruntime-genai` son backends opcionales detectados al arrancar o al consultar estado; solo los disponibles se pueden seleccionar. `onnxruntime-genai` no está instalado en el entorno auditado. No se compila toolchain ni se reinstalan runtimes automáticamente.

## Protección de memoria y Supabase

No se modificó `Memoria/`, `Infinity/libs/nube.py`, `.env`, `.env_keys` ni esquemas Supabase. Las sesiones y caché nuevas viven solo en la RAM del servicio, con límites y expiración; no crean bases de datos, no persisten memoria ni se sincronizan a Supabase. MCP consulta salud/estadísticas mediante la API existente y no accede a documentos.

## Capacidades multimodales comprobadas

- Infinity ya dispone de rutas de voz en el servidor principal y capacidades de dictado del navegador; `termux-tts-speak` está instalado. La conversión de archivos con Whisper no está lista en este entorno: no se detectó `faster-whisper` ni `whisper`.
- Media expone edición local básica por filtros. La generación de imágenes IA no está configurada: Gemini, OpenAI y Stable Diffusion reportan no disponible.
- SmolVLM y su proyector están presentes; la ejecución real de `llama-mtmd-cli` contestó a una imagen sintética. Se corrigió Media para limpiar `LD_LIBRARY_PATH`, aplicar el template User/Assistant y no declarar éxito ante salida vacía. El servidor Media activo conserva el código anterior hasta su reinicio.
- Infinity ahora ofrece una fachada de API para delegar texto, voz, transcripción, generación/edición de imágenes y análisis visual a los servicios existentes. Esta capa reemplaza dependencias directas de los consumidores; mantiene motores de inferencia maduros como backends sustituibles.

## Validación

- Refutador `Sistema.comite_agentes.regulador.auditar_codigo_python`: sintaxis de los componentes nuevos/modificados.
- Unit tests: adaptadores simulados/fallback, router, sesiones, caché, contexto, descarga segura, CLI, endpoints API, transporte MCP, modelo registry y agent runtime.
- La inferencia de producción en el dispositivo no se reinició durante esta implementación para mantener conexiones activas. El proceso ya activo sigue ejecutando el código que tenía cargado antes del cambio; los endpoints y adaptadores nuevos entrarán en servicio al reiniciar Inferencia en una ventana autorizada.
- Compatibilidad específica ONNX, Termux/Kali ARM64 y Linux debe verificarse con un modelo/runtime de cada entorno; el entorno actual no tiene ONNX Runtime GenAI instalado.
