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
    found="$(find "$HOME" -maxdepth 9 -type f -path '*/Infinity/registry.json' -print -quit)"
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
  if [[ -n "${TERMUX_VERSION:-}" && -d "${PREFIX:-/data/data/com.termux/files/usr}/lib" ]]; then
    export LD_LIBRARY_PATH="${PREFIX:-/data/data/com.termux/files/usr}/lib${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
  fi
  export PYTHONPATH="$(dirname "$root")${PYTHONPATH:+:$PYTHONPATH}"
  if [[ -n "${PREFIX:-}" && -d "$PREFIX/opt/android-sdk" ]]; then
    export ANDROID_HOME="${ANDROID_HOME:-$PREFIX/opt/android-sdk}"
    export ANDROID_SDK_ROOT="$ANDROID_HOME"
    export JAVA_HOME="${JAVA_HOME:-$PREFIX/lib/jvm/java-21-openjdk}"
    if [[ -d "$ANDROID_HOME/build-tools" ]]; then
      local build_tools
      build_tools="$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
      export PATH="$build_tools:$ANDROID_HOME/platform-tools:$PATH"
    fi
  fi
}

Infinity() {
  _inf_prepare || return 1
  echo "Iniciando Infinity y sus módulos desde el registro central..."
  encender
  local result=$?
  if [[ $result -ne 0 ]]; then
    echo "No se pudo iniciar el núcleo Infinity."
    if command -v termux-wake-unlock >/dev/null 2>&1; then
      if ! termux-wake-unlock; then echo "ERROR: también falló termux-wake-unlock." >&2; fi
    fi
    return "$result"
  fi
  echo "Abriendo la consola de Infinity. La interfaz web está en http://127.0.0.1:4445"
  if command -v termux-open-url >/dev/null 2>&1; then
    termux-open-url "http://127.0.0.1:4445" || { local open_status=$?; echo "ERROR: no se pudo abrir la interfaz." >&2; return "$open_status"; }
  fi
  python3 -m modulos.Terminal.terminal
  local terminal_status=$?
  if [[ $terminal_status -ne 0 ]]; then
    echo "La consola terminó con código $terminal_status; los servicios permanecen activos."
  fi
  echo "Los servicios siguen activos en segundo plano. Usa off para detenerlos y liberar el wakelock."
  return "$terminal_status"
}

# Acepta la palabra de activación en minúsculas en shells sensibles a mayúsculas.
infinity() {
  Infinity "$@"
}

encender() {
  _inf_prepare || return 1
  if command -v termux-wake-lock >/dev/null 2>&1; then
    termux-wake-lock || { local lock_status=$?; echo "ERROR: termux-wake-lock falló." >&2; return "$lock_status"; }
  fi
  python3 -m modulos.Infinity.service_manager start-core || return $?
  python3 -m modulos.Infinity.service_manager start-modules
}

estado() {
  _inf_prepare || return 1
  python3 -m modulos.Infinity.service_manager status
}

inf-conexion() {
  _inf_prepare || return 1
  python3 - <<'PYCONEXION'
import json
import urllib.error
import urllib.request
from modulos.Infinity.registry import REGISTRY
for name, spec in REGISTRY["services"].items():
    url = f"http://127.0.0.1:{spec['port']}{spec.get('health', '/health')}"
    try:
        with urllib.request.urlopen(url, timeout=2) as response:
            status = f"HTTP {response.status}"
    except (OSError, urllib.error.URLError, TimeoutError):
        status = "apagado"
    print(f"{name:14} :{spec['port']:<5} {status}")
PYCONEXION
}

banner() {
  _inf_prepare || return 1
  python3 -c 'from modulos.Terminal.terminal import banner; banner()'
}

atajos() {
  printf '%s\n' \
    'Infinity / infinity  Iniciar módulos y abrir CLI' \
    'nh [args]             Entrar a NetHunter usando kali' \
    'encender              Iniciar todos los servicios' \
    'estado                Ver estado real de los servicios' \
    'inf-conexion          Comprobar puertos y salud HTTP' \
    'kdf-studio [start|stop|status]  Abrir o controlar Studio' \
    'gemini | agy | ia     CLIs externos instalados' \
    'termux-mcp            Herramienta MCP externa' \
    'inf-unlock / inf-lock Editar o volver a bloquear Infinity' \
    'cambiar-config <ruta> Editar un archivo dentro del repositorio' \
    'off                    Detener servicios de Infinity' \
    'CLI local: /ayuda, /estado, /modo, /skills, /herramientas, /alpha, /osint, /recordar, /buscar, /cubos, /nube, /radar, /guardar'
}

kdf-studio() {
  _inf_prepare || return 1
  local action="${1:-open}"
  case "$action" in
    start) python3 -m modulos.Infinity.service_manager start studio ;;
    stop) python3 -m modulos.Infinity.service_manager stop studio ;;
    status)
      python3 - <<'PYSTUDIO'
import json, urllib.request
try:
    with urllib.request.urlopen("http://127.0.0.1:4443/health", timeout=3) as response:
        print(json.dumps(json.load(response), ensure_ascii=False, indent=2))
except Exception as exc:
    print(f"Studio apagado: {exc}")
    raise SystemExit(1)
PYSTUDIO
      ;;
    open)
      python3 -m modulos.Infinity.service_manager start studio || return $?
      if command -v termux-open-url >/dev/null 2>&1; then termux-open-url "http://127.0.0.1:4443"; else printf '%s\n' 'Studio: http://127.0.0.1:4443'; fi
      ;;
    *) echo "Uso: kdf-studio [open|start|stop|status]" >&2; return 2 ;;
  esac
}

# Mantén intactos los CLIs externos; solo prepara las bibliotecas nativas de Termux.
gemini() { _inf_prepare || return 1; command gemini "$@"; }
agy() { _inf_prepare || return 1; command agy "$@"; }
ia() { _inf_prepare || return 1; command ia "$@"; }

off() {
  _inf_prepare || return 1
  echo "Deteniendo únicamente los procesos iniciados y registrados por Infinity..."
  if python3 -m modulos.Infinity.service_manager stop-managed; then
    :
  else
    local stop_status=$?
    echo "ERROR: no se pudieron detener todos los servicios administrados." >&2
    return "$stop_status"
  fi
  if command -v termux-wake-unlock >/dev/null 2>&1; then
    termux-wake-unlock
  else
    echo "AVISO: termux-wake-unlock no está instalado."
  fi
}

_inf_archivos() {
  _inf_prepare || return 1
  find "$INFINITY_MODULES_ROOT" -type f \( -name '*.py' -o -name '*.sh' -o -name '*.yaml' -o -name '*.md' -o -name '*.txt' \) \
    -not -path '*/logs/*' -not -path '*/apk/*' -not -path '*/__pycache__/*' "$@"
}
inf-lock() {
  _inf_prepare || return 1
  _inf_archivos -exec chmod a-w {} + || return $?
  chmod a-w "$INFINITY_MODULES_ROOT" "$INFINITY_MODULES_ROOT/Infinity" || return $?
  echo "Infinity bloqueado"
}
inf-unlock() {
  _inf_prepare || return 1
  chmod u+w "$INFINITY_MODULES_ROOT" "$INFINITY_MODULES_ROOT/Infinity" || return $?
  _inf_archivos -exec chmod u+w {} + || return $?
  echo "Infinity desbloqueado: usa inf-lock al terminar"
}
cambiar-config() {
  _inf_prepare || return $?
  local target="${1:-}"
  [ -n "$target" ] || { echo "uso: cambiar-config <archivo-del-repositorio>" >&2; return 2; }
  [[ "$target" = /* ]] || target="$INFINITY_MODULES_ROOT/$target"
  case "$target" in
    "$INFINITY_MODULES_ROOT"/*) ;;
    *) echo "Por seguridad, cambiar-config solo edita archivos dentro de KDF-LX-AO." >&2; return 2 ;;
  esac
  [ -f "$target" ] || { echo "No existe el archivo: $target" >&2; return 1; }
  chmod u+w "$target" || return $?
  ${EDITOR:-nano} "$target" || return $?
  chmod a-w "$target" || return $?
  python3 -m modulos.Terminal.terminal --guardar
}
# <<< infinity
