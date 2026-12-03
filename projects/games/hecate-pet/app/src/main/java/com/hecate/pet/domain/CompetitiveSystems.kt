package com.hecate.pet.domain

import kotlin.math.pow

/**
 * Reglas puras compartidas para progresión competitiva, emparejamiento y economía.
 * El servidor debe volver a validar estas reglas antes de guardar resultados PvP.
 */
object CompetitiveSystems {
    const val STARTING_RATING = 1000
    const val MIN_RATING = 0
    const val MAX_RATING = 10000
    const val MAX_DAILY_REWARDS = 10
    const val MAX_CURRENCY_BALANCE = 2_000_000_000

    enum class RankTier { BRONZE, SILVER, GOLD, PLATINUM, DIAMOND, MYTHIC }

    data class LeaderboardEntry(
        val playerId: String,
        val displayName: String,
        val rating: Int,
        val wins: Int,
        val losses: Int
    )

    data class MatchProfile(
        val playerId: String,
        val rating: Int,
        val level: Int,
        val region: String = "global",
        val lastOpponentId: String? = null
    )

    data class MatchCandidate(
        val profile: MatchProfile,
        val ratingGap: Int,
        val searchWindow: Int
    )

    /** Ventana progresiva: empieza estricta y se amplía con el tiempo de espera. */
    fun matchmakingWindow(waitSeconds: Int): Int {
        val safeWait = waitSeconds.coerceAtLeast(0)
        return when {
            safeWait < 5 -> 100
            safeWait < 10 -> 175
            safeWait < 20 -> 275
            safeWait < 30 -> 400
            else -> 600
        }
    }

    fun findOpponent(
        player: MatchProfile,
        candidates: List<MatchProfile>,
        waitSeconds: Int
    ): MatchCandidate? {
        fun valid(profile: MatchProfile): Boolean =
            profile.playerId.isNotBlank() &&
                profile.rating in MIN_RATING..MAX_RATING &&
                profile.level in 1..100 &&
                profile.region.isNotBlank()

        if (!valid(player)) return null
        val window = matchmakingWindow(waitSeconds)
        val playerRegion = player.region.trim().lowercase()
        return candidates.asSequence()
            .filter(::valid)
            .filter { it.playerId != player.playerId }
            .filter { it.lastOpponentId != player.playerId }
            .filter { player.lastOpponentId != it.playerId }
            .filter { it.region.trim().lowercase() == playerRegion }
            .map { it to kotlin.math.abs(it.rating - player.rating) }
            .filter { (_, gap) -> gap <= window }
            .sortedWith(
                compareBy<Pair<MatchProfile, Int>> { it.second }
                    .thenBy { it.first.playerId }
                    .thenBy { it.first.rating }
                    .thenBy { it.first.level }
                    .thenBy { it.first.region.trim().lowercase() }
                    .thenBy { it.first.lastOpponentId.orEmpty() }
            )
            // Si llegan perfiles duplicados, conservar el más cercano, no el primero recibido.
            .distinctBy { it.first.playerId }
            .firstOrNull()
            ?.let { MatchCandidate(it.first, it.second, window) }
    }


    fun rankTier(rating: Int): RankTier = when (rating.coerceIn(MIN_RATING, MAX_RATING)) {
        in 0..1199 -> RankTier.BRONZE
        in 1200..1499 -> RankTier.SILVER
        in 1500..1799 -> RankTier.GOLD
        in 1800..2099 -> RankTier.PLATINUM
        in 2100..2399 -> RankTier.DIAMOND
        else -> RankTier.MYTHIC
    }

    /** Reinicio de temporada suave: conserva parte del mérito y acerca ratings al punto inicial. */
    fun seasonResetRating(rating: Int): Int {
        val safe = rating.coerceIn(MIN_RATING, MAX_RATING)
        return (STARTING_RATING + (safe - STARTING_RATING) / 2).coerceIn(MIN_RATING, MAX_RATING)
    }

    /** Clasificación estable: elimina IDs vacíos/duplicados y nunca depende del orden de llegada. */
    fun leaderboard(entries: List<LeaderboardEntry>, limit: Int = 100): List<LeaderboardEntry> {
        if (limit <= 0) return emptyList()
        return entries.asSequence()
            .filter { it.playerId.isNotBlank() && it.displayName.isNotBlank() }
            .map { it.copy(
                rating = it.rating.coerceIn(MIN_RATING, MAX_RATING),
                wins = it.wins.coerceAtLeast(0),
                losses = it.losses.coerceAtLeast(0)
            ) }
            // Ordenar antes de deduplicar evita que el orden de llegada decida qué perfil sobrevive.
            .sortedWith(
                compareByDescending<LeaderboardEntry> { it.rating }
                    .thenByDescending { it.wins }
                    .thenBy { it.losses }
                    .thenBy { it.displayName.lowercase() }
                    .thenBy { it.playerId }
            )
            .distinctBy { it.playerId }
            .take(limit)
            .toList()
    }

    /** Bonus pequeño y acotado para rachas; el servidor debe verificar las victorias consecutivas. */
    fun winStreakReward(verifiedConsecutiveWins: Int): MatchReward {
        val streak = verifiedConsecutiveWins.coerceIn(0, 5)
        return MatchReward(coins = streak * 5, pvpPoints = streak * 2, experience = streak * 8)
    }

    /** ELO acotado y determinista. K menor para ratings altos, evitando saltos excesivos. */
    fun calculateRating(
        currentRating: Int,
        opponentRating: Int,
        won: Boolean,
        draw: Boolean = false
    ): Int {
        val current = currentRating.coerceIn(MIN_RATING, MAX_RATING)
        val opponent = opponentRating.coerceIn(MIN_RATING, MAX_RATING)
        val expected = 1.0 / (1.0 + 10.0.pow((opponent - current) / 400.0))
        val actual = when { draw -> 0.5; won -> 1.0; else -> 0.0 }
        val k = if (current >= 2000) 20 else 32
        return (current + (k * (actual - expected)).toInt()).coerceIn(MIN_RATING, MAX_RATING)
    }

    data class MatchReward(val coins: Int, val pvpPoints: Int, val experience: Int)

    /** Recompensa sin depender del gasto: evita que perder repetidamente sea más rentable. */
    fun matchReward(won: Boolean, surrendered: Boolean = false, verifiedTurnCount: Int): MatchReward {
        if (surrendered || verifiedTurnCount < 2) return MatchReward(0, 0, 0)
        return if (won) MatchReward(35, 12, 45) else MatchReward(12, 3, 18)
    }

    /** Aplica una recompensa PvP verificada solo si cartera y cantidades son íntegros. */
    fun applyMatchReward(progress: PlayerProgress, reward: MatchReward): PlayerProgress {
        if (!hasValidPlayerProgress(progress) || progress.pvpPoints < 0 ||
            reward.coins < 0 || reward.pvpPoints < 0 || reward.experience < 0) return progress
        val safe = SaveRules.sanitizeProgress(progress)
        val coins = (safe.inventory["coins"] ?: 0).toLong() + reward.coins.toLong()
        val pvp = safe.pvpPoints.toLong() + reward.pvpPoints.toLong()
        if (coins > SaveRules.MAX_ITEM_STACK || pvp > Int.MAX_VALUE) return progress
        val updated = safe.inventory.toMutableMap()
        if (coins > 0) updated["coins"] = coins.toInt()
        return Progression.addExperience(
            safe.copy(inventory = updated, pvpPoints = pvp.toInt()),
            reward.experience
        )
    }

    data class ShopItem(val id: String, val price: Int, val quantity: Int = 1)

    /** Compra atómica: no descuenta monedas si el artículo o el saldo no son válidos. */
    fun purchase(progress: PlayerProgress, item: ShopItem): PlayerProgress? {
        if (item.id.isBlank() || item.id == "coins" || item.price <= 0 || item.quantity !in 1..SaveRules.MAX_ITEM_STACK ||
            progress.pvpPoints < 0 || progress.inventory.any { (id, quantity) ->
                id.isBlank() || quantity !in 0..SaveRules.MAX_ITEM_STACK
            }) return null
        val safe = SaveRules.sanitizeProgress(progress)
        val coins = safe.inventory["coins"] ?: 0
        if (coins < item.price) return null
        val current = safe.inventory[item.id] ?: 0
        if (current.toLong() + item.quantity > SaveRules.MAX_ITEM_STACK) return null
        val inventory = safe.inventory.toMutableMap()
        val remaining = coins - item.price
        if (remaining == 0) inventory.remove("coins") else inventory["coins"] = remaining
        inventory[item.id] = current + item.quantity
        return safe.copy(inventory = inventory)
    }

    private fun hasValidPlayerProgress(progress: PlayerProgress): Boolean {
        if (progress.level !in 1..Progression.MAX_LEVEL || progress.experience < 0 || progress.pvpPoints < 0) {
            return false
        }
        val experienceLimit = Progression.experienceRequiredForNextLevel(progress.level)
        if (experienceLimit == null && progress.experience != 0) return false
        if (experienceLimit != null && progress.experience >= experienceLimit) return false
        return progress.inventory.all { (id, quantity) ->
            id.isNotBlank() && quantity in 0..SaveRules.MAX_ITEM_STACK
        }
    }

    fun grantItem(progress: PlayerProgress, itemId: String, quantity: Int): PlayerProgress? {
        if (!hasValidPlayerProgress(progress) || itemId.isBlank() || quantity <= 0) return null
        val safe = SaveRules.sanitizeProgress(progress)
        val current = safe.inventory[itemId] ?: 0
        if (current.toLong() + quantity > SaveRules.MAX_ITEM_STACK) return null
        return safe.copy(inventory = safe.inventory + (itemId to (current + quantity)))
    }

    fun spendItem(progress: PlayerProgress, itemId: String, quantity: Int): PlayerProgress? {
        if (!hasValidPlayerProgress(progress) || itemId.isBlank() || quantity <= 0) return null
        val safe = SaveRules.sanitizeProgress(progress)
        val current = safe.inventory[itemId] ?: 0
        if (current < quantity) return null
        val inventory = safe.inventory.toMutableMap()
        if (current == quantity) inventory.remove(itemId) else inventory[itemId] = current - quantity
        return safe.copy(inventory = inventory)
    }

    data class DailyClaim(val progress: PlayerProgress, val claimedCount: Int)

    /** Límite diario explícito para que la capa de persistencia pueda impedir reclamaciones duplicadas. */
    fun claimDailyReward(
        progress: PlayerProgress,
        alreadyClaimedToday: Int,
        rewardCoins: Int,
        rewardExperience: Int
    ): DailyClaim? {
        if (alreadyClaimedToday !in 0 until MAX_DAILY_REWARDS) return null
        if (!hasValidPlayerProgress(progress) || progress.pvpPoints < 0) return null
        if (rewardCoins < 0 || rewardExperience < 0) return null
        val granted = if (rewardCoins == 0) SaveRules.sanitizeProgress(progress) else grantItem(progress, "coins", rewardCoins) ?: return null
        return DailyClaim(
            Progression.addExperience(granted, rewardExperience),
            alreadyClaimedToday + 1
        )
    }

    /** Evita estados imposibles que pueden provocar daños negativos o objetivos ambiguos. */
    fun validateBattleUnits(allies: List<CardUnit>, enemies: List<CardUnit>, allowKnockout: Boolean = false): List<String> {
        val errors = mutableListOf<String>()
        if (allies.isEmpty()) errors += "El equipo aliado está vacío."
        if (enemies.isEmpty()) errors += "El equipo rival está vacío."
        if (!allowKnockout) {
            if (allies.isNotEmpty() && allies.none { it.health > 0 }) errors += "El equipo aliado no tiene criaturas en pie."
            if (enemies.isNotEmpty() && enemies.none { it.health > 0 }) errors += "El equipo rival no tiene criaturas en pie."
        }
        val all = allies + enemies
        if (all.any { it.id.isBlank() || it.name.isBlank() }) errors += "Hay criaturas sin identificador o nombre."
        if (all.map { it.id }.distinct().size != all.size) errors += "Los identificadores de criatura deben ser únicos."
        if (all.any { it.maxHealth <= 0 || it.health !in 0..it.maxHealth || it.shield < 0 || it.poison < 0 }) {
            errors += "Hay estadísticas de combate fuera de rango."
        }
        return errors
    }

    /** La cola clasificada de cartas es exclusivamente 3 contra 3. */
    fun validateCompetitiveBattleUnits(allies: List<CardUnit>, enemies: List<CardUnit>, allowKnockout: Boolean = false): List<String> {
        val errors = validateBattleUnits(allies, enemies, allowKnockout).toMutableList()
        if (allies.size != 3) errors += "La Arena competitiva exige exactamente 3 criaturas aliadas."
        if (enemies.size != 3) errors += "La Arena competitiva exige exactamente 3 criaturas rivales."
        return errors
    }


    /**
     * Comprueba la integridad del estado completo: las cartas no pueden aparecer,
     * desaparecer ni cambiar de definición al pasar entre mano, robo y descarte.
     */
    fun validateBattleState(state: CardBattleState, competitive: Boolean = false): List<String> {
        val errors = mutableListOf<String>()
        if (state.turn < 1) errors += "El turno debe ser positivo."
        if (state.maxEnergy !in 1..MAX_BATTLE_ENERGY) errors += "La energía máxima está fuera de rango."
        if (state.energy !in 0..state.maxEnergy) errors += "La energía actual está fuera de rango."
        if (state.handLimit !in 1..MAX_BATTLE_HAND) errors += "El límite de mano está fuera de rango."
        if (state.hand.size > state.handLimit) errors += "La mano supera su límite."
        val cards = state.hand + state.drawPile + state.discardPile
        if (competitive) {
            if (cards.size != CardBattleEngine.DECK_SIZE) {
                errors += "El total de cartas del combate no coincide con el mazo inicial."
            }
            if (CardBattleEngine.validateCompetitiveDeck(cards).isNotEmpty()) {
                errors += "El combate contiene cartas no oficiales o modificadas."
            }
        } else {
            if (cards.any { it.id.isBlank() || it.name.isBlank() || it.description.isBlank() ||
                    it.energyCost !in 0..6 || it.value < 0 }) {
                errors += "Hay cartas con datos no válidos."
            }
            if (cards.groupBy { it.id }.any { (_, copies) ->
                    copies.size > (if (copies.first().rarity == CardRarity.LEGENDARY) 1 else 2) ||
                        copies.any { it != copies.first() }
                }) errors += "Hay copias de cartas incompatibles o por encima del límite."
            if (CardBattleEngine.validateDeck(cards).isNotEmpty()) {
                errors += "La composición de cartas del combate no cumple las reglas del mazo."
            }
        }
        errors += validateBattleUnits(state.allies, state.enemies, allowKnockout = true)
        val alliesKnockedOut = state.allies.none { it.health > 0 }
        val enemiesKnockedOut = state.enemies.none { it.health > 0 }
        val knockoutReached = alliesKnockedOut || enemiesKnockedOut
        if (alliesKnockedOut && enemiesKnockedOut) errors += "Los dos equipos no pueden quedar derrotados simultáneamente."
        if (state.finished != knockoutReached) errors += "El estado de finalización no coincide con los equipos."
        if (competitive) errors += validateCompetitiveBattleUnits(state.allies, state.enemies, allowKnockout = true)
        return errors.distinct()
    }

    private const val MAX_BATTLE_ENERGY = 6
    private const val MAX_BATTLE_HAND = 7

    fun safeBattleState(state: CardBattleState): CardBattleState {
        // Keep normalization aligned with validateBattleState and the actual card-engine rules.
        val maxEnergy = state.maxEnergy.coerceIn(1, MAX_BATTLE_ENERGY)
        val handLimit = state.handLimit.coerceIn(1, MAX_BATTLE_HAND)
        return state.copy(
            turn = state.turn.coerceAtLeast(1),
            maxEnergy = maxEnergy,
            energy = state.energy.coerceIn(0, maxEnergy),
            handLimit = handLimit,
            hand = state.hand.take(handLimit)
        )
    }
}
