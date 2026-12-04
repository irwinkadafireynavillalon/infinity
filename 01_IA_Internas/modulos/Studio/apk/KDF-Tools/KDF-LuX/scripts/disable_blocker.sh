#!/usr/bin/env bash
# ==============================================================================
# KDF-LuX / KDF-Tools: scripts/disable_blocker.sh
# Desactiva (pm disable-user) o desinstala paquete bloqueador + wipe opcional
# ==============================================================================
set -euo pipefail

PACKAGE_NAME="${1:-}"
WIPE_USERDATA="${2:-no}"

if [ -z "$PACKAGE_NAME" ]; then
    echo "Uso: ./scripts/disable_blocker.sh <nombre.del.paquete> [yes|no]"
    exit 1
fi

echo "[KDF-LuX] Activando bandera de Modo Seguro preventiva..."
adb shell setprop persist.sys.safemode 1 || true

echo "[KDF-LuX] Desactivando paquete bloqueador: $PACKAGE_NAME..."
adb shell pm disable-user --user 0 "$PACKAGE_NAME" || true

echo "[KDF-LuX] Forzando detención y desinstalación para el usuario 0..."
adb shell am force-stop "$PACKAGE_NAME" || true
adb shell pm clear "$PACKAGE_NAME" || true
adb shell pm uninstall -k --user 0 "$PACKAGE_NAME" || true

if [ "$WIPE_USERDATA" = "yes" ]; then
    echo "[KDF-LuX] Reiniciando a bootloader para ejecutar fastboot -w..."
    adb reboot bootloader
    sleep 5
    fastboot -w
    fastboot reboot
fi

echo "[OK] Operación app_blocker finalizada para $PACKAGE_NAME."
