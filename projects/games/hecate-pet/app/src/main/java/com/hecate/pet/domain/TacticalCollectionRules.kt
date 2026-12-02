package com.hecate.pet.domain

/** Guardado versionado de colección, mazo activo, recibos e historial local. */
data class TacticalCollectionSave(
    val schemaVersion: Int = TacticalCollectionRules.CURRENT_SCHEMA_VERSION,
    val ownedCardIds: Set<String> = TacticalCollectionRules.STARTER_CARD_IDS,
    val activeDeckIds: List<String> = emptyList(),
    val claimedBattleIds: Set<String> = emptySet(),
    val matchHistory: List<TacticalMatchRecord> = emptyList(),
    val creatureMastery: Map<String, CreatureMastery> = emptyMap(),
    val evolutionHistory: List<CreatureEvolutionRecord> = emptyList()
)

data class TacticalMatchRecord(
    val battleId: String,
    val winner: TacticalWinner,
    val turns: Int
)

data class CreatureMastery(
    val experience: Int = 0,
    val battlesUsed: Int = 0
)

data class CreatureEvolutionRecord(
    val baseCreatureId: String,
    val evolvedCreatureId: String,
    val itemId: String?
)

data class TacticalRewardClaim(
    val save: TacticalCollectionSave,
    val progress: PlayerProgress,
    val reward: TacticalPracticeReward
)

/** Operaciones deterministas y puras sobre el guardado táctico. */
object TacticalCollectionRules {
    const val CURRENT_SCHEMA_VERSION = 3
    const val MAX_MATCH_HISTORY = 50
    const val MAX_EVOLUTION_HISTORY = 100
    const val MAX_MASTERY_EXPERIENCE = 100_000

    val STARTER_CARD_IDS: Set<String> = setOf(
        "ash_fang", "umbra_cut", "storm_lance", "frost_bite",
        "moon_spear", "wild_thorns", "inferno_claw", "bark_skin",
        "ice_wall", "ash_mantle", "pack_bond", "lunar_breath"
    )

    fun sanitize(save: TacticalCollectionSave): TacticalCollectionSave {
        val knownCards = TacticalCardCatalog.byId.keys
        val owned = save.ownedCardIds.filter { it in knownCards }.toSet()
            .ifEmpty { STARTER_CARD_IDS }
        val cleanDeck = save.activeDeckIds.fold(emptyList<String>()) { deck, id ->
            val card = TacticalCardCatalog.byId[id]
            if (card != null && id in owned) TacticalDeckRules.add(deck, card) ?: deck else deck
        }.take(TacticalCardEngine.DECK_SIZE)
        val cleanHistory = save.matchHistory
            .filter { it.battleId.isNotBlank() && it.turns in 1..TacticalBattleOutcome.MAX_TURNS }
            .distinctBy { it.battleId }
            .takeLast(MAX_MATCH_HISTORY)
        val creatureById = StarterCatalog.creatures.associateBy(Creature::id)
        val cleanMastery = save.creatureMastery
            .filterKeys { it in creatureById }
            .mapValues { (_, mastery) ->
                CreatureMastery(
                    experience = mastery.experience.coerceIn(0, MAX_MASTERY_EXPERIENCE),
                    battlesUsed = mastery.battlesUsed.coerceIn(0, Int.MAX_VALUE)
                )
            }
        return TacticalCollectionSave(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            ownedCardIds = owned,
            activeDeckIds = cleanDeck,
            claimedBattleIds = save.claimedBattleIds.filter { it.isNotBlank() }.toSet(),
            matchHistory = cleanHistory,
            creatureMastery = cleanMastery,
            evolutionHistory = save.evolutionHistory.filter { record ->
                creatureById[record.baseCreatureId]?.evolutionId == record.evolvedCreatureId &&
                    record.evolvedCreatureId in creatureById
            }.distinctBy { it.baseCreatureId to it.evolvedCreatureId }.takeLast(MAX_EVOLUTION_HISTORY)
        )
    }

    /** Desbloqueo idempotente: una carta ya poseída no crea duplicados. */
    fun unlockCard(save: TacticalCollectionSave, cardId: String): TacticalCollectionSave? {
        val safe = sanitize(save)
        if (cardId !in TacticalCardCatalog.byId) return null
        if (cardId in safe.ownedCardIds) return null
        return safe.copy(ownedCardIds = safe.ownedCardIds + cardId)
    }

    fun setActiveDeck(save: TacticalCollectionSave, deck: List<String>): TacticalCollectionSave? {
        val safe = sanitize(save)
        if (deck.size > TacticalCardEngine.DECK_SIZE) return null
        if (deck.any { it !in safe.ownedCardIds }) return null
        if (TacticalDeckRules.validationMessage(deck, safe.ownedCardIds, TacticalCardCatalog.byId) != null) return null
        return safe.copy(activeDeckIds = deck.toList())
    }

    /** Una partida local solo puede abonar su recompensa una vez por battleId. */
    fun claimPracticeReward(
        save: TacticalCollectionSave,
        progress: PlayerProgress,
        battleId: String,
        winner: TacticalWinner,
        turns: Int
    ): TacticalRewardClaim? {
        if (battleId.isBlank() || winner == TacticalWinner.NONE) return null
        if (turns !in 1..TacticalBattleOutcome.MAX_TURNS) return null
        val safe = sanitize(save)
        if (battleId in safe.claimedBattleIds) return null
        val reward = TacticalPracticeRewards.forResult(winner)
        val updatedProgress = TacticalPracticeRewards.applyToProgress(progress, winner)
        val record = TacticalMatchRecord(battleId, winner, turns)
        val updatedSave = safe.copy(
            claimedBattleIds = safe.claimedBattleIds + battleId,
            matchHistory = (safe.matchHistory.filterNot { it.battleId == battleId } + record)
                .takeLast(MAX_MATCH_HISTORY)
        )
        return TacticalRewardClaim(updatedSave, updatedProgress, reward)
    }

    fun recordCreatureBattleUse(
        save: TacticalCollectionSave,
        creatureId: String,
        earnedExperience: Int = 10
    ): TacticalCollectionSave? {
        val safe = sanitize(save)
        if (creatureId !in SaveRules.sanitizeOwnedCreatureIds(setOf(creatureId))) return null
        if (creatureId !in StarterCatalog.creatures.map(Creature::id).toSet()) return null
        require(earnedExperience >= 0) { "La maestría no puede perder experiencia." }
        val current = safe.creatureMastery[creatureId] ?: CreatureMastery()
        val updated = CreatureMastery(
            experience = (current.experience.toLong() + earnedExperience)
                .coerceAtMost(MAX_MASTERY_EXPERIENCE.toLong()).toInt(),
            battlesUsed = if (current.battlesUsed == Int.MAX_VALUE) Int.MAX_VALUE else current.battlesUsed + 1
        )
        return safe.copy(creatureMastery = safe.creatureMastery + (creatureId to updated))
    }

    fun masteryLevel(mastery: CreatureMastery): Int =
        (1 + (mastery.experience.coerceAtLeast(0) / 100)).coerceAtMost(100)

    fun masteryTitle(mastery: CreatureMastery): String = when (masteryLevel(mastery)) {
        in 50..99 -> "Ascendente"
        100 -> "Leyenda"
        in 25..49 -> "Despertado"
        in 10..24 -> "Vinculado"
        else -> "Novato"
    }

    fun recordEvolution(
        save: TacticalCollectionSave,
        baseCreatureId: String,
        evolvedCreatureId: String,
        itemId: String?
    ): TacticalCollectionSave? {
        val creatures = StarterCatalog.creatures.associateBy(Creature::id)
        if (creatures[baseCreatureId]?.evolutionId != evolvedCreatureId) return null
        if (evolvedCreatureId !in creatures) return null
        val safe = sanitize(save)
        val record = CreatureEvolutionRecord(baseCreatureId, evolvedCreatureId, itemId?.takeIf { it.isNotBlank() })
        return safe.copy(
            evolutionHistory = (safe.evolutionHistory.filterNot {
                it.baseCreatureId == baseCreatureId && it.evolvedCreatureId == evolvedCreatureId
            } + record).takeLast(MAX_EVOLUTION_HISTORY)
        )
    }
}
