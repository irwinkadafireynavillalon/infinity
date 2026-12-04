#!/usr/bin/env bash
# ==============================================================================
# KDF-LuX / KDF-Tools: scripts/unlock_bootloader.sh
# Ejecuta fastboot flashing unlock / fastboot oem unlock
# ==============================================================================
set -euo pipefail

METHOD="${1:-flashing}"
echo "[KDF-LuX] Verificando dispositivo en modo Fastboot..."
fastboot devices

echo "[KDF-LuX] Consultando estado actual de bloqueo OEM..."
fastboot getvar unlocked || true

if [ "$METHOD" = "oem" ]; then
    echo "[KDF-LuX] Ejecutando: fastboot oem unlock"
    fastboot oem unlock
elif [ "$METHOD" = "critical" ]; then
    echo "[KDF-LuX] Ejecutando: fastboot flashing unlock_critical"
    fastboot flashing unlock_critical
else
    echo "[KDF-LuX] Ejecutando: fastboot flashing unlock"
    fastboot flashing unlock
fi

echo "[OK] Confirma el desbloqueo en la pantalla del dispositivo usando las teclas de volumen."
