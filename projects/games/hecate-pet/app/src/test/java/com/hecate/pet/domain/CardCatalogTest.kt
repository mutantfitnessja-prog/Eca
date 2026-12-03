package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardCatalogTest {
    @Test
    fun catalogContainsNinetyStableUniqueCardsInApprovedFamilies() {
        assertEquals(90, CardCatalog.all.size)
        assertEquals(90, CardCatalog.all.map { it.id }.distinct().size)
        assertEquals(20, CardCatalog.all.count { it.family == CardFamily.ASSAULT })
        assertEquals(20, CardCatalog.all.count { it.family == CardFamily.GUARD })
        assertEquals(18, CardCatalog.all.count { it.family == CardFamily.BOND })
        assertEquals(18, CardCatalog.all.count { it.family == CardFamily.RITUAL })
        assertEquals(14, CardCatalog.all.count { it.family == CardFamily.RELIC })
    }

    @Test
    fun starterDecksExposeCardsFromEveryExpansionRange() {
        val includedIds = CardCatalog.starterDecks.values.flatten().map { it.id }.toSet()
        assertTrue("La expansión de asalto debe aparecer en los mazos.", "as-020" in includedIds)
        assertTrue("La expansión de guardia debe aparecer en los mazos.", "gu-020" in includedIds)
        assertTrue("La expansión de vínculo debe aparecer en los mazos.", "vi-018" in includedIds)
        assertTrue("La expansión de ritual debe aparecer en los mazos.", "ri-018" in includedIds)
        assertTrue("La expansión de reliquias debe aparecer en los mazos.", "re-014" in includedIds)
    }

    @Test
    fun everyCardHasValidRulesAndTargeting() {
        assertTrue(CardBattleEngine.validateDeck(CardCatalog.all.take(20)).isEmpty())
        CardCatalog.all.forEach { card ->
            assertTrue(card.id.isNotBlank())
            assertTrue(card.name.isNotBlank())
            assertTrue(card.description.isNotBlank())
            assertTrue(card.energyCost in 0..6)
            assertTrue(card.value >= 0)
            when (card.effect) {
                CardEffect.DAMAGE, CardEffect.POISON -> {
                    assertTrue(card.requiresEnemyTarget)
                    assertTrue(!card.requiresAllyTarget)
                }
                CardEffect.SHIELD, CardEffect.HEAL -> {
                    assertTrue(card.requiresAllyTarget)
                    assertTrue(!card.requiresEnemyTarget)
                }
                CardEffect.DRAW, CardEffect.ENERGY -> {
                    assertTrue(!card.requiresAllyTarget && !card.requiresEnemyTarget)
                }
            }
        }
    }

    @Test
    fun fourStarterDecksAreCompleteAndPassDeckValidation() {
        assertEquals(setOf("agresion", "control", "defensa", "sinergia"), CardCatalog.starterDecks.keys)
        CardCatalog.starterDecks.values.forEach { deck ->
            assertEquals(CardBattleEngine.DECK_SIZE, deck.size)
            assertTrue(CardBattleEngine.validateDeck(deck).isEmpty())
            assertEquals(deck.size, deck.map { it.id }.distinct().size)
        }
    }
}
