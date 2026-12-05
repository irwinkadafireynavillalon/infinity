#!/data/data/com.termux/files/usr/bin/bash
# Instalador de primer arranque de Infinity para Android/Termux.
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MODULES="$ROOT/01_IA_Internas"
STATE="$HOME/.cache/infinity"
LOGS="$STATE/logs"
mkdir -p "$LOGS"

if ! command -v pkg >/dev/null 2>&1; then
  echo "ERROR: este instalador es para Termux en Android."
  echo "En otros sistemas usa el perfil de modulos/Servidor/config."
  exit 2
fi

echo "== Infinity: preparar Termux =="
pkg update -y
pkg upgrade -y
pkg install -y python python-pip python-numpy python-pillow nodejs-lts ffmpeg sox libsndfile git openssl curl wget unzip zip file which openssh termux-api termux-services jq ripgrep llama-cpp openjdk-21 gradle android-sdk android-tools aapt aapt2 aidl apksigner d8 zipalign clang cmake ninja make pkg-config ndk-sysroot gh

cd "$MODULES"
export PYTHONPATH="$MODULES${PYTHONPATH:+:$PYTHONPATH}"

echo
export ANDROID_HOME="${ANDROID_HOME:-$PREFIX/opt/android-sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export JAVA_HOME="${JAVA_HOME:-$PREFIX/lib/jvm/java-21-openjdk}"
if [[ -d "$ANDROID_HOME/build-tools" ]]; then
  ANDROID_BUILD_TOOLS="$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
  export PATH="$ANDROID_BUILD_TOOLS:$ANDROID_HOME/platform-tools:$PATH"
fi

echo "== Verificar runtimes Python/Node y herramientas de audio =="
python --version
node --version
npm --version
for tool in llama-cli llama llama-completion llama-server; do
  if command -v "$tool" >/dev/null 2>&1; then
    echo "Motor nativo detectado: $tool ($(command -v "$tool"))"
  fi
done
for tool in termux-microphone-record termux-tts-speak ffmpeg sox; do
  if command -v "$tool" >/dev/null 2>&1; then
    tool_path="$(command -v "$tool")"
    echo "Disponible: $tool ($tool_path)"
  else
    echo "AVISO: herramienta opcional no instalada: $tool"
  fi
done

echo "== Instalar dependencias Python y detectar motores =="
python -m modulos.Infinity.installer.bootstrap --repair --skip-system-packages

echo
echo "== Iniciar MCP local (8080) =="
if ! curl -fsS http://127.0.0.1:8080/health >/dev/null 2>&1; then
  nohup python "$MODULES/modulos/Servidor/mcp/mcp_server_fallback.py" \
    >>"$LOGS/mcp.log" 2>&1 </dev/null &
  for _ in $(seq 1 20); do
    if curl -fsS http://127.0.0.1:8080/health >/dev/null 2>&1; then break; fi
    sleep 0.5
  done
fi
curl -fsS http://127.0.0.1:8080/health || {
  echo "ERROR: MCP no respondió. Revisa $LOGS/mcp.log"
  exit 1
}

echo
echo "== Reiniciar chatbot para cargar las nuevas funciones =="
python -m modulos.Infinity.service_manager stop infinity

echo
echo "== Iniciar servicios principales de Infinity =="
python -m modulos.Infinity.service_manager start-core

echo
echo "== Iniciar interfaces de todos los módulos == "
if ! python -m modulos.Infinity.service_manager start-modules; then
  echo "ERROR: uno o más módulos no iniciaron. Se detiene la instalación; revisa sus registros en $LOGS."
  python -m modulos.Infinity.service_manager status
  exit 1
fi

echo
echo "== Diagnóstico final =="
python -m modulos.Infinity.service_manager status
echo
if command -v termux-tts-speak >/dev/null 2>&1; then
  echo "Termux:API está instalado; la reproducción de voz del dispositivo está disponible."
else
  echo "AVISO: para la voz del dispositivo instala también la aplicación Android Termux:API desde la misma fuente que Termux."
fi

echo "Infinity terminó la preparación inicial."
echo "Chat: http://127.0.0.1:4445/"
echo "Terminal compartida: http://127.0.0.1:4454/"
echo "MCP local: http://127.0.0.1:8080/health"
echo "Registros: $LOGS"
