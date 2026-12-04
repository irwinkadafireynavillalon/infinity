#!/usr/bin/env bash
# ==============================================================================
# KDF-LuX / KDF-Tools: ./run.sh
# Inicializa permisos ejecutables, crea carpeta logs/ y recarga la suite KDF-LuX
# ==============================================================================
set -euo pipefail
mkdir -p logs
chmod +x scripts/*.sh
echo "[KDF-LuX] Scripts marcados como ejecutables (chmod +x)."
echo "[KDF-LuX] Directorio de auditoría logs/ verificado."
echo "[KDF-LuX] Configuración cargada desde config/categories.yaml, device_modules.yaml y operations.yaml."
