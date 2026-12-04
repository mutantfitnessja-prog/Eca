#!/usr/bin/env python3
"""Structural checks for the proposed HÉCATE PET PvP OpenAPI contract."""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SPEC_PATH = ROOT / "api" / "openapi.pvp.json"


def fail(message: str) -> None:
    raise SystemExit(f"ERROR: {message}")


def main() -> None:
    try:
        spec = json.loads(SPEC_PATH.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        fail(f"No se puede leer OpenAPI PvP: {exc}")

    if spec.get("openapi") != "3.1.0":
        fail("El contrato debe usar OpenAPI 3.1.0.")
    if "marcador" not in spec.get("info", {}).get("description", "").lower() and "no implica" not in spec.get("info", {}).get("description", "").lower():
        fail("La descripción debe dejar claro que el contrato no significa que el backend esté desplegado.")
    paths = spec.get("paths", {})
    required = {
        ("/v1/auth/me", "get"),
        ("/v1/pvp/queue", "post"),
        ("/v1/pvp/queue", "delete"),
        ("/v1/pvp/queue/status", "get"),
        ("/v1/pvp/matches/{matchId}", "get"),
        ("/v1/pvp/matches/{matchId}/actions", "post"),
        ("/v1/pvp/leaderboard", "get"),
        ("/v1/catalog/creatures", "get"),
        ("/v1/pvp/team", "put"),
        ("/v1/cards/catalog", "get"),
        ("/v1/cards/deck", "get"),
        ("/v1/cards/deck", "put"),
    }
    missing = sorted(f"{method.upper()} {path}" for path, method in required if method not in paths.get(path, {}))
    if missing:
        fail("Faltan operaciones: " + ", ".join(missing))

    security = spec.get("components", {}).get("securitySchemes", {})
    if security.get("BearerAuth", {}).get("scheme") != "bearer":
        fail("Las rutas privadas requieren BearerAuth.")
    schemas = spec.get("components", {}).get("schemas", {})
    action = schemas.get("ActionRequest", {})
    if action.get("additionalProperties") is not False:
        fail("ActionRequest debe rechazar campos arbitrarios del cliente.")
    props = action.get("properties", {})
    if props.get("actionId", {}).get("format") != "uuid":
        fail("Cada acción necesita actionId UUID para idempotencia.")
    if props.get("expectedRevision", {}).get("minimum") != 0:
        fail("expectedRevision debe ser un contador no negativo.")
    if set(props.get("type", {}).get("enum", [])) != {"BASIC_ATTACK", "ELEMENTAL_SKILL", "GUARD", "SWITCH", "SURRENDER", "CARD_PLAY"}:
        fail("El contrato debe enumerar las seis acciones implementadas, incluido CARD_PLAY.")
    if props.get("cardId", {}).get("minLength") != 1:
        fail("CARD_PLAY necesita un cardId explícito del catálogo oficial.")
    if props.get("switchTo", {}).get("maximum") != 2:
        fail("SWITCH debe limitar el índice al equipo 3v3.")
    teams = schemas.get("MatchSnapshot", {}).get("properties", {}).get("teams", {})
    if (teams.get("minItems"), teams.get("maxItems")) != (2, 2):
        fail("Una partida debe tener exactamente dos equipos.")
    team_items = teams.get("items", {}).get("properties", {}).get("fighters", {})
    if (team_items.get("minItems"), team_items.get("maxItems")) != (3, 3):
        fail("Cada equipo debe tener exactamente tres criaturas.")
    for route, operations in paths.items():
        for method, operation in operations.items():
            if method == "parameters":
                continue
            if "security" in operation and operation["security"] == []:
                continue  # Public auth endpoints and public leaderboard opt out explicitly.
            if not operation.get("security", spec.get("security")):
                fail(f"La operación privada {method.upper()} {route} no exige autenticación.")
    print(f"OK: contrato OpenAPI 3.1.0; {len(required)} operaciones; auth, idempotencia, cartas PvP y privacidad 3v3 verificados.")


if __name__ == "__main__":
    main()
