#!/usr/bin/env bash
# KDF · inventario USB para diagnóstico. No envía loaders ni escribe particiones.
set -Eeuo pipefail
if ! command -v termux-usb >/dev/null 2>&1; then
    echo "ERROR: termux-usb no está instalado; instala Termux:API si necesitas inventario USB." >&2
    exit 127
fi
echo "Dispositivos USB visibles (solo lectura):"
termux-usb -l
echo "EDL/flasheo no está habilitado desde este script."
