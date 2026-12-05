#!/usr/bin/env bash
# KDF · diagnóstico Fastboot de AOSP/GSI. No flashea imágenes.
set -Eeuo pipefail
command -v fastboot >/dev/null 2>&1 || { echo "ERROR: Fastboot no está instalado." >&2; exit 127; }
devices=$(fastboot devices)
device=$(printf '%s\n' "$devices" | awk 'NF {print $1; exit}')
[ -n "$device" ] || { echo "ERROR: no hay dispositivo Fastboot." >&2; exit 1; }
for variable in product is-userspace current-slot unlocked; do
    if output=$(fastboot getvar "$variable" 2>&1); then printf '%s\n' "$output"; else
        echo "ERROR: fastboot getvar $variable falló." >&2
        printf '%s\n' "$output" >&2
        exit 1
    fi
done
echo "Diagnóstico completado; no se escribió ninguna partición."
