#!/usr/bin/env python3
"""Validate HÉCATE CARDS catalog data using only the Python standard library."""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any

ALLOWED_FACTIONS = {
    "lunar", "crimson", "ash", "abyssal", "dawnless", "neutral", "hybrid"
}
ALLOWED_TYPES = {"creature", "spell", "event", "weapon", "curse", "relic"}
ALLOWED_RARITIES = {"common", "rare", "epic", "legendary"}
ALLOWED_TRIGGERS = {
    "on_play", "on_attack", "on_damage", "on_death",
    "start_turn", "end_turn", "passive"
}
ALLOWED_TARGETS = {
    "self", "friendly_creature", "enemy_creature", "any_creature",
    "enemy_hero", "friendly_hero", "all_enemies", "all_friends", "none"
}
ALLOWED_CARD_KEYS = {
    "id", "name", "faction", "type", "rarity", "cost", "attack",
    "health", "keywords", "effects", "deck_limit", "set", "version",
    "status", "art"
}


def is_int(value: Any) -> bool:
    """Reject bool, which is a subclass of int in Python."""
    return type(value) is int


def validate_catalog(cards: Any, registry_data: Any) -> list[str]:
    errors: list[str] = []
    if not isinstance(cards, list):
        return ["catalog: expected a JSON array"]
    if not isinstance(registry_data, dict) or not isinstance(
        registry_data.get("effects"), list
    ):
        return ["effect registry: expected an object with an effects array"]

    registry: dict[str, dict[str, Any]] = {}
    for entry in registry_data["effects"]:
        if not isinstance(entry, dict) or not isinstance(entry.get("action"), str):
            errors.append("effect registry: each entry needs an action")
            continue
        targets = entry.get("targets", [])
        if not isinstance(targets, list) or not all(
            isinstance(target, str) for target in targets
        ):
            errors.append(f"effect registry: invalid targets for {entry['action']}")
            continue
        registry[entry["action"]] = {
            "targets": set(targets),
            "implemented": entry.get("implemented", False),
            "required_fields": entry.get("required_fields", []),
        }

    seen_ids: set[str] = set()
    required = {
        "id", "name", "faction", "type", "rarity", "cost",
        "effects", "deck_limit", "set", "version"
    }

    for index, card in enumerate(cards):
        prefix = f"cards[{index}]"
        if not isinstance(card, dict):
            errors.append(f"{prefix}: expected an object")
            continue

        missing = required - card.keys()
        unknown = card.keys() - ALLOWED_CARD_KEYS
        if missing:
            errors.append(f"{prefix}: missing fields {sorted(missing)}")
        if unknown:
            errors.append(f"{prefix}: unknown fields {sorted(unknown)}")

        card_id = card.get("id")
        if not isinstance(card_id, str) or not card_id:
            errors.append(f"{prefix}: id must be a non-empty string")
        elif card_id in seen_ids:
            errors.append(f"{prefix}: duplicate id {card_id}")
        else:
            seen_ids.add(card_id)

        for field in ("name", "set"):
            if not isinstance(card.get(field), str) or not card[field].strip():
                errors.append(f"{prefix}: {field} must be a non-empty string")

        if card.get("faction") not in ALLOWED_FACTIONS:
            errors.append(f"{prefix}: invalid faction")
        if card.get("type") not in ALLOWED_TYPES:
            errors.append(f"{prefix}: invalid card type")
        if card.get("rarity") not in ALLOWED_RARITIES:
            errors.append(f"{prefix}: invalid rarity")

        cost = card.get("cost")
        if not is_int(cost) or not 0 <= cost <= 10:
            errors.append(f"{prefix}: cost must be an integer from 0 to 10")

        if card.get("type") == "creature":
            for stat in ("attack", "health"):
                value = card.get(stat)
                minimum = 0 if stat == "attack" else 1
                if not is_int(value) or not minimum <= value <= 30:
                    errors.append(
                        f"{prefix}: creature {stat} must be an integer "
                        f"from {minimum} to 30"
                    )

        deck_limit = card.get("deck_limit")
        max_copies = 1 if card.get("rarity") == "legendary" else 3
        if not is_int(deck_limit) or not 1 <= deck_limit <= max_copies:
            errors.append(f"{prefix}: deck_limit must be from 1 to {max_copies}")

        version = card.get("version")
        if not is_int(version) or version < 1:
            errors.append(f"{prefix}: version must be a positive integer")

        keywords = card.get("keywords", [])
        if not isinstance(keywords, list) or not all(
            isinstance(item, str) and item for item in keywords
        ):
            errors.append(f"{prefix}: keywords must be an array of non-empty strings")
        elif len(set(keywords)) != len(keywords):
            errors.append(f"{prefix}: keywords must be unique")

        effects = card.get("effects")
        if not isinstance(effects, list):
            errors.append(f"{prefix}: effects must be an array")
            continue

        for effect_index, effect in enumerate(effects):
            ep = f"{prefix}.effects[{effect_index}]"
            if not isinstance(effect, dict):
                errors.append(f"{ep}: expected an object")
                continue
            trigger = effect.get("trigger")
            action = effect.get("action")
            target = effect.get("target", "none")
            if trigger not in ALLOWED_TRIGGERS:
                errors.append(f"{ep}: invalid trigger")
            if not isinstance(action, str) or action not in registry:
                errors.append(f"{ep}: action is not registered")
                continue
            definition = registry[action]
            if not definition["implemented"]:
                errors.append(f"{ep}: action {action} is registered but not implemented")
            if target not in ALLOWED_TARGETS:
                errors.append(f"{ep}: invalid target")
            elif target not in definition["targets"]:
                errors.append(f"{ep}: target {target} is not allowed for {action}")
            for required_field in definition["required_fields"]:
                if required_field not in effect:
                    errors.append(f"{ep}: missing required field {required_field}")
            if "value" in effect and (
                not is_int(effect["value"]) or not 0 <= effect["value"] <= 30
            ):
                errors.append(f"{ep}: value must be an integer from 0 to 30")
            if "max_targets" in effect and (
                not is_int(effect["max_targets"])
                or not 1 <= effect["max_targets"] <= 5
            ):
                errors.append(f"{ep}: max_targets must be from 1 to 5")

    return errors


def main() -> int:
    root = Path(__file__).resolve().parents[1]
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--catalog",
        type=Path,
        default=root / "data/cards/founders_seed.json"
    )
    parser.add_argument(
        "--registry",
        type=Path,
        default=root / "data/effect-registry.json"
    )
    args = parser.parse_args()

    try:
        cards = json.loads(args.catalog.read_text(encoding="utf-8"))
        registry = json.loads(args.registry.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        print(f"Could not read catalog inputs: {exc}", file=sys.stderr)
        return 2

    errors = validate_catalog(cards, registry)
    if errors:
        print("\n".join(errors), file=sys.stderr)
        return 1

    print(f"Catalog valid: {len(cards)} cards checked.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
