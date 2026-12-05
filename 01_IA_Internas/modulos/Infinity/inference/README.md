# Infinity Engine · inferencia local

Infinity expone una API compatible con OpenAI en `127.0.0.1:4444` mediante FastAPI + Uvicorn. La API y el control de modelos pertenecen a Infinity.

## Backends en orden de preferencia

1. **`llama-cpp-python`**: biblioteca residente dentro del proceso de Inferencia Infinity. Es el modo preferido cuando existe una build compatible con la plataforma.
2. **`llama-cli`**: runtime nativo de `llama.cpp` invocado por Infinity para generar sin levantar otro servidor HTTP. El modelo se vuelve a cargar en cada petición; evita el servicio lateral 4452, pero no es aún inferencia residente.
3. **`llama-server` heredado**: desactivado por defecto. Solo se permite con `INFINITY_ALLOW_LEGACY_LLAMA_SERVER=1` durante migraciones o recuperación.

El objetivo de evolución es sustituir el modo CLI one-shot por un binding nativo residente C/C++/JNI, manteniendo la API de Infinity en 4444 y los contratos OpenAI/SSE.

## Android / Termux

El instalador incorpora el paquete Termux `llama-cpp`; Infinity detecta `llama-cli`, `llama` o `llama-completion`. No compila toolchains grandes automáticamente.

```bash
pkg update
pkg install llama-cpp
command -v llama-cli
```

Para probar una inferencia real desde el teléfono después de actualizar el repositorio:

```bash
cd ~/KDF-LX-AO
bash 01_IA_Internas/modulos/Infinity/inference/smoke_test_termux.sh
```

El script inicia Inferencia mediante el administrador central, comprueba el endpoint 4444, lista modelos GGUF y envía una petición real de chat. Usa por defecto contexto 1024 e hilos 2 para reducir presión de memoria en móviles; pueden ajustarse con `INFINITY_N_CTX` e `INFINITY_THREADS`.

## API

- `GET /health`: backend disponible, modelo seleccionado/cargado, modo residente y puerto secundario si aplica.
- `GET /v1/models`: modelos GGUF detectados y selección activa.
- `POST /admin/load`: selecciona/carga el modelo disponible.
- `POST /v1/chat/completions`: chat compatible con OpenAI y streaming SSE.

Variables principales:

- `INFINITY_MODEL`: nombre del GGUF preferido.
- `INFINITY_N_CTX`: contexto (por defecto 2048; smoke test Termux 1024).
- `INFINITY_THREADS`: hilos CPU (por defecto 4; smoke test Termux 2).
- `INFINITY_LLAMA_CLI`: ruta explícita a `llama-cli` si no está en PATH.
- `INFINITY_ALLOW_LEGACY_LLAMA_SERVER=1`: habilita temporalmente el backend heredado.

Los modelos permanecen en la carpeta GGUF registrada. No se eliminan ni se sobrescriben al instalar o reparar Infinity. Los servicios siguen limitados a `127.0.0.1`; el puerto externo `termux-mcp` 8080 no se administra desde aquí.

## Estado de validación

Las pruebas unitarias verifican el formato de prompts Llama 3/Qwen/Gemma, la construcción de argumentos y la respuesta compatible OpenAI. El smoke test debe ejecutarse en el Android real para confirmar el binario, los argumentos nativos, la carga del GGUF y la generación. No se declara esa prueba de dispositivo como completada desde una sesión sin acceso a Termux.
