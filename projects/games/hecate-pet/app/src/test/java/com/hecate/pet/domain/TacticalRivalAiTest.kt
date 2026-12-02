package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TacticalRivalAiTest {
    @Test fun choosesAffordableCardAndLivingTarget() {
        val deck = TacticalCardCatalog.cards.filter { it.rarity != TacticalRarity.LEGENDARY }.take(10).flatMap { listOf(it.id, it.id) }
        val state = TacticalCardEngine.createBattle(
            List(3) { TacticalFighter(30) }, List(3) { TacticalFighter(30) }, deck
        )
        val decision = TacticalRivalAi.choose(state, TacticalCardCatalog.byId)
        assertNotNull(decision)
        val card = TacticalCardCatalog.byId.getValue(decision!!.cardId)
        assertEquals(true, card.energyCost <= state.energy)
        val targets = if (card.target == TacticalTarget.ALLY) state.allies else state.enemies
        assertEquals(false, targets[decision.targetIndex].isDefeated)
    }

    @Test fun automatedTurnConsumesCardsAndUpdatesBattle() {
        val attack = TacticalCardCatalog.cards.first { it.effect == TacticalEffect.DAMAGE && it.energyCost <= 3 }
        val state = TacticalBattleState(
            allies = List(3) { TacticalFighter(30) },
            enemies = List(3) { TacticalFighter(30) },
            energy = 3,
            hand = listOf(attack.id, attack.id),
            drawPile = listOf(attack.id)
        )
        val next = TacticalRivalAi.playTurn(state, TacticalCardCatalog.byId, maxActions = 1)
        assertEquals(26, next.enemies.first().health)
        assertEquals(2, next.hand.size)
        assertEquals(2, next.turn)
    }

    @Test fun allyCardsTargetRivalsOwnTeam() {
        val heal = TacticalCardCatalog.cards.first { it.effect == TacticalEffect.HEAL }
        val state = TacticalBattleState(
            allies = listOf(TacticalFighter(30, 8), TacticalFighter(30), TacticalFighter(30)),
            enemies = List(3) { TacticalFighter(30) },
            energy = 3,
            hand = listOf(heal.id)
        )
        val decision = TacticalRivalAi.choose(state, TacticalCardCatalog.byId)
        assertNotNull(decision)
        assertEquals(0, decision!!.targetIndex)
    }

    @Test fun rivalDoesNotWasteHealOnFullHealthTeam() {
        val heal = TacticalCardCatalog.cards.first { it.effect == TacticalEffect.HEAL }
        val state = TacticalBattleState(
            allies = List(3) { TacticalFighter(30) },
            enemies = List(3) { TacticalFighter(30) },
            energy = 6,
            hand = listOf(heal.id)
        )
        assertNull(TacticalRivalAi.choose(state, TacticalCardCatalog.byId))
    }

    @Test fun rivalDoesNotChooseActionsAfterBattleEnds() {
        val attack = TacticalCardCatalog.cards.first { it.effect == TacticalEffect.DAMAGE }
        val finished = TacticalBattleState(
            allies = List(3) { TacticalFighter(30) },
            enemies = List(3) { TacticalFighter(30, 0) },
            energy = 6,
            hand = listOf(attack.id)
        )
        assertNull(TacticalRivalAi.choose(finished, TacticalCardCatalog.byId))
    }

    @Test fun malformedRegistryEntryIsIgnoredSafely() {
        val attack = TacticalCardCatalog.cards.first { it.effect == TacticalEffect.DAMAGE }
        val state = TacticalBattleState(
            allies = List(3) { TacticalFighter(30) },
            enemies = List(3) { TacticalFighter(30) },
            energy = 6,
            hand = listOf(attack.id)
        )
        assertNull(TacticalRivalAi.choose(state, mapOf(attack.id to attack.copy(id = "wrong_id"))))
    }

    @Test fun returnsNullWhenNoCardCanBePlayed() {
        val card = TacticalCardCatalog.cards.first { it.energyCost == 1 }
        val state = TacticalBattleState(
            allies = List(3) { TacticalFighter(30) },
            enemies = List(3) { TacticalFighter(30) },
            energy = 0,
            hand = listOf(card.id)
        )
        assertNull(TacticalRivalAi.choose(state, TacticalCardCatalog.byId))
    }
}
