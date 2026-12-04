import os
import time
import math
import subprocess
import threading
from typing import Dict, Any, Callable, Optional, List

class ChaosEngine:
    """
    Motor Adaptativo de Fatiga Extrema y Caos para Android.
    Intenta Monkey nativo o vía ADB/Rish; si WindowManager está restringido en Android 14,
    conmuta automáticamente al 'Synthetic Chaos Loop' mediante Termux AM,
    saturación multihilo de CPU, inyección de memoria crítica y tormenta de intents.
    """

    def __init__(
        self,
        package_name: str,
        activities: Optional[List[str]] = None,
        receivers: Optional[List[str]] = None,
        total_events: int = 1500,
        throttle_ms: int = 50,
        duration_sec: int = 30
    ):
        self.package_name = package_name
        self.activities = activities or []
        self.receivers = receivers or []
        self.total_events = total_events
        self.throttle_ms = throttle_ms
        self.duration_sec = duration_sec
        self._stop_event = threading.Event()
        self._cpu_threads = []
        self.am_bin = "/data/data/com.termux/files/usr/bin/am" if os.path.exists("/data/data/com.termux/files/usr/bin/am") else "am"

    def execute_chaos(self, progress_callback: Optional[Callable[[int, int, str], None]] = None) -> Dict[str, Any]:
        results = {
            "mode": "Desconocido",
            "events_attempted": self.total_events,
            "events_completed": 0,
            "lmk_injections": 0,
            "duration_actual_sec": 0,
            "chaos_log": "",
            "errors": []
        }

        # 1. Iniciar hilos de saturación multi-núcleo de CPU
        self._stop_event.clear()
        self._start_cpu_saturators(thread_count=3)
        start_time = time.time()

        # 2. Determinar si Monkey funciona o requiere modo sintético
        monkey_available = self._test_monkey_capability()

        if monkey_available:
            results["mode"] = "Native/ADB Monkey"
            self._run_monkey_engine(results, start_time, progress_callback)
        else:
            results["mode"] = "Synthetic CLI Intent & Pressure Storm"
            self._run_synthetic_chaos(results, start_time, progress_callback)

        self._stop_cpu_saturators()
        results["duration_actual_sec"] = round(time.time() - start_time, 2)
        return results

    def _test_monkey_capability(self) -> bool:
        env = os.environ.copy()
        env["PATH"] = "/system/bin:/system/xbin:" + env.get("PATH", "")
        try:
            # Probar si monkey puede inyectar 1 evento de test
            test_proc = subprocess.run(
                "monkey -p com.android.settings 1 2>&1",
                shell=True,
                capture_output=True,
                text=True,
                timeout=3,
                env=env
            )
            out = (test_proc.stdout + " " + test_proc.stderr)
            if "Unable to connect to window manager" in out or "Killed" in out:
                return False
            return test_proc.returncode == 0 or "Events injected: 1" in out
        except Exception:
            return False

    def _run_monkey_engine(self, results: Dict[str, Any], start_time: float, progress_callback):
        env = os.environ.copy()
        env["PATH"] = "/system/bin:/system/xbin:" + env.get("PATH", "")
        monkey_cmd = (
            f"monkey -p {self.package_name} "
            f"--throttle {self.throttle_ms} "
            f"--pct-touch 35 --pct-motion 25 --pct-trackball 5 "
            f"--pct-syskeys 15 --pct-nav 10 --pct-majornav 5 --pct-appswitch 5 "
            f"--ignore-crashes --ignore-timeouts --ignore-security-exceptions "
            f"{self.total_events} 2>&1"
        )
        try:
            proc = subprocess.Popen(monkey_cmd, shell=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, env=env)
            lmk_count = 0
            while proc.poll() is None and (time.time() - start_time) < self.duration_sec:
                time.sleep(2.0)
                elapsed = time.time() - start_time
                # Inyección periódica de LMK
                subprocess.run(f"am send-trim-memory {self.package_name} RUNNING_CRITICAL 2>/dev/null", shell=True)
                lmk_count += 1
                if progress_callback:
                    pct = min(100, int((elapsed / self.duration_sec) * 100))
                    progress_callback(pct, int(elapsed), f"Inyectando Monkey + LMK #{lmk_count}")

            if proc.poll() is None:
                proc.terminate()
            stdout, _ = proc.communicate()
            results["lmk_injections"] = lmk_count
            results["chaos_log"] = stdout[-1000:] if stdout else ""
            for line in stdout.splitlines():
                if "Events injected:" in line:
                    results["events_completed"] = int(line.split(":")[1].strip())
        except Exception as e:
            results["errors"].append(str(e))

    def _run_synthetic_chaos(self, results: Dict[str, Any], start_time: float, progress_callback):
        """
        Emulador de Caos Sintético: dispara ráfagas ultra-rápidas de intents,
        eventos de ciclo de vida, broadcast storms y estrés de memoria simulada.
        """
        events_done = 0
        lmk_count = 0

        # Broadcasts del sistema a simular
        broadcast_actions = [
            "android.intent.action.CONFIGURATION_CHANGED",
            "android.intent.action.BATTERY_LOW",
            "android.intent.action.BATTERY_OKAY",
            "android.intent.action.LOCALE_CHANGED",
            "android.intent.action.TIME_TICK"
        ]

        target_acts = self.activities or [self.package_name]
        target_recs = self.receivers or []

        while (time.time() - start_time) < self.duration_sec and events_done < self.total_events:
            elapsed = time.time() - start_time

            # 1. Ráfaga de lanzamientos a activities con extras cambiantes
            for act in target_acts:
                act_clean = act if "/" in act else f"{self.package_name}/{act}"
                subprocess.run(
                    f"{self.am_bin} start -n '{act_clean}' --es stress_cycle '{events_done}' >/dev/null 2>&1",
                    shell=True
                )
                events_done += 10

            # 2. Ráfaga de broadcasts
            for b_act in broadcast_actions:
                subprocess.run(f"{self.am_bin} broadcast -a '{b_act}' >/dev/null 2>&1", shell=True)
                events_done += 5

            # 3. Trim-memory y presión de asignación cada 50 eventos
            if events_done % 50 == 0:
                subprocess.run(f"am send-trim-memory {self.package_name} RUNNING_CRITICAL 2>/dev/null", shell=True)
                lmk_count += 1

            if progress_callback:
                pct = min(100, int((elapsed / self.duration_sec) * 100))
                progress_callback(pct, int(elapsed), f"Tormenta Sintética: {events_done} ev / {lmk_count} LMK")

            time.sleep(self.throttle_ms / 1000.0)

        results["events_completed"] = events_done
        results["lmk_injections"] = lmk_count
        results["chaos_log"] = f"Completados {events_done} eventos sintéticos de ciclo de vida e intents."

    def _start_cpu_saturators(self, thread_count: int = 3):
        self._cpu_threads = []
        for _ in range(thread_count):
            t = threading.Thread(target=self._cpu_worker, daemon=True)
            t.start()
            self._cpu_threads.append(t)

    def _cpu_worker(self):
        while not self._stop_event.is_set():
            _ = [math.sin(x) * math.cos(x) for x in range(1500)]
            time.sleep(0.01)

    def _stop_cpu_saturators(self):
        self._stop_event.set()
        for t in self._cpu_threads:
            t.join(timeout=1.0)
        self._cpu_threads = []
