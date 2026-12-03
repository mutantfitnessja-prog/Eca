package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterCatalogIntegrityTest {
    @Test
    fun catalogContainsOneHundredFiftyUniqueCreatures() {
        assertEquals(150, StarterCatalog.creatures.size)
        assertEquals(150, StarterCatalog.creatures.map { it.id }.toSet().size)
    }

    @Test
    fun everyEvolutionTargetExistsAndSharesTheCatalog() {
        val ids = StarterCatalog.creatures.map { it.id }.toSet()
        StarterCatalog.creatures.filter { it.evolutionId != null }.forEach {
            assertTrue("Missing evolution target for ${it.id}", it.evolutionId in ids)
        }
    }
}
