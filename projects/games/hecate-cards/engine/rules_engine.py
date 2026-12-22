"""Deterministic, server-authoritative core combat rules for HÉCATE CARDS.

First playable rules slice: creature deployment, attacks, shields, bleed,
turn transitions, fatigue and concession. Unsupported effects are rejected.
"""
from __future__ import annotations

from copy import deepcopy
from dataclasses import dataclass, field
from typing import Any

MAX_HEALTH = 40
MAX_ENERGY = 10
MAX_BOARD = 5
MAX_HAND = 9


class RuleViolation(ValueError):
    """Illegal action; the caller's original match state remains unchanged."""


@dataclass
class Creature:
    instance_id: str
    card_id: str
    owner_id: str
    attack: int
    max_health: int
    health: int
    summoned_turn: int
    shield: int = 0
    bleed: int = 0
    attacks_used: int = 0
    silenced: bool = False


@dataclass
class Player:
    player_id: str
    hero_health: int = MAX_HEALTH
    hero_shield: int = 0
    energy: int = 0
    max_energy: int = 0
    hand: list[dict[str, Any]] = field(default_factory=list)
    deck: list[dict[str, Any]] = field(default_factory=list)
    board: list[Creature] = field(default_factory=list)
    graveyard: list[dict[str, Any]] = field(default_factory=list)
    fatigue: int = 0


@dataclass
class Match:
    players: dict[str, Player]
    active_player_id: str
    turn_number: int = 1
    phase: str = "main"
    winner_id: str | None = None
    is_draw: bool = False
    processed_action_ids: set[str] = field(default_factory=set)


def new_match(first: Player, second: Player) -> Match:
    """Create a deterministic match; opening hands are dealt by the session layer."""
    if first.player_id == second.player_id:
        raise RuleViolation("Players must have distinct IDs")
    if len(first.hand) > MAX_HAND or len(second.hand) > MAX_HAND:
        raise RuleViolation("Opening hand exceeds hand limit")
    first = deepcopy(first)
    second = deepcopy(second)
    first.energy = first.max_energy = 1
    second.energy = second.max_energy = 0
    return Match(players={first.player_id: first, second.player_id: second},
                 active_player_id=first.player_id)


def _opponent(match: Match, player_id: str) -> Player:
    others = [p for key, p in match.players.items() if key != player_id]
    if len(others) != 1:
        raise RuleViolation("Match must contain exactly two players")
    return others[0]


def _player(match: Match, player_id: str) -> Player:
    if player_id not in match.players:
        raise RuleViolation("Unknown player")
    return match.players[player_id]


def _find_creature(player: Player, instance_id: str) -> Creature:
    for creature in player.board:
        if creature.instance_id == instance_id:
            return creature
    raise RuleViolation("Creature is not on the battlefield")


def _deal_to_creature(creature: Creature, amount: int) -> int:
    if amount < 0:
        raise RuleViolation("Damage cannot be negative")
    absorbed = min(creature.shield, amount)
    creature.shield -= absorbed
    actual = amount - absorbed
    creature.health -= actual
    return actual


def _deal_to_hero(player: Player, amount: int) -> int:
    if amount < 0:
        raise RuleViolation("Damage cannot be negative")
    absorbed = min(player.hero_shield, amount)
    player.hero_shield -= absorbed
    actual = amount - absorbed
    player.hero_health -= actual
    return actual


def _remove_dead(player: Player) -> list[str]:
    dead = [c for c in player.board if c.health <= 0]
    dead_ids = {c.instance_id for c in dead}
    if dead_ids:
        player.board = [c for c in player.board if c.instance_id not in dead_ids]
        for creature in dead:
            player.graveyard.append({
                "instance_id": creature.instance_id,
                "card_id": creature.card_id,
                "owner_id": creature.owner_id,
                "reason": "destroyed",
            })
    return [c.instance_id for c in dead]


def _check_victory(match: Match) -> None:
    alive = [p for p in match.players.values() if p.hero_health > 0]
    if len(alive) == 1:
        match.winner_id = alive[0].player_id
        match.phase = "finished"
    elif len(alive) == 0:
        match.is_draw = True
        match.phase = "finished"


def _start_turn(match: Match, player: Player,
                events: list[dict[str, Any]]) -> None:
    player.max_energy = min(MAX_ENERGY, player.max_energy + 1)
    player.energy = player.max_energy
    # Ready all surviving creatures owned by the player whose turn begins.
    for creature in player.board:
        creature.attacks_used = 0
    if len(player.hand) >= MAX_HAND and player.deck:
        burned = player.deck.pop(0)
        events.append({"type": "burned_draw", "player_id": player.player_id,
                       "card_instance_id": burned.get("instance_id")})
    elif player.deck and len(player.hand) < MAX_HAND:
        card = player.deck.pop(0)
        player.hand.append(card)
        events.append({"type": "draw", "player_id": player.player_id,
                       "card_instance_id": card.get("instance_id")})
    else:
        player.fatigue += 1
        damage = _deal_to_hero(player, player.fatigue)
        events.append({"type": "fatigue", "player_id": player.player_id,
                       "damage": damage, "fatigue": player.fatigue})


def _end_turn_effects(player: Player,
                      events: list[dict[str, Any]]) -> None:
    for creature in list(player.board):
        if creature.bleed > 0:
            dealt = _deal_to_creature(creature, creature.bleed)
            events.append({"type": "bleed",
                           "target_instance_id": creature.instance_id,
                           "damage": dealt})
            creature.bleed = max(0, creature.bleed - 1)
    for instance_id in _remove_dead(player):
        events.append({"type": "creature_died", "instance_id": instance_id})


def _resolve_spell_effect(actor: Player, opponent: Player,
                         effect: dict[str, Any], target_data: dict[str, Any],
                         events: list[dict[str, Any]]) -> None:
    action = effect.get("action")
    effect_target = effect.get("target", "none")
    value = effect.get("value")
    if action != "transform_creature":
        if type(value) is not int or not 1 <= value <= 30:
            raise RuleViolation("Spell effect value must be an integer from 1 to 30")

    if action == "transform_creature":
        if effect_target != "friendly_creature":
            raise RuleViolation("Transformation must target a friendly creature")
        if target_data.get("kind") != "creature" or target_data.get("player_id") != actor.player_id:
            raise RuleViolation("Transformation must target a friendly creature")
        creature = _find_creature(
            actor, str(target_data.get("instance_id", ""))
        )
        new_attack = effect.get("new_attack")
        new_health = effect.get("new_health")
        new_card_id = effect.get("new_card_id")
        if type(new_attack) is not int or not 0 <= new_attack <= 30:
            raise RuleViolation("Transformation attack is invalid")
        if type(new_health) is not int or not 1 <= new_health <= 30:
            raise RuleViolation("Transformation health is invalid")
        damage_taken = creature.max_health - creature.health
        creature.card_id = str(new_card_id or creature.card_id)
        creature.attack = new_attack
        creature.max_health = new_health
        creature.health = new_health - damage_taken
        events.append({"type": "creature_transformed",
                       "instance_id": creature.instance_id,
                       "card_id": creature.card_id,
                       "attack": creature.attack,
                       "health": creature.health})
        if creature.health <= 0:
            for dead_id in _remove_dead(actor):
                events.append({"type": "creature_died", "instance_id": dead_id})

    elif action == "heal_hero":
        if effect_target != "friendly_hero":
            raise RuleViolation("heal_hero requires friendly_hero target")
        healed = min(value, MAX_HEALTH - actor.hero_health)
        actor.hero_health += healed
        events.append({"type": "hero_healed", "player_id": actor.player_id,
                       "amount": healed})

    elif action == "deal_damage":
        kind = target_data.get("kind")
        if kind == "hero":
            if effect_target != "enemy_hero" or target_data.get("player_id") != opponent.player_id:
                raise RuleViolation("Spell cannot target this hero")
            dealt = _deal_to_hero(opponent, value)
            events.append({"type": "spell_damage_hero",
                           "player_id": opponent.player_id, "damage": dealt})
        elif kind == "creature":
            target_player_id = target_data.get("player_id")
            if effect_target == "enemy_creature":
                if target_player_id != opponent.player_id:
                    raise RuleViolation("Spell must target an enemy creature")
                target_owner = opponent
            elif effect_target == "any_creature":
                if target_player_id not in (actor.player_id, opponent.player_id):
                    raise RuleViolation("Unknown creature owner")
                target_owner = _player_from_pair(actor, opponent, target_player_id)
            else:
                raise RuleViolation("Unsupported damage target")
            creature = _find_creature(
                target_owner, str(target_data.get("instance_id", ""))
            )
            dealt = _deal_to_creature(creature, value)
            events.append({"type": "spell_damage_creature",
                           "instance_id": creature.instance_id, "damage": dealt})
            for dead_id in _remove_dead(target_owner):
                events.append({"type": "creature_died", "instance_id": dead_id})
        else:
            raise RuleViolation("Spell damage requires a valid target")

    elif action == "grant_shield":
        if effect_target == "friendly_hero":
            actor.hero_shield = min(30, actor.hero_shield + value)
            events.append({"type": "hero_shielded", "player_id": actor.player_id,
                           "amount": value})
        elif effect_target == "friendly_creature":
            if target_data.get("kind") != "creature" or target_data.get("player_id") != actor.player_id:
                raise RuleViolation("Shield must target a friendly creature")
            creature = _find_creature(
                actor, str(target_data.get("instance_id", ""))
            )
            creature.shield = min(30, creature.shield + value)
            events.append({"type": "creature_shielded",
                           "instance_id": creature.instance_id, "amount": value})
        else:
            raise RuleViolation("Unsupported shield target")

    elif action == "apply_bleed":
        if effect_target != "enemy_creature":
            raise RuleViolation("Bleed must target an enemy creature")
        if target_data.get("kind") != "creature" or target_data.get("player_id") != opponent.player_id:
            raise RuleViolation("Bleed must target an enemy creature")
        creature = _find_creature(
            opponent, str(target_data.get("instance_id", ""))
        )
        creature.bleed = min(10, creature.bleed + value)
        events.append({"type": "bleed_applied",
                       "instance_id": creature.instance_id, "stacks": creature.bleed})

    else:
        raise RuleViolation("Unsupported spell effect")


def _player_from_pair(first: Player, second: Player, player_id: str) -> Player:
    if first.player_id == player_id:
        return first
    if second.player_id == player_id:
        return second
    raise RuleViolation("Unknown player")


def apply_action(match: Match,
                 action: dict[str, Any]) -> tuple[Match, list[dict[str, Any]]]:
    """Apply one action atomically and return a new state plus public events."""
    if not isinstance(action, dict):
        raise RuleViolation("Action must be an object")
    action_id = action.get("action_id")
    actor_id = action.get("actor_id")
    action_type = action.get("type")
    if not isinstance(action_id, str) or not action_id:
        raise RuleViolation("action_id is required")
    if not isinstance(actor_id, str) or not actor_id:
        raise RuleViolation("actor_id is required")
    if action_id in match.processed_action_ids:
        return deepcopy(match), [{"type": "duplicate_action_ignored",
                                  "action_id": action_id}]
    if match.phase != "main":
        raise RuleViolation("Match is not accepting actions")
    if actor_id != match.active_player_id:
        raise RuleViolation("It is not this player's turn")

    # Mutate only a private copy. Any raised exception discards all partial work.
    next_match = deepcopy(match)
    actor = _player(next_match, actor_id)
    opponent = _opponent(next_match, actor_id)
    events: list[dict[str, Any]] = []

    if action_type == "play_card":
        instance_id = action.get("card_instance_id")
        if not isinstance(instance_id, str) or not instance_id:
            raise RuleViolation("card_instance_id is required")
        index = next((i for i, card in enumerate(actor.hand)
                      if card.get("instance_id") == instance_id), None)
        if index is None:
            raise RuleViolation("Card is not in this player's hand")
        card = actor.hand[index]
        cost = card.get("cost")
        if type(cost) is not int or not 0 <= cost <= MAX_ENERGY:
            raise RuleViolation("Card has invalid energy cost")
        if actor.energy < cost:
            raise RuleViolation("Insufficient energy")
        if card.get("type") == "creature":
            if len(actor.board) >= MAX_BOARD:
                raise RuleViolation("Battlefield is full")
            attack, health = card.get("attack"), card.get("health")
            if type(attack) is not int or attack < 0:
                raise RuleViolation("Creature attack is invalid")
            if type(health) is not int or health < 1:
                raise RuleViolation("Creature health is invalid")
            actor.energy -= cost
            actor.hand.pop(index)
            creature = Creature(
                instance_id=instance_id,
                card_id=str(card.get("card_id", card.get("id", "unknown"))),
                owner_id=actor_id,
                attack=attack,
                max_health=health,
                health=health,
                summoned_turn=next_match.turn_number,
            )
            actor.board.append(creature)
            events.append({"type": "creature_summoned", "player_id": actor_id,
                           "instance_id": instance_id, "card_id": creature.card_id})
        elif card.get("type") == "spell":
            effects = card.get("effects")
            if not isinstance(effects, list) or not effects:
                raise RuleViolation("Spell must contain at least one effect")
            target_data = action.get("target", {})
            if not isinstance(target_data, dict):
                raise RuleViolation("Spell target must be an object")
            for effect in effects:
                if not isinstance(effect, dict):
                    raise RuleViolation("Invalid spell effect")
                _resolve_spell_effect(actor, opponent, effect, target_data, events)
            actor.energy -= cost
            actor.hand.pop(index)
            events.append({"type": "spell_cast", "player_id": actor_id,
                           "card_instance_id": instance_id})
        else:
            raise RuleViolation("Unsupported card type")

    elif action_type == "attack":
        attacker_id = action.get("attacker_instance_id")
        target = action.get("target")
        if not isinstance(attacker_id, str) or not isinstance(target, dict):
            raise RuleViolation("Attack requires attacker and target")
        attacker = _find_creature(actor, attacker_id)
        if attacker.summoned_turn == next_match.turn_number:
            raise RuleViolation("A newly summoned creature cannot attack")
        if attacker.attacks_used >= 1:
            raise RuleViolation("Creature has already attacked this turn")
        if target.get("kind") == "hero":
            if target.get("player_id") != opponent.player_id:
                raise RuleViolation("You may only attack the opposing hero")
            damage = _deal_to_hero(opponent, attacker.attack)
            events.append({"type": "hero_attacked", "attacker_instance_id": attacker_id,
                           "target_player_id": opponent.player_id, "damage": damage})
        elif target.get("kind") == "creature":
            target_id = target.get("instance_id")
            if not isinstance(target_id, str):
                raise RuleViolation("Target creature ID is required")
            defender = _find_creature(opponent, target_id)
            _deal_to_creature(defender, attacker.attack)
            _deal_to_creature(attacker, defender.attack)
            events.append({"type": "creature_combat",
                           "attacker_instance_id": attacker_id,
                           "defender_instance_id": target_id})
            for owner in (actor, opponent):
                for dead_id in _remove_dead(owner):
                    events.append({"type": "creature_died", "instance_id": dead_id})
        else:
            raise RuleViolation("Unsupported attack target")
        attacker.attacks_used += 1

    elif action_type == "end_turn":
        _end_turn_effects(actor, events)
        _check_victory(next_match)
        if next_match.phase != "finished":
            next_match.active_player_id = opponent.player_id
            next_match.turn_number += 1
            _start_turn(next_match, opponent, events)
            _check_victory(next_match)
        events.append({"type": "turn_ended", "player_id": actor_id})

    elif action_type == "concede":
        next_match.winner_id = opponent.player_id
        next_match.phase = "finished"
        events.append({"type": "player_conceded", "player_id": actor_id})

    else:
        raise RuleViolation("Unknown action type")

    next_match.processed_action_ids.add(action_id)
    _check_victory(next_match)
    return next_match, events
