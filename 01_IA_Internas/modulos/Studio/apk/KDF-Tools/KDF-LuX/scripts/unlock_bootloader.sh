#!/usr/bin/env bash
# KDF-Tools · diagnóstico del bootloader. No desbloquea ni borra datos.
set -Eeuo pipefail
command -v fastboot >/dev/null 2>&1 || { echo "ERROR: Fastboot no está instalado." >&2; exit 127; }
devices=$(fastboot devices)
device=$(printf '%s\n' "$devices" | awk 'NF {print $1; exit}')
[ -n "$device" ] || { echo "ERROR: no hay dispositivo Fastboot." >&2; exit 1; }
fastboot getvar unlocked
echo "No se ejecutó ningún comando de desbloqueo."
