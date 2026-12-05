#!/usr/bin/env bash
# KDF-Tools · mantenimiento seguro de cachés Android.
# No borra datos personales ni ejecuta fastboot -w.
set -Eeuo pipefail
if [ "${1:-}" != "--confirm-clean" ]; then
    echo "Uso: $0 --confirm-clean"
    echo "Requiere confirmación explícita para solicitar a Android la limpieza de cachés."
    exit 2
fi
command -v adb >/dev/null 2>&1 || { echo "ERROR: ADB no está instalado." >&2; exit 127; }
devices=$(adb devices -l)
device=$(printf '%s\n' "$devices" | awk 'NR>1 && $2=="device" {print $1; exit}')
[ -n "$device" ] || { echo "ERROR: no hay dispositivo ADB autorizado." >&2; exit 1; }
echo "Almacenamiento antes:"
adb -s "$device" shell df -h /data
echo "Solicitando a Android liberar hasta 1 GiB de cachés administradas..."
adb -s "$device" shell pm trim-caches 1G
echo "Almacenamiento después:"
adb -s "$device" shell df -h /data
echo "Mantenimiento completado; no se borraron archivos de usuario."
