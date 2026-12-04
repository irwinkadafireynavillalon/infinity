#!/usr/bin/env bash
# backup.sh - respaldo incremental de 01_IA_Internas/modulos
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV_DIR="$(dirname "$DIR")"
MOD_DIR="$(dirname "$SRV_DIR")"
IA_DIR="$(dirname "$MOD_DIR")"
BACKUP_ROOT="${IA_DIR}/modulos/Sistema/respaldos"
TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
DEST="${BACKUP_ROOT}/modulos_${TIMESTAMP}"

mkdir -p "$DEST"
rsync -a --exclude='apk/' --exclude='respaldos/' --exclude='__pycache__/' --exclude='logs/' "$MOD_DIR/" "$DEST/"
echo "Backup saved to $DEST"
