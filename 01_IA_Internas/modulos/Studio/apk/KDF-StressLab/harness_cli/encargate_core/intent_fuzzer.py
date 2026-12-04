import os
import time
import subprocess
from typing import Dict, Any, List

class IntentFuzzer:
    """
    Fuzzing de componentes Android (Activities, Services, Receivers).
    Prueba el lanzamiento con intents frontera para cazar NullPointerException y fallos de argumentos.
    """

    def __init__(self, package_name: str, activities: List[str], services: List[str], receivers: List[str]):
        self.package_name = package_name
        self.activities = activities
        self.services = services
        self.receivers = receivers

    def run_tests(self) -> Dict[str, Any]:
        results = {
            "tested_activities": 0,
            "failed_activities": [],
            "tested_services": 0,
            "failed_services": [],
            "tested_receivers": 0,
            "failed_receivers": [],
            "fuzz_logs": []
        }

        # 1. Probar lanzamiento de Activities con diferentes combinaciones de Intent
        for act in self.activities[:5]:  # Probar hasta 5 activities para no saturar
            results["tested_activities"] += 1
            act_clean = act if "/" in act else f"{self.package_name}/{act}"
            
            # Lanzamiento normal
            cmd_normal = f"am start -n '{act_clean}' 2>&1"
            out_n = self._exec_am(cmd_normal)
            if "Error" in out_n or "Exception" in out_n:
                results["failed_activities"].append({"activity": act, "error": out_n[:150]})
                continue

            time.sleep(1.0)

            # Lanzamiento Fuzz con extras frontera
            cmd_fuzz = (
                f"am start -n '{act_clean}' "
                f"--es fuzz_str 'TEST_BOUNDARY_STRING_$%&/()=?' "
                f"--ei fuzz_int 2147483647 "
                f"--ez fuzz_bool true 2>&1"
            )
            out_f = self._exec_am(cmd_fuzz)
            if "Error" in out_f or "Exception" in out_f:
                results["failed_activities"].append({"activity": act, "error": f"Fuzz Extra Error: {out_f[:150]}"})

        # 2. Probar Broadcast Receivers
        for rec in self.receivers[:3]:
            results["tested_receivers"] += 1
            rec_clean = rec if "/" in rec else f"{self.package_name}/{rec}"
            cmd_rec = f"am broadcast -n '{rec_clean}' -a 'android.intent.action.BOOT_COMPLETED' 2>&1"
            out_r = self._exec_am(cmd_rec)
            if "Error" in out_r or "Exception" in out_r:
                results["failed_receivers"].append({"receiver": rec, "error": out_r[:150]})

        return results

    def _exec_am(self, cmd: str) -> str:
        am_bin = "/data/data/com.termux/files/usr/bin/am" if os.path.exists("/data/data/com.termux/files/usr/bin/am") else "am"
        if cmd.startswith("am "):
            cmd = am_bin + cmd[2:]
        env = os.environ.copy()
        env["PATH"] = "/system/bin:/system/xbin:" + env.get("PATH", "")
        try:
            res = subprocess.run(cmd, shell=True, capture_output=True, text=True, timeout=10, env=env)
            return (res.stdout + " " + res.stderr).strip()
        except Exception as e:
            return f"Timeout/Error: {str(e)}"
