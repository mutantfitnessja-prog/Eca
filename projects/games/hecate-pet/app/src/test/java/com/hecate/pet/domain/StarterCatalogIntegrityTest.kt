package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterCatalogIntegrityTest {
    @Test
    fun catalogContainsExactlyOneHundredUniqueCreatures() {
        assertEquals(100, StarterCatalog.creatures.size)
        assertEquals(100, StarterCatalog.creatures.map { it.id }.toSet().size)
    }

    @Test
    fun everyEvolutionTargetExistsAndSharesTheCatalog() {
        val ids = StarterCatalog.creatures.map { it.id }.toSet()
        StarterCatalog.creatures.filter { it.evolutionTargetId != null }.forEach {
            assertTrue("Missing evolution target for ${it.id}", it.evolutionTargetId in ids)
        }
    }
}
