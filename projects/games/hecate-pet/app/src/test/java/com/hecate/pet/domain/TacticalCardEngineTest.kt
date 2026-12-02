package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalCardEngineTest {
    private val strike = TacticalDeckCard(
        id = "umbra_strike",
        name = "Corte de penumbra",
        family = TacticalCardFamily.ASSAULT,
        rarity = TacticalRarity.COMMON,
        affinity = "sombra",
        energyCost = 2,
        target = TacticalTarget.ENEMY,
        effect = TacticalEffect.DAMAGE,
        power = 7
    )
    private val ward = TacticalDeckCard(
        id = "moon_ward",
        name = "Velo lunar",
        family = TacticalCardFamily.GUARD,
        rarity = TacticalRarity.RARE,
        affinity = "luna",
        energyCost = 1,
        target = TacticalTarget.ALLY,
        effect = TacticalEffect.SHIELD,
        power = 5
    )
    private val cards = mapOf(strike.id to strike, ward.id to ward)

    private fun fighters() = List(3) { TacticalFighter(maxHealth = 30) }

    @Test fun cardRejectsEffectTargetMismatch() {
        var rejected = false
        try {
            strike.copy(target = TacticalTarget.ALLY)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test fun cardRejectsHealingAgainstEnemyTarget() {
        var rejected = false
        try {
            ward.copy(effect = TacticalEffect.HEAL, target = TacticalTarget.ENEMY)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test fun battleStartsWithFiveCardsAndThreeEnergy() {
        val deck = listOf(strike.id, ward.id, strike.id, ward.id, strike.id, ward.id)
        val state = TacticalCardEngine.createBattle(fighters(), fighters(), deck)
        assertEquals(5, state.hand.size)
        assertEquals(1, state.drawPile.size)
        assertEquals(3, state.energy)
    }

    @Test fun turnDrawsOneAndCapsHandAndEnergy() {
        val deck = listOf(strike.id, ward.id, strike.id, ward.id, strike.id, ward.id)
        val initial = TacticalCardEngine.createBattle(fighters(), fighters(), deck)
        val next = TacticalCardEngine.beginTurn(initial.copy(energy = 6))
        assertEquals(6, next.energy)
        assertEquals(6, next.hand.size)
        assertEquals(2, next.turn)
    }

    @Test fun shieldAbsorbsDamageBeforeHealth() {
        val initial = TacticalCardEngine.createBattle(
            allies = fighters(),
            enemies = fighters().mapIndexed { index, fighter ->
                if (index == 0) fighter.copy(shield = 3) else fighter
            },
            orderedDeck = listOf(strike.id, ward.id, strike.id, ward.id, strike.id)
        )
        val result = TacticalCardEngine.play(initial, strike.id, 0, cards)
        assertEquals(26, result.state.enemies[0].health)
        assertEquals(0, result.state.enemies[0].shield)
        assertEquals(7, result.appliedPower)
        assertEquals(1, result.state.energy)
        assertFalse(result.defeatedTarget)
    }

    @Test fun healingCannotTargetFullHealthCreature() {
        val heal = TacticalDeckCard(
            id = "test_heal", name = "Luz sanadora",
            family = TacticalCardFamily.BOND, rarity = TacticalRarity.COMMON,
            affinity = "luna", energyCost = 1, target = TacticalTarget.ALLY,
            effect = TacticalEffect.HEAL, power = 5
        )
        val state = TacticalCardEngine.createBattle(
            allies = fighters(), enemies = fighters(),
            orderedDeck = listOf(heal.id, strike.id, strike.id, strike.id, strike.id)
        )
        assertFalse(TacticalCardEngine.canTarget(state, heal, 0))
        assertTrue(TacticalCardEngine.canTarget(state.copy(allies = listOf(TacticalFighter(30, 20), fighters()[1], fighters()[2])), heal, 0))
    }

    @Test fun targetEligibilityRejectsDefeatedAndOutOfRangeTargets() {
        val state = TacticalCardEngine.createBattle(
            allies = fighters(), enemies = fighters().mapIndexed { index, fighter ->
                if (index == 1) fighter.copy(health = 0) else fighter
            },
            orderedDeck = listOf(strike.id, ward.id, strike.id, ward.id, strike.id)
        )
        assertFalse(TacticalCardEngine.canTarget(state, strike, 1))
        assertFalse(TacticalCardEngine.canTarget(state, strike, 3))
    }

    @Test fun exhaustedDrawPileRecyclesDiscardDeterministically() {
        val state = TacticalBattleState(
            allies = fighters(), enemies = fighters(), energy = 3,
            hand = emptyList(), drawPile = emptyList(),
            discardPile = listOf(strike.id, ward.id)
        )
        val next = TacticalCardEngine.beginTurn(state)
        assertEquals(listOf(ward.id), next.hand)
        assertEquals(listOf(strike.id), next.drawPile)
        assertTrue(next.discardPile.isEmpty())
    }

    @Test fun shieldHasHardCapAndReportsOnlyAppliedAmount() {
        val state = TacticalBattleState(
            allies = listOf(TacticalFighter(30, shield = 29), fighters()[1], fighters()[2]),
            enemies = fighters(), energy = 3, hand = listOf(ward.id)
        )
        assertTrue(TacticalCardEngine.canTarget(state, ward, 0))
        val result = TacticalCardEngine.play(state, ward.id, 0, cards)
        assertEquals(30, result.state.allies[0].shield)
        assertEquals(1, result.appliedPower)
        assertFalse(TacticalCardEngine.canTarget(result.state, ward, 0))
    }

    @Test fun fighterRejectsShieldAboveCap() {
        var rejected = false
        try {
            TacticalFighter(maxHealth = 30, shield = TacticalCardEngine.MAX_SHIELD + 1)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test fun battleRejectsBlankCardIdentifiers() {
        var rejected = false
        try {
            TacticalBattleState(
                allies = fighters(), enemies = fighters(),
                hand = listOf("")
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test fun deckValidationRejectsMismatchedCatalogKeys() {
        var rejected = false
        try {
            val malformed = (0 until 20).associate { index ->
                "card_$index" to strike.copy(id = "wrong_$index")
            }
            TacticalCardEngine.validateDeck(malformed.keys.toList(), malformed.keys, malformed)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test fun finishedBattleCannotDrawOrGainEnergy() {
        val finished = TacticalBattleState(
            allies = listOf(TacticalFighter(30, 0), fighters()[1].copy(health = 0), fighters()[2].copy(health = 0)),
            enemies = fighters(),
            energy = 2,
            hand = listOf(strike.id),
            drawPile = listOf(ward.id),
            turn = TacticalBattleOutcome.MAX_TURNS + 1
        )
        assertEquals(finished, TacticalCardEngine.beginTurn(finished))
    }

    @Test fun finishedBattleCannotPlayCards() {
        val finished = TacticalBattleState(
            allies = fighters(), enemies = fighters().map { it.copy(health = 0) },
            energy = 3, hand = listOf(strike.id)
        )
        var rejected = false
        try {
            TacticalCardEngine.play(finished, strike.id, 0, cards)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test fun legendaryCardsAllowOnlyOneCopy() {
        val legendary = strike.copy(id = "eclipse", rarity = TacticalRarity.LEGENDARY)
        val fillers = (0 until 18).map { strike.copy(id = "filler_$it") }
        val registry = (fillers + legendary).associateBy { it.id }
        val deck = listOf(legendary.id, legendary.id) + fillers.map { it.id }
        var rejected = false
        try {
            TacticalCardEngine.validateDeck(deck, registry.keys, registry)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test fun piercingDamageBypassesShield() {
        val piercing = strike.copy(id = "pierce", effect = TacticalEffect.PIERCING_DAMAGE, power = 5)
        val state = TacticalBattleState(
            allies = fighters(),
            enemies = listOf(TacticalFighter(30, shield = 4), fighters()[1], fighters()[2]),
            energy = 3,
            hand = listOf(piercing.id)
        )
        val result = TacticalCardEngine.play(state, piercing.id, 0, mapOf(piercing.id to piercing))
        assertEquals(25, result.state.enemies[0].health)
        assertEquals(4, result.state.enemies[0].shield)
        assertEquals(5, result.appliedPower)
    }

    @Test fun healingIsCappedAndReportsActualAmount() {
        val heal = TacticalDeckCard(
            id = "test_heal_cap", name = "Luz sanadora",
            family = TacticalCardFamily.BOND, rarity = TacticalRarity.COMMON,
            affinity = "luna", energyCost = 1, target = TacticalTarget.ALLY,
            effect = TacticalEffect.HEAL, power = 5
        )
        val state = TacticalBattleState(
            allies = listOf(TacticalFighter(30, 29), fighters()[1], fighters()[2]),
            enemies = fighters(), energy = 3, hand = listOf(heal.id)
        )
        val result = TacticalCardEngine.play(state, heal.id, 0, mapOf(heal.id to heal))
        assertEquals(30, result.state.allies[0].health)
        assertEquals(1, result.appliedPower)
    }

    @Test fun lethalDamageReportsDefeatedTargetAndActualHealthLoss() {
        val state = TacticalBattleState(
            allies = fighters(),
            enemies = listOf(TacticalFighter(30, 5), fighters()[1], fighters()[2]),
            energy = 3, hand = listOf(strike.id)
        )
        val result = TacticalCardEngine.play(state, strike.id, 0, cards)
        assertEquals(0, result.state.enemies[0].health)
        assertEquals(5, result.appliedPower)
        assertTrue(result.defeatedTarget)
    }

    @Test fun insufficientEnergyDoesNotChangeBattleState() {
        val state = TacticalBattleState(
            allies = fighters(), enemies = fighters(),
            energy = 1, hand = listOf(strike.id)
        )
        var rejected = false
        try {
            TacticalCardEngine.play(state, strike.id, 0, cards)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
        assertEquals(1, state.energy)
        assertEquals(listOf(strike.id), state.hand)
    }

    @Test fun fullHandDoesNotDrawButTurnAndEnergyStillAdvance() {
        val hand = List(TacticalCardEngine.MAX_HAND) { strike.id }
        val state = TacticalBattleState(
            allies = fighters(), enemies = fighters(),
            energy = 2, hand = hand, drawPile = listOf(ward.id)
        )
        val next = TacticalCardEngine.beginTurn(state)
        assertEquals(hand, next.hand)
        assertEquals(listOf(ward.id), next.drawPile)
        assertEquals(3, next.energy)
        assertEquals(2, next.turn)
    }

    @Test fun unknownCardCannotBePlayed() {
        val state = TacticalBattleState(
            allies = fighters(), enemies = fighters(),
            energy = 3, hand = listOf("missing_card")
        )
        var rejected = false
        try {
            TacticalCardEngine.play(state, "missing_card", 0, cards)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test fun damagePlayEmitsStructuredEventWithActualHealthAndShieldChanges() {
        val state = TacticalBattleState(
            allies = fighters(),
            enemies = listOf(TacticalFighter(30, health = 25, shield = 3), fighters()[1], fighters()[2]),
            energy = 3, hand = listOf(strike.id)
        )
        val result = TacticalCardEngine.play(state, strike.id, 0, cards)
        val event = result.event
        assertEquals(strike.id, event.cardId)
        assertEquals(TacticalEffect.DAMAGE, event.effect)
        assertEquals(TacticalTeam.ENEMIES, event.team)
        assertEquals(0, event.targetIndex)
        assertEquals(7, event.appliedPower)
        assertEquals(25, event.healthBefore)
        assertEquals(21, event.healthAfter)
        assertEquals(3, event.shieldBefore)
        assertEquals(0, event.shieldAfter)
        assertEquals(TacticalEventKind.DAMAGE, event.kind)
        assertFalse(event.defeatedTarget)
    }

    @Test fun healingPlayEmitsRestorationEvent() {
        val heal = TacticalDeckCard(
            id = "event_heal", name = "Luz sanadora",
            family = TacticalCardFamily.BOND, rarity = TacticalRarity.COMMON,
            affinity = "luna", energyCost = 1, target = TacticalTarget.ALLY,
            effect = TacticalEffect.HEAL, power = 5
        )
        val state = TacticalBattleState(
            allies = listOf(TacticalFighter(30, health = 20), fighters()[1], fighters()[2]),
            enemies = fighters(), energy = 3, hand = listOf(heal.id)
        )
        val event = TacticalCardEngine.play(state, heal.id, 0, mapOf(heal.id to heal)).event
        assertEquals(TacticalEventKind.HEALTH_RESTORED, event.kind)
        assertEquals(TacticalTeam.ALLIES, event.team)
        assertEquals(20, event.healthBefore)
        assertEquals(25, event.healthAfter)
        assertEquals(5, event.appliedPower)
    }

    @Test fun shieldPlayEmitsShieldGainEvent() {
        val state = TacticalBattleState(
            allies = listOf(TacticalFighter(30, shield = 27), fighters()[1], fighters()[2]),
            enemies = fighters(), energy = 3, hand = listOf(ward.id)
        )
        val event = TacticalCardEngine.play(state, ward.id, 0, cards).event
        assertEquals(TacticalEventKind.SHIELD_GAINED, event.kind)
        assertEquals(27, event.shieldBefore)
        assertEquals(30, event.shieldAfter)
        assertEquals(3, event.appliedPower)
    }

    @Test fun successfulPlayMovesCardToDiscardAndSpendsEnergy() {
        val initial = TacticalCardEngine.createBattle(
            fighters(), fighters(), listOf(strike.id, ward.id, strike.id, ward.id, strike.id)
        )
        val result = TacticalCardEngine.play(initial, strike.id, 0, cards)
        assertEquals(1, result.state.energy)
        assertEquals(4, result.state.hand.size)
        assertEquals(listOf(strike.id), result.state.discardPile)
    }
}
