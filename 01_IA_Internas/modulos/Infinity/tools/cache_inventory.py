#!/usr/bin/env python3
"""Índice compacto de caché: solo lee nombres, extensiones y tamaños; no extrae archivos."""
from __future__ import annotations
import argparse
import json
import os
from collections import Counter
from pathlib import Path

MAX_FILES = 100_000


def inventory(root: Path, max_files: int = MAX_FILES, sample_limit: int = 8) -> dict:
    root = root.expanduser().resolve(strict=True)
    if not root.is_dir():
        raise ValueError("La ruta debe ser una carpeta.")
    if not 1 <= max_files <= MAX_FILES:
        raise ValueError(f"max_files debe estar entre 1 y {MAX_FILES}.")
    counts: Counter[str] = Counter()
    sizes: Counter[str] = Counter()
    largest: list[tuple[int, str]] = []
    seen = total = skipped = 0
    truncated = False
    for current, dirs, files in os.walk(root, followlinks=False):
        folder = Path(current)
        kept = []
        for name in dirs:
            candidate = folder / name
            if candidate.is_symlink():
                skipped += 1
            else:
                kept.append(name)
        dirs[:] = kept
        for name in files:
            path = folder / name
            if path.is_symlink():
                skipped += 1
                continue
            try:
                size = path.stat(follow_symlinks=False).st_size
            except OSError:
                continue
            seen += 1
            if seen > max_files:
                truncated = True
                break
            total += size
            ext = path.suffix.lower() or "[sin extensión]"
            counts[ext] += 1
            sizes[ext] += size
            largest.append((size, path.relative_to(root).as_posix()))
            if len(largest) > sample_limit:
                largest.sort(reverse=True)
                largest.pop()
        if truncated:
            break
    largest.sort(reverse=True)
    return {
        "root": str(root), "files_indexed": min(seen, max_files), "truncated": truncated,
        "total_bytes_indexed": total,
        "extensions": [{"extension": ext, "files": count, "bytes": sizes[ext]}
                       for ext, count in counts.most_common(40)],
        "largest_files": [{"path": name, "bytes": size} for size, name in largest],
        "skipped_symlinks": skipped, "content_read": False, "archive_extraction": False,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    parser.add_argument("--max-files", type=int, default=MAX_FILES)
    parser.add_argument("--output", type=Path, help="JSON de salida; por defecto stdout")
    args = parser.parse_args()
    result = json.dumps(inventory(args.directory, args.max_files), ensure_ascii=False, indent=2) + "\n"
    if args.output:
        args.output.write_text(result, encoding="utf-8")
    else:
        print(result, end="")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
