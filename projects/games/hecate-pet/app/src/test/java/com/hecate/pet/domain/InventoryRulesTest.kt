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
    fun craftingRejectsFullAmuletStackWithoutConsumingCrystals() {
        val progress = PlayerProgress(inventory = mapOf(
            InventoryRules.LUNAR_CRYSTAL to 3,
            InventoryRules.LUNAR_AMULET to SaveRules.MAX_ITEM_STACK
        ))
        assertNull(InventoryRules.craftLunarAmulet(progress))
        assertEquals(3, progress.inventory[InventoryRules.LUNAR_CRYSTAL])
    }

    @Test
    fun testBundleCapsEveryItemStackInsteadOfOverflowing() {
        val item = StarterCatalog.creatures.first { it.evolutionItem != null }.evolutionItem!!
        val result = InventoryRules.grantTestBundle(
            PlayerProgress(inventory = mapOf(item to Int.MAX_VALUE))
        )
        assertEquals(SaveRules.MAX_ITEM_STACK, result.inventory[item])
    }

    @Test
    fun evolutionRejectsForgedCreatureDefinitions() {
        val base = StarterCatalog.creatures.first { it.id == "umbra-wolf" }
        val evolved = StarterCatalog.creatures.first { it.id == "umbra-alpha" }
        val forged = base.copy(evolutionPvpPoints = 0)
        val progress = PlayerProgress(
            level = 100,
            pvpPoints = 1000,
            inventory = mapOf("colmillo-lunar" to 1)
        )
        assertNull(InventoryRules.evolve(progress, forged, evolved))
    }

    @Test
    fun craftingSanitizesAllProgressFieldsNotOnlyInventory() {
        val corrupted = PlayerProgress(
            level = 0,
            experience = Int.MAX_VALUE,
            pvpPoints = -10,
            inventory = mapOf(InventoryRules.LUNAR_CRYSTAL to 3, " " to 100)
        )
        val result = InventoryRules.craftLunarAmulet(corrupted)
        requireNotNull(result)
        assertEquals(1, result.level)
        assertEquals(124, result.experience)
        assertEquals(0, result.pvpPoints)
        assertEquals(1, result.inventory[InventoryRules.LUNAR_AMULET])
        assertEquals(null, result.inventory[" "])
    }

    @Test
    fun evolutionRejectsUnknownOwnedCreatureIds() {
        val base = StarterCatalog.creatures.first { it.id == "umbra-wolf" }
        val evolved = StarterCatalog.creatures.first { it.id == "umbra-alpha" }
        val progress = PlayerProgress(level = 100, pvpPoints = 1000,
            inventory = mapOf("colmillo-lunar" to 1))
        assertNull(InventoryRules.evolveOwned(
            progress, setOf(base.id, "forged-creature"), base, evolved
        ))
    }

    @Test
    fun lunarAmuletCraftFailsWithoutEnoughCrystals() {
        assertNull(InventoryRules.craftLunarAmulet(
            PlayerProgress(inventory = mapOf("lunar-crystal" to 2))
        ))
    }

}
