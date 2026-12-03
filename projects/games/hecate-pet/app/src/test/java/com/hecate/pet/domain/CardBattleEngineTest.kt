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
    fun targetlessCardsRejectUnexpectedTargetWithoutConsumingResources() {
        val draw = TacticalCard(
            id = "draw-no-target", name = "Robo", family = CardFamily.RITUAL,
            rarity = CardRarity.COMMON, energyCost = 1, effect = CardEffect.DRAW,
            value = 1, description = "Roba una carta."
        )
        val cards = deck(damageCard()).toMutableList().also { it[0] = draw }
        val state = CardBattleEngine.startBattle(
            cards,
            listOf(CardUnit("ally", "Aliada", 100)),
            listOf(CardUnit("enemy", "Rival", 100))
        )!!
        val result = CardBattleEngine.playCard(state, draw.id, "enemy")
        assertFalse(result.accepted)
        assertEquals(state, result.state)
    }

    @Test
    fun deckRejectsMoreThanTwoCopiesAndAcceptsTwentyValidCards() {
        val valid = deck(damageCard())
        assertTrue(CardBattleEngine.validateDeck(valid).isEmpty())
        val invalid = listOf(damageCard(), damageCard(), damageCard()) + valid.drop(3)
        assertTrue(CardBattleEngine.validateDeck(invalid).isNotEmpty())
        assertNull(CardBattleEngine.startBattle(invalid, listOf(CardUnit("a", "A", 10)), listOf(CardUnit("e", "E", 10))))
    }

    @Test
    fun rejectsCardsWhoseEffectAndTargetTypeDoNotMatch() {
        val invalid = damageCard().copy(requiresEnemyTarget = false)
        assertTrue(CardBattleEngine.validateDeck(deck(invalid)).isNotEmpty())
        val invalidHeal = damageCard().copy(effect = CardEffect.HEAL, requiresAllyTarget = false)
        assertTrue(CardBattleEngine.validateDeck(deck(invalidHeal)).isNotEmpty())
    }

    @Test
    fun rejectsDuplicateUnitIdsAcrossTeams() {
        assertNull(CardBattleEngine.startBattle(
            deck(damageCard()),
            listOf(CardUnit("same", "Aliada", 20)),
            listOf(CardUnit("same", "Rival", 20))
        ))
    }

    @Test
    fun discardPileIsNotLostWhenHandIsFullAndDrawPileIsEmpty() {
        val cards = deck(damageCard())
        val state = CardBattleState(
            hand = cards.take(CardBattleEngine.MAX_HAND),
            drawPile = emptyList(),
            discardPile = cards.drop(CardBattleEngine.MAX_HAND),
            allies = listOf(CardUnit("ally", "Aliada", 100)),
            enemies = listOf(CardUnit("enemy", "Rival", 100))
        )
        val next = CardBattleEngine.endTurn(state)
        assertEquals(state.discardPile, next.discardPile)
        assertTrue(next.drawPile.isEmpty())
    }

    @Test
    fun discardPileRecyclesOneCardAtATimeWithoutLosingRemainingCards() {
        val cards = deck(damageCard())
        // El estado conserva las 20 cartas: todas están en el descarte.
        val discard = cards
        val state = CardBattleState(
            hand = emptyList(),
            drawPile = emptyList(),
            discardPile = discard,
            allies = listOf(CardUnit("ally", "Aliada", 100)),
            enemies = listOf(CardUnit("enemy", "Rival", 100))
        )
        val next = CardBattleEngine.endTurn(state)
        assertEquals(1, next.hand.size)
        assertEquals(CardBattleEngine.DECK_SIZE - 1, next.discardPile.size)
        assertEquals(discard.drop(1), next.discardPile)
    }

    @Test
    fun cardEffectsClampShieldPoisonAndHealingWithoutIntegerOverflow() {
        val huge = damageCard().copy(
            id = "shield-overflow",
            effect = CardEffect.SHIELD,
            requiresEnemyTarget = false,
            requiresAllyTarget = true,
            value = Int.MAX_VALUE
        )
        val cards = listOf(huge) + (1 until CardBattleEngine.DECK_SIZE).map { i ->
            damageCard().copy(id = "filler-$i")
        }
        val state = CardBattleEngine.startBattle(
            cards,
            listOf(CardUnit("ally", "Aliada", 100, shield = Int.MAX_VALUE - 2)),
            listOf(CardUnit("enemy", "Rival", 100))
        )!!
        val result = CardBattleEngine.playCard(state, huge.id, "ally")
        assertTrue(result.accepted)
        assertEquals(Int.MAX_VALUE, result.state.allies.single().shield)
    }

    @Test
    fun practiceTurnMakesLivingEnemiesAttackAndShieldsAbsorbDamage() {
        val cards = deck(damageCard())
        val state = CardBattleState(
            turn = 1,
            energy = 2,
            hand = cards.take(2),
            drawPile = cards.drop(2),
            allies = listOf(CardUnit("ally", "Aliada", 100, shield = 10)),
            enemies = listOf(
                CardUnit("enemy-1", "Rival 1", 100),
                CardUnit("enemy-2", "Rival 2", 100)
            )
        )

        val next = CardBattleEngine.endPracticeTurn(state)

        // Dos rivales atacan por 6: el escudo absorbe 10 y solo se pierden 2 PS.
        assertEquals(98, next.allies.single().health)
        assertEquals(0, next.allies.single().shield)
        assertEquals(2, next.turn)
        assertFalse(next.finished)
    }

    @Test
    fun practiceTurnCanFinishWhenTheLastAllyFalls() {
        val cards = deck(damageCard())
        val state = CardBattleState(
            hand = cards.take(2),
            drawPile = cards.drop(2),
            allies = listOf(CardUnit("ally", "Aliada", 5)),
            enemies = listOf(CardUnit("enemy", "Rival", 100))
        )

        val next = CardBattleEngine.endPracticeTurn(state)

        assertEquals(0, next.allies.single().health)
        assertTrue(next.finished)
    }

    @Test
    fun practiceTurnNeverSimulatesAnOnlineCompetitiveOpponent() {
        val cards = CardCatalog.starterDecks.getValue("agresion")
        val units = listOf(
            CardUnit("a1", "Aliada 1", 100),
            CardUnit("a2", "Aliada 2", 100),
            CardUnit("a3", "Aliada 3", 100)
        )
        val rivals = listOf(
            CardUnit("e1", "Rival 1", 100),
            CardUnit("e2", "Rival 2", 100),
            CardUnit("e3", "Rival 3", 100)
        )
        val competitive = CardBattleEngine.startCompetitiveBattle(cards, units, rivals)!!

        assertEquals(competitive, CardBattleEngine.endPracticeTurn(competitive))
    }

    @Test
    fun endTurnNeverExceedsConfiguredEnergyOrHandLimit() {
        val cards = deck(damageCard())
        val state = CardBattleState(
            energy = 99,
            maxEnergy = 4,
            handLimit = 2,
            hand = cards.take(2),
            drawPile = cards.drop(2),
            allies = listOf(CardUnit("ally", "Aliada", 100)),
            enemies = listOf(CardUnit("enemy", "Rival", 100))
        )
        val next = CardBattleEngine.endTurn(state)
        // Un estado malformado se rechaza sin normalizarlo ni avanzar el turno.
        assertEquals(state, next)
        assertEquals(2, next.hand.size)
        assertEquals(99, next.energy)
    }
    @Test
    fun endTurnRejectsMalformedTurnLimitsWithoutMutation() {
        val cards = deck(damageCard())
        val valid = CardBattleState(
            turn = 3, energy = 2, maxEnergy = 6, handLimit = 7,
            hand = cards.take(2), drawPile = cards.drop(2),
            allies = listOf(CardUnit("ally", "Aliada", 100)),
            enemies = listOf(CardUnit("enemy", "Rival", 100))
        )
        listOf(
            valid.copy(turn = 0),
            valid.copy(maxEnergy = 0),
            valid.copy(energy = 7),
            valid.copy(handLimit = 0)
        ).forEach { malformed ->
            assertEquals(malformed, CardBattleEngine.endTurn(malformed))
        }
    }

    @Test
    fun poisonEndingBattleDoesNotDrawOrRegenerateEnergyAfterVictory() {
        val cards = deck(damageCard())
        val state = CardBattleState(
            turn = 7,
            energy = 2,
            hand = emptyList(),
            drawPile = cards,
            allies = listOf(CardUnit("ally", "Aliada", 100)),
            enemies = listOf(CardUnit("enemy", "Rival", 100, health = 5, poison = 5))
        )

        val finished = CardBattleEngine.endTurn(state)

        assertTrue(finished.finished)
        assertEquals(7, finished.turn)
        assertEquals(2, finished.energy)
        assertTrue(finished.hand.isEmpty())
        assertEquals(cards, finished.drawPile)
        assertEquals(0, finished.enemies.single().health)
    }

    @Test
    fun catalogAndStarterDecksContainNinetyUniqueCardsAndValidTwentyCardDecks() {
        assertEquals(90, CardCatalog.all.size)
        assertEquals(90, CardCatalog.all.map { it.id }.distinct().size)
        assertEquals(setOf("agresion", "control", "defensa", "sinergia"), CardCatalog.starterDecks.keys)

        CardCatalog.starterDecks.forEach { (name, deck) ->
            assertEquals("El mazo $name debe tener 20 cartas.", CardBattleEngine.DECK_SIZE, deck.size)
            assertTrue("El mazo $name no es válido: ${CardBattleEngine.validateDeck(deck)}",
                CardBattleEngine.validateDeck(deck).isEmpty())
        }
    }

    @Test
    fun competitiveDeckRequiresExactOfficialCardDefinitions() {
        val officialDeck = CardCatalog.starterDecks.getValue("agresion")
        assertTrue(CardBattleEngine.validateCompetitiveDeck(officialDeck).isEmpty())

        val forged = officialDeck.toMutableList().also { cards ->
            cards[0] = cards[0].copy(value = cards[0].value + 500)
        }
        assertTrue(CardBattleEngine.validateDeck(forged).isEmpty())
        assertTrue(CardBattleEngine.validateCompetitiveDeck(forged).isNotEmpty())

        val custom = officialDeck.toMutableList().also { cards ->
            cards[0] = cards[0].copy(id = "carta-inventada")
        }
        assertTrue(CardBattleEngine.validateCompetitiveDeck(custom).isNotEmpty())
    }

    @Test
    fun competitiveBattleAcceptsOfficialDeckAndRejectsForgedOrCustomDecks() {
        val official = CardCatalog.starterDecks.getValue("agresion")
        val allies = listOf(
            CardUnit("ally-1", "Aliada 1", 100),
            CardUnit("ally-2", "Aliada 2", 100),
            CardUnit("ally-3", "Aliada 3", 100)
        )
        val enemies = listOf(
            CardUnit("enemy-1", "Rival 1", 100),
            CardUnit("enemy-2", "Rival 2", 100),
            CardUnit("enemy-3", "Rival 3", 100)
        )
        assertNotNull(CardBattleEngine.startCompetitiveBattle(official, allies, enemies))

        val forged = official.toMutableList().also { it[0] = it[0].copy(value = it[0].value + 1) }
        assertNull(CardBattleEngine.startCompetitiveBattle(forged, allies, enemies))
        assertNull(CardBattleEngine.startCompetitiveBattle(deck(damageCard()), allies, enemies))
    }

    @Test
    fun endTurnRejectsInvalidBattleStateWithoutChangingIt() {
        val state = CardBattleState(
            turn = 4,
            energy = 2,
            hand = emptyList(),
            drawPile = deck(damageCard()),
            allies = listOf(CardUnit("ally", "Aliada", 100, health = 0)),
            enemies = listOf(CardUnit("enemy", "Rival", 100))
        )
        assertEquals(state, CardBattleEngine.endTurn(state))
    }


    @Test
    fun competitiveBattleRequiresExactlyThreeUnitsOnBothTeams() {
        val deck = CardCatalog.starterDecks.getValue("agresion")
        val threeAllies = listOf(
            CardUnit("a1", "Aliada 1", 100),
            CardUnit("a2", "Aliada 2", 100),
            CardUnit("a3", "Aliada 3", 100)
        )
        val threeEnemies = listOf(
            CardUnit("e1", "Rival 1", 100),
            CardUnit("e2", "Rival 2", 100),
            CardUnit("e3", "Rival 3", 100)
        )

        assertNotNull(CardBattleEngine.startCompetitiveBattle(deck, threeAllies, threeEnemies))
        assertNull(CardBattleEngine.startCompetitiveBattle(deck, threeAllies.take(2), threeEnemies))
        assertNull(CardBattleEngine.startCompetitiveBattle(deck, threeAllies, threeEnemies.take(2)))
        assertNull(CardBattleEngine.startCompetitiveBattle(deck, threeAllies + CardUnit("a4", "Aliada 4", 100), threeEnemies))
    }


    @Test
    fun battleStateRejectsLostDuplicatedAndTamperedCards() {
        val deck = CardCatalog.starterDecks.getValue("agresion")
        val allies = listOf(
            CardUnit("a1", "Aliada 1", 100), CardUnit("a2", "Aliada 2", 100), CardUnit("a3", "Aliada 3", 100)
        )
        val enemies = listOf(
            CardUnit("e1", "Rival 1", 100), CardUnit("e2", "Rival 2", 100), CardUnit("e3", "Rival 3", 100)
        )
        val state = CardBattleEngine.startCompetitiveBattle(deck, allies, enemies)!!
        assertTrue(CompetitiveSystems.validateBattleState(state, competitive = true).isEmpty())

        val lostCard = state.copy(drawPile = state.drawPile.drop(1))
        assertTrue(CompetitiveSystems.validateBattleState(lostCard, competitive = true).isNotEmpty())

        val altered = state.copy(hand = state.hand.drop(1) + state.hand.first().copy(value = 9999))
        assertTrue(CompetitiveSystems.validateBattleState(altered, competitive = true).isNotEmpty())

        val badEnergy = state.copy(energy = state.maxEnergy + 1)
        assertTrue(CompetitiveSystems.validateBattleState(badEnergy).isNotEmpty())
        assertFalse(CardBattleEngine.playCard(badEnergy, state.hand.first().id).accepted)
        assertEquals(badEnergy, CardBattleEngine.endTurn(badEnergy))

        val malformedDrawCard = state.copy(
            drawPile = state.drawPile.toMutableList().also { cards ->
                cards[0] = cards[0].copy(requiresEnemyTarget = false, requiresAllyTarget = true)
            }
        )
        assertTrue(CompetitiveSystems.validateBattleState(malformedDrawCard).isNotEmpty())
        assertEquals(malformedDrawCard, CardBattleEngine.endTurn(malformedDrawCard))
    }

    @Test
    fun battleFinishedFlagMustMatchKnockoutState() {
        val official = CardCatalog.starterDecks.getValue("agresion")
        val allies = listOf(
            CardUnit("a1", "Aliada 1", 100), CardUnit("a2", "Aliada 2", 100), CardUnit("a3", "Aliada 3", 100)
        )
        val enemies = listOf(
            CardUnit("e1", "Rival 1", 100), CardUnit("e2", "Rival 2", 100), CardUnit("e3", "Rival 3", 100)
        )
        val state = CardBattleEngine.startCompetitiveBattle(official, allies, enemies)!!
        val falseFinished = state.copy(finished = true)
        assertTrue(CompetitiveSystems.validateBattleState(falseFinished, competitive = true).isNotEmpty())
        assertEquals(falseFinished, CardBattleEngine.endTurn(falseFinished))

        val hiddenKnockout = state.copy(
            enemies = state.enemies.map { unit -> unit.copy(health = 0) },
            finished = false
        )
        assertTrue(CompetitiveSystems.validateBattleState(hiddenKnockout, competitive = true).isNotEmpty())
        assertEquals(hiddenKnockout, CardBattleEngine.endTurn(hiddenKnockout))

        val legitimateFinished = hiddenKnockout.copy(finished = true)
        assertTrue(CompetitiveSystems.validateBattleState(legitimateFinished, competitive = true).isEmpty())
        assertEquals(legitimateFinished, CardBattleEngine.endTurn(legitimateFinished))
    }

    @Test
    fun competitiveFlagPersistsAndRejectsTamperedCardsOnEveryAction() {
        val official = CardCatalog.starterDecks.getValue("agresion")
        val allies = listOf(
            CardUnit("a1", "Aliada 1", 100), CardUnit("a2", "Aliada 2", 100), CardUnit("a3", "Aliada 3", 100)
        )
        val enemies = listOf(
            CardUnit("e1", "Rival 1", 100), CardUnit("e2", "Rival 2", 100), CardUnit("e3", "Rival 3", 100)
        )
        val state = CardBattleEngine.startCompetitiveBattle(official, allies, enemies)!!
        assertTrue(state.competitive)

        val forged = state.copy(
            hand = state.hand.drop(1) + state.hand.first().copy(value = state.hand.first().value + 500)
        )
        assertFalse(CardBattleEngine.playCard(forged, forged.hand.last().id, "e1").accepted)
        assertEquals(forged, CardBattleEngine.endTurn(forged))

        val validNextTurn = CardBattleEngine.endTurn(state)
        assertTrue(validNextTurn.competitive)
        assertTrue(CompetitiveSystems.validateBattleState(validNextTurn, competitive = validNextTurn.competitive).isEmpty())
    }

}
