#!/usr/bin/env bash
# Compatibilidad con comandos históricos; el registro central decide módulos y puertos.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MODULES_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
export INFINITY_MODULES_ROOT="$MODULES_ROOT"
export PYTHONPATH="$(dirname "$MODULES_ROOT")${PYTHONPATH:+:$PYTHONPATH}"
ACTION="${1:-status}"
TARGET="${2:-}"
case "$TARGET" in
  server|llama) TARGET=inference ;;
  ui) TARGET=infinity ;;
  memory) echo "Memoria es una capacidad interna de Infinity; no tiene servicio separado."; exit 2 ;;
  api) echo "La API independiente fue integrada en Infinity 4445."; exit 2 ;;
  mcp|termux-mcp|8080) echo "Protegido: termux-mcp 8080 es externo y no se modifica."; exit 2 ;;
esac
if [[ "$ACTION" == "start" && -n "$TARGET" ]]; then
  exec python3 -m modulos.Infinity.service_manager start "$TARGET"
elif [[ "$ACTION" == "stop" && "$TARGET" == "all" ]]; then
  exec python3 -m modulos.Infinity.service_manager stop-managed
elif [[ "$ACTION" == "stop" && -n "$TARGET" ]]; then
  exec python3 -m modulos.Infinity.service_manager stop "$TARGET"
elif [[ "$ACTION" == "status" ]]; then
  exec python3 -m modulos.Infinity.service_manager status
fi
echo "Uso: $0 start|stop|status <inference|infinity|studio|taller|media|mcp_catalog|portal>"
exit 2
