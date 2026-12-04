#!/usr/bin/env bash
# ==============================================================================
# KDF-LuX / KDF-Tools: scripts/enter_safe_mode.sh
# Activa modo seguro de Android (persist.sys.safemode=1) y reinicia
# ==============================================================================
set -euo pipefail

echo "[KDF-LuX] Verificando disponibilidad de ADB..."
if ! command -v adb >/dev/null 2>&1; then
    echo "[ERROR] adb no está instalado en el PATH del sistema."
    exit 1
fi

DEVICE_SERIAL=$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')
if [ -z "$DEVICE_SERIAL" ]; then
    echo "[ERROR] Ningún dispositivo detectado por ADB en estado 'device'."
    exit 1
fi

echo "[KDF-LuX] Dispositivo detectado: $DEVICE_SERIAL"
echo "[KDF-LuX] Estableciendo propiedad persist.sys.safemode=1..."
adb -s "$DEVICE_SERIAL" shell setprop persist.sys.safemode 1

echo "[KDF-LuX] Reiniciando dispositivo en Modo Seguro..."
adb -s "$DEVICE_SERIAL" reboot
echo "[OK] El dispositivo arrancará en Modo Seguro con apps de terceros deshabilitadas."
