#!/usr/bin/env bash
# run_server.sh - arranca llama-server (o llama_cpp.server / fallback Python) en el puerto 4444
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$DIR")"
MOD_DIR="$(dirname "$SRV_DIR")"
IA_DIR="$(dirname "$MOD_DIR")"
MODELS_DIR="${MODELS_DIR:-$IA_DIR/models/Modelos_GGUF}"

export PYTHONPATH="${IA_DIR}:${PYTHONPATH:-}"

if [[ -z "${LLAMA_MODEL:-}" ]]; then
  for candidate in \
    "$MODELS_DIR/Llama-3.2-1B-Instruct-Q4_K_M.gguf" \
    "$MODELS_DIR/qwen2.5-1.5b-instruct-q4_k_m.gguf" \
    "$MODELS_DIR/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf" \
    "$MODELS_DIR/gemma-2-2b-it-Q4_K_M.gguf" \
    "$MODELS_DIR/gemma-3-270m.Q8_0.gguf"; do
    if [[ -f "$candidate" ]]; then
      LLAMA_MODEL="$candidate"
      break
    fi
  done
  if [[ -z "${LLAMA_MODEL:-}" ]]; then
    LLAMA_MODEL=$(ls "$MODELS_DIR"/*.gguf 2>/dev/null | head -n1 || true)
  fi
fi

if [[ -z "${LLAMA_MODEL:-}" ]] || [[ ! -f "$LLAMA_MODEL" ]]; then
  echo "Error: No se encontró modelo GGUF en $MODELS_DIR"
  exit 1
fi

echo "Iniciando servidor LLaMA con modelo: $LLAMA_MODEL en puerto 4444..."

if command -v llama-server >/dev/null 2>&1; then
  exec llama-server -m "$LLAMA_MODEL" --host 127.0.0.1 --port 4444 -c 2048 -t 4 "$@"
elif python3 -c "import llama_cpp.server" >/dev/null 2>&1; then
  exec python3 -m llama_cpp.server --model "$LLAMA_MODEL" --host 127.0.0.1 --port 4444 --n_ctx 2048 --n_threads 4 "$@"
else
  echo "Aviso: 'llama-server' y 'llama_cpp.server' no están instalados; usando placeholder Python en :4444."
  export LLAMA_MODEL
  exec python3 "$DIR/placeholder_llama_server.py"
fi
