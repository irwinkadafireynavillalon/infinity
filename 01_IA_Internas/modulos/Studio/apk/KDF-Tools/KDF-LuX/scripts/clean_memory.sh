#!/usr/bin/env bash
# ==============================================================================
# KDF-LuX / KDF-Tools: scripts/clean_memory.sh
# Borra /data/cache, /cache y opcionalmente ejecuta fastboot -w
# ==============================================================================
set -euo pipefail

WIPE_USERDATA="${1:-no}"

echo "[KDF-LuX] Purgando cachés del gestor de paquetes (pm trim-caches)..."
adb shell pm trim-caches 999G || true

echo "[KDF-LuX] Limpiando directorios temporales en /data/local/tmp y /cache..."
adb shell rm -rf /data/local/tmp/* 2>/dev/null || true
adb shell rm -rf /cache/* 2>/dev/null || true
adb shell rm -rf /data/cache/* 2>/dev/null || true

if [ "$WIPE_USERDATA" = "yes" ]; then
    echo "[ALERTA] Confirmado wipe userdata (fastboot -w)..."
    adb reboot bootloader || true
    fastboot erase cache
    fastboot -w
    fastboot reboot
fi

echo "[OK] Limpieza de memoria y caché completada."
