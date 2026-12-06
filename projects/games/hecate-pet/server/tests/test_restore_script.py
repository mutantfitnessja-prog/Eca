import sqlite3
import sys
from pathlib import Path

import pytest

SERVER_DIR = Path(__file__).parents[1]
sys.path.insert(0, str(SERVER_DIR))
from scripts.restore_pvp_db import restore_database


def make_database(path: Path, value: str = "luna") -> None:
    with sqlite3.connect(path) as db:
        db.execute("CREATE TABLE sample (id INTEGER PRIMARY KEY, value TEXT)")
        db.execute("INSERT INTO sample(value) VALUES (?)", (value,))


def test_restore_creates_verified_copy_without_changing_source(tmp_path):
    source = tmp_path / "backup.sqlite3"
    destination = tmp_path / "restored" / "hecate.sqlite3"
    make_database(source)

    result = restore_database(source, destination)

    assert result == destination.resolve()
    with sqlite3.connect(source) as db:
        assert db.execute("SELECT value FROM sample").fetchone()[0] == "luna"
    with sqlite3.connect(destination) as db:
        assert db.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
        assert db.execute("SELECT value FROM sample").fetchone()[0] == "luna"


def test_restore_refuses_to_overwrite_existing_database(tmp_path):
    source = tmp_path / "backup.sqlite3"
    destination = tmp_path / "existing.sqlite3"
    make_database(source)
    make_database(destination, "keep")

    with pytest.raises(FileExistsError):
        restore_database(source, destination)

    with sqlite3.connect(destination) as db:
        assert db.execute("SELECT value FROM sample").fetchone()[0] == "keep"


def test_restore_rejects_corrupt_source_and_cleans_destination(tmp_path):
    source = tmp_path / "corrupt.sqlite3"
    source.write_bytes(b"not a sqlite database")
    destination = tmp_path / "restored.sqlite3"

    with pytest.raises(sqlite3.DatabaseError):
        restore_database(source, destination)

    assert not destination.exists()


def test_restore_rejects_same_source_and_destination(tmp_path):
    source = tmp_path / "backup.sqlite3"
    make_database(source)

    with pytest.raises(ValueError, match="distintos"):
        restore_database(source, source)
