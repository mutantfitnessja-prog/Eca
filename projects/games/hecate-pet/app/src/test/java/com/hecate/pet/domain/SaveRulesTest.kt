package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveRulesTest {
    @Test
    fun unknownCreatureIdsAreDiscarded() {
        val result = SaveRules.sanitizeOwnedCreatureIds(setOf("umbra-wolf", "hacked-creature"))
        assertEquals(setOf("umbra-wolf"), result)
    }

    @Test
    fun emptyOrInvalidCollectionRestoresStarterTeam() {
        assertEquals(6, SaveRules.sanitizeOwnedCreatureIds(emptySet()).size)
        assertTrue(SaveRules.sanitizeOwnedCreatureIds(setOf("unknown")).contains("umbra-wolf"))
    }

    @Test
    fun inventoryRemovesBlankKeysAndZeroStacksAndCapsQuantities() {
        val result = SaveRules.sanitizeInventory(
            mapOf(" " to 5, "empty" to 0, "negative" to -2, "ancient-seed" to Int.MAX_VALUE)
        )
        assertFalse(result.containsKey(" "))
        assertFalse(result.containsKey("empty"))
        assertFalse(result.containsKey("negative"))
        assertEquals(SaveRules.MAX_ITEM_STACK, result["ancient-seed"])
    }

    @Test
    fun experienceIsClampedBelowNextLevelAndClearedAtMaximumLevel() {
        val belowCap = SaveRules.sanitizeProgress(PlayerProgress(level = 1, experience = Int.MAX_VALUE))
        assertEquals(124, belowCap.experience)
        val maxLevel = SaveRules.sanitizeProgress(PlayerProgress(level = Progression.MAX_LEVEL, experience = 5000))
        assertEquals(0, maxLevel.experience)
    }

    @Test
    fun progressIsClampedToValidGameBounds() {
        val result = SaveRules.sanitizeProgress(
            PlayerProgress(level = 999, experience = -5, pvpPoints = -10)
        )
        assertEquals(Progression.MAX_LEVEL, result.level)
        assertEquals(0, result.experience)
        assertEquals(0, result.pvpPoints)
    }
}
