# >>> infinity
# Punto de entrada único. La ubicación del repositorio se descubre por registro.
_inf_find_modules_root() {
  if [[ -n "${INFINITY_MODULES_ROOT:-}" && -f "${INFINITY_MODULES_ROOT}/Infinity/registry.json" ]]; then
    printf '%s\n' "$INFINITY_MODULES_ROOT"
    return 0
  fi
  local d="$PWD"
  while [[ "$d" != "/" ]]; do
    if [[ -f "$d/01_IA_Internas/modulos/Infinity/registry.json" ]]; then
      printf '%s\n' "$d/01_IA_Internas/modulos"
      return 0
    fi
    if [[ -f "$d/Infinity/registry.json" && -d "$d/Servidor" ]]; then
      printf '%s\n' "$d"
      return 0
    fi
    d="$(dirname "$d")"
  done
  if [[ -d "$HOME" ]]; then
    local found
    found="$(find "$HOME" -maxdepth 9 -type f -path '*/Infinity/registry.json' -print -quit 2>/dev/null || true)"
    if [[ -n "$found" ]]; then
      dirname "$(dirname "$found")"
      return 0
    fi
  fi
  return 1
}

_inf_prepare() {
  local root
  root="$(_inf_find_modules_root)" || {
    echo "No localicé Infinity/registry.json. Define INFINITY_MODULES_ROOT con la carpeta modulos."
    return 1
  }
  export INFINITY_MODULES_ROOT="$root"
  export PYTHONPATH="$(dirname "$root")${PYTHONPATH:+:$PYTHONPATH}"
}

Infinity() {
  _inf_prepare || return 1
  termux-wake-lock 2>/dev/null || true
  echo "Iniciando el cerebro Infinity desde su registro central..."
  python3 -m modulos.Infinity.service_manager start-core
  local result=$?
  if [[ $result -ne 0 ]]; then
    echo "No se pudo iniciar el núcleo Infinity."
    termux-wake-unlock 2>/dev/null || true
    return "$result"
  fi
  echo "Abriendo la consola de Infinity. La interfaz web está en http://127.0.0.1:4445"
  if command -v termux-open-url >/dev/null 2>&1; then
    termux-open-url "http://127.0.0.1:4445" >/dev/null 2>&1 || true
  fi
  python3 -m modulos.Terminal.terminal
  local terminal_status=$?
  if [[ $terminal_status -ne 0 ]]; then
    echo "La consola terminó con código $terminal_status; los servicios permanecen activos."
  fi
  echo "Los servicios siguen activos en segundo plano. Usa off para detenerlos y liberar el wakelock."
  return "$terminal_status"
}

off() {
  _inf_prepare || return 1
  echo "Deteniendo únicamente los procesos iniciados y registrados por Infinity..."
  python3 -m modulos.Infinity.service_manager stop-managed
  termux-wake-unlock 2>/dev/null || true
}

_inf_archivos() {
  _inf_prepare || return 1
  find "$INFINITY_MODULES_ROOT" -type f \( -name '*.py' -o -name '*.sh' -o -name '*.yaml' -o -name '*.md' -o -name '*.txt' \) \
    -not -path '*/logs/*' -not -path '*/apk/*' -not -path '*/__pycache__/*' "$@"
}
inf-lock() {
  _inf_prepare || return 1
  _inf_archivos -exec chmod a-w {} + 2>/dev/null
  chmod a-w "$INFINITY_MODULES_ROOT" "$INFINITY_MODULES_ROOT/Infinity" 2>/dev/null
  echo "Infinity bloqueado"
}
inf-unlock() {
  _inf_prepare || return 1
  chmod u+w "$INFINITY_MODULES_ROOT" "$INFINITY_MODULES_ROOT/Infinity" 2>/dev/null
  _inf_archivos -exec chmod u+w {} + 2>/dev/null
  echo "Infinity desbloqueado: usa inf-lock al terminar"
}
cambiar-config() {
  [ -f "$1" ] || { echo "uso: cambiar-config <archivo>"; return 1; }
  chmod u+w "$1"
  ${EDITOR:-nano} "$1"
  chmod a-w "$1"
  _inf_prepare && python3 -m modulos.Terminal.terminal --guardar
}
# <<< infinity
