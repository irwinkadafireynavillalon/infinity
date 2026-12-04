# Servidor de inferencia propio de Infinity

Infinity expone una API compatible con OpenAI en `127.0.0.1:4444` mediante FastAPI + Uvicorn.

## Arquitectura

- **Servidor HTTP:** Uvicorn.
- **API:** `modulos.Infinity.inference.server:app`.
- **Motor local:** `llama-cpp-python` como biblioteca Python.
- **Modelos:** GGUF en la carpeta declarada por `registry.json`.
- **Chat principal:** Infinity en 4445 llama a esta API.
- **No se ejecuta `llama-server`** ni se inicia un proceso paralelo para cambiar modelos.

La API ofrece:
- `GET /health`: estado del servidor y disponibilidad del backend nativo.
- `GET /v1/models`: modelos GGUF detectados y modelo activo.
- `POST /admin/load`: carga controlada de un modelo local.
- `POST /v1/chat/completions`: inferencia compatible con el formato OpenAI, con streaming SSE.

## Dependencia nativa

`llama-cpp-python` compila código C/C++ y su instalación depende de la arquitectura, versión de Python y toolchain disponible en Android/Termux. Está separada en `Servidor/config/requirements-inference.txt` para no intentar compilarla automáticamente ni bloquear el arranque del cerebro.

Antes de habilitar inferencia, comprobar manualmente:
```bash
python3 -c "import llama_cpp; print('llama-cpp-python disponible')"
```

Si no está disponible, el endpoint de salud informa `backend_available: false`, Infinity marca Inferencia como **Parcial** y el chat muestra un error explícito. No recurre a `llama-server` silenciosamente.

## Configuración

Se controla desde `Infinity/registry.json` y variables de entorno:
- `INFINITY_MODEL`: nombre de archivo GGUF preferido.
- `INFINITY_N_CTX`: contexto (predeterminado 2048).
- `INFINITY_THREADS`: hilos CPU (predeterminado 4).
- `INFINITY_MODULES_ROOT`: raíz `modulos` cuando el repositorio está en una ubicación no detectable automáticamente.

El servidor escucha únicamente en `127.0.0.1`. No cambiar el puerto externo `termux-mcp` 8080.
