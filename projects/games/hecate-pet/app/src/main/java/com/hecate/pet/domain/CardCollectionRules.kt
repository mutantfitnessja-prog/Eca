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

    data class DeckAnalysis(
        val totalCards: Int,
        val averageEnergyCost: Double,
        val lowCostCards: Int,
        val mediumCostCards: Int,
        val highCostCards: Int,
        val damageCards: Int,
        val defenseCards: Int,
        val supportCards: Int,
        val legendaryCards: Int,
        val validationErrors: List<String>
    ) {
        val isValid: Boolean get() = validationErrors.isEmpty()
        val balanceLabel: String get() = when {
            totalCards == 0 -> "SIN CARTAS"
            damageCards >= totalCards * 0.55 -> "AGRESIVO"
            defenseCards >= totalCards * 0.45 -> "DEFENSIVO"
            supportCards >= totalCards * 0.45 -> "TÁCTICO"
            else -> "EQUILIBRADO"
        }
    }

    /** Analiza curva de energía y función táctica sin modificar ni recompensar el mazo. */
    fun analyzeDeck(deck: List<TacticalCard>): DeckAnalysis = DeckAnalysis(
        totalCards = deck.size,
        averageEnergyCost = if (deck.isEmpty()) 0.0 else deck.map { it.energyCost.coerceIn(0, 6) }.average(),
        lowCostCards = deck.count { it.energyCost <= 1 },
        mediumCostCards = deck.count { it.energyCost in 2..3 },
        highCostCards = deck.count { it.energyCost >= 4 },
        damageCards = deck.count { it.effect == CardEffect.DAMAGE || it.effect == CardEffect.POISON },
        defenseCards = deck.count { it.effect == CardEffect.SHIELD },
        supportCards = deck.count { it.effect == CardEffect.HEAL || it.effect == CardEffect.DRAW || it.effect == CardEffect.ENERGY },
        legendaryCards = deck.count { it.rarity == CardRarity.LEGENDARY },
        validationErrors = CardBattleEngine.validateCompetitiveDeck(deck)
    )

    fun completionPercent(ownedIds: Set<String>, catalog: List<TacticalCard> = CardCatalog.all): Int {
        val validIds = catalog.map { it.id }.toSet()
        if (validIds.isEmpty()) return 0
        val owned = ownedIds.count { it in validIds }
        return (owned * 100.0 / validIds.size).toInt().coerceIn(0, 100)
    }
}
