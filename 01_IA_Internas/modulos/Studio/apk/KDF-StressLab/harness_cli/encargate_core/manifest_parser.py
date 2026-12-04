import os
import shutil
import subprocess
import re
from typing import Dict, Any, List

class ManifestParser:
    """
    Extractor de metadatos, componentes y permisos del Manifiesto Android.
    Soporta formatos generados por aapt y aapt2.
    """

    def __init__(self, apk_path: str):
        self.apk_path = os.path.abspath(apk_path)
        # Preferir aapt (v1) por compatibilidad directa de sintaxis, o aapt2
        self.aapt = shutil.which("aapt") or shutil.which("aapt2")

    def parse(self) -> Dict[str, Any]:
        info = {
            "package_name": "desconocido",
            "version_code": "1",
            "version_name": "1.0",
            "min_sdk": "21",
            "target_sdk": "34",
            "main_activity": None,
            "activities": [],
            "services": [],
            "receivers": [],
            "providers": [],
            "permissions": []
        }

        if not self.aapt or not os.path.exists(self.apk_path):
            return info

        # 1. Obtener badging general (package, version, sdk, launchable)
        cmd_badging = f"{self.aapt} dump badging '{self.apk_path}' 2>/dev/null"
        try:
            out_badging = subprocess.check_output(cmd_badging, shell=True, text=True, errors="replace")
            for line in out_badging.splitlines():
                if line.startswith("package:"):
                    m_name = re.search(r"name='([^']+)'", line)
                    m_vcode = re.search(r"versionCode='([^']+)'", line)
                    m_vname = re.search(r"versionName='([^']+)'", line)
                    if m_name: info["package_name"] = m_name.group(1)
                    if m_vcode: info["version_code"] = m_vcode.group(1)
                    if m_vname: info["version_name"] = m_vname.group(1)
                elif line.startswith("sdkVersion:"):
                    m_sdk = re.search(r"'([^']+)'", line)
                    if m_sdk: info["min_sdk"] = m_sdk.group(1)
                elif line.startswith("targetSdkVersion:"):
                    m_tsdk = re.search(r"'([^']+)'", line)
                    if m_tsdk: info["target_sdk"] = m_tsdk.group(1)
                elif "launchable-activity:" in line:
                    m_act = re.search(r"name='([^']+)'", line)
                    if m_act:
                        act_val = m_act.group(1)
                        info["main_activity"] = act_val
                        if act_val not in info["activities"]:
                            info["activities"].append(act_val)
                elif line.startswith("uses-permission:"):
                    m_perm = re.search(r"name='([^']+)'", line)
                    if m_perm: info["permissions"].append(m_perm.group(1))
        except Exception:
            pass

        # 2. Obtener lista completa de componentes vía xmltree
        if "aapt2" in self.aapt:
            cmd_xml = f"{self.aapt} dump xmltree --file AndroidManifest.xml '{self.apk_path}' 2>/dev/null"
        else:
            cmd_xml = f"{self.aapt} dump xmltree '{self.apk_path}' AndroidManifest.xml 2>/dev/null"

        try:
            out_xml = subprocess.check_output(cmd_xml, shell=True, text=True, errors="replace")
            curr_elem = None
            for line in out_xml.splitlines():
                l = line.strip()
                if l.startswith("E: activity"):
                    curr_elem = "activity"
                elif l.startswith("E: service"):
                    curr_elem = "service"
                elif l.startswith("E: receiver"):
                    curr_elem = "receiver"
                elif l.startswith("E: provider"):
                    curr_elem = "provider"
                elif l.startswith("E:"):
                    curr_elem = None

                if curr_elem and ":name(" in l:
                    m_cname = re.search(r':name\([^)]*\)="([^"]+)"', l)
                    if m_cname:
                        comp_name = m_cname.group(1)
                        if comp_name.startswith("."):
                            comp_name = info["package_name"] + comp_name
                        if curr_elem == "activity" and comp_name not in info["activities"]:
                            info["activities"].append(comp_name)
                        elif curr_elem == "service" and comp_name not in info["services"]:
                            info["services"].append(comp_name)
                        elif curr_elem == "receiver" and comp_name not in info["receivers"]:
                            info["receivers"].append(comp_name)
                        elif curr_elem == "provider" and comp_name not in info["providers"]:
                            info["providers"].append(comp_name)
        except Exception:
            pass

        if not info["main_activity"] and info["activities"]:
            info["main_activity"] = info["activities"][0]

        return info
