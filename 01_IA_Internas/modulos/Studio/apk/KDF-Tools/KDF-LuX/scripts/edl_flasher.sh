#!/usr/bin/env bash
# ==============================================================================
# KDF-LuX / KDF-Tools: scripts/edl_flasher.sh
# Usa edl.py / QFIL para flashear bootloader.img y radio.img desde modo EDL
# ==============================================================================
set -euo pipefail

LOADER_ELF="${1:-prog_firehose_ddr.elf}"
BOOTLOADER_IMG="${2:-bootloader.img}"
RADIO_IMG="${3:-radio.img}"

echo "[KDF-LuX] Buscando puerto Qualcomm HS-USB QDLoader 9008 (VID:05C6 PID:9008)..."
lsusb | grep -i "05c6:9008" || echo "[INFO] Asegura puente en Test-Point o cable EDL Deep-Flash."

echo "[KDF-LuX] Cargando programador Firehose: $LOADER_ELF"
edl.py w bootloader "$BOOTLOADER_IMG" --loader="$LOADER_ELF"
edl.py w radio "$RADIO_IMG" --loader="$LOADER_ELF"
edl.py reset

echo "[OK] Flasheo EDL de bootloader.img y radio.img completado. Reiniciando..."
