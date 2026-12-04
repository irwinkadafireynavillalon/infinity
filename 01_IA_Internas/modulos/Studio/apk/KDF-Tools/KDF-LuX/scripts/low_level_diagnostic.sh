#!/usr/bin/env bash
# ==============================================================================
# KDF-LuX / KDF-Tools: scripts/low_level_diagnostic.sh
# Detecta estado ADB, Fastboot o Qualcomm EDL 9008 automáticamente
# ==============================================================================
echo "=== KDF-LuX LOW-LEVEL HARDWARE DIAGNOSTIC ==="
adb devices -l
fastboot devices -l
lsusb | grep -E "18d1|05c6|04e8|2717|22b8" || true
