#!/usr/bin/env bash
# KDF · diagnóstico de recuperación. No instala recovery ni escribe firmware.
set -Eeuo pipefail
echo "=== Diagnóstico ADB/Fastboot/USB (solo lectura) ==="
if command -v adb >/dev/null 2>&1; then adb devices -l; else echo "ADB no instalado."; fi
if command -v fastboot >/dev/null 2>&1; then fastboot devices; else echo "Fastboot no instalado."; fi
if command -v termux-usb >/dev/null 2>&1; then termux-usb -l; else echo "termux-usb no instalado."; fi
echo "No se reinició, desbloqueó ni flasheó el dispositivo."
