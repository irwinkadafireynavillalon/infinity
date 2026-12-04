#!/usr/bin/env bash
# Panel central del módulo Servidor — puerto 3333
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$DIR")"
MOD_DIR="$(dirname "$SRV_DIR")"
IA_DIR="$(dirname "$MOD_DIR")"
export PYTHONPATH="${IA_DIR}:${PYTHONPATH:-}"
exec python3 -m uvicorn modulos.Servidor.portal.app:app --host 127.0.0.1 --port 3333 "$@"
