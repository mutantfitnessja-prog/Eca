package com.hecate.pet.domain

data class TacticalDeckSummary(
    val totalCards: Int,
    val averageCost: Double,
    val assault: Int,
    val guard: Int,
    val bond: Int,
    val ritual: Int,
    val relic: Int,
    val legendary: Int
)

object TacticalDeckAnalysis {
    fun summarize(deck: List<String>, cards: Map<String, TacticalDeckCard>): TacticalDeckSummary {
        val resolved = deck.map { id -> cards[id] ?: throw IllegalArgumentException("Carta desconocida: $id") }
        val count = resolved.size
        return TacticalDeckSummary(
            totalCards = count,
            averageCost = if (count == 0) 0.0 else resolved.sumOf { it.energyCost }.toDouble() / count,
            assault = resolved.count { it.family == TacticalDeckCardFamily.ASSAULT },
            guard = resolved.count { it.family == TacticalDeckCardFamily.GUARD },
            bond = resolved.count { it.family == TacticalDeckCardFamily.BOND },
            ritual = resolved.count { it.family == TacticalDeckCardFamily.RITUAL },
            relic = resolved.count { it.family == TacticalDeckCardFamily.RELIC },
            legendary = resolved.count { it.rarity == TacticalRarity.LEGENDARY }
        )
    }
}
