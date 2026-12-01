package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun rejectsInvalidFragmentCostAndLevelRequirement() {
        val progress = PlayerProgress(level = 100)
        assertNull(CreatureRecruitmentRules.recruit(progress, emptySet(), creature, 0))
        assertNull(CreatureRecruitmentRules.recruit(progress, emptySet(), creature, 1, 0))
    }
}
