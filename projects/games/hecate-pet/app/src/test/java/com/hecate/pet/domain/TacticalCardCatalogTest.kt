package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalCardCatalogTest {
    @Test fun catalogueContainsFortyUniqueCardsInApprovedFamilies() {
        val cards = TacticalCardCatalog.cards
        assertEquals(40, cards.size)
        assertEquals(40, cards.map { it.id }.toSet().size)
        assertEquals(10, cards.count { it.family == TacticalCardFamily.ASSAULT })
        assertEquals(10, cards.count { it.family == TacticalCardFamily.GUARD })
        assertEquals(8, cards.count { it.family == TacticalCardFamily.BOND })
        assertEquals(8, cards.count { it.family == TacticalCardFamily.RITUAL })
        assertEquals(4, cards.count { it.family == TacticalCardFamily.RELIC })
    }

    @Test fun everyCardHasValidRulesAndKnownAffinity() {
        val affinities = setOf("sombra", "luna", "fuego", "hielo", "naturaleza", "tormenta")
        TacticalCardCatalog.cards.forEach { card ->
            assertTrue(card.id.isNotBlank())
            assertTrue(card.name.isNotBlank())
            assertTrue(card.affinity in affinities)
            assertTrue(card.energyCost in 0..6)
            assertTrue(card.power > 0)
        }
    }

    @Test fun allCardsUseOneOfSixApprovedAffinities() {
        assertEquals(TacticalCardCatalog.allowedAffinities, TacticalCardCatalog.cards.map { it.affinity }.toSet())
    }

    @Test fun cardCostsAndPowerStayInsideBalanceLimits() {
        TacticalCardCatalog.cards.forEach { card ->
            assertTrue(card.energyCost in 0..TacticalCardEngine.MAX_ENERGY)
            assertTrue(card.power in 1..15)
            assertTrue(card.balanceVersion >= 1)
        }
    }

    @Test fun offensiveAndSupportEffectsUseCorrectTargetSide() {
        TacticalCardCatalog.cards.forEach { card ->
            when (card.effect) {
                TacticalEffect.DAMAGE, TacticalEffect.PIERCING_DAMAGE ->
                    assertEquals(TacticalTarget.ENEMY, card.target)
                TacticalEffect.SHIELD, TacticalEffect.HEAL ->
                    assertEquals(TacticalTarget.ALLY, card.target)
            }
        }
    }

    @Test fun registryMapsEveryStableIdToItsCard() {
        TacticalCardCatalog.cards.forEach { card ->
            assertEquals(card, TacticalCardCatalog.byId[card.id])
        }
    }
}
