package com.hecate.pet.domain

/** Normaliza datos locales antes de aceptarlos como progreso del jugador. */
object SaveRules {
    private val knownCreatureIds = StarterCatalog.creatures.map { it.id }.toSet()
    private val starterIds = setOf(
        "umbra-wolf", "moon-raven", "ash-kitten",
        "frost-lynx", "thorn-fawn", "storm-fox"
    )

    fun sanitizeOwnedCreatureIds(ids: Set<String>): Set<String> {
        val valid = ids.filter { it in knownCreatureIds }.toSet()
        return valid.ifEmpty { starterIds }
    }

    fun sanitizeInventory(inventory: Map<String, Int>): Map<String, Int> =
        inventory.filterKeys { it.isNotBlank() }
            .mapValues { (_, quantity) -> quantity.coerceIn(0, MAX_ITEM_STACK) }
            .filterValues { it > 0 }

    fun sanitizeProgress(progress: PlayerProgress): PlayerProgress {
        val level = progress.level.coerceIn(1, Progression.MAX_LEVEL)
        val experience = if (level == Progression.MAX_LEVEL) {
            0
        } else {
            val maximum = (Progression.experienceRequiredForNextLevel(level) ?: 1) - 1
            progress.experience.coerceIn(0, maximum)
        }
        return progress.copy(
            level = level,
            experience = experience,
            pvpPoints = progress.pvpPoints.coerceAtLeast(0),
            inventory = sanitizeInventory(progress.inventory)
        )
    }

    const val MAX_ITEM_STACK = 9999
}
