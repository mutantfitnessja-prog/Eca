package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandExpeditionRulesTest {
    @Test
    fun unlockedExpeditionGrantsExperienceAndFragmentForUnownedCreature() {
        val island = StarterCatalog.islands.first { it.id == "veil" }
        val owned = setOf("umbra-wolf")
        val result = IslandExpeditionRules.explore(island, 1, PlayerProgress(), owned)

        requireNotNull(result)
        val target = StarterCatalog.creatures.first { it.id == result.targetCreatureId }
        assertEquals(Element.SHADOW, target.element)
        assertEquals(1, result.fragmentsGranted)
        assertEquals(1, result.progress.inventory[CreatureRecruitmentRules.fragmentKey(target.id)])
        assertEquals(20, result.progress.experience)
    }

    @Test
    fun expeditionRejectsLockedOrUnknownIsland() {
        val locked = StarterCatalog.islands.first { it.id == "ashes" }
        assertNull(IslandExpeditionRules.explore(locked, 1, PlayerProgress(), emptySet()))
        assertNull(IslandExpeditionRules.explore(
            Island("unknown", "Desconocida", "", 1), 10, PlayerProgress(level = 10), emptySet()
        ))
    }

    @Test
    fun expeditionDoesNotAwardFragmentsForAlreadyOwnedCreatures() {
        val island = StarterCatalog.islands.first { it.id == "veil" }
        val allShadow = StarterCatalog.creatures.filter { it.element == Element.SHADOW }.map { it.id }.toSet()
        assertNull(IslandExpeditionRules.explore(island, 1, PlayerProgress(), allShadow))
    }

    @Test
    fun expeditionHonorsFragmentStackLimit() {
        val island = StarterCatalog.islands.first { it.id == "veil" }
        val target = StarterCatalog.creatures.first { it.element == Element.SHADOW && it.id != "umbra-wolf" }
        val key = CreatureRecruitmentRules.fragmentKey(target.id)
        val result = IslandExpeditionRules.explore(
            island, 1, PlayerProgress(inventory = mapOf(key to SaveRules.MAX_ITEM_STACK)),
            setOf("umbra-wolf")
        )
        requireNotNull(result)
        assertEquals(SaveRules.MAX_ITEM_STACK, result.progress.inventory[key])
    }
}
