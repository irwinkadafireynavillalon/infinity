# Infinity Orchestrador (Español)

## Visión general
Infinity es el orquestador para la suite KDF AI. Integra:
- **Servidor llama‑cpp** (puerto 4444) – sirve un modelo GGUF desde la carpeta `models/Modelos_GGUF`.
- **Servicio FastAPI de inferencia** (puerto 8080) con los endpoints `/chat`, `/embed` y `/rag/query`.
- **Studio** (puerto 4443) – herramientas para crear aplicaciones Android (Kotlin, Java, CLI de Antigravity, Gemini, Copilot, Claude‑code, etc.).
- **Taller** (puerto 4442) – utilidades de reparación y flasheo de dispositivos (adb, fastboot, FRP bypass, desbloqueo de bootloader, reparación de brick, cambio de IMEI, etc.).
- **Media** (puerto 4447) – generación y edición de imágenes y videos mediante modelos de difusión.
- **MCP controller** (`mcp_controller.sh`) para iniciar/detener cada componente.
- **Modo de operación** (`mode_switch.sh`) que permite los estados `offline` y `online`.
- **Backup** (`backup.sh`) que guarda copia incremental de todo el proyecto.

## Prerrequisitos
- Entorno Termux (Android) con `bash`, `python‑3.12+`.
- Instalar dependencias Python:
  ```bash
  pip install -r requirements.txt
  ```
- Colocar los modelos GGUF en `models/Modelos_GGUF/` (ejemplo: `Llama-3.2-1B-Instruct-Q4_K_M.gguf`).

## Variables de entorno
- `LLAMA_MODEL` – ruta al modelo GGUF que se cargará. Si no se define, se utiliza el primer modelo encontrado en la carpeta de modelos.
- `KDF_AI_MODE` – `offline` o `online` (por defecto `offline`). Afecta a qué herramientas remotas están habilitadas.

## Uso rápido
```bash
# Dar permisos de ejecución (una sola vez)
chmod +x Infinity/*.sh

# Encender todos los servicios
./Infinity/encender.sh          # o simplemente: ./encender.sh

# Encender un servicio concreto, por ejemplo sólo Media
./Infinity/encender.sh media
```

### Cambiar modo
```bash
./Infinity/mode_switch.sh offline   # modo offline
./Infinity/mode_switch.sh online    # modo online
```

### Realizar backup
```bash
./Infinity/backup.sh
```

## Detalle de los servicios
| Servicio | Puerto | Script de arranque | Descripción |
|----------|--------|--------------------|-------------|
| **Chatbot (llama‑cpp)** | 4444 | `run_server.sh` | Servidor de modelo GGUF que expone la API de chat y embeddings. |
| **FastAPI inference** | 8080 | `mcp/mcp_controller.sh start api` | Endpoints `/chat`, `/embed`, `/rag/query`. |
| **Studio** | 4443 | `run_studio.sh` | Herramientas para generar aplicaciones Android, Kotlin/Java y CLIs. |
| **Taller** | 4442 | `run_taller.sh` | Scripts de reparación, flasheo, desbloqueo y bypass. |
| **Media** | 4447 | `run_media.sh` | Generación y edición de imágenes y videos ( aún como placeholder ). |

## Observabilidad y salud
Cada API expone `/health` que devuelve JSON con el estado y el modo actual (`offline`/`online`).

## Actualizar modelos
Coloque nuevos archivos GGUF en `models/Modelos_GGUF/`. En el próximo arranque del servidor, si `LLAMA_MODEL` no está definido, se seleccionará automáticamente el primer modelo encontrado.

---
Para más información consulte el archivo original `README.md` (en inglés) o la documentación interna del proyecto.
