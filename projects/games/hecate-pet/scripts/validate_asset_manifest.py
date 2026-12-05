#!/usr/bin/env python3
"""Fail CI when shipped third-party art lacks traceable licensing metadata."""
import hashlib
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "assets" / "ASSET_MANIFEST.json"
ALLOWED_LICENSES = {"CC0-1.0", "CC-BY-3.0", "CC-BY-4.0", "Apache-2.0", "OFL-1.1"}
SHA256 = re.compile(r"^[0-9a-f]{64}$")


def fail(message: str) -> None:
    print(f"ERROR: {message}", file=sys.stderr)
    raise SystemExit(1)


def main() -> None:
    try:
        data = json.loads(MANIFEST.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        fail(f"No se pudo leer el manifiesto de recursos: {exc}")
    if data.get("schemaVersion") != 1 or not isinstance(data.get("assets"), list):
        fail("El manifiesto debe usar schemaVersion 1 y una lista assets.")

    seen_ids, seen_paths = set(), set()
    for item in data["assets"]:
        required = ("id", "path", "source", "license", "author", "sha256")
        missing = [key for key in required if not isinstance(item.get(key), str) or not item[key].strip()]
        if missing:
            fail(f"Recurso incompleto; faltan campos: {', '.join(missing)}.")
        if item["id"] in seen_ids or item["path"] in seen_paths:
            fail(f"ID o ruta duplicados en el manifiesto: {item['id']}.")
        seen_ids.add(item["id"])
        seen_paths.add(item["path"])
        if item["license"] not in ALLOWED_LICENSES:
            fail(f"{item['id']}: licencia no aprobada para distribución: {item['license']}.")
        if not SHA256.fullmatch(item["sha256"]):
            fail(f"{item['id']}: SHA-256 inválido.")
        path = (ROOT / item["path"]).resolve()
        if ROOT.resolve() not in path.parents or not path.is_file():
            fail(f"{item['id']}: archivo inexistente o fuera del proyecto: {item['path']}.")
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        if digest != item["sha256"]:
            fail(f"{item['id']}: checksum SHA-256 no coincide.")

        if item["license"].startswith("CC-BY-") and not item.get("attribution", "").strip():
            fail(f"{item['id']}: CC-BY exige texto de atribución.")

    print(f"OK: manifiesto de recursos válido; {len(data['assets'])} recursos externos verificados.")


if __name__ == "__main__":
    main()
