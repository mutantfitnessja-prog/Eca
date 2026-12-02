package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class EvolutionRulesTest {
    private val source = StarterCatalog.creatures.first { it.id == "dusk-wolf" }
    private val owned = setOf("dusk-wolf")
    private fun ready() = PlayerProgress(
        level = source.evolutionLevel!!,
        pvpPoints = source.evolutionPvpPoints,
        inventory = mapOf(source.evolutionItem!! to 2)
    )

    @Test fun evolvesDarkWolfAndConsumesExactCosts() {
        val result = EvolutionRules.evolve(ready(), owned, source.id)!!
        assertEquals("dusk-direwolf", result.evolvedCreature.id)
        assertEquals(setOf("dusk-direwolf"), result.ownedCreatureIds)
        assertEquals(0, result.progress.pvpPoints)
        assertEquals(1, result.progress.inventory[source.evolutionItem!!])
    }

    @Test fun rejectsMissingOwnershipTargetAlreadyOwnedAndUnknownCreature() {
        assertNull(EvolutionRules.evolve(ready(), emptySet(), source.id))
        assertNull(EvolutionRules.evolve(ready(), owned + "dusk-direwolf", source.id))
        assertNull(EvolutionRules.evolve(ready(), owned, "not-a-creature"))
    }

    @Test fun rejectsInsufficientLevelPointsOrMaterialWithoutChangingInput() {
        val noLevel = ready().copy(level = source.evolutionLevel!! - 1)
        val noPoints = ready().copy(pvpPoints = source.evolutionPvpPoints - 1)
        val noItem = ready().copy(inventory = emptyMap())
        assertNull(EvolutionRules.evolve(noLevel, owned, source.id))
        assertNull(EvolutionRules.evolve(noPoints, owned, source.id))
        assertNull(EvolutionRules.evolve(noItem, owned, source.id))
        assertEquals(2, ready().inventory[source.evolutionItem!!])
    }

    @Test fun rejectsMalformedOwnedIdsAndNeverCreatesNegativeBalances() {
        assertNull(EvolutionRules.evolve(ready(), owned + "forged-id", source.id))
        val result = EvolutionRules.evolve(ready(), owned, source.id)!!
        assertTrue(result.progress.pvpPoints >= 0)
        assertTrue(result.progress.inventory.values.all { it > 0 })
    }

    @Test fun everyCatalogEvolutionHasValidRequirements() {
        StarterCatalog.creatures.filter { it.evolutionId != null }.forEach {
            assertTrue(it.evolutionLevel != null && it.evolutionLevel in 1..Progression.MAX_LEVEL)
            assertTrue(!it.evolutionItem.isNullOrBlank())
            assertTrue(it.evolutionPvpPoints >= 0)
        }
    }
}
