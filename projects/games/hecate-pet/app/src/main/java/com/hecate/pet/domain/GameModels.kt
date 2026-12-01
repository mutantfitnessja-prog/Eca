package com.hecate.pet.domain

enum class Element { SHADOW, MOON, FIRE, FROST, NATURE, STORM }

data class Creature(
    val id: String,
    val name: String,
    val element: Element,
    val rarity: String,
    val basePower: Int,
    val evolutionId: String? = null,
    val evolutionLevel: Int? = null,
    val evolutionItem: String? = null,
    val evolutionPvpPoints: Int = 0
)

data class Island(
    val id: String,
    val name: String,
    val description: String,
    val recommendedLevel: Int,
    val unlockLevel: Int = recommendedLevel
)

data class PlayerProgress(
    val level: Int = 1,
    val experience: Int = 0,
    val pvpPoints: Int = 0,
    val inventory: Map<String, Int> = emptyMap()
) {
    fun canEvolve(creature: Creature, target: Creature): Boolean {
        val requiredLevel = creature.evolutionLevel ?: return false
        val requiredItem = creature.evolutionItem ?: return false
        return level >= requiredLevel &&
            pvpPoints >= creature.evolutionPvpPoints &&
            (inventory[requiredItem] ?: 0) > 0 &&
            creature.evolutionId == target.id
    }
}
