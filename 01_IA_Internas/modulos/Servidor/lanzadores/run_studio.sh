#!/usr/bin/env bash
# run_studio.sh - lanza Studio (Android / CLIs) en el puerto 4443
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$DIR")"
MOD_DIR="$(dirname "$SRV_DIR")"
IA_DIR="$(dirname "$MOD_DIR")"

export PYTHONPATH="${IA_DIR}:${PYTHONPATH:-}"
exec python3 -m uvicorn modulos.Studio.server:app --host 127.0.0.1 --port 4443 "$@"
