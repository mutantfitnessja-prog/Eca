#!/usr/bin/env python3
"""Ensure the backend catalog is an exact export of the Android source catalog."""
from __future__ import annotations

import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
KOTLIN = ROOT / "app/src/main/java/com/hecate/pet/domain/StarterCatalog.kt"
BACKEND = ROOT / "server/app/catalog.json"

CREATURE_RE = re.compile(
    r'Creature\("([^"]+)",\s*"([^"]+)",\s*Element\.(\w+),\s*"([^"]+)",\s*(\d+)'
    r'(?:,\s*"([^"]+)",\s*(\d+),\s*"([^"]+)",\s*(\d+))?\)'
)
ISLAND_RE = re.compile(
    r'Island\("([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*(\d+)(?:,\s*(\d+))?\)'
)


def main() -> None:
    source = KOTLIN.read_text(encoding="utf-8")
    exported = json.loads(BACKEND.read_text(encoding="utf-8"))
    creatures = []
    for match in CREATURE_RE.finditer(source):
        values = match.groups()
        creatures.append({
            "id": values[0], "name": values[1], "element": values[2],
            "rarity": values[3], "basePower": int(values[4]),
            "evolutionId": values[5], "evolutionLevel": int(values[6]) if values[6] else None,
            "evolutionItem": values[7], "evolutionPvpPoints": int(values[8] or 0),
        })
    islands = []
    for match in ISLAND_RE.finditer(source):
        values = match.groups()
        islands.append({
            "id": values[0], "name": values[1], "description": values[2],
            "recommendedLevel": int(values[3]),
            "unlockLevel": int(values[4] or values[3]),
        })
    if len(creatures) != 100:
        raise SystemExit(f"ERROR: Kotlin source expected 100 creatures, found {len(creatures)}")
    if len({item["id"] for item in creatures}) != len(creatures):
        raise SystemExit("ERROR: duplicate creature IDs in Kotlin source")
    if exported.get("creatures") != creatures:
        raise SystemExit("ERROR: backend catalog differs from StarterCatalog.kt")
    if exported.get("islands") != islands:
        raise SystemExit("ERROR: backend island data differs from StarterCatalog.kt")
    if exported.get("creatureCount") != len(creatures):
        raise SystemExit("ERROR: backend creatureCount is inconsistent")
    print("OK: backend export matches all 100 Android creatures and all islands.")


if __name__ == "__main__":
    main()
