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
        assertEquals(4, result.appliedPower)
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
