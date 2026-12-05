#!/usr/bin/env bash
# KDF · consulta de estado de arranque. No modifica propiedades ni reinicia.
set -Eeuo pipefail
command -v adb >/dev/null 2>&1 || { echo "ERROR: ADB no está instalado." >&2; exit 127; }
devices=$(adb devices)
device=$(printf '%s\n' "$devices" | awk 'NR>1 && $2=="device" {print $1; exit}')
[ -n "$device" ] || { echo "ERROR: no hay dispositivo ADB autorizado." >&2; exit 1; }
for property in persist.sys.safemode ro.boot.verifiedbootstate ro.boot.flash.locked; do
    printf '%s: ' "$property"
    adb -s "$device" shell getprop "$property"
done
echo "Consulta completada; no se activó ni desactivó modo seguro."
