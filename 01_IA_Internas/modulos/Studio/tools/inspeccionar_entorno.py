"""Inspección multiplataforma y de solo lectura del entorno de desarrollo."""
from __future__ import annotations

import os
import platform
import shutil
import sys
from pathlib import Path

TOOL_GROUPS = {
    "codigo": ["git", "python", "python3", "pip", "pip3", "node", "npm", "pnpm", "tsc", "vite", "clang", "clang++", "cmake", "ninja", "make", "pkg-config", "ndk-build"],
    "java_android": ["java", "javac", "kotlinc", "gradle", "adb", "fastboot", "sdkmanager", "aapt", "aapt2", "aidl", "d8", "apksigner", "zipalign", "bundletool", "keytool", "jarsigner", "javap"],
    "multimedia": ["ffmpeg", "ffprobe", "magick", "convert"],
    "asistentes": ["gemini", "claude", "copilot", "antigravity-cli"],
}


def inspect_environment() -> dict:
    tools = {}
    for group, names in TOOL_GROUPS.items():
        tools[group] = {
            name: {"available": bool(shutil.which(name)), "path": shutil.which(name)}
            for name in names
        }

    sdk_value = os.getenv("ANDROID_SDK_ROOT") or os.getenv("ANDROID_HOME")
    if not sdk_value and os.getenv("PREFIX"):
        termux_sdk = Path(os.environ["PREFIX"]) / "opt" / "android-sdk"
        if termux_sdk.is_dir():
            sdk_value = str(termux_sdk)
    sdk_path = Path(sdk_value).expanduser() if sdk_value else None
    sdk_exists = bool(sdk_path and sdk_path.is_dir())
    sdk_platforms = []
    if sdk_exists:
        platforms = sdk_path / "platforms"
        if platforms.is_dir():
            sdk_platforms = sorted(p.name for p in platforms.iterdir() if p.is_dir())

    return {
        "platform": platform.system(),
        "platform_release": platform.release(),
        "architecture": platform.machine(),
        "python": sys.version.split()[0],
        "workspace": str(Path(os.getenv("INFINITY_STUDIO_WORKSPACE", Path.home() / ".infinity" / "studio" / "projects")).expanduser()),
        "android_sdk": {
            "configured": bool(sdk_value),
            "path": str(sdk_path) if sdk_path else None,
            "exists": sdk_exists,
            "platforms": sdk_platforms,
        },
        "tools": tools,
        "read_only": True,
    }


if __name__ == "__main__":
    import json
    print(json.dumps(inspect_environment(), ensure_ascii=False, indent=2))
