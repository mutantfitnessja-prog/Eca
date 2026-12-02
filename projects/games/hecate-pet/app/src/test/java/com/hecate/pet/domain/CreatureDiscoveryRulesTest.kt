package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatureDiscoveryRulesTest {
    @Test
    fun rarityOddsCoverAllHundredRolls() {
        assertEquals("Común", CreatureDiscoveryRules.rarityFor(0))
        assertEquals("Común", CreatureDiscoveryRules.rarityFor(59))
        assertEquals("Rara", CreatureDiscoveryRules.rarityFor(60))
        assertEquals("Rara", CreatureDiscoveryRules.rarityFor(87))
        assertEquals("Épica", CreatureDiscoveryRules.rarityFor(88))
        assertEquals("Épica", CreatureDiscoveryRules.rarityFor(97))
        assertEquals("Legendaria", CreatureDiscoveryRules.rarityFor(98))
        assertEquals("Legendaria", CreatureDiscoveryRules.rarityFor(99))
        assertNull(CreatureDiscoveryRules.rarityFor(100))
    }

    @Test
    fun discoveryReturnsAnUnownedCreatureFromTheIslandAffinity() {
        val found = CreatureDiscoveryRules.discover(
            islandId = "ashes",
            playerLevel = 15,
            ownedCreatureIds = emptySet(),
            rarityRoll = 10,
            creatureRoll = 0
        )
        assertNotNull(found)
        assertEquals(Element.FIRE, found!!.creature.element)
        assertEquals("Común", found.rarity)
        assertTrue(found.creature.evolutionId != null)
    }

    @Test
    fun discoveryRejectsLockedUnknownAndInvalidRequests() {
        assertNull(CreatureDiscoveryRules.discover("ashes", 14, emptySet(), 0, 0))
        assertNull(CreatureDiscoveryRules.discover("unknown", 100, emptySet(), 0, 0))
        assertNull(CreatureDiscoveryRules.discover("veil", 1, emptySet(), 100, 0))
        assertNull(CreatureDiscoveryRules.discover("veil", 1, emptySet(), 0, -1))
    }

    @Test
    fun ownedCreaturesAreNeverDiscoveredAgain() {
        val allShadowCommons = StarterCatalog.creatures
            .filter { it.element == Element.SHADOW && it.evolutionId != null && it.rarity == "Común" }
            .map { it.id }
            .toSet()
        assertNull(CreatureDiscoveryRules.discover("veil", 1, allShadowCommons, 0, 0))
    }

    @Test
    fun discoveryRejectsForgedOwnedCreatureIdentifiers() {
        assertNull(CreatureDiscoveryRules.discover(
            "veil", 1, setOf("umbra-wolf", "not-in-catalog"), 0, 0
        ))
    }

    @Test
    fun evolvedFormsAreNotDirectDiscoveryRewards() {
        val found = CreatureDiscoveryRules.discover("thunder", 70, emptySet(), 10, 0)
        assertNotNull(found)
        assertTrue(found!!.creature.evolutionId != null)
    }
}
