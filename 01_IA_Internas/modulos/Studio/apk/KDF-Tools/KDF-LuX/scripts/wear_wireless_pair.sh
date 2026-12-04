#!/usr/bin/env bash
# KDF-LuX Studio - Wear OS Wireless Diagnostic
adb shell dumpsys battery
adb shell cmd power set-fixed-performance-mode-enabled true
adb shell pm trim-caches 512M
