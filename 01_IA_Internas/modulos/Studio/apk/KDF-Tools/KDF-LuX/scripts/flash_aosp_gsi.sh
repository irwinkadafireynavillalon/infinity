#!/usr/bin/env bash
# KDF-LuX Studio - Tablet GSI & DPI Optimization
fastboot flash system system_tablet_aosp.img
adb wait-for-device
adb shell wm density 280
adb shell settings put global force_resizable_activities 1
