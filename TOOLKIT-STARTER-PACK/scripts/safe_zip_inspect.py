#!/usr/bin/env python3
"""Safely inspect ZIP archives before importing them; never extracts files."""
from __future__ import annotations
import argparse
import json
import stat
import sys
import zipfile
from pathlib import PurePosixPath

MAX_FILES = 5000
MAX_TOTAL_SIZE = 512 * 1024 * 1024
MAX_FILE_SIZE = 128 * 1024 * 1024
MAX_RATIO = 100
MAX_PATH_LENGTH = 240

class UnsafeArchive(ValueError):
    pass

def inspect_zip(path: str) -> dict:
    try:
        archive = zipfile.ZipFile(path)
    except (OSError, zipfile.BadZipFile) as exc:
        raise UnsafeArchive(f"Invalid ZIP: {exc}") from exc
    with archive:
        entries = archive.infolist()
        if len(entries) > MAX_FILES:
            raise UnsafeArchive("Too many entries")
        seen: set[str] = set()
        total = 0
        files = 0
        for item in entries:
            name = item.filename
            if not name or len(name) > MAX_PATH_LENGTH or "\x00" in name:
                raise UnsafeArchive("Invalid or excessively long path")
            normalized = name.replace("\\", "/")
            p = PurePosixPath(normalized)
            if normalized.startswith("/") or p.is_absolute() or any(part in ("..", "") for part in p.parts):
                raise UnsafeArchive(f"Path traversal or absolute path: {name!r}")
            if len(p.parts) and ":" in p.parts[0]:
                raise UnsafeArchive(f"Drive-qualified path: {name!r}")
            key = normalized.casefold().rstrip("/")
            if key and key in seen:
                raise UnsafeArchive(f"Duplicate path (case-insensitive): {name!r}")
            if key:
                seen.add(key)
            mode = (item.external_attr >> 16) & 0xFFFF
            if stat.S_ISLNK(mode):
                raise UnsafeArchive(f"Symlink entry not allowed: {name!r}")
            if item.flag_bits & 0x1:
                raise UnsafeArchive(f"Encrypted entry not allowed: {name!r}")
            if item.file_size > MAX_FILE_SIZE:
                raise UnsafeArchive(f"Entry exceeds size limit: {name!r}")
            total += item.file_size
            if total > MAX_TOTAL_SIZE:
                raise UnsafeArchive("Archive exceeds total uncompressed size limit")
            if item.file_size and item.compress_size == 0:
                raise UnsafeArchive(f"Invalid compression size: {name!r}")
            if item.compress_size and item.file_size / item.compress_size > MAX_RATIO:
                raise UnsafeArchive(f"Suspicious compression ratio: {name!r}")
            if not item.is_dir():
                files += 1
        return {"safe": True, "entries": len(entries), "files": files, "uncompressed_bytes": total,
                "limits": {"max_files": MAX_FILES, "max_total_bytes": MAX_TOTAL_SIZE,
                           "max_file_bytes": MAX_FILE_SIZE, "max_compression_ratio": MAX_RATIO}}

def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive")
    args = parser.parse_args()
    try:
        print(json.dumps(inspect_zip(args.archive), indent=2))
        return 0
    except UnsafeArchive as exc:
        print(json.dumps({"safe": False, "error": str(exc)}, indent=2), file=sys.stderr)
        return 2

if __name__ == "__main__":
    raise SystemExit(main())
