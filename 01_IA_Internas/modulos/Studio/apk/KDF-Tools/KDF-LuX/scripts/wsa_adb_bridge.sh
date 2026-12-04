#!/usr/bin/env bash
# KDF-LuX Studio - Laptop Android-x86 & WSA Bridge
WSA_PORT="${WSA_PORT:-58526}"
TARGET_IP="${1:-127.0.0.1:$WSA_PORT}"
if ! adb connect "$TARGET_IP"; then
    echo "[!] WSA/Android-x86 no detectado en $TARGET_IP (puerto externo)."
    exit 0
fi
adb -s "$TARGET_IP" shell getprop ro.product.cpu.abi
adb -s "$TARGET_IP" shell settings put global enable_freeform_support 1
