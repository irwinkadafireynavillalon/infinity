#!/usr/bin/env bash
# Alias histórico; la palabra Infinity es el punto de entrada recomendado.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec "$SCRIPT_DIR/auto_controller.sh" "$@"
