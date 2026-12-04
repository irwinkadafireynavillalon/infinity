#!/usr/bin/env bash
# Controlador de servicios locales Infinity.
# termux-mcp (8080) es externo: nunca se inicia, detiene ni modifica aquí.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$SCRIPT_DIR")"
LOG_DIR="$SRV_DIR/logs"
mkdir -p "$LOG_DIR"

ACTION="${1:-}"
AGENT="${2:-}"

case "$ACTION" in
  start)
    case "$AGENT" in
      server|llama)
        nohup "$SRV_DIR/llama/run_server.sh" > "$LOG_DIR/server.log" 2>&1 &
        ;;
      ui)
        nohup "$SRV_DIR/ui/run_ui.sh" > "$LOG_DIR/ui.log" 2>&1 &
        ;;
      studio)
        nohup "$SRV_DIR/lanzadores/run_studio.sh" > "$LOG_DIR/studio.log" 2>&1 &
        ;;
      taller)
        nohup "$SRV_DIR/lanzadores/run_taller.sh" > "$LOG_DIR/taller.log" 2>&1 &
        ;;
      media)
        nohup "$SRV_DIR/lanzadores/run_media.sh" > "$LOG_DIR/media.log" 2>&1 &
        ;;
      portal)
        nohup "$SRV_DIR/lanzadores/run_portal.sh" > "$LOG_DIR/portal.log" 2>&1 &
        ;;
      mcp_catalog)
        PROJECT_DIR="$(dirname "$(dirname "$SRV_DIR")")"
        (
          cd "$PROJECT_DIR"
          export PYTHONPATH="$PROJECT_DIR${PYTHONPATH:+:$PYTHONPATH}"
          exec python3 -m uvicorn modulos.MCP.server:app --host 127.0.0.1 --port 4451
        ) > "$LOG_DIR/mcp_catalog.log" 2>&1 &
        ;;
      mcp|termux-mcp|8080)
        echo "Protegido: termux-mcp en 8080 es externo y no se modifica."
        exit 2
        ;;
      api|memory)
        echo "Servicio legado retirado: API 4446 y Memoria 4448 no forman parte de la asignación vigente."
        exit 2
        ;;
      *)
        echo "Agente desconocido: $AGENT"
        exit 1
        ;;
    esac
    ;;
  stop)
    case "$AGENT" in
      server|llama)
        pkill -f "llama-server.*4444" || pkill -f "llama_cpp\.server.*4444" || pkill -f "placeholder_llama_server\.py" || true
        ;;
      ui) pkill -f "modulos\.Servidor\.ui\.app" || true ;;
      studio) pkill -f "modulos\.Studio\.server" || true ;;
      taller) pkill -f "modulos\.Taller\.server" || true ;;
      media) pkill -f "modulos\.Media\.server" || true ;;
      portal) pkill -f "modulos\.Servidor\.portal\.app" || true ;;
      mcp_catalog) pkill -f "modulos\.MCP\.server" || true ;;
      mcp|termux-mcp|8080)
        echo "Protegido: termux-mcp en 8080 no se detiene ni modifica."
        exit 2
        ;;
      api|memory)
        echo "No existe servicio asignado a los puertos legados 4446/4448."
        exit 2
        ;;
      all)
        pkill -f "llama-server.*4444" || true
        pkill -f "llama_cpp\.server.*4444" || true
        pkill -f "placeholder_llama_server\.py" || true
        pkill -f "modulos\.(Servidor\.(ui|portal)|Studio|Taller|Media)" || true
        pkill -f "modulos\.MCP\.server" || true
        echo "Servicios locales Infinity detenidos. termux-mcp (8080) permanece intacto."
        ;;
      *)
        echo "Agente desconocido: $AGENT"
        exit 1
        ;;
    esac
    ;;
  *)
    echo "Uso: $0 start|stop <server|ui|studio|taller|media|portal|mcp_catalog|all>"
    exit 1
    ;;
esac
