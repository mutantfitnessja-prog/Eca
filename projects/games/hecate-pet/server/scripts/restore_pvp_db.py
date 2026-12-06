#!/usr/bin/env python3
"""Safely restore a verified HÉCATE PET SQLite backup without overwriting data."""
from __future__ import annotations

import argparse
import os
import sqlite3
from pathlib import Path


def integrity_check(database: sqlite3.Connection) -> None:
    result = database.execute("PRAGMA integrity_check").fetchone()
    if not result or result[0] != "ok":
        raise RuntimeError(f"Falló integrity_check: {result}")


def restore_database(source: Path, destination: Path) -> Path:
    source = source.expanduser().resolve()
    destination = destination.expanduser().resolve()
    if source == destination:
        raise ValueError("El origen y el destino deben ser distintos.")
    if not source.is_file():
        raise FileNotFoundError(f"No existe la copia de seguridad: {source}")
    destination.parent.mkdir(parents=True, exist_ok=True)

    # Reserve the destination atomically: never replace an existing database.
    descriptor = os.open(destination, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
    os.close(descriptor)
    try:
        with sqlite3.connect(str(source), timeout=30) as src:
            integrity_check(src)
            with sqlite3.connect(str(destination), timeout=30) as dst:
                src.backup(dst)
                integrity_check(dst)
        if destination.stat().st_size == 0:
            raise RuntimeError("La restauración está vacía.")
        return destination
    except Exception:
        destination.unlink(missing_ok=True)
        raise


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, required=True, help="Copia SQLite verificada")
    parser.add_argument("--destination", type=Path, required=True, help="Nueva ruta de base de datos; debe no existir")
    args = parser.parse_args()
    restored = restore_database(args.source, args.destination)
    print(restored)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
