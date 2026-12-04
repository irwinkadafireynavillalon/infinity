#!/usr/bin/env bash
# validate.sh - verifica sintaxis Python y Bash en 01_IA_Internas/modulos
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$DIR")"
MOD_DIR="$(dirname "$SRV_DIR")"
LOG_FILE="$SRV_DIR/logs/validation.log"
mkdir -p "$(dirname "$LOG_FILE")"
: > "$LOG_FILE"

echo "=== INICIO DE VALIDACIÓN ===" | tee -a "$LOG_FILE"
date | tee -a "$LOG_FILE"

errors=0
while IFS= read -r -d '' f; do
  case "$f" in
    *.py)
      if python3 -m py_compile "$f" 2>>"$LOG_FILE"; then
        echo "✔ PY: $f" >> "$LOG_FILE"
      else
        echo "✖ PY: $f" | tee -a "$LOG_FILE"
        errors=$((errors + 1))
      fi
      ;;
    *.sh)
      if bash -n "$f" 2>>"$LOG_FILE"; then
        echo "✔ SH: $f" >> "$LOG_FILE"
      else
        echo "✖ SH: $f" | tee -a "$LOG_FILE"
        errors=$((errors + 1))
      fi
      ;;
  esac
done < <(find "$MOD_DIR" -type f \( -name "*.py" -o -name "*.sh" \) -not -path "*/apk/*" -not -path "*/Herramientas_Termux/*" -not -path "*/__pycache__/*" -print0)

echo "=== VALIDACIÓN FINALIZADA (errores: $errors) ===" | tee -a "$LOG_FILE"
exit "$errors"
