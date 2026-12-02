package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalDeckRulesTest {
    private val common = TacticalCardCatalog.cards.first { it.rarity == TacticalRarity.COMMON }
    private val legendary = TacticalCardCatalog.cards.first { it.rarity == TacticalRarity.LEGENDARY }

    @Test fun nonLegendaryCardsAllowTwoCopies() {
        var deck = emptyList<String>()
        deck = TacticalDeckRules.add(deck, common)!!
        deck = TacticalDeckRules.add(deck, common)!!
        assertFalse(TacticalDeckRules.canAdd(deck, common))
        assertEquals(2, TacticalDeckRules.count(deck, common.id))
    }

    @Test fun legendaryCardsAllowOnlyOneCopy() {
        val once = TacticalDeckRules.add(emptyList(), legendary)!!
        assertFalse(TacticalDeckRules.canAdd(once, legendary))
    }

    @Test fun deckCannotExceedTwentyCards() {
        val deck = buildList {
            TacticalCardCatalog.cards.filter { it.rarity != TacticalRarity.LEGENDARY }
                .forEach { card -> repeat(2) { if (size < 20) add(card.id) } }
        }
        assertEquals(20, deck.size)
        assertFalse(TacticalDeckRules.canAdd(deck, common))
    }

    @Test fun removeDeletesOnlyOneCopy() {
        val deck = listOf(common.id, common.id, legendary.id)
        val result = TacticalDeckRules.remove(deck, common.id)
        assertNotNull(result)
        assertEquals(listOf(common.id, legendary.id), result)
        assertNull(TacticalDeckRules.remove(emptyList(), common.id))
    }

    @Test fun cardModelRejectsBlankCardIdBeforeDeckEditing() {
        var rejected = false
        try {
            common.copy(id = " ")
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test fun addingCardRejectsDeckWithBlankLegacyId() {
        assertFalse(TacticalDeckRules.canAdd(listOf(""), common))
        assertNull(TacticalDeckRules.remove(listOf(common.id), " "))
    }

    @Test fun fullDeckValidationAcceptsTwentyOwnedLegalCards() {
        val deck = TacticalCardCatalog.cards
            .filter { it.rarity != TacticalRarity.LEGENDARY }
            .take(10)
            .flatMap { listOf(it.id, it.id) }
        assertEquals(20, deck.size)
        assertNull(TacticalDeckRules.validationMessage(deck, TacticalCardCatalog.byId.keys, TacticalCardCatalog.byId))
    }
}
