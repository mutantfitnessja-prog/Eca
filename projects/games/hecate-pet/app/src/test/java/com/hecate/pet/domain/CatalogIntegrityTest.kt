package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogIntegrityTest {
    @Test
    fun creatureIdsAreUniqueAndCatalogHasExpandedRoster() {
        val creatures = StarterCatalog.creatures
        assertTrue("El bestiario debe contener al menos 60 criaturas.", creatures.size >= 60)
        assertEquals(creatures.size, creatures.map { it.id }.distinct().size)
    }

    @Test
    fun everyEvolutionTargetExistsAndUsesAnItem() {
        val byId = StarterCatalog.creatures.associateBy { it.id }
        StarterCatalog.creatures.filter { it.evolutionId != null }.forEach { creature ->
            assertNotNull("Falta evolución para ${creature.name}", byId[creature.evolutionId])
            assertNotNull("Falta material para ${creature.name}", creature.evolutionItem)
            assertTrue((creature.evolutionLevel ?: 0) > 0)
            assertTrue(creature.evolutionPvpPoints >= 0)
        }
    }

    @Test
    fun everyCreatureHasValidIdentityPowerAndRarity() {
        val allowedRarities = setOf("Común", "Rara", "Épica", "Legendaria")
        StarterCatalog.creatures.forEach { creature ->
            assertTrue(creature.id.isNotBlank())
            assertTrue(creature.name.isNotBlank())
            assertTrue(creature.basePower > 0)
            assertTrue("Rareza inválida: ${creature.rarity}", creature.rarity in allowedRarities)
        }
    }

    @Test
    fun everyCreatureElementHasCatalogRepresentation() {
        assertEquals(Element.values().toSet(), StarterCatalog.creatures.map { it.element }.toSet())
    }

    @Test
    fun everyIslandHasValidUnlockLevel() {
        assertTrue(StarterCatalog.islands.isNotEmpty())
        StarterCatalog.islands.forEach {
            assertTrue(it.unlockLevel in 1..Progression.MAX_LEVEL)
            assertTrue(it.recommendedLevel in 1..Progression.MAX_LEVEL)
        }
    }
}
