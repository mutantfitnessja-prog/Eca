import json
import unittest
from pathlib import Path

from tools.validate_catalog import validate_catalog


ROOT = Path(__file__).resolve().parents[1]


class CatalogValidatorTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.cards = json.loads(
            (ROOT / "data/cards/founders_seed.json").read_text(encoding="utf-8")
        )
        cls.registry = json.loads(
            (ROOT / "data/effect-registry.json").read_text(encoding="utf-8")
        )

    def test_founder_seed_is_valid(self):
        self.assertEqual(validate_catalog(self.cards, self.registry), [])

    def test_duplicate_ids_are_rejected(self):
        cards = self.cards + [dict(self.cards[0])]
        errors = validate_catalog(cards, self.registry)
        self.assertTrue(any("duplicate id" in error for error in errors))

    def test_unregistered_effect_is_rejected(self):
        cards = json.loads(json.dumps(self.cards))
        cards[0]["effects"][0]["action"] = "invented_effect"
        errors = validate_catalog(cards, self.registry)
        self.assertTrue(any("action is not registered" in error for error in errors))

    def test_legendary_copy_limit_is_one(self):
        cards = json.loads(json.dumps(self.cards))
        cards[0]["rarity"] = "legendary"
        cards[0]["deck_limit"] = 2
        errors = validate_catalog(cards, self.registry)
        self.assertTrue(any("deck_limit must be from 1 to 1" in error for error in errors))


    def test_registered_but_unimplemented_effect_is_rejected(self):
        cards = json.loads(json.dumps(self.cards))
        cards[0]["effects"] = [{
            "trigger": "on_play", "action": "apply_curse",
            "target": "enemy_creature", "value": 2
        }]
        errors = validate_catalog(cards, self.registry)
        self.assertTrue(any("registered but not implemented" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
