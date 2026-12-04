#!/usr/bin/env python3
import ctypes
import os
import struct
import sys
import time

libusb_path = "/data/data/com.termux/files/usr/lib/libusb-1.0.so"
libusb = ctypes.CDLL(libusb_path)

class libusb_endpoint_descriptor(ctypes.Structure):
    _fields_ = [
        ("bLength", ctypes.c_uint8),
        ("bDescriptorType", ctypes.c_uint8),
        ("bEndpointAddress", ctypes.c_uint8),
        ("bmAttributes", ctypes.c_uint8),
        ("wMaxPacketSize", ctypes.c_uint16),
        ("bInterval", ctypes.c_uint8),
        ("bRefresh", ctypes.c_uint8),
        ("bSynchAddress", ctypes.c_uint8),
        ("extra", ctypes.c_void_p),
        ("extra_length", ctypes.c_int),
    ]

class libusb_interface_descriptor(ctypes.Structure):
    _fields_ = [
        ("bLength", ctypes.c_uint8),
        ("bDescriptorType", ctypes.c_uint8),
        ("bInterfaceNumber", ctypes.c_uint8),
        ("bAlternateSetting", ctypes.c_uint8),
        ("bNumEndpoints", ctypes.c_uint8),
        ("bInterfaceClass", ctypes.c_uint8),
        ("bInterfaceSubClass", ctypes.c_uint8),
        ("bInterfaceProtocol", ctypes.c_uint8),
        ("iInterface", ctypes.c_uint8),
        ("endpoint", ctypes.POINTER(libusb_endpoint_descriptor)),
        ("extra", ctypes.c_void_p),
        ("extra_length", ctypes.c_int),
    ]

class libusb_interface(ctypes.Structure):
    _fields_ = [
        ("altsetting", ctypes.POINTER(libusb_interface_descriptor)),
        ("num_altsetting", ctypes.c_int),
    ]

class libusb_config_descriptor(ctypes.Structure):
    _fields_ = [
        ("bLength", ctypes.c_uint8),
        ("bDescriptorType", ctypes.c_uint8),
        ("wTotalLength", ctypes.c_uint16),
        ("bNumInterfaces", ctypes.c_uint8),
        ("bConfigurationValue", ctypes.c_uint8),
        ("iConfiguration", ctypes.c_uint8),
        ("bmAttributes", ctypes.c_uint8),
        ("MaxPower", ctypes.c_uint8),
        ("interface", ctypes.POINTER(libusb_interface)),
        ("extra", ctypes.c_void_p),
        ("extra_length", ctypes.c_int),
    ]

libusb.libusb_set_option.argtypes = [ctypes.c_void_p, ctypes.c_int]
libusb.libusb_init.argtypes = [ctypes.POINTER(ctypes.c_void_p)]
libusb.libusb_wrap_sys_device.argtypes = [ctypes.c_void_p, ctypes.c_ssize_t, ctypes.POINTER(ctypes.c_void_p)]
libusb.libusb_get_device.argtypes = [ctypes.c_void_p]
libusb.libusb_get_device.restype = ctypes.c_void_p
libusb.libusb_get_active_config_descriptor.argtypes = [ctypes.c_void_p, ctypes.POINTER(ctypes.POINTER(libusb_config_descriptor))]
libusb.libusb_set_auto_detach_kernel_driver.argtypes = [ctypes.c_void_p, ctypes.c_int]
libusb.libusb_claim_interface.argtypes = [ctypes.c_void_p, ctypes.c_int]
libusb.libusb_bulk_transfer.argtypes = [
    ctypes.c_void_p, ctypes.c_uint8, ctypes.c_void_p, ctypes.c_int, ctypes.POINTER(ctypes.c_int), ctypes.c_uint
]
libusb.libusb_clear_halt.argtypes = [ctypes.c_void_p, ctypes.c_uint8]

LIBUSB_OPTION_NO_DEVICE_DISCOVERY = 2

def main():
    fd = int(sys.argv[1])
    mode = "recover"

    libusb.libusb_set_option(None, LIBUSB_OPTION_NO_DEVICE_DISCOVERY)
    ctx = ctypes.c_void_p()
    libusb.libusb_init(ctypes.byref(ctx))
    handle = ctypes.c_void_p()
    libusb.libusb_wrap_sys_device(ctx, fd, ctypes.byref(handle))
    dev = libusb.libusb_get_device(handle)
    cfg = ctypes.POINTER(libusb_config_descriptor)()
    libusb.libusb_get_active_config_descriptor(dev, ctypes.byref(cfg))

    ep_in, ep_out, iface_num = None, None, 0
    for i in range(cfg.contents.bNumInterfaces):
        iface = cfg.contents.interface[i]
        for j in range(iface.num_altsetting):
            alt = iface.altsetting[j]
            if alt.bInterfaceClass == 8:
                iface_num = alt.bInterfaceNumber
                for k in range(alt.bNumEndpoints):
                    ep = alt.endpoint[k]
                    if (ep.bmAttributes & 0x03) == 2:
                        if ep.bEndpointAddress & 0x80:
                            ep_in = ep.bEndpointAddress
                        else:
                            ep_out = ep.bEndpointAddress

    libusb.libusb_set_auto_detach_kernel_driver(handle, 1)
    libusb.libusb_claim_interface(handle, iface_num)

    tag_counter = [1]

    def scsi_cmd_raw(cdb: bytes, data_len: int, direction_in: bool = True, timeout: int = 8000):
        tag = tag_counter[0]
        tag_counter[0] += 1
        flags = 0x80 if direction_in else 0x00
        cbw = struct.pack("<4sIIBBB", b"USBC", tag, data_len, flags, 0, len(cdb)) + cdb.ljust(16, b"\x00")
        transferred = ctypes.c_int()
        cbw_buf = ctypes.create_string_buffer(cbw, 31)
        r = libusb.libusb_bulk_transfer(handle, ep_out, cbw_buf, 31, ctypes.byref(transferred), timeout)
        if r != 0:
            libusb.libusb_clear_halt(handle, ep_out)
            raise RuntimeError(f"CBW error {r}")

        data = b""
        if data_len > 0:
            buf = ctypes.create_string_buffer(data_len)
            r = libusb.libusb_bulk_transfer(handle, ep_in if direction_in else ep_out, buf, data_len, ctypes.byref(transferred), timeout)
            if r != 0:
                libusb.libusb_clear_halt(handle, ep_in if direction_in else ep_out)
            data = buf.raw[:transferred.value]

        csw_buf = ctypes.create_string_buffer(13)
        r = libusb.libusb_bulk_transfer(handle, ep_in, csw_buf, 13, ctypes.byref(transferred), timeout)
        if r != 0:
            libusb.libusb_clear_halt(handle, ep_in)
            r = libusb.libusb_bulk_transfer(handle, ep_in, csw_buf, 13, ctypes.byref(transferred), timeout)
        csw = csw_buf.raw[:transferred.value]
        status = csw[12] if len(csw) == 13 else 1
        return data, status

    def scsi_cmd(cdb: bytes, data_len: int, direction_in: bool = True, timeout: int = 8000):
        for attempt in range(4):
            data, status = scsi_cmd_raw(cdb, data_len, direction_in, timeout)
            if status == 0 and (data_len == 0 or len(data) > 0):
                return data
            scsi_cmd_raw(bytes([0x03, 0, 0, 0, 18, 0]), 18, True, 3000)
            time.sleep(0.05)
        return data

    scsi_cmd(bytes([0x12, 0, 0, 0, 36, 0]), 36)
    cap = scsi_cmd(bytes([0x25, 0, 0, 0, 0, 0, 0, 0, 0, 0]), 8)
    max_lba, block_size = struct.unpack(">II", cap)

    def read_sectors(lba: int, count: int) -> bytes:
        out = bytearray()
        cur = 0
        while cur < count:
            n = min(128, count - cur)
            cdb = struct.pack(">BBIBHB", 0x28, 0, lba + cur, 0, n, 0)
            chunk = scsi_cmd(cdb, n * block_size, True, timeout=10000)
            out.extend(chunk)
            cur += n
        return bytes(out)

    mbr = read_sectors(0, 1)
    for i in range(4):
        off = 446 + i * 16
        status, s_h, s_s, s_c, ptype, e_h, e_s, e_c, start_lba, num_sec = struct.unpack("<BBBBBBBBII", mbr[off:off+16])
        if ptype != 0 or num_sec != 0:
            print(f"MBR Partición {i+1}: status=0x{status:02x}, tipo=0x{ptype:02x}, start_lba={start_lba}, sectores={num_sec} ({num_sec*512/(1024**3):.2f} GB)")

    part_lba = 2048
    boot = read_sectors(part_lba, 1)
    fs_name = boot[3:11].decode("ascii", errors="ignore")
    vol_offset, vol_len, fat_offset, fat_len, cluster_heap_offset, cluster_count, root_dir_cluster, vol_serial, fs_rev, vol_flags, bps_shift, spc_shift, num_fats = struct.unpack(
        "<QQIIIIIIHHBBB", boot[64:111]
    )
    bytes_per_sector = 1 << bps_shift
    sectors_per_cluster = 1 << spc_shift
    cluster_size = bytes_per_sector * sectors_per_cluster
    print(f"=== Cabecera exFAT en LBA {part_lba} ===")
    print(f"FS: '{fs_name}', VolumeFlags: 0x{vol_flags:04x} (Dirty={bool(vol_flags & 2)})")
    print(f"FAT Offset: {fat_offset} sectores, FAT Len: {fat_len} sectores")
    print(f"Cluster Heap Offset: {cluster_heap_offset} sectores (LBA {part_lba + cluster_heap_offset})")
    print(f"Cluster Count: {cluster_count}, Root Dir Cluster: {root_dir_cluster}")
    print(f"Bytes/Sector: {bytes_per_sector}, Sectors/Cluster: {sectors_per_cluster} (Cluster Size = {cluster_size // 1024} KB)")

    def cluster_to_lba(cluster_idx: int) -> int:
        return part_lba + cluster_heap_offset + (cluster_idx - 2) * sectors_per_cluster

    def get_next_cluster(cluster_idx: int) -> int:
        fat_byte_offset = cluster_idx * 4
        fat_sec = part_lba + fat_offset + (fat_byte_offset // 512)
        sec_off = fat_byte_offset % 512
        sec_data = read_sectors(fat_sec, 1)
        return struct.unpack("<I", sec_data[sec_off:sec_off+4])[0]

    def read_cluster_chain(start_cluster: int, no_fat_chain: bool, data_len: int) -> bytes:
        clusters_needed = (data_len + cluster_size - 1) // cluster_size if data_len > 0 else 1
        out = bytearray()
        c = start_cluster
        for _ in range(clusters_needed):
            if c < 2 or c >= 0xFFFFFFF0:
                break
            lba = cluster_to_lba(c)
            out.extend(read_sectors(lba, sectors_per_cluster))
            if no_fat_chain:
                c += 1
            else:
                c = get_next_cluster(c)
        return bytes(out[:data_len]) if data_len > 0 else bytes(out)

    def parse_directory(dir_cluster: int, no_fat_chain: bool = False, dir_size: int = 0, prefix: str = ""):
        raw = read_cluster_chain(dir_cluster, no_fat_chain, dir_size if dir_size > 0 else cluster_size * 4)
        entries = []
        i = 0
        while i + 32 <= len(raw):
            etype = raw[i]
            if etype == 0x00:
                break
            if etype == 0x83:  # Volume Label
                c_count = raw[i+1]
                label = raw[i+2:i+2+c_count*2].decode("utf-16le", errors="ignore")
                print(f"Etiqueta de Volumen USB: '{label}'")
            elif etype == 0x85:  # File Directory Entry
                sec_count = raw[i+1]
                attr = struct.unpack("<H", raw[i+4:i+6])[0]
                is_dir = bool(attr & 0x10)
                if i + 64 <= len(raw) and raw[i+32] == 0xC0:
                    stream = raw[i+32:i+64]
                    flags = stream[1]
                    no_chain = bool(flags & 0x02)
                    name_len = stream[3]
                    first_cluster = struct.unpack("<I", stream[20:24])[0]
                    valid_size = struct.unpack("<Q", stream[8:16])[0]
                    data_size = struct.unpack("<Q", stream[24:32])[0]
                    name_bytes = bytearray()
                    idx = i + 64
                    while idx + 32 <= len(raw) and raw[idx] == 0xC1 and len(name_bytes) < name_len * 2:
                        name_bytes.extend(raw[idx+2:idx+32])
                        idx += 32
                    fname = name_bytes[:name_len*2].decode("utf-16le", errors="ignore")
                    entries.append((fname, is_dir, first_cluster, valid_size, no_chain))
                    i = idx
                    continue
            i += 32
        return entries

    out_root = "/data/data/com.termux/files/home/KDF-LX-AO/05_Boveda_y_Documentacion/Archivos_Recuperados_USB"
    os.makedirs(out_root, exist_ok=True)

    recovered_count = [0]
    recovered_bytes = [0]

    def walk_and_recover(cluster: int, no_chain: bool, size: int, rel_path: str, depth: int = 0):
        if depth > 8:
            return
        try:
            items = parse_directory(cluster, no_chain, size, rel_path)
        except Exception as e:
            print(f"Error leyendo directorio {rel_path}: {e}")
            return

        for fname, is_dir, fcluster, fsize, fno_chain in items:
            safe_name = fname.replace("/", "_").replace("\x00", "").strip()
            if not safe_name or safe_name in (".", "..", "$Recycle.Bin", "System Volume Information"):
                continue
            full_rel = os.path.join(rel_path, safe_name) if rel_path else safe_name
            if is_dir:
                print(f"📁 [CARPETA] {full_rel}/")
                os.makedirs(os.path.join(out_root, full_rel), exist_ok=True)
                if fcluster >= 2:
                    walk_and_recover(fcluster, fno_chain, fsize, full_rel, depth + 1)
            else:
                if mode == "recover" and fcluster >= 2 and fsize > 0:
                    dest_path = os.path.join(out_root, full_rel)
                    if os.path.exists(dest_path) and os.path.getsize(dest_path) == fsize:
                        print(f"✅ [OK] {full_rel} ({fsize / 1024:.1f} KB)")
                        recovered_count[0] += 1
                        recovered_bytes[0] += fsize
                        continue
                    print(f"📄 [RECUPERANDO] {full_rel} ({fsize / 1024:.1f} KB)", flush=True)
                    os.makedirs(os.path.dirname(dest_path), exist_ok=True)
                    remaining = fsize
                    cur_c = fcluster
                    with open(dest_path, "wb") as out_f:
                        while remaining > 0 and 2 <= cur_c < 0xFFFFFFF0:
                            lba = cluster_to_lba(cur_c)
                            data = read_sectors(lba, sectors_per_cluster)
                            to_write = min(remaining, len(data))
                            out_f.write(data[:to_write])
                            remaining -= to_write
                            if fno_chain:
                                cur_c += 1
                            else:
                                cur_c = get_next_cluster(cur_c)
                    recovered_count[0] += 1
                    recovered_bytes[0] += fsize

    print("\n=== Contenido encontrado en la memoria USB ===")
    walk_and_recover(root_dir_cluster, False, 0, "")
    if mode == "recover":
        print(f"\n✅ Total recuperado: {recovered_count[0]} archivos ({recovered_bytes[0] / (1024**2):.2f} MB) en {out_root}")

if __name__ == "__main__":
    main()
