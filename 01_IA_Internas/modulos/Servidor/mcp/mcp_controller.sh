#!/usr/bin/env bash
# mcp_controller.sh - controla servicios Infinity (4442-4451, 3333 y MCP 8080)
# Uso: ./mcp_controller.sh start|stop <agente|all>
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
        echo "Starting LLaMA server on port 4444..."
        nohup "$SRV_DIR/llama/run_server.sh" > "$LOG_DIR/server.log" 2>&1 &
        ;;
      ui)
        echo "Starting UI (orquestador web) on port 4445..."
        nohup "$SRV_DIR/ui/run_ui.sh" > "$LOG_DIR/ui.log" 2>&1 &
        ;;
      api)
        echo "Starting API FastAPI on port 4446..."
        nohup "$SRV_DIR/api/run_api.sh" > "$LOG_DIR/api.log" 2>&1 &
        ;;
      studio)
        echo "Starting Studio on port 4443..."
        nohup "$SRV_DIR/lanzadores/run_studio.sh" > "$LOG_DIR/studio.log" 2>&1 &
        ;;
      taller)
        echo "Starting Taller on port 4442..."
        nohup "$SRV_DIR/lanzadores/run_taller.sh" > "$LOG_DIR/taller.log" 2>&1 &
        ;;
      media)
        echo "Starting Media server on port 4447..."
        nohup "$SRV_DIR/lanzadores/run_media.sh" > "$LOG_DIR/media.log" 2>&1 &
        ;;
      memory)
        echo "Starting Memory service on port 4448..."
        nohup "$SRV_DIR/lanzadores/run_memory.sh" > "$LOG_DIR/memory.log" 2>&1 &
        ;;
      portal)
        echo "Starting Server Portal on port 3333..."
        nohup "$SRV_DIR/lanzadores/run_portal.sh" > "$LOG_DIR/portal.log" 2>&1 &
        ;;
      mcp_catalog)
        echo "Starting MCP Catalog on port 4451..."
        PROJECT_DIR="$(dirname "$(dirname "$SRV_DIR")")"
        (
          cd "$PROJECT_DIR"
          export PYTHONPATH="$PROJECT_DIR${PYTHONPATH:+:$PYTHONPATH}"
          nohup python3 -m uvicorn modulos.MCP.server:app --host 127.0.0.1 --port 4451
        ) > "$LOG_DIR/mcp_catalog.log" 2>&1 &
        ;;
      mcp)
        echo "Starting MCP server on port 8080..."
        nohup "$SRV_DIR/mcp/run_mcp.sh" > "$LOG_DIR/mcp.log" 2>&1 &
        ;;
      *)
        echo "Unknown agent: $AGENT"
        exit 1
        ;;
    esac
    ;;
  stop)
    case "$AGENT" in
      server|llama)
        pkill -f "llama-server.*4444" || pkill -f "llama_cpp\.server.*4444" || pkill -f "placeholder_llama_server\.py" || echo "Server not running"
        ;;
      ui)     pkill -f "modulos\.Servidor\.ui\.app" || echo "UI not running" ;;
      api)    pkill -f "modulos\.Servidor\.api\.app" || echo "API not running" ;;
      studio) pkill -f "modulos\.Studio\.server" || echo "Studio not running" ;;
      taller) pkill -f "modulos\.Taller\.server" || echo "Taller not running" ;;
      media)  pkill -f "modulos\.Media\.server" || echo "Media not running" ;;
      memory) pkill -f "modulos\.Memoria\.api" || echo "Memory not running" ;;
      portal) pkill -f "modulos\.Servidor\.portal\.app" || echo "Server Portal not running" ;;
      mcp_catalog) pkill -f "modulos\.MCP\.server" || echo "MCP Catalog not running" ;;
      mcp)    pkill -f "termux-mcp" || pkill -f "mcp_server_fallback\.py" || echo "MCP not running" ;;
      all)
        pkill -f "llama-server.*4444" || true
        pkill -f "llama_cpp\.server.*4444" || true
        pkill -f "placeholder_llama_server\.py" || true
        pkill -f "modulos\.(Servidor\.(ui|api|portal)|Studio|Taller|Media|Memoria)" || true
        pkill -f "modulos\.MCP\.server" || true
        pkill -f "termux-mcp" || true
        pkill -f "mcp_server_fallback\.py" || true
        echo "Todos los servicios detenidos."
        ;;
      *)
        echo "Unknown agent: $AGENT"
        exit 1
        ;;
    esac
    ;;
  *)
    echo "Usage: $0 start|stop <server|ui|api|studio|taller|media|memory|portal|mcp_catalog|mcp|all>"
    exit 1
    ;;
esac
