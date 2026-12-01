package com.hecate.pet.domain

/** Expediciones diarias: experiencia y fragmentos de una criatura aún no vinculada. */
object IslandExpeditionRules {
    data class ExpeditionResult(
        val progress: PlayerProgress,
        val targetCreatureId: String,
        val fragmentsGranted: Int
    )

    fun explore(
        island: Island,
        playerLevel: Int,
        progress: PlayerProgress,
        ownedCreatureIds: Set<String>
    ): ExpeditionResult? {
        if (playerLevel < island.unlockLevel || progress.level < island.unlockLevel) return null
        val element = elementForIsland(island.id) ?: return null
        val target = StarterCatalog.creatures.firstOrNull {
            it.element == element && it.id !in ownedCreatureIds
        } ?: return null

        val key = CreatureRecruitmentRules.fragmentKey(target.id)
        val inventory = progress.inventory.toMutableMap()
        val currentFragments = inventory[key] ?: 0
        if (currentFragments >= SaveRules.MAX_ITEM_STACK) return null
        inventory[key] = currentFragments + 1
        return ExpeditionResult(
            progress = Progression.addExperience(progress.copy(inventory = inventory), 20),
            targetCreatureId = target.id,
            fragmentsGranted = 1
        )
    }

    private fun elementForIsland(islandId: String): Element? = when (islandId) {
        "veil" -> Element.SHADOW
        "ashes" -> Element.FIRE
        "frost" -> Element.FROST
        "eclipse" -> Element.MOON
        "thunder" -> Element.STORM
        "crown" -> Element.NATURE
        else -> null
    }
}
