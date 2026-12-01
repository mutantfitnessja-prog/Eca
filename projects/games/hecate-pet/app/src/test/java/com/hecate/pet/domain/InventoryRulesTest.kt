package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InventoryRulesTest {
    @Test
    fun evolutionConsumesExactlyOneMaterialAndRequiredPvpPoints() {
        val base = StarterCatalog.creatures.first { it.id == "umbra-wolf" }
        val evolved = StarterCatalog.creatures.first { it.id == "umbra-alpha" }
        val progress = PlayerProgress(
            level = 20,
            pvpPoints = 100,
            inventory = mapOf("colmillo-lunar" to 2)
        )

        val result = InventoryRules.evolve(progress, base, evolved)

        requireNotNull(result)
        assertEquals(20, result.level)
        assertEquals(20, result.pvpPoints)
        assertEquals(1, result.inventory["colmillo-lunar"])
    }

    @Test
    fun evolutionFailsWhenAnyRequirementIsMissing() {
        val base = StarterCatalog.creatures.first { it.id == "umbra-wolf" }
        val evolved = StarterCatalog.creatures.first { it.id == "umbra-alpha" }

        assertNull(InventoryRules.evolve(PlayerProgress(level = 19, pvpPoints = 100,
            inventory = mapOf("colmillo-lunar" to 1)), base, evolved))
        assertNull(InventoryRules.evolve(PlayerProgress(level = 20, pvpPoints = 79,
            inventory = mapOf("colmillo-lunar" to 1)), base, evolved))
        assertNull(InventoryRules.evolve(PlayerProgress(level = 20, pvpPoints = 100),
            base, evolved))
    }

    @Test
    fun testBundleDoesNotOverflowPvpPoints() {
        val result = InventoryRules.grantTestBundle(
            PlayerProgress(pvpPoints = Int.MAX_VALUE - 10)
        )

        assertEquals(Int.MAX_VALUE, result.pvpPoints)
    }
    @Test
    fun lunarAmuletCraftConsumesThreeCrystalsAndAddsOneAmulet() {
        val result = InventoryRules.craftLunarAmulet(
            PlayerProgress(inventory = mapOf("lunar-crystal" to 5))
        )
        requireNotNull(result)
        assertEquals(2, result.inventory["lunar-crystal"])
        assertEquals(1, result.inventory["amuleto-lunar"])
    }

    @Test
    fun lunarAmuletCraftFailsWithoutEnoughCrystals() {
        assertNull(InventoryRules.craftLunarAmulet(
            PlayerProgress(inventory = mapOf("lunar-crystal" to 2))
        ))
    }

}
