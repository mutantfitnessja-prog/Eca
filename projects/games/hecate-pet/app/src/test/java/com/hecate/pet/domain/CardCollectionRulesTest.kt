package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardCollectionRulesTest {
    @Test
    fun catalogSummaryCountsAllFamiliesRaritiesAndEffects() {
        val summary = CardCollectionRules.summarize(CardCatalog.all)
        assertEquals(90, summary.total)
        assertEquals(5, summary.familyCount)
        assertEquals(4, summary.rarityCount)
        assertEquals(20, summary.familyCounts[CardFamily.ASSAULT])
        assertEquals(20, summary.familyCounts[CardFamily.GUARD])
        assertEquals(18, summary.familyCounts[CardFamily.BOND])
        assertEquals(18, summary.familyCounts[CardFamily.RITUAL])
        assertEquals(14, summary.familyCounts[CardFamily.RELIC])
        assertEquals(6, summary.effectCounts.size)
        assertEquals(10, summary.legendaryCount)
        assertTrue(summary.averageEnergyCost in 0.0..6.0)
    }

    @Test
    fun officialCatalogHasNoDuplicateIdsOrNames() {
        assertTrue(CardCollectionRules.validateCatalog(CardCatalog.all).isEmpty())
    }

    @Test
    fun catalogValidationRejectsDuplicateIdsAndNames() {
        val first = CardCatalog.all.first()
        val invalid = listOf(first, first.copy(id = "different-id"))
        val errors = CardCollectionRules.validateCatalog(invalid)
        assertTrue(errors.any { it.contains("nombres") })
    }

    @Test
    fun catalogValidationRejectsBlankAndInvalidDefinitions() {
        val invalid = CardCatalog.all.take(1).map {
            it.copy(id = "", name = "", energyCost = 9, value = -1, description = "")
        }
        assertTrue(CardCollectionRules.validateCatalog(invalid).isNotEmpty())
    }

    @Test
    fun completionCountsOnlyOwnedIdsThatExistInCatalog() {
        val ids = CardCatalog.all.take(45).map { it.id }.toSet() + "not-in-catalog"
        assertEquals(50, CardCollectionRules.completionPercent(ids))
        assertEquals(0, CardCollectionRules.completionPercent(emptySet()))
        assertEquals(100, CardCollectionRules.completionPercent(CardCatalog.all.map { it.id }.toSet()))
    }

    @Test
    fun emptyCatalogSummaryIsSafe() {
        val summary = CardCollectionRules.summarize(emptyList())
        assertEquals(0, summary.total)
        assertEquals(0.0, summary.averageEnergyCost, 0.0)
        assertEquals(0, summary.legendaryCount)
    }
}
