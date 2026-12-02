package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TacticalDeckAnalysisTest {
    @Test fun summarizesDeckCurveAndFamilies() {
        val cards = TacticalCardCatalog.cards.filter { it.rarity != TacticalRarity.LEGENDARY }.take(10)
        val deck = cards.flatMap { listOf(it.id, it.id) }
        val summary = TacticalDeckAnalysis.summarize(deck, TacticalCardCatalog.byId)
        assertEquals(20, summary.totalCards)
        assertEquals(10, summary.assault)
        assertEquals(10, summary.guard)
        assertEquals(0, summary.legendary)
        assert(summary.averageCost > 0.0)
    }

    @Test fun emptyDeckHasZeroAverageCost() {
        assertEquals(0.0, TacticalDeckAnalysis.summarize(emptyList(), TacticalCardCatalog.byId).averageCost, 0.0)
    }
}
