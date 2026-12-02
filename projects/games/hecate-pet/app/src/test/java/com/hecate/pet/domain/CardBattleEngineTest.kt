package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardBattleEngineTest {
    private fun deck(first: TacticalCard): List<TacticalCard> =
        listOf(first) + (1 until CardBattleEngine.DECK_SIZE).map { index ->
            TacticalCard(
                id = "test-$index",
                name = "Carta $index",
                family = CardFamily.ASSAULT,
                rarity = CardRarity.COMMON,
                energyCost = 1,
                effect = CardEffect.DAMAGE,
                value = 2,
                requiresEnemyTarget = true,
                description = "Carta de prueba."
            )
        }

    private fun damageCard() = TacticalCard(
        id = "golpe-prueba",
        name = "Golpe de prueba",
        family = CardFamily.ASSAULT,
        rarity = CardRarity.COMMON,
        energyCost = 2,
        effect = CardEffect.DAMAGE,
        value = 12,
        requiresEnemyTarget = true,
        description = "Inflige daño."
    )

    @Test
    fun startsWithFiveCardsAndThreeEnergy() {
        val state = CardBattleEngine.startBattle(
            deck(damageCard()),
            listOf(CardUnit("ally", "Aliada", 100)),
            listOf(CardUnit("enemy", "Rival", 100))
        )
        assertNotNull(state)
        assertEquals(5, state!!.hand.size)
        assertEquals(3, state.energy)
        assertEquals(15, state.drawPile.size)
    }

    @Test
    fun playingDamageCardConsumesEnergyAndResolvesShieldFirst() {
        val state = CardBattleEngine.startBattle(
            deck(damageCard()),
            listOf(CardUnit("ally", "Aliada", 100)),
            listOf(CardUnit("enemy", "Rival", 100, shield = 5))
        )!!
        val result = CardBattleEngine.playCard(state, "golpe-prueba", "enemy")
        assertTrue(result.accepted)
        assertEquals(1, result.state.energy)
        assertEquals(93, result.state.enemies.single().health)
        assertEquals(0, result.state.enemies.single().shield)
    }

    @Test
    fun invalidTargetDoesNotConsumeCardOrEnergy() {
        val state = CardBattleEngine.startBattle(
            deck(damageCard()),
            listOf(CardUnit("ally", "Aliada", 100)),
            listOf(CardUnit("enemy", "Rival", 100))
        )!!
        val result = CardBattleEngine.playCard(state, "golpe-prueba", "missing")
        assertFalse(result.accepted)
        assertEquals(state.energy, result.state.energy)
        assertEquals(state.hand, result.state.hand)
    }

    @Test
    fun deckRejectsMoreThanTwoCopiesAndAcceptsTwentyValidCards() {
        val valid = deck(damageCard())
        assertTrue(CardBattleEngine.validateDeck(valid).isEmpty())
        val invalid = listOf(damageCard(), damageCard(), damageCard()) + valid.drop(3)
        assertTrue(CardBattleEngine.validateDeck(invalid).isNotEmpty())
        assertNull(CardBattleEngine.startBattle(invalid, listOf(CardUnit("a", "A", 10)), listOf(CardUnit("e", "E", 10))))
    }
}
