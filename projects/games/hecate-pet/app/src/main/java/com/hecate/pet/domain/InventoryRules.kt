package com.hecate.pet.domain

object InventoryRules {
    const val LUNAR_CRYSTAL = "lunar-crystal"
    const val LUNAR_AMULET = "amuleto-lunar"
    const val LUNAR_AMULET_COST = 3

    /** Fabrica un amuleto consumiendo tres cristales lunares; no permite saldo negativo. */
    fun craftLunarAmulet(progress: PlayerProgress): PlayerProgress? {
        val crystals = progress.inventory[LUNAR_CRYSTAL] ?: 0
        if (crystals < LUNAR_AMULET_COST) return null
        val inventory = progress.inventory.toMutableMap()
        val remaining = crystals - LUNAR_AMULET_COST
        if (remaining == 0) inventory.remove(LUNAR_CRYSTAL) else inventory[LUNAR_CRYSTAL] = remaining
        inventory[LUNAR_AMULET] = ((inventory[LUNAR_AMULET] ?: 0) + 1).coerceAtMost(SaveRules.MAX_ITEM_STACK)
        return progress.copy(inventory = inventory)
    }

    fun grantTestBundle(progress: PlayerProgress): PlayerProgress {
        val items = StarterCatalog.creatures
            .mapNotNull { it.evolutionItem }
            .distinct()
            .associateWith { 1 }
        val updatedInventory = progress.inventory.toMutableMap()
        items.forEach { (item, quantity) ->
            updatedInventory[item] = (updatedInventory[item] ?: 0) + quantity
        }
        return progress.copy(
            inventory = updatedInventory,
            pvpPoints = (progress.pvpPoints.toLong() + 100L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        )
    }

    data class EvolutionResult(
        val progress: PlayerProgress,
        val ownedCreatureIds: Set<String>
    )

    fun evolveOwned(
        progress: PlayerProgress,
        ownedCreatureIds: Set<String>,
        creature: Creature,
        target: Creature
    ): EvolutionResult? {
        if (creature.id !in ownedCreatureIds) return null
        if (target.id in ownedCreatureIds) return null
        val updatedProgress = evolve(progress, creature, target) ?: return null
        return EvolutionResult(
            progress = updatedProgress,
            ownedCreatureIds = ownedCreatureIds - creature.id + target.id
        )
    }

    fun evolve(
        progress: PlayerProgress,
        creature: Creature,
        target: Creature
    ): PlayerProgress? {
        if (!progress.canEvolve(creature, target)) return null
        val item = creature.evolutionItem ?: return null
        val remaining = (progress.inventory[item] ?: 0) - 1
        val inventory = progress.inventory.toMutableMap()
        if (remaining <= 0) inventory.remove(item) else inventory[item] = remaining
        return progress.copy(
            pvpPoints = progress.pvpPoints - creature.evolutionPvpPoints,
            inventory = inventory
        )
    }
}
