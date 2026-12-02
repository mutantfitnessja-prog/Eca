package com.hecate.pet.domain

import kotlin.random.Random

/** Expediciones diarias: fragmentos aleatorios ponderados por rareza y afinidad de isla. */
object IslandExpeditionRules {
    private val rarityWeights = linkedMapOf(
        "Común" to 60,
        "Rara" to 28,
        "Épica" to 10,
        "Legendaria" to 2
    )

    data class ExpeditionResult(
        val progress: PlayerProgress,
        val targetCreatureId: String,
        val fragmentsGranted: Int
    )

    fun explore(
        island: Island,
        playerLevel: Int,
        progress: PlayerProgress,
        ownedCreatureIds: Set<String>,
        rarityRoll: Int = Random.nextInt(100),
        creatureRoll: Int = Random.nextInt(Int.MAX_VALUE)
    ): ExpeditionResult? {
        val officialIsland = StarterCatalog.islands.firstOrNull { it.id == island.id } ?: return null
        if (island != officialIsland || playerLevel !in 1..Progression.MAX_LEVEL) return null
        val safeProgress = SaveRules.sanitizeProgress(progress)
        // El nivel enviado por la interfaz no puede contradecir el guardado autoritativo.
        if (playerLevel != safeProgress.level || playerLevel < officialIsland.unlockLevel) return null
        val officialCreatureIds = StarterCatalog.creatures.map { it.id }.toSet()
        if (ownedCreatureIds.any { it.isBlank() || it !in officialCreatureIds }) return null
        if (rarityRoll !in 0..99 || creatureRoll < 0) return null
        val element = elementForIsland(officialIsland.id) ?: return null
        val candidates = StarterCatalog.creatures.filter {
            it.element == element && it.id !in ownedCreatureIds
        }
        if (candidates.isEmpty()) return null

        // Si una rareza ya no tiene criaturas disponibles, su peso se redistribuye
        // proporcionalmente entre las rarezas que aún quedan por descubrir.
        val availableByRarity = candidates.groupBy { it.rarity }
        val availableWeights = rarityWeights.filterKeys { availableByRarity[it]?.isNotEmpty() == true }
        val totalWeight = availableWeights.values.sum()
        if (totalWeight == 0) return null

        var ticket = rarityRoll * totalWeight / 100
        var selectedRarity = availableWeights.keys.last()
        for ((rarity, weight) in availableWeights) {
            if (ticket < weight) {
                selectedRarity = rarity
                break
            }
            ticket -= weight
        }
        val rarityPool = availableByRarity[selectedRarity].orEmpty().sortedBy { it.id }
        val target = rarityPool[creatureRoll % rarityPool.size]

        val key = CreatureRecruitmentRules.fragmentKey(target.id)
        val inventory = safeProgress.inventory.toMutableMap()
        val currentFragments = inventory[key] ?: 0
        if (currentFragments >= SaveRules.MAX_ITEM_STACK) return null
        inventory[key] = currentFragments + 1
        return ExpeditionResult(
            progress = Progression.addExperience(safeProgress.copy(inventory = inventory), 20),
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
