#!/usr/bin/env bash
# run_memory.sh - lanza Memoria (200 MB FTS5) en el puerto 4448
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$DIR")"
MOD_DIR="$(dirname "$SRV_DIR")"
IA_DIR="$(dirname "$MOD_DIR")"

export PYTHONPATH="${IA_DIR}:${PYTHONPATH:-}"
exec python3 -m uvicorn modulos.Memoria.api:app --host 127.0.0.1 --port 4448 "$@"
