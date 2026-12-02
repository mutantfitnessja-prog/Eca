package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class CreatureRecruitmentRulesTest {
    private val creature = StarterCatalog.creatures.first { it.id == "grave-hare" }

    @Test
    fun recruitsCreatureAndConsumesExactlyRequiredFragments() {
        val key = CreatureRecruitmentRules.fragmentKey(creature.id)
        val progress = PlayerProgress(level = 18, inventory = mapOf(key to 5))
        val owned = setOf("umbra-wolf")

        val result = CreatureRecruitmentRules.recruit(progress, owned, creature, requiredLevel = 15)

        requireNotNull(result)
        assertEquals(setOf("umbra-wolf", creature.id), result.ownedCreatureIds)
        assertEquals(2, result.progress.inventory[key])
    }

    @Test
    fun rejectsRecruitmentWhenLevelOrFragmentsAreInsufficient() {
        val key = CreatureRecruitmentRules.fragmentKey(creature.id)
        val progress = PlayerProgress(level = 14, inventory = mapOf(key to 3))

        assertNull(CreatureRecruitmentRules.recruit(progress, emptySet(), creature, 15))
        assertNull(CreatureRecruitmentRules.recruit(
            progress.copy(level = 15, inventory = mapOf(key to 2)), emptySet(), creature, 15
        ))
    }

    @Test
    fun rejectsAlreadyOwnedOrUnknownCreatureWithoutChangingSave() {
        val key = CreatureRecruitmentRules.fragmentKey(creature.id)
        val progress = PlayerProgress(level = 20, inventory = mapOf(key to 3))

        assertNull(CreatureRecruitmentRules.recruit(progress, setOf(creature.id), creature, 1))
        val unknown = creature.copy(id = "not-in-catalog")
        assertNull(CreatureRecruitmentRules.recruit(progress, emptySet(), unknown, 1))
        assertEquals(3, progress.inventory[key])
    }

    @Test
    fun rejectsForgedCreatureWithModifiedRarityOrRecruitmentData() {
        val forged = creature.copy(rarity = if (creature.rarity == "Común") "Legendaria" else "Común")
        val key = CreatureRecruitmentRules.fragmentKey(creature.id)
        val progress = PlayerProgress(level = 100, inventory = mapOf(key to 999))
        assertNull(CreatureRecruitmentRules.recruit(progress, emptySet(), forged, requiredLevel = 1))
    }

    @Test
    fun rejectsInvalidFragmentCostAndLevelRequirement() {
        val progress = PlayerProgress(level = 100)
        assertNull(CreatureRecruitmentRules.recruit(progress, emptySet(), creature, 0))
        assertNull(CreatureRecruitmentRules.recruit(progress, emptySet(), creature, 1, 0))
    }

    @Test
    fun recruitmentRejectsUnknownOwnedIdsAndUsesSanitizedProgress() {
        val key = CreatureRecruitmentRules.fragmentKey(creature.id)
        val validProgress = PlayerProgress(level = 100, inventory = mapOf(key to 5))
        assertNull(CreatureRecruitmentRules.recruit(
            validProgress, setOf("forged-creature"), creature, requiredLevel = 1
        ))
        val corruptedInventory = PlayerProgress(level = 100, inventory = mapOf(key to Int.MAX_VALUE))
        val result = CreatureRecruitmentRules.recruit(
            corruptedInventory, emptySet(), creature, requiredLevel = 1
        )
        requireNotNull(result)
        assertEquals(SaveRules.MAX_ITEM_STACK - CreatureRecruitmentRules.fragmentCostFor(creature),
            result.progress.inventory[key])
    }

    @Test
    fun recruitmentCostsAndLevelGatesScaleWithRarity() {
        val common = StarterCatalog.creatures.first { it.rarity == "Común" }
        val rare = StarterCatalog.creatures.first { it.rarity == "Rara" }
        val epic = StarterCatalog.creatures.first { it.rarity == "Épica" }
        val legendary = StarterCatalog.creatures.first { it.rarity == "Legendaria" }

        assertEquals(3, CreatureRecruitmentRules.fragmentCostFor(common))
        assertEquals(5, CreatureRecruitmentRules.fragmentCostFor(rare))
        assertEquals(8, CreatureRecruitmentRules.fragmentCostFor(epic))
        assertEquals(12, CreatureRecruitmentRules.fragmentCostFor(legendary))

        assertEquals(1, CreatureRecruitmentRules.requiredLevelFor(common))
        assertEquals(10, CreatureRecruitmentRules.requiredLevelFor(rare))
        assertEquals(25, CreatureRecruitmentRules.requiredLevelFor(epic))
        assertEquals(45, CreatureRecruitmentRules.requiredLevelFor(legendary))
    }

    @Test
    fun rarityLevelGateIsEnforcedWhenRecruitingLegendaryCreature() {
        val legendary = StarterCatalog.creatures.first { it.rarity == "Legendaria" }
        val key = CreatureRecruitmentRules.fragmentKey(legendary.id)
        val progress = PlayerProgress(level = 44, inventory = mapOf(key to 12))

        assertNull(CreatureRecruitmentRules.recruit(
            progress, emptySet(), legendary,
            CreatureRecruitmentRules.requiredLevelFor(legendary)
        ))
        // El llamador no puede saltarse el nivel mínimo enviando un requisito menor.
        assertNull(CreatureRecruitmentRules.recruit(progress, emptySet(), legendary, requiredLevel = 1))
        // Tampoco puede reducir el coste de fragmentos de una criatura legendaria.
        val highLevel = PlayerProgress(level = 100, inventory = mapOf(key to 11))
        assertNull(CreatureRecruitmentRules.recruit(highLevel, emptySet(), legendary, requiredLevel = 1, fragmentCost = 1))
    }

    @Test
    fun recruitmentUsesSanitizedInventoryAndDoesNotCarryCorruptStacksForward() {
        val creature = StarterCatalog.creatures.first { it.id == "moon-raven" }
        val fragmentKey = CreatureRecruitmentRules.fragmentKey(creature.id)
        val progress = PlayerProgress(
            level = 10,
            inventory = mapOf(fragmentKey to CreatureRecruitmentRules.fragmentCostFor(creature),
                "forged-negative-stack" to -100, "zero-stack" to 0)
        )

        val result = CreatureRecruitmentRules.recruit(
            progress, setOf("umbra-wolf"), creature, requiredLevel = 1
        )

        requireNotNull(result)
        assertTrue(result.ownedCreatureIds.contains(creature.id))
        assertFalse(result.progress.inventory.containsKey("forged-negative-stack"))
        assertFalse(result.progress.inventory.containsKey("zero-stack"))
        assertFalse(result.progress.inventory.containsKey(fragmentKey))
    }
}
