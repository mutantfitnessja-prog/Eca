#!/usr/bin/env python3
"""Create a consistent SQLite backup of the HÉCATE PET PvP database."""
from __future__ import annotations

import argparse
import os
import sqlite3
from datetime import datetime, timezone
from pathlib import Path


def backup_database(source: Path, destination_dir: Path) -> Path:
    source = source.expanduser().resolve()
    destination_dir = destination_dir.expanduser().resolve()
    if not source.is_file():
        raise FileNotFoundError(f"No existe la base de datos: {source}")
    destination_dir.mkdir(parents=True, exist_ok=True)
    stamp = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%S%fZ")
    destination = destination_dir / f"hecate-pvp-{stamp}.sqlite3"
    try:
        with sqlite3.connect(str(source), timeout=30) as src:
            with sqlite3.connect(str(destination), timeout=30) as dst:
                src.backup(dst)
                check = dst.execute("PRAGMA integrity_check").fetchone()
                if not check or check[0] != "ok":
                    raise RuntimeError(f"Falló integrity_check: {check}")
        if destination.stat().st_size == 0:
            raise RuntimeError("La copia de seguridad está vacía.")
        return destination
    except Exception:
        destination.unlink(missing_ok=True)
        raise


def prune_backups(destination_dir: Path, keep: int) -> list[Path]:
    """Remove only this tool's oldest backups, retaining at least one."""
    if keep < 1:
        raise ValueError("keep debe ser al menos 1")
    candidates = sorted(
        destination_dir.glob("hecate-pvp-*.sqlite3"),
        key=lambda path: path.name,
        reverse=True,
    )
    removed = candidates[keep:]
    for path in removed:
        path.unlink()
    return removed


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    default_source = os.getenv(
        "HECATE_PVP_DB", str(Path.home() / ".hecate-pet" / "hecate-pvp.sqlite3")
    )
    parser.add_argument("--source", type=Path, default=Path(default_source))
    parser.add_argument(
        "--destination-dir", type=Path,
        default=Path.home() / ".hecate-pet" / "backups",
    )
    parser.add_argument(
        "--keep", type=int, default=14,
        help="Número de copias recientes que se conservan (por defecto: 14).",
    )
    args = parser.parse_args()
    if args.keep < 1:
        parser.error("--keep debe ser al menos 1")
    saved = backup_database(args.source, args.destination_dir)
    removed = prune_backups(args.destination_dir, args.keep)
    print(saved)
    if removed:
        print(f"Copias antiguas eliminadas: {len(removed)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
