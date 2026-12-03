package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogIntegrityTest {
    @Test
    fun creatureIdsAreUniqueAndCatalogHasExpandedRoster() {
        val creatures = StarterCatalog.creatures
        assertEquals("El catálogo actual debe conservar las 150 criaturas diseñadas.", 150, creatures.size)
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
    fun evolutionFamiliesHaveUniqueTargetsAndNoSelfEvolution() {
        val evolutions = StarterCatalog.creatures.filter { it.evolutionId != null }
        val targets = evolutions.mapNotNull { it.evolutionId }
        assertEquals("Cada forma evolucionada debe tener un único origen.", targets.size, targets.distinct().size)
        evolutions.forEach { creature ->
            assertTrue("Una criatura no puede evolucionar hacia sí misma.", creature.id != creature.evolutionId)
            assertTrue("La evolución debe pertenecer a la misma afinidad.",
                StarterCatalog.creatures.first { it.id == creature.evolutionId }.element == creature.element)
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
