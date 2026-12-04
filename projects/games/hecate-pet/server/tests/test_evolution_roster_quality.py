"""Content integrity regression tests for the complete HÉCATE PET roster.

The parameterized evolution test contributes 50 independently collected cases;
global tests cover every creature and all evolution links.
"""
import re

import pytest

from fastapi.testclient import TestClient

from app import main


@pytest.fixture()
def client(tmp_path, monkeypatch):
    monkeypatch.setattr(main, "DB_PATH", str(tmp_path / "catalog-quality.sqlite3"))
    monkeypatch.setattr(main, "JWT_SECRET", "test-secret-that-is-at-least-thirty-two-characters")
    main.init_db()
    return TestClient(main.app)


CREATURES = main.CATALOG_DATA["creatures"]
BY_ID = {creature["id"]: creature for creature in CREATURES}
EVOLVABLE = tuple(creature for creature in CREATURES if creature.get("evolutionId"))


@pytest.mark.parametrize(
    "creature",
    EVOLVABLE[:50],
    ids=lambda creature: creature["id"],
)
def test_first_fifty_evolution_paths_are_complete_and_balanced(creature):
    """Each of these 50 paths must point to a valid stronger form and material."""
    assert re.fullmatch(r"[a-z0-9-]{2,48}", creature["id"])
    assert creature["evolutionId"] in BY_ID
    evolved = BY_ID[creature["evolutionId"]]
    assert evolved["element"] == creature["element"]
    assert evolved["basePower"] > creature["basePower"]
    assert 1 <= creature["evolutionLevel"] <= 100
    assert 0 <= creature["evolutionPvpPoints"] <= 100_000
    assert re.fullmatch(r"[a-z0-9-]{2,48}", creature["evolutionItem"])
    assert evolved["evolutionId"] is None


def test_complete_roster_has_150_unique_playable_forms():
    ids = [creature["id"] for creature in CREATURES]
    assert len(CREATURES) == 150
    assert len(ids) == len(set(ids))
    assert all(creature["name"].strip() for creature in CREATURES)


def test_all_seventy_five_evolution_links_resolve():
    assert len(EVOLVABLE) == 75
    for creature in EVOLVABLE:
        assert creature["evolutionId"] in BY_ID
        assert BY_ID[creature["evolutionId"]]["element"] == creature["element"]


def test_every_evolution_material_is_declared_and_usable():
    materials = [creature["evolutionItem"] for creature in EVOLVABLE]
    assert len(materials) == 75
    assert all(isinstance(item, str) and item for item in materials)
    assert all(re.fullmatch(r"[a-z0-9-]{2,48}", item) for item in materials)


def test_evolution_requirements_never_exceed_level_cap():
    assert all(1 <= creature["evolutionLevel"] <= 100 for creature in EVOLVABLE)


def test_evolved_forms_are_stronger_than_their_base_forms():
    assert all(
        BY_ID[creature["evolutionId"]]["basePower"] > creature["basePower"]
        for creature in EVOLVABLE
    )


def test_all_roster_entries_use_supported_elements():
    supported = {"SHADOW", "MOON", "FIRE", "FROST", "NATURE", "STORM"}
    assert {creature["element"] for creature in CREATURES} == supported


def test_all_roster_entries_use_supported_rarities():
    supported = {"Común", "Rara", "Épica", "Legendaria"}
    assert {creature["rarity"] for creature in CREATURES} <= supported


def test_roster_power_values_are_positive_and_bounded():
    assert all(1 <= creature["basePower"] <= 10_000 for creature in CREATURES)


def test_public_creature_endpoint_matches_authoritative_catalog():
    # Directly exercise the route function without depending on a live database.
    payload = main.get_creature_catalog()
    assert payload["count"] == 150
    assert payload["creatures"] == CREATURES


def test_store_catalog_has_no_pay_to_win_products():
    payload = main.store_catalog()
    assert payload["currency"] == "EUR"
    assert payload["paymentsEnabled"] is False
    assert all(product["competitiveImpact"] == "none" for product in payload["products"])


def test_store_delivery_map_only_references_declared_products():
    assert set(main.STORE_DELIVERIES) <= main.STORE_PRODUCT_IDS
    assert all(amount > 0 for _, amount in main.STORE_DELIVERIES.values())


def test_evolution_material_endpoint_exposes_all_seventy_five_paths(client):
    response = client.get("/v1/catalog/evolution-materials")
    assert response.status_code == 200
    payload = response.json()
    assert payload["count"] == 75
    assert len(payload["materials"]) == 75
    assert all(
        item["itemId"]
        and item["sourceCreatureId"]
        and item["evolvedCreatureId"]
        and 1 <= item["requiredLevel"] <= 100
        and item["requiredPvpPoints"] >= 0
        for item in payload["materials"]
    )


@pytest.mark.parametrize(
    ("product_id", "expected_price"),
    [
        ("banner-lunar-wolf", 199),
        ("frame-obsidian", 299),
        ("trail-moonlight", 299),
        ("emote-guardian", 199),
    ],
)
def test_new_cosmetic_store_products_are_deliverable_and_non_competitive(client, product_id, expected_price):
    response = client.get("/v1/store/catalog")
    assert response.status_code == 200
    product = next(item for item in response.json()["products"] if item["id"] == product_id)
    assert product["priceCents"] == expected_price
    assert product["category"] == "cosmetic"
    assert product["competitiveImpact"] == "none"
    assert product_id in main.STORE_DELIVERIES
