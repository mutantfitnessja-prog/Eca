package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardDeckShuffleTest {
    private val deck = CardCatalog.starterDecks.getValue("agresion")
    private val allies = listOf(
        CardUnit("a1", "Aliada 1", 100),
        CardUnit("a2", "Aliada 2", 100),
        CardUnit("a3", "Aliada 3", 100)
    )
    private val enemies = listOf(
        CardUnit("e1", "Rival 1", 100),
        CardUnit("e2", "Rival 2", 100),
        CardUnit("e3", "Rival 3", 100)
    )

    @Test
    fun sameSeedProducesSameOpeningHandAndDrawPile() {
        val first = CardBattleEngine.startBattle(deck, allies, enemies, shuffleSeed = 42L)
        val second = CardBattleEngine.startBattle(deck, allies, enemies, shuffleSeed = 42L)
        assertNotNull(first)
        assertEquals(first, second)
    }

    @Test
    fun differentSeedsCanProduceDifferentOpeningHands() {
        val first = CardBattleEngine.startBattle(deck, allies, enemies, shuffleSeed = 1L)!!
        val second = CardBattleEngine.startBattle(deck, allies, enemies, shuffleSeed = 2L)!!
        assertNotEquals(first.hand.map { it.id }, second.hand.map { it.id })
    }

    @Test
    fun shufflingNeverLosesOrDuplicatesCards() {
        val state = CardBattleEngine.startBattle(deck, allies, enemies, shuffleSeed = 987654L)!!
        val allIds = (state.hand + state.drawPile + state.discardPile).map { it.id }
        assertEquals(deck.size, allIds.size)
        assertEquals(deck.map { it.id }.sorted(), allIds.sorted())
        assertEquals(deck.size, allIds.distinct().size)
    }

    @Test
    fun seededShuffleDoesNotBypassDeckValidation() {
        val invalid = deck.drop(1)
        assertNull(CardBattleEngine.startBattle(invalid, allies, enemies, shuffleSeed = 7L))
    }

    @Test
    fun competitiveBattleAlsoSupportsReproducibleShuffle() {
        val first = CardBattleEngine.startCompetitiveBattle(deck, allies, enemies, shuffleSeed = 2026L)
        val second = CardBattleEngine.startCompetitiveBattle(deck, allies, enemies, shuffleSeed = 2026L)
        assertNotNull(first)
        assertEquals(first, second)
        assertTrue(first!!.competitive)
        assertTrue(CompetitiveSystems.validateBattleState(first, competitive = true).isEmpty())
    }

    @Test
    fun noSeedPreservesTheLegacyDeckOrderForDeterministicFixtures() {
        val state = CardBattleEngine.startBattle(deck, allies, enemies)!!
        assertEquals(deck.take(CardBattleEngine.STARTING_HAND), state.hand)
        assertEquals(deck.drop(CardBattleEngine.STARTING_HAND), state.drawPile)
    }
}
