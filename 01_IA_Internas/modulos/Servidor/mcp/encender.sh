#!/usr/bin/env bash
# encender.sh - atajo para iniciar servicios de Servidor (4444, derivados 4442-4448) y MCP (8080)
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SERVICE="${1:-all}"

if [[ "$SERVICE" == "all" ]]; then
  "$DIR/auto_controller.sh"
else
  "$DIR/auto_controller.sh" "$SERVICE"
fi
