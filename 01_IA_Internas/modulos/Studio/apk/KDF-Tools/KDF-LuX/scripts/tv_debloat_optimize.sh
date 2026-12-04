#!/usr/bin/env bash
# KDF-LuX Studio - Smart TV & Google TV Optimizer
adb shell settings put global window_animation_scale 0.5
adb shell settings put global transition_animation_scale 0.5
adb shell pm trim-caches 4G
echo "[KDF-Tools] Caché de televisión purgada y animaciones aceleradas."
