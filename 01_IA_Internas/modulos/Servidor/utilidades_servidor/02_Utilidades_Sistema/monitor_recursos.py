#!/usr/bin/env python3
"""
Monitor de Recursos y Estado del Servidor Eterno (Termux / Android)
Permite inspeccionar uso de memoria, disco, procesos activos y batería.
"""

import os
import sys
import json
import subprocess
import shutil

def get_system_stats():
    stats = {}
    
    # Disk usage
    total, used, free = shutil.disk_usage("/")
    stats["disk"] = {
        "total_gb": round(total / (2**30), 2),
        "used_gb": round(used / (2**30), 2),
        "free_gb": round(free / (2**30), 2),
        "percent_used": round((used / total) * 100, 1)
    }
    
    # Load average
    try:
        load1, load5, load15 = os.getloadavg()
        stats["load_avg"] = [load1, load5, load15]
    except Exception:
        stats["load_avg"] = None

    # Battery status via termux-battery-status if available
    try:
        res = subprocess.run(["termux-battery-status"], capture_output=True, text=True, timeout=3)
        if res.returncode == 0 and res.stdout.strip():
            stats["battery"] = json.loads(res.stdout)
        else:
            stats["battery"] = {"status": "unavailable"}
    except Exception:
        stats["battery"] = {"status": "not_termux_or_error"}

    # Running core processes
    core_procs = ["app.py", "gemma_server.py", "kdf_orchestrator_core.py", "kdf_vigia_daemon.py"]
    running_procs = []
    try:
        ps_res = subprocess.run(["ps", "aux"], capture_output=True, text=True)
        output = ps_res.stdout
        for proc in core_procs:
            if proc in output:
                running_procs.append(proc)
    except Exception:
        pass
    stats["active_core_processes"] = running_procs

    return stats

if __name__ == "__main__":
    data = get_system_stats()
    print(json.dumps(data, indent=2, ensure_ascii=False))
