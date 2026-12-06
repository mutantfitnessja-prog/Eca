import unittest

from engine.rules_engine import Creature, Player, RuleViolation, apply_action, new_match


def creature(instance_id, owner, attack=2, health=3, turn=0, shield=0, bleed=0):
    return Creature(
        instance_id=instance_id, card_id="test_creature", owner_id=owner,
        attack=attack, max_health=health, health=health, summoned_turn=turn,
        shield=shield, bleed=bleed,
    )


class RulesEngineTests(unittest.TestCase):
    def setUp(self):
        self.p1 = Player(
            "p1",
            hand=[{"instance_id": "c1", "card_id": "lunar_test",
                   "type": "creature", "cost": 1, "attack": 2, "health": 3}],
            deck=[{"instance_id": "draw1", "card_id": "draw_card"}],
        )
        self.p2 = Player("p2", deck=[{"instance_id": "draw2", "card_id": "draw_card"}])
        self.match = new_match(self.p1, self.p2)

    def action(self, action_id, actor_id="p1", **values):
        return {"action_id": action_id, "actor_id": actor_id, **values}

    def test_initial_energy(self):
        self.assertEqual(self.match.players["p1"].energy, 1)
        self.assertEqual(self.match.players["p2"].energy, 0)

    def test_summon_spends_energy(self):
        updated, events = apply_action(
            self.match, self.action("a1", type="play_card", card_instance_id="c1")
        )
        self.assertEqual(updated.players["p1"].energy, 0)
        self.assertEqual(updated.players["p1"].hand, [])
        self.assertEqual(updated.players["p1"].board[0].instance_id, "c1")
        self.assertEqual(events[0]["type"], "creature_summoned")

    def test_invalid_action_is_atomic(self):
        with self.assertRaises(RuleViolation):
            apply_action(self.match, self.action(
                "bad", type="play_card", card_instance_id="missing"
            ))
        self.assertEqual(len(self.match.players["p1"].hand), 1)
        self.assertEqual(self.match.players["p1"].energy, 1)

    def test_duplicate_action_is_ignored(self):
        first, _ = apply_action(
            self.match, self.action("same", type="play_card", card_instance_id="c1")
        )
        repeated, events = apply_action(first, self.action("same", type="end_turn"))
        self.assertEqual(events[0]["type"], "duplicate_action_ignored")
        self.assertEqual(repeated.active_player_id, "p1")
        self.assertEqual(repeated.players["p1"].energy, 0)

    def test_wrong_player_cannot_act(self):
        with self.assertRaises(RuleViolation):
            apply_action(self.match, self.action(
                "p2-action", actor_id="p2", type="end_turn"
            ))

    def test_summoned_creature_cannot_attack_same_turn(self):
        summoned, _ = apply_action(
            self.match, self.action("summon", type="play_card", card_instance_id="c1")
        )
        with self.assertRaises(RuleViolation):
            apply_action(summoned, self.action(
                "attack-too-soon", type="attack", attacker_instance_id="c1",
                target={"kind": "hero", "player_id": "p2"}
            ))

    def test_combat_removes_both_dead_creatures_to_graveyards(self):
        self.match.players["p1"].board = [
            creature("attacker", "p1", attack=4, health=2)
        ]
        self.match.players["p2"].board = [
            creature("defender", "p2", attack=2, health=3)
        ]
        updated, events = apply_action(self.match, self.action(
            "combat", type="attack", attacker_instance_id="attacker",
            target={"kind": "creature", "instance_id": "defender"}
        ))
        self.assertEqual(updated.players["p1"].board, [])
        self.assertEqual(updated.players["p2"].board, [])
        self.assertEqual(len(updated.players["p1"].graveyard), 1)
        self.assertEqual(len(updated.players["p2"].graveyard), 1)
        self.assertEqual(sum(e["type"] == "creature_died" for e in events), 2)

    def test_shield_absorbs_damage(self):
        self.match.players["p1"].board = [creature("attacker", "p1", 3, 3)]
        self.match.players["p2"].board = [
            creature("defender", "p2", 1, 4, shield=2)
        ]
        updated, _ = apply_action(self.match, self.action(
            "shield", type="attack", attacker_instance_id="attacker",
            target={"kind": "creature", "instance_id": "defender"}
        ))
        defender = updated.players["p2"].board[0]
        self.assertEqual(defender.shield, 0)
        self.assertEqual(defender.health, 3)

    def test_bleed_applies_once_at_owner_end_turn(self):
        self.match.players["p1"].board = [creature("bleeding", "p1", health=4, bleed=2)]
        updated, events = apply_action(
            self.match, self.action("end", type="end_turn")
        )
        self.assertEqual(updated.players["p1"].board[0].health, 2)
        self.assertEqual(updated.players["p1"].board[0].bleed, 1)
        self.assertTrue(any(e["type"] == "bleed" for e in events))

    def test_turn_draw_and_energy_refresh(self):
        updated, events = apply_action(
            self.match, self.action("end", type="end_turn")
        )
        self.assertEqual(updated.active_player_id, "p2")
        self.assertEqual(updated.players["p2"].energy, 1)
        self.assertEqual(updated.players["p2"].hand[0]["instance_id"], "draw2")
        self.assertTrue(any(e["type"] == "draw" for e in events))

    def test_concede_finishes_match(self):
        updated, _ = apply_action(self.match, self.action("concede", type="concede"))
        self.assertEqual(updated.winner_id, "p2")
        self.assertEqual(updated.phase, "finished")


    def test_attacks_refresh_when_owner_turn_returns(self):
        self.match.players["p1"].board = [
            creature("ready_again", "p1", turn=0)
        ]
        self.match.players["p1"].board[0].attacks_used = 1
        after_p1, _ = apply_action(
            self.match, self.action("p1-end", type="end_turn")
        )
        after_p2, _ = apply_action(
            after_p1,
            {"action_id": "p2-end", "actor_id": "p2", "type": "end_turn"}
        )
        self.assertEqual(after_p2.active_player_id, "p1")
        self.assertEqual(after_p2.players["p1"].board[0].attacks_used, 0)


    def test_spell_deals_damage_to_enemy_hero(self):
        self.match.players["p1"].hand = [{
            "instance_id": "spell1", "card_id": "moon_bolt",
            "type": "spell", "cost": 1,
            "effects": [{
                "trigger": "on_play", "action": "deal_damage",
                "target": "enemy_hero", "value": 4
            }]
        }]
        updated, events = apply_action(self.match, self.action(
            "spell-damage", type="play_card", card_instance_id="spell1",
            target={"kind": "hero", "player_id": "p2"}
        ))
        self.assertEqual(updated.players["p2"].hero_health, 36)
        self.assertEqual(updated.players["p1"].energy, 0)
        self.assertTrue(any(event["type"] == "spell_cast" for event in events))

    def test_spell_heals_friendly_hero(self):
        self.match.players["p1"].hero_health = 35
        self.match.players["p1"].hand = [{
            "instance_id": "spell-heal", "card_id": "lunar_mend",
            "type": "spell", "cost": 1,
            "effects": [{
                "trigger": "on_play", "action": "heal_hero",
                "target": "friendly_hero", "value": 3
            }]
        }]
        updated, _ = apply_action(self.match, self.action(
            "spell-heal-action", type="play_card",
            card_instance_id="spell-heal"
        ))
        self.assertEqual(updated.players["p1"].hero_health, 38)

    def test_spell_cannot_target_friendly_hero_for_enemy_damage(self):
        self.match.players["p1"].hand = [{
            "instance_id": "spell-invalid", "card_id": "moon_bolt",
            "type": "spell", "cost": 1,
            "effects": [{
                "trigger": "on_play", "action": "deal_damage",
                "target": "enemy_hero", "value": 4
            }]
        }]
        with self.assertRaises(RuleViolation):
            apply_action(self.match, self.action(
                "spell-invalid-action", type="play_card",
                card_instance_id="spell-invalid",
                target={"kind": "hero", "player_id": "p1"}
            ))
        self.assertEqual(self.match.players["p1"].energy, 1)
        self.assertEqual(len(self.match.players["p1"].hand), 1)
        self.assertEqual(self.match.players["p1"].hero_health, 40)

    def test_spell_applies_bleed_to_enemy_creature(self):
        self.match.players["p1"].hand = [{
            "instance_id": "spell-bleed", "card_id": "blood_hex",
            "type": "spell", "cost": 1,
            "effects": [{
                "trigger": "on_play", "action": "apply_bleed",
                "target": "enemy_creature", "value": 2
            }]
        }]
        self.match.players["p2"].board = [
            creature("enemy", "p2", health=5)
        ]
        updated, _ = apply_action(self.match, self.action(
            "spell-bleed-action", type="play_card",
            card_instance_id="spell-bleed",
            target={"kind": "creature", "player_id": "p2",
                    "instance_id": "enemy"}
        ))
        self.assertEqual(updated.players["p2"].board[0].bleed, 2)


    def test_transformation_preserves_damage_shield_and_bleed(self):
        original = creature("wolf", "p1", attack=2, health=5, shield=2, bleed=1)
        original.health = 2
        self.match.players["p1"].board = [original]
        self.match.players["p1"].hand = [{
            "instance_id": "awakening", "card_id": "moon_awakening",
            "type": "spell", "cost": 1,
            "effects": [{
                "trigger": "on_play", "action": "transform_creature",
                "target": "friendly_creature",
                "new_card_id": "moon_wolf_evolved",
                "new_attack": 6, "new_health": 8
            }]
        }]
        updated, events = apply_action(self.match, self.action(
            "transform", type="play_card", card_instance_id="awakening",
            target={"kind": "creature", "player_id": "p1", "instance_id": "wolf"}
        ))
        transformed = updated.players["p1"].board[0]
        self.assertEqual(transformed.card_id, "moon_wolf_evolved")
        self.assertEqual(transformed.attack, 6)
        self.assertEqual(transformed.max_health, 8)
        self.assertEqual(transformed.health, 5)
        self.assertEqual(transformed.shield, 2)
        self.assertEqual(transformed.bleed, 1)
        self.assertTrue(any(e["type"] == "creature_transformed" for e in events))


if __name__ == "__main__":
    unittest.main()
