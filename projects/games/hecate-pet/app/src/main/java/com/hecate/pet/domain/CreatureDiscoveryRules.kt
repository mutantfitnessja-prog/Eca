package com.hecate.pet.domain

/**
 * Encuentros de exploración reproducibles: la capa de juego aporta dos tiradas
 * de 0..99; esta regla decide rareza y criatura sin depender de APIs aleatorias.
 */
object CreatureDiscoveryRules {
    data class Discovery(val creature: Creature, val rarity: String)

    private data class Route(val element: Element, val requiredLevel: Int)

    private val routes = mapOf(
        "veil" to Route(Element.SHADOW, 1),
        "ashes" to Route(Element.FIRE, 15),
        "frost" to Route(Element.FROST, 30),
        "eclipse" to Route(Element.MOON, 50),
        "thunder" to Route(Element.STORM, 70),
        "crown" to Route(Element.NATURE, 90)
    )

    /** Probabilidades acumuladas: Común 60%, Rara 28%, Épica 10%, Legendaria 2%. */
    fun rarityFor(roll: Int): String? {
        if (roll !in 0..99) return null
        return when (roll) {
            in 0..59 -> "Común"
            in 60..87 -> "Rara"
            in 88..97 -> "Épica"
            else -> "Legendaria"
        }
    }

    fun discover(
        islandId: String,
        playerLevel: Int,
        ownedCreatureIds: Set<String>,
        rarityRoll: Int,
        creatureRoll: Int
    ): Discovery? {
        val route = routes[islandId] ?: return null
        if (playerLevel < route.requiredLevel || playerLevel !in 1..Progression.MAX_LEVEL) return null
        if (creatureRoll < 0) return null
        val officialIds = StarterCatalog.creatures.map { it.id }.toSet()
        if (ownedCreatureIds.any { it.isBlank() || it !in officialIds }) return null
        val rarity = rarityFor(rarityRoll) ?: return null

        // Solo aparecen formas iniciales; las evoluciones se consiguen mediante el sistema de evolución.
        val candidates = StarterCatalog.creatures.filter {
            it.element == route.element &&
                it.evolutionId != null &&
                it.id !in ownedCreatureIds &&
                it.rarity == rarity
        }.sortedBy { it.id }
        if (candidates.isEmpty()) return null
        val creature = candidates[creatureRoll % candidates.size]
        return Discovery(creature, rarity)
    }
}
