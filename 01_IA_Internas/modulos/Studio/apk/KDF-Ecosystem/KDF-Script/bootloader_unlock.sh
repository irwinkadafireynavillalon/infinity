#!/usr/bin/env bash
# KDF-LuX · diagnóstico de estado del bootloader (solo lectura).
# No reinicia, desbloquea ni borra dispositivos.
set -Eeuo pipefail

DEVICE="${1:-auto}"
BRAND="${2:-desconocida}"
PROCESSOR="${3:-desconocido}"

echo "=========================================================="
echo "  KDF-LuX · DIAGNÓSTICO DE BOOTLOADER (SOLO LECTURA)"
echo "  Equipo: $DEVICE · Marca: $BRAND · Procesador: $PROCESSOR"
echo "=========================================================="

ADB_DEVICE=""
FB_DEVICE=""

if command -v adb >/dev/null 2>&1; then
    ADB_OUTPUT=$(adb devices -l)
    ADB_DEVICE=$(printf '%s\n' "$ADB_OUTPUT" | awk 'NR > 1 && $2 == "device" {print $1; exit}')
fi
if command -v fastboot >/dev/null 2>&1; then
    FB_OUTPUT=$(fastboot devices)
    FB_DEVICE=$(printf '%s\n' "$FB_OUTPUT" | awk 'NF >= 1 {print $1; exit}')
fi

if [ -n "$FB_DEVICE" ]; then
    echo "[1/3] Dispositivo en Fastboot: $FB_DEVICE"
    for variable in unlocked secure device-locked anti; do
        if output=$(fastboot getvar "$variable" 2>&1); then
            printf '  %s: %s\n' "$variable" "$output"
        else
            echo "ERROR: fastboot getvar $variable falló." >&2
            printf '%s\n' "$output" >&2
            exit 1
        fi
    done
elif [ -n "$ADB_DEVICE" ]; then
    echo "[1/3] Dispositivo ADB: $ADB_DEVICE"
    for property in ro.product.manufacturer ro.product.model ro.boot.verifiedbootstate ro.boot.flash.locked ro.build.version.release; do
        if output=$(adb -s "$ADB_DEVICE" shell getprop "$property"); then
            printf '  %s: %s\n' "$property" "$output"
        else
            echo "ERROR: adb getprop $property falló." >&2
            exit 1
        fi
    done
else
    echo "ERROR: no se detectó un dispositivo autorizado en ADB o Fastboot." >&2
    exit 1
fi

echo "[2/3] Información del procedimiento oficial"
case "$BRAND" in
    *Motorola*|*Moto*) echo "  Consulta el procedimiento oficial de Motorola/Lenovo para el modelo exacto." ;;
    *Xiaomi*|*Redmi*|*POCO*) echo "  Consulta Mi Unlock y las condiciones oficiales de Xiaomi para el modelo exacto." ;;
    *Samsung*) echo "  Consulta la documentación oficial Samsung; algunos modelos no admiten Fastboot." ;;
    *) echo "  Confirma soporte, elegibilidad y requisitos con el fabricante." ;;
esac

echo "[3/3] Límite de seguridad"
echo "  Esta herramienta no ejecuta fastboot flashing unlock, oem unlock, unlock_critical ni wipe."
echo "  Desbloquear el bootloader puede borrar todos los datos y afectar la garantía."
echo "  Diagnóstico completado; no se modificó el dispositivo."
