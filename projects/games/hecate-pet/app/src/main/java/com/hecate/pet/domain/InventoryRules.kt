package com.hecate.pet.domain

object InventoryRules {
    const val LUNAR_CRYSTAL = "lunar-crystal"
    const val LUNAR_AMULET = "amuleto-lunar"
    const val LUNAR_AMULET_COST = 3

    /** Fabrica un amuleto consumiendo tres cristales lunares; no permite saldo negativo. */
    fun craftLunarAmulet(progress: PlayerProgress): PlayerProgress? {
        val safeProgress = SaveRules.sanitizeProgress(progress)
        val safeInventory = safeProgress.inventory
        val crystals = safeInventory[LUNAR_CRYSTAL] ?: 0
        val amulets = safeInventory[LUNAR_AMULET] ?: 0
        if (crystals < LUNAR_AMULET_COST || amulets >= SaveRules.MAX_ITEM_STACK) return null

        val inventory = safeInventory.toMutableMap()
        val remaining = crystals - LUNAR_AMULET_COST
        if (remaining == 0) inventory.remove(LUNAR_CRYSTAL) else inventory[LUNAR_CRYSTAL] = remaining
        inventory[LUNAR_AMULET] = amulets + 1
        return safeProgress.copy(inventory = inventory)
    }

    fun grantTestBundle(progress: PlayerProgress): PlayerProgress {
        val safe = SaveRules.sanitizeProgress(progress)
        val items = StarterCatalog.creatures
            .mapNotNull { it.evolutionItem }
            .distinct()
        val updatedInventory = safe.inventory.toMutableMap()
        items.forEach { item ->
            updatedInventory[item] = ((updatedInventory[item] ?: 0).toLong() + 1L)
                .coerceAtMost(SaveRules.MAX_ITEM_STACK.toLong()).toInt()
        }
        return safe.copy(
            inventory = updatedInventory,
            pvpPoints = (safe.pvpPoints.toLong() + 100L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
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
        val knownIds = StarterCatalog.creatures.map { it.id }.toSet()
        if (ownedCreatureIds.any { it.isBlank() || it !in knownIds }) return null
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
        val officialCreature = StarterCatalog.creatures.firstOrNull { it.id == creature.id } ?: return null
        val officialTarget = StarterCatalog.creatures.firstOrNull { it.id == target.id } ?: return null
        if (creature != officialCreature || target != officialTarget) return null

        val safe = SaveRules.sanitizeProgress(progress)
        if (!safe.canEvolve(officialCreature, officialTarget)) return null
        val item = officialCreature.evolutionItem ?: return null
        val remaining = (safe.inventory[item] ?: 0) - 1
        val inventory = safe.inventory.toMutableMap()
        if (remaining == 0) inventory.remove(item) else inventory[item] = remaining
        return safe.copy(
            pvpPoints = safe.pvpPoints - officialCreature.evolutionPvpPoints,
            inventory = inventory
        )
    }
}
