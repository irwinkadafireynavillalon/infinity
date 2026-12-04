# Infinity Project

## Overview
Infinity is the orchestrator for the KDF AI suite. It bundles:
- **llama‑cpp server** (port 4444) – serves a GGUF model from the `models/Modelos_GGUF` directory.
- **FastAPI inference service** (port 8080) exposing `/chat`, `/embed`, `/rag/query`.
- **Studio UI** (port 4443).
- **Taller utilities** (port 4442).
- **MCP controller** (`mcp_controller.sh`) to start/stop each component.
- **Mode switch** (`mode_switch.sh`) to toggle `KDF_AI_MODE` (offline/online).
- **Backup script** (`backup.sh`) that creates timestamped incremental backups of the entire Infinity directory.

## Prerequisites
- Android Termux environment (bash, python 3.12+)
- `python -m pip install -r requirements.txt`
- GGUF models placed under `models/Modelos_GGUF/` (e.g., `Llama-3.2-1B-Instruct-Q4_K_M.gguf`).

## Environment variables
- `LLAMA_MODEL` – path to the GGUF model to load. If unset, the first model found in the GGUF folder is used.
- `KDF_AI_MODE` – `offline` or `online` (defaults to `offline`).

## Usage
```bash
# Make scripts executable (run once)
chmod +x Infinity/*.sh

# Start the llama-cpp server
./Infinity/run_server.sh &

# Start the FastAPI service
./Infinity/mcp/mcp_controller.sh start api

# Start Studio UI
./Infinity/mcp/mcp_controller.sh start studio

# Start Taller utilities
./Infinity/mcp/mcp_controller.sh start taller
```

### Switching modes
```bash
./Infinity/mode_switch.sh offline   # or online
```

### Backup
```bash
./Infinity/backup.sh
```

## Updating models
Place new GGUF files in `models/Modelos_GGUF/`. The next server start will automatically pick the first model if `LLAMA_MODEL` is not set.
