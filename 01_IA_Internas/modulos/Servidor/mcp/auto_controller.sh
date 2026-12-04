#!/usr/bin/env bash
# Compatibilidad histórica: Infinity administra los servicios desde su registro.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MODULES_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
export INFINITY_MODULES_ROOT="$MODULES_ROOT"
export PYTHONPATH="$(dirname "$MODULES_ROOT")${PYTHONPATH:+:$PYTHONPATH}"
if [[ -n "${1:-}" ]]; then
  case "$1" in server|llama) set -- inference ;; ui) set -- infinity ;; mcp|8080) echo "termux-mcp 8080 es externo y no se gestiona."; exit 2 ;; esac
  exec python3 -m modulos.Infinity.service_manager start "$1"
fi
exec python3 -m modulos.Infinity.service_manager start-core
