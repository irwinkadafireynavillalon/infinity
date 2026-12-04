import os
import re
import time
import subprocess
import threading
from typing import Dict, Any, List

class TelemetryHunter:
    """
    Cazador de telemetría, excepciones fatales, ANRs y errores ignorados en logcat.
    """

    CRASH_PATTERNS = [
        re.compile(r"FATAL EXCEPTION:\s*(.*)", re.IGNORECASE),
        re.compile(r"fatal signal (\d+)\s*\((SIG\w+)\)", re.IGNORECASE),
        re.compile(r"ANR in\s+([a-zA-Z0-9_\.]+)", re.IGNORECASE),
        re.compile(r"java\.lang\.(\w+Exception):\s*(.*)", re.IGNORECASE),
        re.compile(r"java\.lang\.(\w+Error):\s*(.*)", re.IGNORECASE)
    ]

    IGNORED_WARN_PATTERNS = [
        re.compile(r"System\.err:\s*(java\.lang\.\w+Exception.*)", re.IGNORECASE),
        re.compile(r"CoroutineExceptionHandler:\s*(.*)", re.IGNORECASE),
        re.compile(r"W\s+StrictMode:\s*(.*)", re.IGNORECASE),
        re.compile(r"W\s+ActivityManager:\s*(.*Sending non-protected broadcast.*)", re.IGNORECASE),
        re.compile(r"W\s+Bundle:\s*(.*Key .* expected .* but value was a.*)", re.IGNORECASE)
    ]

    def __init__(self, target_pkg: str):
        self.target_pkg = target_pkg
        self._stop_event = threading.Event()
        self._thread = None
        self._proc = None
        self.crashes: List[Dict[str, Any]] = []
        self.ignored_warnings: List[str] = []
        self.gc_events: List[str] = []
        self.raw_log_lines: List[str] = []

    def start_monitoring(self):
        # Limpiar buffer de logcat previo
        try:
            subprocess.run("logcat -c", shell=True, capture_output=True, text=True, timeout=5)
        except Exception:
            pass

        self._stop_event.clear()
        self._thread = threading.Thread(target=self._logcat_streamer, daemon=True)
        self._thread.start()

    def _logcat_streamer(self):
        cmd = "logcat -v time"
        env = os.environ.copy()
        env["PATH"] = "/system/bin:/system/xbin:" + env.get("PATH", "")
        
        try:
            self._proc = subprocess.Popen(
                cmd,
                shell=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True,
                errors="replace",
                env=env
            )
            proc = self._proc
            while not self._stop_event.is_set():
                line = proc.stdout.readline()
                if not line:
                    time.sleep(0.05)
                    continue

                line_str = line.strip()
                self.raw_log_lines.append(line_str)
                if len(self.raw_log_lines) > 5000:
                    self.raw_log_lines.pop(0)

                # 1. Comprobar patrones de crashes fatales
                for pattern in self.CRASH_PATTERNS:
                    match = pattern.search(line_str)
                    if match:
                        if self.target_pkg in line_str or "FATAL" in line_str or "signal" in line_str:
                            crash_item = {
                                "timestamp": line_str[:18],
                                "raw": line_str,
                                "type": match.group(0)
                            }
                            if crash_item not in self.crashes:
                                self.crashes.append(crash_item)
                        break

                # 2. Comprobar patrones de errores ignorados / silenciados
                for warn_pattern in self.IGNORED_WARN_PATTERNS:
                    match_warn = warn_pattern.search(line_str)
                    if match_warn:
                        if line_str not in self.ignored_warnings:
                            self.ignored_warnings.append(line_str)
                        break

                # 3. Comprobar eventos GC de memoria
                if "GC" in line_str and ("Alloc" in line_str or "Freed" in line_str):
                    if len(self.gc_events) < 20:
                        self.gc_events.append(line_str)

            proc.terminate()
        except Exception:
            pass

    def stop_monitoring(self) -> Dict[str, Any]:
        self._stop_event.set()
        if self._proc:
            try:
                self._proc.terminate()
            except Exception:
                pass
        if self._thread and self._thread.is_alive():
            self._thread.join(timeout=1.0)

        # Volcado complementario directo de logcat en caso de líneas pendientes
        try:
            dump_cmd = f"logcat -d | grep -E 'FATAL|SIGSEGV|ANR in {self.target_pkg}' | tail -n 25"
            dump_out = subprocess.check_output(dump_cmd, shell=True, text=True, errors="replace")
            for line in dump_out.splitlines():
                line_str = line.strip()
                if line_str and not any(c.get("raw") == line_str for c in self.crashes):
                    self.crashes.append({
                        "timestamp": line_str[:18] if len(line_str) > 18 else "",
                        "raw": line_str,
                        "type": "Logcat Crash Dump"
                    })
        except Exception:
            pass

        return {
            "target_package": self.target_pkg,
            "total_crashes": len(self.crashes),
            "crashes": self.crashes,
            "ignored_warnings_count": len(self.ignored_warnings),
            "ignored_warnings": self.ignored_warnings[:15],
            "gc_events_count": len(self.gc_events)
        }
