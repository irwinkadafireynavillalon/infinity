"""Inspección de solo lectura del encabezado OTA Android CrAU.

No extrae particiones ni modifica el archivo de entrada.
"""
from __future__ import annotations

import os
import struct
import zipfile
from pathlib import Path
from typing import BinaryIO

from modulos.Infinity.registry import MODULES_ROOT

MAX_INPUT_BYTES = 2 * 1024 * 1024 * 1024
MAX_MANIFEST_BYTES = 256 * 1024 * 1024
MAX_SIGNATURE_BYTES = 64 * 1024 * 1024


def _resolve_input(relative: str, root: str) -> tuple[Path, str]:
    value = str(relative or "").strip()
    root_id = str(root or "workspace").strip().lower()
    if not value or "\x00" in value:
        raise ValueError("Indica una ruta de archivo relativa válida.")
    if root_id == "workspace":
        allowed = MODULES_ROOT.resolve()
    elif root_id == "shared":
        allowed = (Path.home() / "storage" / "shared").resolve()
        if not allowed.is_dir():
            raise FileNotFoundError("El almacenamiento compartido de Android no está disponible.")
    else:
        raise ValueError("La raíz debe ser workspace o shared.")
    rel = Path(value)
    if rel.is_absolute() or any(part in {"", ".", ".."} for part in rel.parts):
        raise ValueError("La ruta debe ser relativa y no puede subir fuera de su raíz.")
    cursor = allowed
    for part in rel.parts:
        cursor = cursor / part
        if cursor.is_symlink():
            raise ValueError("No se permiten enlaces simbólicos dentro de la ruta.")
    target = cursor.resolve()
    if allowed not in target.parents or not target.is_file():
        raise FileNotFoundError("No se encontró el archivo dentro de la raíz autorizada.")
    if target.stat().st_size > MAX_INPUT_BYTES:
        raise ValueError("El archivo supera el límite de inspección de 2 GiB.")
    return target, root_id


def _read_header(stream: BinaryIO, file_size: int, *, source_kind: str, source_name: str) -> dict:
    prefix = stream.read(24)
    if len(prefix) < 20 or prefix[:4] != b"CrAU":
        raise ValueError("El archivo no contiene un encabezado OTA Android CrAU válido.")
    version = struct.unpack(">Q", prefix[4:12])[0]
    manifest_size = struct.unpack(">Q", prefix[12:20])[0]
    if version < 1 or version > 2:
        raise ValueError(f"Versión OTA no soportada por el inspector: {version}.")
    header_size = 20
    signature_size = 0
    if version >= 2:
        if len(prefix) < 24:
            raise ValueError("El encabezado OTA versión 2 está truncado.")
        signature_size = struct.unpack(">I", prefix[20:24])[0]
        header_size = 24
    if manifest_size <= 0 or manifest_size > MAX_MANIFEST_BYTES:
        raise ValueError("El tamaño del manifiesto OTA está vacío o excede 256 MiB.")
    if signature_size > MAX_SIGNATURE_BYTES:
        raise ValueError("La firma de metadatos excede 64 MiB.")
    required = header_size + manifest_size + signature_size
    if required > file_size:
        raise ValueError("El manifiesto o la firma declarados exceden el tamaño del payload.")
    return {
        "status": "inspected",
        "source_kind": source_kind,
        "source_name": source_name,
        "file_size_bytes": file_size,
        "payload_version": version,
        "header_size_bytes": header_size,
        "manifest_size_bytes": manifest_size,
        "metadata_signature_size_bytes": signature_size,
        "operations_offset_bytes": required,
        "mode": "read_only_header_inspection",
        "partitions_extracted": False,
    }


def inspect_payload_file(relative: str, root: str = "workspace") -> dict:
    """Inspecciona payload.bin o el payload.bin en la raíz de un ZIP OTA."""
    path, root_id = _resolve_input(relative, root)
    if zipfile.is_zipfile(path):
        with zipfile.ZipFile(path) as archive:
            matches = [item for item in archive.infolist() if item.filename == "payload.bin"]
            if len(matches) != 1:
                raise ValueError("El ZIP OTA debe contener exactamente un payload.bin en su raíz.")
            info = matches[0]
            if info.file_size <= 0 or info.file_size > MAX_INPUT_BYTES:
                raise ValueError("El payload.bin está vacío o excede 2 GiB.")
            with archive.open(info, "r") as stream:
                result = _read_header(stream, info.file_size, source_kind="ota_zip", source_name=path.name)
    else:
        with path.open("rb") as stream:
            result = _read_header(stream, path.stat().st_size, source_kind="payload_bin", source_name=path.name)
    result.update({"root": root_id, "path": path.relative_to((Path.home() / "storage" / "shared").resolve() if root_id == "shared" else MODULES_ROOT.resolve()).as_posix()})
    return result
