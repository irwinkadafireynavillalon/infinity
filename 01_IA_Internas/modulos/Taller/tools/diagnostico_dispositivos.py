"""Diagnóstico USB/ADB/Fastboot y red. Todas las operaciones son de solo lectura."""
from __future__ import annotations

import platform
import shutil
import subprocess


def _run(command: list[str], timeout: int = 8) -> dict:
    if not command or not shutil.which(command[0]):
        return {"available": False, "returncode": None, "output": f"{command[0] if command else 'comando'} no instalado."}
    try:
        proc = subprocess.run(
            command,
            capture_output=True,
            text=True,
            timeout=timeout,
            check=False,
        )
        output = (proc.stdout or proc.stderr or "").strip()
        return {
            "available": True,
            "returncode": proc.returncode,
            "output": output[:8000],
        }
    except subprocess.TimeoutExpired:
        return {"available": True, "returncode": None, "output": "Tiempo de espera agotado."}
    except OSError as exc:
        return {"available": True, "returncode": None, "output": str(exc)}


def run_diagnostics() -> dict:
    commands = {}
    commands["adb_devices"] = _run(["adb", "devices", "-l"])
    commands["fastboot_devices"] = _run(["fastboot", "devices"])
    commands["termux_usb"] = _run(["termux-usb", "-l"])
    # Consultas reales de Termux:API; nunca se inicia grabación ni se solicita ubicación.
    commands["battery"] = _run(["termux-battery-status"], timeout=8)
    commands["camera_info"] = _run(["termux-camera-info"], timeout=8)
    commands["sensor_inventory"] = _run(["termux-sensor", "-l"], timeout=8)
    commands["wifi_connection"] = _run(["termux-wifi-connectioninfo"], timeout=8)
    commands["cell_info"] = _run(["termux-telephony-cellinfo"], timeout=8)
    if platform.system().lower() == "windows":
        commands["network_interfaces"] = _run(["ipconfig"], timeout=5)
    else:
        commands["network_interfaces"] = _run(["ip", "-brief", "address"], timeout=5)

    tools = {
        name: {"available": bool(shutil.which(name)), "path": shutil.which(name)}
        for name in ("adb", "fastboot", "termux-usb", "termux-battery-status", "termux-camera-info", "termux-sensor", "termux-wifi-connectioninfo", "termux-telephony-cellinfo", "ip", "ipconfig", "curl", "git", "ffmpeg")
    }
    return {
        "platform": platform.system(),
        "architecture": platform.machine(),
        "tools": tools,
        "checks": commands,
        "operations": "read_only",
        "warning": "Este diagnóstico no flashea, borra, desbloquea ni modifica dispositivos.",
    }


if __name__ == "__main__":
    import json
    print(json.dumps(run_diagnostics(), ensure_ascii=False, indent=2))
