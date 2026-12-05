#!/usr/bin/env bash
# KDF · inventario de paquetes Android. No deshabilita, suspende ni desinstala.
set -Eeuo pipefail
command -v adb >/dev/null 2>&1 || { echo "ERROR: ADB no está instalado." >&2; exit 127; }
devices=$(adb devices -l)
device=$(printf '%s\n' "$devices" | awk 'NR>1 && $2=="device" {print $1; exit}')
[ -n "$device" ] || { echo "ERROR: no hay dispositivo ADB autorizado." >&2; exit 1; }
echo "Paquetes de terceros en $device (solo lectura):"
adb -s "$device" shell pm list packages -3
echo "No se modificó ninguna aplicación."
