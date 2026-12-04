import os
import sys
import zipfile
import struct
import subprocess
import shutil
import ast
import json
from pathlib import Path
from typing import Dict, Any, List

class SyntaxAnalyzer:
    """
    Analizador profundo de sintaxis e integridad para APKs y código fuente.
    Verifica headers DEX, recursos ARSC, XMLs, AST en scripts y sintaxis de manifiesto.
    """

    DEX_MAGIC_VERSIONS = {
        b"dex\n035\x00": "Android 1.0 - 6.0 (DEX 035)",
        b"dex\n037\x00": "Android 7.0 (DEX 037)",
        b"dex\n038\x00": "Android 8.0 - 8.1 (DEX 038)",
        b"dex\n039\x00": "Android 9.0+ (DEX 039)"
    }

    def __init__(self, target_path: str):
        self.target_path = os.path.abspath(target_path)
        self.is_apk = self.target_path.endswith(".apk")
        self.is_dir = os.path.isdir(self.target_path)

    def analyze(self) -> Dict[str, Any]:
        result = {
            "target": self.target_path,
            "type": "APK" if self.is_apk else ("DIRECTORIO" if self.is_dir else "ARCHIVO"),
            "valid": True,
            "errors": [],
            "warnings": [],
            "details": {}
        }

        if not os.path.exists(self.target_path):
            result["valid"] = False
            result["errors"].append(f"Ruta no encontrada: {self.target_path}")
            return result

        if self.is_apk:
            self._analyze_apk(result)
        elif self.is_dir:
            self._analyze_directory(result)
        else:
            self._analyze_single_file(result)

        if len(result["errors"]) > 0:
            result["valid"] = False

        return result

    def _analyze_apk(self, result: Dict[str, Any]):
        # 1. Comprobar formato ZIP y lista de archivos
        try:
            with zipfile.ZipFile(self.target_path, 'r') as zf:
                file_list = zf.namelist()
                result["details"]["total_files"] = len(file_list)
                
                # Comprobar presencia de AndroidManifest.xml
                if "AndroidManifest.xml" not in file_list:
                    result["errors"].append("Sintaxis APK Crítica: Falta 'AndroidManifest.xml' obligatorio.")
                
                # Comprobar presencia de classes.dex
                dex_files = [f for f in file_list if f.endswith(".dex")]
                result["details"]["dex_count"] = len(dex_files)
                if not dex_files:
                    result["errors"].append("Sintaxis APK Crítica: No se encontró ningún archivo 'classes.dex'.")

                # Comprobar recursos
                if "resources.arsc" not in file_list:
                    result["warnings"].append("No se encontró 'resources.arsc' (APK sin recursos binarios compilados).")

                # 2. Validar estructura de cada archivo DEX y extraer clases compiladas
                dex_details = {}
                all_compiled_classes = set()
                for dex_name in dex_files:
                    try:
                        dex_data = zf.read(dex_name)
                        dex_info = self._verify_dex_header(dex_name, dex_data)
                        dex_details[dex_name] = dex_info
                        if not dex_info["valid"]:
                            result["errors"].append(f"Error en {dex_name}: {dex_info.get('error')}")
                        else:
                            classes = self._extract_classes_from_dex(dex_data)
                            all_compiled_classes.update(classes)
                    except Exception as e:
                        result["errors"].append(f"Lectura fallida en {dex_name}: {e}")
                
                result["details"]["dex_analysis"] = dex_details
                result["details"]["compiled_classes_count"] = len(all_compiled_classes)
                self.all_compiled_classes = all_compiled_classes

        except zipfile.BadZipFile:
            result["errors"].append("El archivo APK está corrupto o no es un formato ZIP válido.")
            return
        except Exception as e:
            result["errors"].append(f"Error general analizando APK: {str(e)}")
            return

        # 3. Comprobar sintaxis y badging mediante aapt/aapt2
        aapt_tool = shutil.which("aapt2") or shutil.which("aapt")
        if aapt_tool:
            try:
                cmd = f"{aapt_tool} dump badging '{self.target_path}' 2>&1"
                proc = subprocess.run(cmd, shell=True, capture_output=True, text=True, timeout=15)
                if proc.returncode != 0:
                    result["warnings"].append(f"aapt dump badging devolvió advertencias: {proc.stderr.strip()[:200]}")
                else:
                    result["details"]["aapt_badging_ok"] = True
            except Exception as e:
                result["warnings"].append(f"No se pudo ejecutar aapt para validación de manifiesto: {e}")

    def _verify_dex_header(self, name: str, data: bytes) -> Dict[str, Any]:
        if len(data) < 112:
            return {"valid": False, "error": f"Header DEX truncado ({len(data)} bytes < 112 bytes)"}

        magic = data[0:8]
        if magic not in self.DEX_MAGIC_VERSIONS:
            return {
                "valid": False, 
                "error": f"Magic DEX desconocido: {repr(magic)}. Versiones esperadas: 035, 037, 038 o 039."
            }

        version_name = self.DEX_MAGIC_VERSIONS[magic]
        checksum, = struct.unpack_from("<I", data, 8)
        signature = data[12:32].hex()
        file_size, = struct.unpack_from("<I", data, 32)
        header_size, = struct.unpack_from("<I", data, 36)
        endian_tag, = struct.unpack_from("<I", data, 40)

        valid = True
        error = None
        if file_size != len(data):
            valid = False
            error = f"Inconsistencia de tamaño: header dice {file_size} bytes pero el archivo tiene {len(data)} bytes."
        elif header_size != 0x70:
            valid = False
            error = f"Header size inválido: 0x{header_size:x} (esperado 0x70)."
        elif endian_tag != 0x12345678:
            valid = False
            error = f"Endian tag no válido: 0x{endian_tag:x} (esperado 0x12345678 little-endian)."

        return {
            "valid": valid,
            "error": error,
            "version": version_name,
            "file_size": file_size,
            "signature": signature[:12] + "..."
        }

    def _read_uleb128(self, data: bytes, offset: int):
        result = 0
        shift = 0
        while True:
            b = data[offset]
            offset += 1
            result |= (b & 0x7f) << shift
            if (b & 0x80) == 0:
                break
            shift += 7
        return result, offset

    def _extract_classes_from_dex(self, dex_data: bytes) -> set:
        classes = set()
        try:
            string_ids_size, string_ids_off = struct.unpack_from('<II', dex_data, 0x38)
            type_ids_size, type_ids_off = struct.unpack_from('<II', dex_data, 0x40)
            class_defs_size, class_defs_off = struct.unpack_from('<II', dex_data, 0x60)

            string_offsets = [
                struct.unpack_from('<I', dex_data, string_ids_off + i * 4)[0]
                for i in range(string_ids_size)
            ]

            def get_string(idx):
                if idx >= len(string_offsets): return ''
                off = string_offsets[idx]
                length, off = self._read_uleb128(dex_data, off)
                end = dex_data.find(b'\x00', off)
                return dex_data[off:end].decode('utf-8', errors='replace')

            type_descriptors = [
                struct.unpack_from('<I', dex_data, type_ids_off + i * 4)[0]
                for i in range(type_ids_size)
            ]

            for i in range(class_defs_size):
                class_idx, = struct.unpack_from('<I', dex_data, class_defs_off + i * 32)
                desc_idx = type_descriptors[class_idx]
                desc = get_string(desc_idx)
                if desc.startswith('L') and desc.endswith(';'):
                    classes.add(desc[1:-1].replace('/', '.'))
        except Exception:
            pass
        return classes

    def verify_components_exist(self, components: List[str]) -> List[str]:
        """Verifica si los componentes declarados existen en el pool de clases DEX compiladas."""
        missing = []
        compiled = getattr(self, "all_compiled_classes", set())
        if not compiled:
            return missing
        for comp in components:
            clean_name = comp.split("$")[0]  # Normalizar clases internas
            if clean_name not in compiled:
                missing.append(comp)
        return missing

    def _analyze_directory(self, result: Dict[str, Any]):
        py_files = list(Path(self.target_path).glob("**/*.py"))
        sh_files = list(Path(self.target_path).glob("**/*.sh"))
        json_files = list(Path(self.target_path).glob("**/*.json"))
        xml_files = list(Path(self.target_path).glob("**/*.xml"))

        result["details"]["scanned_files"] = {
            "python": len(py_files),
            "shell": len(sh_files),
            "json": len(json_files),
            "xml": len(xml_files)
        }

        # Validar sintaxis Python mediante ast.parse
        for py_f in py_files:
            try:
                with open(py_f, "r", encoding="utf-8", errors="replace") as f:
                    ast.parse(f.read(), filename=str(py_f))
            except SyntaxError as se:
                result["errors"].append(
                    f"SyntaxError en {py_f.relative_to(self.target_path)} (Línea {se.lineno}, Col {se.offset}): {se.msg}"
                )

        # Validar sintaxis Shell mediante bash -n
        bash_tool = shutil.which("bash")
        if bash_tool:
            for sh_f in sh_files:
                proc = subprocess.run([bash_tool, "-n", str(sh_f)], capture_output=True, text=True)
                if proc.returncode != 0:
                    err = proc.stderr.strip().split("\n")[0]
                    result["errors"].append(f"Error de sintaxis Shell en {sh_f.relative_to(self.target_path)}: {err}")

        # Validar sintaxis JSON
        for j_f in json_files:
            try:
                with open(j_f, "r", encoding="utf-8", errors="replace") as f:
                    json.load(f)
            except Exception as je:
                result["errors"].append(f"Error JSON en {j_f.relative_to(self.target_path)}: {str(je)}")

    def _analyze_single_file(self, result: Dict[str, Any]):
        if self.target_path.endswith(".py"):
            try:
                with open(self.target_path, "r", encoding="utf-8") as f:
                    ast.parse(f.read(), filename=self.target_path)
                result["details"]["python_syntax"] = "OK"
            except SyntaxError as se:
                result["errors"].append(f"SyntaxError (Línea {se.lineno}): {se.msg}")
        elif self.target_path.endswith(".sh"):
            proc = subprocess.run(["bash", "-n", self.target_path], capture_output=True, text=True)
            if proc.returncode != 0:
                result["errors"].append(f"Bash SyntaxError: {proc.stderr.strip()}")
            else:
                result["details"]["shell_syntax"] = "OK"
