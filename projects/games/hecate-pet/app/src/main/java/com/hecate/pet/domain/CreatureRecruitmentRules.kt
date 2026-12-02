package com.hecate.pet.domain

/** Reclutamiento atómico: valida propiedad, nivel y fragmentos antes de modificar el guardado. */
object CreatureRecruitmentRules {
    const val DEFAULT_FRAGMENT_COST = 3

    data class RecruitmentResult(
        val progress: PlayerProgress,
        val ownedCreatureIds: Set<String>
    )

    fun recruit(
        progress: PlayerProgress,
        ownedCreatureIds: Set<String>,
        creature: Creature,
        requiredLevel: Int,
        fragmentCost: Int = fragmentCostFor(officialCreature)
    ): RecruitmentResult? {
        val officialCreature = StarterCatalog.creatures.firstOrNull { it.id == creature.id } ?: return null
        if (creature != officialCreature) return null
        if (creature.id in ownedCreatureIds) return null
        if (requiredLevel !in 1..Progression.MAX_LEVEL) return null
        val effectiveRequiredLevel = maxOf(requiredLevel, requiredLevelFor(officialCreature))
        if (progress.level < effectiveRequiredLevel) return null
        if (fragmentCost < fragmentCostFor(creature)) return null

        val fragmentKey = fragmentKey(officialCreature.id)
        val available = progress.inventory[fragmentKey] ?: 0
        if (available < fragmentCost) return null

        val remaining = available - fragmentCost
        val inventory = progress.inventory.toMutableMap()
        if (remaining == 0) inventory.remove(fragmentKey) else inventory[fragmentKey] = remaining

        return RecruitmentResult(
            progress = progress.copy(inventory = inventory),
            ownedCreatureIds = ownedCreatureIds + creature.id
        )
    }

    fun requiredLevelFor(creature: Creature): Int = when (creature.rarity) {
        "Común" -> 1
        "Rara" -> 10
        "Épica" -> 25
        "Legendaria" -> 45
        else -> 1
    }

    fun fragmentCostFor(creature: Creature): Int = when (creature.rarity) {
        "Común" -> 3
        "Rara" -> 5
        "Épica" -> 8
        "Legendaria" -> 12
        else -> DEFAULT_FRAGMENT_COST
    }

    fun fragmentKey(creatureId: String): String = "fragmento-$creatureId"
}
