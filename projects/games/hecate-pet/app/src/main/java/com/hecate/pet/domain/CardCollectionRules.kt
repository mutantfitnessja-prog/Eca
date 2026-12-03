package com.hecate.pet.domain

/**
 * Consultas puras del archivo de cartas. La propiedad de cartas y las recompensas
 * se mantienen en la capa de guardado/servidor; este resumen nunca concede cartas.
 */
object CardCollectionRules {
    data class CatalogSummary(
        val total: Int,
        val familyCounts: Map<CardFamily, Int>,
        val rarityCounts: Map<CardRarity, Int>,
        val effectCounts: Map<CardEffect, Int>,
        val averageEnergyCost: Double,
        val legendaryCount: Int
    ) {
        val familyCount: Int get() = familyCounts.values.count { it > 0 }
        val rarityCount: Int get() = rarityCounts.values.count { it > 0 }
    }

    fun summarize(cards: List<TacticalCard>): CatalogSummary {
        val safeCards = cards.filter { it.id.isNotBlank() }
        return CatalogSummary(
            total = safeCards.size,
            familyCounts = CardFamily.values().associateWith { family ->
                safeCards.count { it.family == family }
            },
            rarityCounts = CardRarity.values().associateWith { rarity ->
                safeCards.count { it.rarity == rarity }
            },
            effectCounts = CardEffect.values().associateWith { effect ->
                safeCards.count { it.effect == effect }
            },
            averageEnergyCost = if (safeCards.isEmpty()) 0.0 else
                safeCards.map { it.energyCost.coerceIn(0, 6) }.average(),
            legendaryCount = safeCards.count { it.rarity == CardRarity.LEGENDARY }
        )
    }

    /** Devuelve errores estables para que el catálogo no tenga IDs o nombres repetidos. */
    fun validateCatalog(cards: List<TacticalCard>): List<String> {
        val errors = mutableListOf<String>()
        if (cards.isEmpty()) errors += "El catálogo está vacío."
        if (cards.any { it.id.isBlank() || it.name.isBlank() }) {
            errors += "Todas las cartas necesitan ID y nombre."
        }
        if (cards.map { it.id }.distinct().size != cards.size) {
            errors += "Hay identificadores de carta duplicados."
        }
        if (cards.map { it.name.trim().lowercase() }.distinct().size != cards.size) {
            errors += "Hay nombres de carta duplicados."
        }
        cards.forEach { card ->
            if (card.energyCost !in 0..6 || card.value < 0 || card.description.isBlank()) {
                errors += "La carta ${card.id} contiene estadísticas inválidas."
            }
        }
        return errors.distinct()
    }

    fun completionPercent(ownedIds: Set<String>, catalog: List<TacticalCard> = CardCatalog.all): Int {
        val validIds = catalog.map { it.id }.toSet()
        if (validIds.isEmpty()) return 0
        val owned = ownedIds.count { it in validIds }
        return (owned * 100.0 / validIds.size).toInt().coerceIn(0, 100)
    }
}
