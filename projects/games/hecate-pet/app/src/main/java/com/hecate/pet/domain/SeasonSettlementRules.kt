package com.hecate.pet.domain

/** Cierre competitivo de temporada con clasificación determinista y premios reclamables una vez. */
object SeasonSettlementRules {
    data class Result(
        val playerId: String,
        val rating: Int,
        val wins: Int,
        val losses: Int,
        val matches: Int
    )

    data class Reward(
        val coins: Int,
        val pvpPoints: Int,
        val experience: Int,
        val titleId: String?
    )

    data class Settlement(
        val seasonId: String,
        val playerId: String,
        val placement: Int,
        val reward: Reward
    )

    data class ClaimState(val claimedKeys: Set<String> = emptySet())

    fun validateResults(results: List<Result>): List<String> = buildList {
        if (results.any {
            it.playerId.isBlank() || it.rating !in CompetitiveSystems.MIN_RATING..CompetitiveSystems.MAX_RATING ||
                it.wins < 0 || it.losses < 0 || it.matches < 0 ||
                it.wins.toLong() + it.losses.toLong() > it.matches.toLong()
        }) add("Hay resultados de temporada inválidos.")
        if (results.map { it.playerId }.distinct().size != results.size) add("Hay jugadores duplicados.")
    }

    fun ranking(results: List<Result>, limit: Int = 100): List<Result> {
        if (limit <= 0 || validateResults(results).isNotEmpty()) return emptyList()
        return results.sortedWith(
            compareByDescending<Result> { it.rating }
                .thenByDescending { it.wins }
                .thenBy { it.losses }
                .thenBy { it.playerId }
        ).take(limit)
    }

    fun rewardForPlacement(placement: Int): Reward? = when (placement) {
        1 -> Reward(9999, 500, 5000, "season-champion")
        in 2..3 -> Reward(7500, 350, 3500, "season-elite")
        in 4..10 -> Reward(5000, 250, 2500, "season-veteran")
        in 11..50 -> Reward(2500, 125, 1500, null)
        in 51..100 -> Reward(1000, 50, 750, null)
        else -> null
    }

    fun settle(seasonId: String, results: List<Result>): List<Settlement> {
        if (seasonId.isBlank() || validateResults(results).isNotEmpty()) return emptyList()
        return ranking(results, Int.MAX_VALUE).mapIndexedNotNull { index, result ->
            val placement = index + 1
            val reward = rewardForPlacement(placement) ?: return@mapIndexedNotNull null
            Settlement(seasonId, result.playerId, placement, reward)
        }
    }

    fun claim(
        settlement: Settlement,
        state: ClaimState,
        progress: PlayerProgress
    ): Pair<ClaimState, PlayerProgress>? {
        if (settlement.seasonId.isBlank() || settlement.playerId.isBlank() ||
            settlement.placement <= 0 || rewardForPlacement(settlement.placement) != settlement.reward ||
            state.claimedKeys.any { it.isBlank() }) return null
        // Length-prefixing prevents collisions when IDs themselves contain separators.
        val key = "${settlement.seasonId.length}:${settlement.seasonId}${settlement.playerId.length}:${settlement.playerId}"
        if (key in state.claimedKeys) return null
        // Rechazar datos corruptos antes de sanear: nunca convertir una cartera inválida en reclamable.
        val experienceLimit = Progression.experienceRequiredForNextLevel(progress.level)
        val validProgress = progress.level in 1..Progression.MAX_LEVEL &&
            progress.experience >= 0 &&
            (experienceLimit == null && progress.experience == 0 ||
                experienceLimit != null && progress.experience < experienceLimit) &&
            progress.pvpPoints >= 0 && progress.inventory.all { (id, quantity) ->
                id.isNotBlank() && quantity in 0..SaveRules.MAX_ITEM_STACK
            }
        if (!validProgress) return null
        val safe = SaveRules.sanitizeProgress(progress)
        val coins = (safe.inventory["coins"] ?: 0).toLong() + settlement.reward.coins
        val pvp = safe.pvpPoints.toLong() + settlement.reward.pvpPoints
        if (coins > SaveRules.MAX_ITEM_STACK || pvp > Int.MAX_VALUE) return null
        val inventory = safe.inventory.toMutableMap()
        if (settlement.reward.coins > 0) inventory["coins"] = coins.toInt()
        val updated = Progression.addExperience(
            safe.copy(inventory = inventory, pvpPoints = pvp.toInt()),
            settlement.reward.experience
        )
        return (state.copy(claimedKeys = state.claimedKeys + key)) to updated
    }
}
