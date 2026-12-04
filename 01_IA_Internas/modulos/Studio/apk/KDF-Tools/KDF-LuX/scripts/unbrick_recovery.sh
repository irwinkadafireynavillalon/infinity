#!/usr/bin/env bash
# KDF-LuX Studio - Unbrick & Partition Recovery
set -e
echo "[KDF-Tools] Detectando slot activo y estado de particiones..."
fastboot getvar current-slot
fastboot flash boot_a boot.img
fastboot flash boot_b boot.img
fastboot flash vendor_boot vendor_boot.img
fastboot flash vbmeta --disable-verity --disable-verification vbmeta.img
echo "[KDF-Tools] Particiones críticas restauradas exitosamente."
