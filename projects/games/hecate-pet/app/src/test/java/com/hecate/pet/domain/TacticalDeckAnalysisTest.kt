package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalDeckAnalysisTest {
    @Test fun summarizesDeckCurveAndFamilies() {
        val cards = TacticalCardCatalog.cards.filter { it.rarity != TacticalRarity.LEGENDARY }.take(20)
        val deck = cards.flatMap { listOf(it.id, it.id) }
        val summary = TacticalDeckAnalysis.summarize(deck, TacticalCardCatalog.byId)
        assertEquals(40, summary.totalCards)
        assertEquals(18, summary.assault)
        assertEquals(18, summary.guard)
        assertEquals(4, summary.bond)
        assertEquals(0, summary.legendary)
        assertTrue(summary.averageCost > 0.0)
    }

    @Test fun emptyDeckHasZeroAverageCost() {
        assertEquals(0.0, TacticalDeckAnalysis.summarize(emptyList(), TacticalCardCatalog.byId).averageCost, 0.0)
    }
}
