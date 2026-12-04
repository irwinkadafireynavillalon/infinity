#!/usr/bin/env bash
# Compatibilidad: la configuración y la ruta real viven en Infinity/registry.json.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MODULES_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
export INFINITY_MODULES_ROOT="$MODULES_ROOT"
export PYTHONPATH="$(dirname "$MODULES_ROOT")${PYTHONPATH:+:$PYTHONPATH}"
exec python3 -m modulos.Infinity.service_manager start inference
