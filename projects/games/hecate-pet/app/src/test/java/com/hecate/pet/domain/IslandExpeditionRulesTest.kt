package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandExpeditionRulesTest {
    @Test
    fun unlockedExpeditionGrantsExperienceAndFragmentForUnownedCreature() {
        val island = StarterCatalog.islands.first { it.id == "veil" }
        val owned = setOf("umbra-wolf")
        val result = IslandExpeditionRules.explore(island, 1, PlayerProgress(), owned, rarityRoll = 0, creatureRoll = 0)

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
    fun expeditionRejectsForgedIslandAndInvalidPlayerLevel() {
        val island = StarterCatalog.islands.first { it.id == "ashes" }
        val forged = island.copy(unlockLevel = 1)
        assertNull(IslandExpeditionRules.explore(forged, 1, PlayerProgress(level = 100), emptySet(),
            rarityRoll = 0, creatureRoll = 0))
        assertNull(IslandExpeditionRules.explore(island, 101, PlayerProgress(level = 100), emptySet(),
            rarityRoll = 0, creatureRoll = 0))
    }

    @Test
    fun expeditionRejectsLevelThatDoesNotMatchSavedProgress() {
        val island = StarterCatalog.islands.first { it.id == "veil" }
        assertNull(IslandExpeditionRules.explore(
            island, 100, PlayerProgress(level = 1), emptySet(), rarityRoll = 0, creatureRoll = 0
        ))
    }

    @Test
    fun expeditionSanitizesInventoryBeforeGrantingFragments() {
        val island = StarterCatalog.islands.first { it.id == "veil" }
        val target = StarterCatalog.creatures.filter { it.element == Element.SHADOW && it.rarity == "Común" }
            .sortedBy { it.id }.first()
        val key = CreatureRecruitmentRules.fragmentKey(target.id)
        val owned = StarterCatalog.creatures.filter { it.element == Element.SHADOW && it.id != target.id }
            .map { it.id }.toSet()
        val result = IslandExpeditionRules.explore(island, 1,
            PlayerProgress(inventory = mapOf(key to -50)), owned, rarityRoll = 0, creatureRoll = 0)
        requireNotNull(result)
        assertEquals(1, result.progress.inventory[key])
    }

    @Test
    fun expeditionDoesNotAwardFragmentsForAlreadyOwnedCreatures() {
        val island = StarterCatalog.islands.first { it.id == "veil" }
        val allShadow = StarterCatalog.creatures.filter { it.element == Element.SHADOW }.map { it.id }.toSet()
        assertNull(IslandExpeditionRules.explore(island, 1, PlayerProgress(), allShadow))
    }

    @Test
    fun expeditionRejectsForgedOwnedCreatureIdentifiers() {
        val island = StarterCatalog.islands.first { it.id == "veil" }
        assertNull(IslandExpeditionRules.explore(
            island, 1, PlayerProgress(), setOf("umbra-wolf", "forged-creature"),
            rarityRoll = 0, creatureRoll = 0
        ))
    }

    @Test
    fun expeditionRejectsFragmentWhenStackIsAlreadyFull() {
        val island = StarterCatalog.islands.first { it.id == "veil" }
        val target = StarterCatalog.creatures.filter {
            it.element == Element.SHADOW && it.rarity == "Común"
        }.sortedBy { it.id }.first()
        val key = CreatureRecruitmentRules.fragmentKey(target.id)
        val owned = StarterCatalog.creatures.filter {
            it.element == Element.SHADOW && it.id != target.id
        }.map { it.id }.toSet()
        val result = IslandExpeditionRules.explore(
            island, 1, PlayerProgress(inventory = mapOf(key to SaveRules.MAX_ITEM_STACK)),
            owned, rarityRoll = 0, creatureRoll = 0
        )
        assertNull(result)
    }
}
