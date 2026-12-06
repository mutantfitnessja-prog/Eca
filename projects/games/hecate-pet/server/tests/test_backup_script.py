import sqlite3
import subprocess
import sys
from pathlib import Path


SCRIPT = Path(__file__).parents[1] / "scripts" / "backup_pvp_db.py"


def test_backup_script_creates_integrity_checked_database(tmp_path):
    source = tmp_path / "source.sqlite3"
    with sqlite3.connect(source) as db:
        db.execute("CREATE TABLE sample (id INTEGER PRIMARY KEY, value TEXT)")
        db.execute("INSERT INTO sample(value) VALUES ('luna')")

    output = subprocess.run(
        [sys.executable, str(SCRIPT), "--source", str(source),
         "--destination-dir", str(tmp_path / "backups")],
        check=True, capture_output=True, text=True,
    )
    backup = Path(output.stdout.strip())
    assert backup.is_file()
    with sqlite3.connect(backup) as db:
        assert db.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
        assert db.execute("SELECT value FROM sample").fetchone()[0] == "luna"


def test_backup_script_fails_for_missing_source(tmp_path):
    result = subprocess.run(
        [sys.executable, str(SCRIPT), "--source", str(tmp_path / "missing.sqlite3"),
         "--destination-dir", str(tmp_path / "backups")],
        capture_output=True, text=True,
    )
    assert result.returncode != 0
    assert "No existe la base de datos" in result.stderr
