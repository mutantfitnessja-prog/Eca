package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

/** Boundary regression coverage for level 100, save sanitization and evolution gates. */
class ProgressionSaveHardeningTest {
    @Test
    fun allNinetyNineLevelThresholdsAdvanceExactlyOnceAtTheBoundary() {
        for (level in 1 until Progression.MAX_LEVEL) {
            val required = Progression.experienceRequiredForNextLevel(level)!!
            val before = Progression.addExperience(PlayerProgress(level = level, experience = required - 1), 0)
            assertEquals("level $level before threshold", level, before.level)
            assertEquals(required - 1, before.experience)

            val after = Progression.addExperience(before, 1)
            assertEquals("level $level at threshold", level + 1, after.level)
            assertEquals(0, after.experience)
        }
    }

    @Test
    fun allEvolutionFamiliesEnforceLevelItemPointsAndCorrectTarget() {
        val byId = StarterCatalog.creatures.associateBy { it.id }
        val evolutions = StarterCatalog.creatures.filter { it.evolutionId != null }
        assertTrue(evolutions.isNotEmpty())
        evolutions.forEach { creature ->
            val target = byId[creature.evolutionId]!!
            val requiredLevel = creature.evolutionLevel!!
            val requiredItem = creature.evolutionItem!!
            val requiredPoints = creature.evolutionPvpPoints

            assertFalse("missing item: ${creature.id}",
                PlayerProgress(level = 100, pvpPoints = Int.MAX_VALUE).canEvolve(creature, target))
            assertFalse("level gate: ${creature.id}",
                PlayerProgress(level = (requiredLevel - 1).coerceAtLeast(1),
                    pvpPoints = requiredPoints, inventory = mapOf(requiredItem to 1))
                    .canEvolve(creature, target))
            assertFalse("PvP gate: ${creature.id}",
                PlayerProgress(level = requiredLevel, pvpPoints = (requiredPoints - 1).coerceAtLeast(0),
                    inventory = mapOf(requiredItem to 1)).canEvolve(creature, target))
            assertTrue("valid evolution: ${creature.id}",
                PlayerProgress(level = requiredLevel, pvpPoints = requiredPoints,
                    inventory = mapOf(requiredItem to 1)).canEvolve(creature, target))
        }
    }

    @Test
    fun saveSanitizationIsIdempotentAcrossExtremeProgressAndInventoryInputs() {
        val inputs = listOf(
            PlayerProgress(level = Int.MIN_VALUE, experience = Int.MIN_VALUE, pvpPoints = Int.MIN_VALUE,
                inventory = mapOf("coins" to Int.MIN_VALUE, "shard" to Int.MAX_VALUE)),
            PlayerProgress(level = 1, experience = Int.MAX_VALUE, pvpPoints = Int.MAX_VALUE,
                inventory = mapOf("coins" to 0, "shard" to 1)),
            PlayerProgress(level = 100, experience = Int.MAX_VALUE, pvpPoints = 0,
                inventory = mapOf(" " to 100, "coins" to 999999))
        )
        inputs.forEach { input ->
            val once = SaveRules.sanitizeProgress(input)
            val twice = SaveRules.sanitizeProgress(once)
            assertEquals(once, twice)
            assertTrue(once.level in 1..100)
            assertTrue(once.experience >= 0)
            assertTrue(once.pvpPoints >= 0)
            assertTrue(once.inventory.values.all { it in 1..SaveRules.MAX_ITEM_STACK })
            assertTrue(once.inventory.keys.none { it.isBlank() })
            if (once.level == 100) assertEquals(0, once.experience)
        }
    }

    @Test
    fun experienceGrantDoesNotRestoreCorruptedInventoryOrNegativePvpPoints() {
        val corrupted = PlayerProgress(
            level = 4,
            experience = 0,
            pvpPoints = -50,
            inventory = mapOf("coins" to Int.MAX_VALUE, " " to 100, "shard" to 0)
        )
        val updated = Progression.addExperience(corrupted, 10)
        assertEquals(4, updated.level)
        assertEquals(10, updated.experience)
        assertEquals(0, updated.pvpPoints)
        assertEquals(mapOf("coins" to SaveRules.MAX_ITEM_STACK), updated.inventory)
    }

    @Test
    fun everyExperienceThresholdIsPositiveAndMaximumLevelHasNoNextStep() {
        for (level in 1 until Progression.MAX_LEVEL) {
            val required = Progression.experienceRequiredForNextLevel(level)
            assertNotNull(required)
            assertTrue("level $level", required!! > 0)
        }
        assertNull(Progression.experienceRequiredForNextLevel(100))
        assertNull(Progression.experienceRequiredForNextLevel(0))
        assertNull(Progression.experienceRequiredForNextLevel(101))
    }

    @Test
    fun creatureOwnershipSanitizationNeverReturnsUnknownIds() {
        val known = StarterCatalog.creatures.map { it.id }.toSet()
        val inputs = listOf(
            emptySet(),
            setOf("not-a-creature"),
            setOf("umbra-wolf", "not-a-creature"),
            known + "forged-creature"
        )
        inputs.forEach { input ->
            val sanitized = SaveRules.sanitizeOwnedCreatureIds(input)
            assertTrue(sanitized.isNotEmpty())
            assertTrue(sanitized.all { it in known })
            assertEquals(sanitized, SaveRules.sanitizeOwnedCreatureIds(sanitized))
        }
    }
}
