#!/usr/bin/env bash
# run_mcp.sh - lanza termux-mcp (o puente MCP en Python) en el puerto 8080
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export TERMUX_MCP_HOST="${TERMUX_MCP_HOST:-127.0.0.1}"
export TERMUX_MCP_PORT="${TERMUX_MCP_PORT:-8080}"
export TERMUX_MCP_WAKELOCK="${TERMUX_MCP_WAKELOCK:-on}"

if command -v termux-mcp >/dev/null 2>&1; then
  echo "Iniciando termux-mcp en ${TERMUX_MCP_HOST}:${TERMUX_MCP_PORT}..."
  exec termux-mcp
else
  echo "Aviso: 'termux-mcp' no está en PATH; iniciando puente MCP Python en ${TERMUX_MCP_HOST}:${TERMUX_MCP_PORT}..."
  exec python3 "$DIR/mcp_server_fallback.py"
fi
