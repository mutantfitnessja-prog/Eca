import sqlite3
import subprocess
import sys
from pathlib import Path

SCRIPT = Path(__file__).parents[1] / "scripts" / "backup_pvp_db.py"
sys.path.insert(0, str(SCRIPT.parents[1]))

from scripts.backup_pvp_db import prune_backups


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



def test_prune_keeps_newest_backups_and_only_its_own_files(tmp_path):
    names = [
        "hecate-pvp-20261201T000000000000Z.sqlite3",
        "hecate-pvp-20261202T000000000000Z.sqlite3",
        "hecate-pvp-20261203T000000000000Z.sqlite3",
        "unrelated.sqlite3",
    ]
    for name in names:
        (tmp_path / name).write_text("data")

    removed = prune_backups(tmp_path, keep=2)
    assert [path.name for path in removed] == [names[0],]
    assert (tmp_path / names[1]).exists()
    assert (tmp_path / names[2]).exists()
    assert (tmp_path / names[3]).exists()


def test_prune_requires_at_least_one_backup(tmp_path):
    try:
        prune_backups(tmp_path, keep=0)
    except ValueError as exc:
        assert "al menos 1" in str(exc)
    else:
        raise AssertionError("keep=0 debía rechazarse")



def test_backup_cli_applies_retention_after_success(tmp_path):
    source = tmp_path / "source.sqlite3"
    with sqlite3.connect(source) as db:
        db.execute("CREATE TABLE sample (id INTEGER PRIMARY KEY)")
    backup_dir = tmp_path / "backups"
    backup_dir.mkdir()
    old_backup = backup_dir / "hecate-pvp-20200101T000000000000Z.sqlite3"
    old_backup.write_bytes(b"old")
    unrelated = backup_dir / "keep-me.sqlite3"
    unrelated.write_bytes(b"unrelated")

    subprocess.run(
        [sys.executable, str(SCRIPT), "--source", str(source),
         "--destination-dir", str(backup_dir), "--keep", "1"],
        check=True, capture_output=True, text=True,
    )

    generated = list(backup_dir.glob("hecate-pvp-*.sqlite3"))
    assert len(generated) == 1
    assert generated[0] != old_backup
    assert not old_backup.exists()
    assert unrelated.exists()
    with sqlite3.connect(generated[0]) as db:
        assert db.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
