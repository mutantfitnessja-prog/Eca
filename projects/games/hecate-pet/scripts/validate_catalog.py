#!/usr/bin/env python3
"""Validate the HÉCATE PET JSON seed and its cross-references."""
import json
import sys
from pathlib import Path

from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "data" / "creatures-islands-pvp-seed.json"
SCHEMA = ROOT / "data" / "creatures-islands-pvp-seed.schema.json"


def fail(message: str) -> None:
    print(f"ERROR: {message}", file=sys.stderr)
    raise SystemExit(1)


def main() -> None:
    try:
        seed = json.loads(DATA.read_text(encoding="utf-8"))
        schema = json.loads(SCHEMA.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        fail(f"No se pudo leer el catálogo o su esquema: {exc}")

    errors = sorted(
        Draft202012Validator(schema).iter_errors(seed),
        key=lambda error: list(error.path),
    )
    if errors:
        for error in errors:
            location = ".".join(str(part) for part in error.path) or "<root>"
            print(f"ERROR: {location}: {error.message}", file=sys.stderr)
        raise SystemExit(1)

    creatures = seed["creatures"]
    if seed["catalogScope"] != "sample" or seed["catalogCreatureCount"] != len(creatures):
        fail("El tamaño declarado del seed de muestra no coincide con sus criaturas.")
    creature_ids = [item["id"] for item in creatures]
    if len(creature_ids) != len(set(creature_ids)):
        fail("Hay IDs de criatura duplicados.")

    known_creatures = set(creature_ids)
    known_elements = set(seed["elements"])
    for creature in creatures:
        if creature["element"] not in known_elements:
            fail(f"{creature['id']}: afinidad no declarada.")
        target = creature["evolvesTo"]
        if target is not None and target not in known_creatures:
            fail(f"{creature['id']}: destino de evolución inexistente: {target}.")

    islands = seed["islands"]
    island_ids = [item["id"] for item in islands]
    if len(island_ids) != len(set(island_ids)):
        fail("Hay IDs de isla duplicados.")
    known_islands = set(island_ids)
    for island in islands:
        for target in island["connections"]:
            if target not in known_islands:
                fail(f"{island['id']}: conexión a isla inexistente: {target}.")

    pvp = seed["pvp"]
    if pvp["format"] != "3v3-turn-based" or pvp["aiOpponentsAllowed"]:
        fail("La configuración PvP no respeta el formato competitivo definido.")

    print(
        f"OK: esquema válido; seed de muestra con {len(creatures)} criaturas, "
        f"{len(islands)} islas, {len(known_elements)} afinidades; "
        "evoluciones y conexiones verificadas."
    )
    if seed["status"] == "design-seed-not-yet-loaded-by-app":
        print(
            "AVISO: este seed es una muestra de diseño y aún no está cargado "
            "por la app; el catálogo Kotlin mantiene su propio control de 100 criaturas."
        )


if __name__ == "__main__":
    main()
