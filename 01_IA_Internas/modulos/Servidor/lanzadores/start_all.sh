#!/usr/bin/env bash
set -euo pipefail
# start_all.sh - lanza MCP (8080), LLaMA (4444) y derivados (4445, 4446, 4448, etc.)

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$DIR")"
exec "$SRV_DIR/mcp/encender.sh" "$@"
