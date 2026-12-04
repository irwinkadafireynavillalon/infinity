#!/usr/bin/env bash
# KDF-LuX Studio - Automotive Infotainment Recovery
adb shell dumpsys car_service
adb shell setprop persist.sys.safemode 0
adb shell am broadcast -a com.android.car.intent.action.CAR_PROJECTION_START
