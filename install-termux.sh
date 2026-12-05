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
pkg install -y python python-pip python-numpy python-pillow nodejs-lts ffmpeg sox libsndfile git openssl curl wget openssh termux-api termux-services jq ripgrep llama-cpp

echo "== Configurar el comando infinity en Bash =="
BASHRC="$HOME/.bashrc"
INFINITY_ENTRYPOINT="$MODULES/modulos/Terminal/bashrc_infinity.sh"
if ! grep -Fq "$INFINITY_ENTRYPOINT" "$BASHRC" 2>/dev/null; then
  printf '\n# Infinity: comando de activación y administración local\n[ -r "%s" ] && . "%s"\n' \
    "$INFINITY_ENTRYPOINT" "$INFINITY_ENTRYPOINT" >>"$BASHRC"
fi

cd "$MODULES"
export PYTHONPATH="$MODULES${PYTHONPATH:+:$PYTHONPATH}"

echo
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
echo "== Comprobar dependencia MCP externa (8080, solo lectura) =="
if curl -sS --max-time 1 -o /dev/null http://127.0.0.1:8080/health 2>/dev/null; then
  echo "MCP externo accesible; Infinity no lo administra."
else
  echo "MCP externo no disponible; Infinity continuará sin esa integración opcional."
fi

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
echo "Abre una terminal nueva o ejecuta: source \"$INFINITY_ENTRYPOINT\""
echo "Después escribe: infinity"
echo "Chat: http://127.0.0.1:4445/"
echo "Terminal compartida: http://127.0.0.1:4454/"
echo "MCP externo (si está instalado): http://127.0.0.1:8080/health"
echo "Registros: $LOGS"
