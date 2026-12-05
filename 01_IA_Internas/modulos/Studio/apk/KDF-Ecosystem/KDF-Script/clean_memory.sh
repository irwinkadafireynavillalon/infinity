#!/usr/bin/env bash
# KDF-Tools · mantenimiento seguro de cachés Android.
# No borra datos de usuario, no usa root y no realiza fastboot -w.
set -Eeuo pipefail

if [ "${1:-}" != "--confirm-clean" ]; then
    echo "Uso: $0 --confirm-clean"
    echo "La operación solicita a Android limpiar cachés administradas; no borra archivos personales."
    exit 2
fi

if ! command -v adb >/dev/null 2>&1; then
    echo "ERROR: ADB no está instalado." >&2
    exit 127
fi

ADB_OUTPUT=$(adb devices -l)
DEVICE=$(printf '%s\n' "$ADB_OUTPUT" | awk 'NR > 1 && $2 == "device" {print $1}')
DEVICE_COUNT=$(printf '%s\n' "$DEVICE" | awk 'NF {count++} END {print count+0}')
if [ "$DEVICE_COUNT" -ne 1 ]; then
    echo "ERROR: se requiere exactamente un dispositivo ADB autorizado; encontrados: $DEVICE_COUNT." >&2
    exit 1
fi

echo "Dispositivo autorizado: $DEVICE"
echo "[1/2] Almacenamiento antes del mantenimiento:"
adb -s "$DEVICE" shell df -h /data

echo "[2/2] Solicitando a Android liberar hasta 1 GiB de cachés administradas..."
adb -s "$DEVICE" shell pm trim-caches 1G

echo "Almacenamiento después del mantenimiento:"
adb -s "$DEVICE" shell df -h /data

echo "Mantenimiento completado. No se ejecutó wipe, root ni borrado manual."
