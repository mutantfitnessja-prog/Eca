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
        fragmentCost: Int = fragmentCostFor(creature)
    ): RecruitmentResult? {
        val officialCreature = StarterCatalog.creatures.firstOrNull { it.id == creature.id } ?: return null
        if (creature != officialCreature) return null
        val knownIds = StarterCatalog.creatures.map { it.id }.toSet()
        if (ownedCreatureIds.any { it.isBlank() || it !in knownIds }) return null
        if (creature.id in ownedCreatureIds) return null
        if (requiredLevel !in 1..Progression.MAX_LEVEL) return null
        val safeProgress = SaveRules.sanitizeProgress(progress)
        val effectiveRequiredLevel = maxOf(requiredLevel, requiredLevelFor(officialCreature))
        if (safeProgress.level < effectiveRequiredLevel) return null
        if (fragmentCost < fragmentCostFor(officialCreature)) return null

        val fragmentKey = fragmentKey(officialCreature.id)
        val available = safeProgress.inventory[fragmentKey] ?: 0
        if (available < fragmentCost) return null

        val remaining = available - fragmentCost
        val inventory = safeProgress.inventory.toMutableMap()
        if (remaining == 0) inventory.remove(fragmentKey) else inventory[fragmentKey] = remaining

        return RecruitmentResult(
            progress = safeProgress.copy(inventory = inventory),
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
