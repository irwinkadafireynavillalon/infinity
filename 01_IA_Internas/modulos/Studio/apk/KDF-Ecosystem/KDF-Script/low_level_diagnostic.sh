#!/usr/bin/env bash
# KDF · diagnóstico de USB/ADB/Fastboot en modo solo lectura.
set -Eeuo pipefail
echo "=== Inventario USB ==="
if command -v termux-usb >/dev/null 2>&1; then
    termux-usb -l
else
    echo "AVISO: termux-usb no está instalado."
fi
if command -v lsusb >/dev/null 2>&1; then
    devices=$(lsusb)
    if matches=$(printf '%s\n' "$devices" | grep -Ei "18d1|05c6|04e8|2717|22b8"); then
        printf '%s\n' "$matches"
    else
        status=$?
        if [ "$status" -eq 1 ]; then echo "No se encontraron identificadores USB conocidos."; else echo "ERROR: grep falló ($status)." >&2; exit "$status"; fi
    fi
else
    echo "AVISO: lsusb no está instalado."
fi
if command -v adb >/dev/null 2>&1; then adb devices -l; else echo "ADB no instalado."; fi
if command -v fastboot >/dev/null 2>&1; then fastboot devices; else echo "Fastboot no instalado."; fi
echo "Diagnóstico completado; no se enviaron comandos de escritura."
