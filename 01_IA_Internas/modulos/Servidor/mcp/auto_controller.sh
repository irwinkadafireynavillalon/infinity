#!/usr/bin/env bash
# auto_controller.sh - verifica y levanta los servicios del servidor (4442-4448 y MCP 8080)
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$SCRIPT_DIR")"

CORE_SERVICES=(mcp server memory api ui studio taller media)

check_health() {
  local svc=$1
  local url
  case "$svc" in
    taller) url="http://127.0.0.1:4442/health" ;;
    studio) url="http://127.0.0.1:4443/health" ;;
    server|llama) url="http://127.0.0.1:4444/health" ;;
    ui)     url="http://127.0.0.1:4445/health" ;;
    api)    url="http://127.0.0.1:4446/health" ;;
    media)  url="http://127.0.0.1:4447/health" ;;
    memory) url="http://127.0.0.1:4448/health" ;;
    mcp)    url="http://127.0.0.1:8080/health" ;;
    *)      echo "Unknown service $svc"; return 1 ;;
  esac
  curl -sf --max-time 2 "$url" >/dev/null
}

start_service() {
  local svc=$1
  echo "[auto] Starting $svc..."
  "$SCRIPT_DIR/mcp_controller.sh" start "$svc"
}

if [[ -n "${1:-}" ]]; then
  SERVICES=("$1")
else
  SERVICES=("${CORE_SERVICES[@]}")
fi

for svc in "${SERVICES[@]}"; do
  if check_health "$svc"; then
    echo "[auto] $svc already running"
  else
    start_service "$svc"
    ok=0
    max_wait=10
    if [[ "$svc" == "server" || "$svc" == "llama" ]]; then
      max_wait=20
    fi
    for _ in $(seq 1 "$max_wait"); do
      sleep 1
      if check_health "$svc"; then
        ok=1
        break
      fi
    done
    if [[ "$ok" -eq 1 ]]; then
      echo "[auto] $svc started successfully"
    else
      echo "[auto] FAILED to start $svc (ver $SRV_DIR/logs/$svc.log)"
    fi
  fi
done
