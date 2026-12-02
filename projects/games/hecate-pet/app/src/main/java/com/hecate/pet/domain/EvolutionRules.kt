package com.hecate.pet.domain

/** Evolución atómica: consume material y puntos solo cuando todos los requisitos se cumplen. */
object EvolutionRules {
    data class Result(
        val progress: PlayerProgress,
        val ownedCreatureIds: Set<String>,
        val evolvedCreature: Creature
    )

    fun evolve(
        progress: PlayerProgress,
        ownedCreatureIds: Set<String>,
        creatureId: String
    ): Result? {
        val creature = StarterCatalog.creatures.firstOrNull { it.id == creatureId } ?: return null
        val targetId = creature.evolutionId ?: return null
        val target = StarterCatalog.creatures.firstOrNull { it.id == targetId } ?: return null
        val requiredLevel = creature.evolutionLevel ?: return null
        val requiredItem = creature.evolutionItem?.takeIf { it.isNotBlank() } ?: return null
        if (creature.id !in ownedCreatureIds || target.id in ownedCreatureIds) return null
        if (ownedCreatureIds.any { id -> StarterCatalog.creatures.none { it.id == id } }) return null
        if (requiredLevel !in 1..Progression.MAX_LEVEL || creature.evolutionPvpPoints < 0) return null

        val safe = SaveRules.sanitizeProgress(progress)
        if (safe.level < requiredLevel || safe.pvpPoints < creature.evolutionPvpPoints) return null
        val quantity = safe.inventory[requiredItem] ?: return null
        if (quantity < 1) return null

        val inventory = safe.inventory.toMutableMap()
        if (quantity == 1) inventory.remove(requiredItem) else inventory[requiredItem] = quantity - 1
        val updated = safe.copy(
            pvpPoints = safe.pvpPoints - creature.evolutionPvpPoints,
            inventory = inventory
        )
        return Result(
            progress = updated,
            ownedCreatureIds = (ownedCreatureIds - creature.id) + target.id,
            evolvedCreature = target
        )
    }

    fun canEvolve(progress: PlayerProgress, ownedCreatureIds: Set<String>, creatureId: String): Boolean =
        evolve(progress, ownedCreatureIds, creatureId) != null
}
