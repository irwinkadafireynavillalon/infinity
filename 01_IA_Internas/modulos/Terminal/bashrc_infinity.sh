# >>> infinity
unalias off 2>/dev/null

_inf_port_for() {
  case "$1" in
    taller) echo 4442 ;;
    studio) echo 4443 ;;
    server|llama) echo 4444 ;;
    ui) echo 4445 ;;
    api) echo 4446 ;;
    media) echo 4447 ;;
    memory) echo 4448 ;;
    mcp_catalog) echo 4451 ;;
    portal) echo 3333 ;;
    mcp) echo 8080 ;;
    *) return 1 ;;
  esac
}

_inf_check_health() {
  local port code
  port="$(_inf_port_for "$1")" || return 1
  if [[ "$1" == "mcp" ]]; then
    code="$(curl -s -o /dev/null -w "%{http_code}" --max-time 2 "http://127.0.0.1:${port}/health" 2>/dev/null)"
    [[ "$code" == "200" || "$code" == "401" ]]
    return $?
  fi
  curl -sf --max-time 2 "http://127.0.0.1:${port}/health" >/dev/null 2>&1
}

Infinity() {
  local MOD="$HOME/KDF-LX-AO/01_IA_Internas/modulos"
  local CTRL="$MOD/Servidor/mcp/mcp_controller.sh"
  local STATE_FILE="$HOME/.kdf/infinity_started_services"
  mkdir -p "$HOME/.kdf"
  : > "$STATE_FILE"

  termux-wake-lock 2>/dev/null

  local services=(server ui api memory taller studio media portal mcp_catalog mcp)
  local svc port ok max_wait i
  for svc in "${services[@]}"; do
    port="$(_inf_port_for "$svc")"
    if _inf_check_health "$svc"; then
      echo "✅ $svc ($port) ya encendido"
    else
      if [[ "$svc" == "mcp" ]]; then
        TERMUX_MCP_AUTH=on bash "$CTRL" start "$svc" >/dev/null 2>&1
      else
        bash "$CTRL" start "$svc" >/dev/null 2>&1
      fi
      ok=0
      max_wait="${INFINITY_WAIT_DEFAULT:-45}"
      if [[ "$svc" == "server" ]]; then
        max_wait="${INFINITY_WAIT_LLM:-90}"
      fi
      for ((i=1; i<=max_wait; i++)); do
        sleep 1
        if _inf_check_health "$svc"; then
          ok=1
          break
        fi
      done
      if [[ "$ok" -eq 1 ]]; then
        echo "✅ $svc ($port)"
        grep -qxF "$svc" "$STATE_FILE" 2>/dev/null || echo "$svc" >> "$STATE_FILE"
      else
        echo "❌ $svc ($port) — revisa $MOD/Servidor/logs/${svc}.log"
      fi
    fi
  done

  trap 'off; trap - INT TERM; return 130' INT TERM
  python3 "$MOD/Terminal/terminal.py"
  trap - INT TERM
  off
}

off() {
  local MOD="$HOME/KDF-LX-AO/01_IA_Internas/modulos"
  local CTRL="$MOD/Servidor/mcp/mcp_controller.sh"
  local STATE_FILE="$HOME/.kdf/infinity_started_services"
  local svc

  if [[ -f "$STATE_FILE" ]]; then
    while IFS= read -r svc; do
      if [[ -n "$svc" ]]; then
        bash "$CTRL" stop "$svc" >/dev/null 2>&1
        echo "Detenido por Infinity: $svc"
      fi
    done < "$STATE_FILE"
    rm -f "$STATE_FILE"
  fi

  termux-wake-unlock 2>/dev/null
  echo "Infinity cerrado."
}

_inf_archivos() {
  find ~/KDF-LX-AO/01_IA_Internas/modulos -type f \( -name '*.py' -o -name '*.sh' -o -name '*.yaml' -o -name '*.md' -o -name '*.txt' \) \
    -not -path '*/logs/*' -not -path '*/Memoria/*' -not -path '*/apk/*' -not -path '*/__pycache__/*' "$@"
}
inf-lock() {
  local MOD=~/KDF-LX-AO/01_IA_Internas/modulos
  _inf_archivos -exec chmod a-w {} + 2>/dev/null
  chmod a-w "$MOD" "$MOD/Servidor" "$MOD/Servidor/mcp" "$MOD/Infinity" 2>/dev/null
  echo "Infinity bloqueado"
}
inf-unlock() {
  local MOD=~/KDF-LX-AO/01_IA_Internas/modulos
  chmod u+w "$MOD" "$MOD/Servidor" "$MOD/Servidor/mcp" "$MOD/Infinity" 2>/dev/null
  _inf_archivos -exec chmod u+w {} + 2>/dev/null
  echo "Infinity desbloqueado: usa inf-lock al terminar"
}
cambiar-config() {
  [ -f "$1" ] || { echo "uso: cambiar-config <archivo>"; return 1; }
  chmod u+w "$1"
  ${EDITOR:-nano} "$1"
  chmod a-w "$1"
  echo "bloqueado de nuevo: $1"
  python3 ~/KDF-LX-AO/01_IA_Internas/modulos/Terminal/terminal.py --guardar
}
# <<< infinity
