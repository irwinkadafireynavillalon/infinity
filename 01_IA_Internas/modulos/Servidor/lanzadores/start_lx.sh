#!/usr/bin/env bash
# start_lx.sh - lanza el orquestador legacy de Sistema
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$DIR")"
MOD_DIR="$(dirname "$SRV_DIR")"
IA_DIR="$(dirname "$MOD_DIR")"

export PYTHONPATH="${IA_DIR}:${PYTHONPATH:-}"
exec python3 -m modulos.Sistema.orchestrator_legacy.orchestrator "$@"
