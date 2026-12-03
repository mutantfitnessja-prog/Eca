package com.hecate.pet.domain

/**
 * Pase de temporada determinista de 100 niveles.
 * La persistencia debe guardar claimedRewardIds por jugador/temporada y validar en servidor.
 */
object BattlePassRules {
    const val TIER_COUNT = 100
    const val MAX_TRACK_XP = 1_000_000

    enum class Track { FREE, PREMIUM }

    data class TierReward(
        val id: String,
        val tier: Int,
        val track: Track,
        val requiredXp: Int,
        val coins: Int,
        val pvpPoints: Int,
        val experience: Int,
        val itemId: String? = null,
        val itemQuantity: Int = 0
    )

    data class ClaimResult(
        val progress: PlayerProgress,
        val claimedRewardIds: Set<String>,
        val reward: TierReward
    )

    /** XP acumulada creciente; los 100 niveles pueden completarse sin saltos negativos. */
    fun requiredXpForTier(tier: Int): Int {
        val safeTier = tier.coerceIn(1, TIER_COUNT)
        val n = safeTier - 1
        return (1_000L * safeTier + 25L * n * (n + 1)).coerceAtMost(MAX_TRACK_XP.toLong()).toInt()
    }

    fun tierForXp(totalXp: Int): Int {
        val xp = totalXp.coerceIn(0, MAX_TRACK_XP)
        var low = 0
        var high = TIER_COUNT
        while (low < high) {
            val mid = (low + high + 1) ushr 1
            if (requiredXpForTier(mid) <= xp) low = mid else high = mid - 1
        }
        return low
    }

    fun rewardFor(tier: Int, track: Track): TierReward? {
        if (tier !in 1..TIER_COUNT) return null
        val premium = track == Track.PREMIUM
        val milestone = tier % 10 == 0
        val item = when {
            premium && milestone -> "reliquia_temporada_${tier}"
            premium && tier % 5 == 0 -> "fragmento_oscuro"
            !premium && milestone -> "polvo lunar"
            else -> null
        }
        val quantity = when {
            item == null -> 0
            item.startsWith("reliquia_") -> 1
            else -> if (milestone) 5 else 2
        }
        return TierReward(
            id = "season_${track.name.lowercase()}_tier_${tier}",
            tier = tier,
            track = track,
            requiredXp = requiredXpForTier(tier),
            coins = if (premium) 80 + tier * 4 else 35 + tier * 2,
            pvpPoints = if (premium && milestone) 8 else if (premium) 2 else 0,
            experience = if (premium) 30 + tier else 15 + tier / 2,
            itemId = item,
            itemQuantity = quantity
        )
    }

    fun claim(
        progress: PlayerProgress,
        seasonXp: Int,
        tier: Int,
        track: Track,
        premiumOwned: Boolean,
        claimedRewardIds: Set<String>
    ): ClaimResult? {
        val reward = rewardFor(tier, track) ?: return null
        if (track == Track.PREMIUM && !premiumOwned) return null
        val nextLevelXp = Progression.experienceRequiredForNextLevel(progress.level)
        val validProgress = progress.level in 1..Progression.MAX_LEVEL &&
            progress.experience >= 0 &&
            (nextLevelXp == null && progress.experience == 0 ||
                nextLevelXp != null && progress.experience < nextLevelXp) &&
            progress.pvpPoints >= 0 &&
            progress.inventory.all { (id, quantity) ->
                id.isNotBlank() && quantity in 0..SaveRules.MAX_ITEM_STACK
            }
        if (seasonXp !in 0..MAX_TRACK_XP || claimedRewardIds.any { it.isBlank() } || !validProgress) return null
        if (tierForXp(seasonXp) < tier) return null
        if (reward.id in claimedRewardIds) return null
        val safeProgress = SaveRules.sanitizeProgress(progress)
        val nextCoins = (safeProgress.inventory["coins"] ?: 0).toLong() + reward.coins.toLong()
        val nextPvp = safeProgress.pvpPoints.toLong() + reward.pvpPoints.toLong()
        if (nextCoins > SaveRules.MAX_ITEM_STACK || nextPvp > Int.MAX_VALUE) return null
        if (reward.itemId != null &&
            (safeProgress.inventory[reward.itemId] ?: 0).toLong() + reward.itemQuantity > SaveRules.MAX_ITEM_STACK) return null

        var updated = CompetitiveSystems.applyMatchReward(
            progress,
            CompetitiveSystems.MatchReward(reward.coins, reward.pvpPoints, reward.experience)
        )
        if (reward.itemId != null) {
            updated = CompetitiveSystems.grantItem(updated, reward.itemId, reward.itemQuantity) ?: return null
        }
        return ClaimResult(updated, claimedRewardIds + reward.id, reward)
    }

    /** Catálogo completo para UI/validación; no concede recompensas por sí mismo. */
    fun catalog(track: Track): List<TierReward> =
        (1..TIER_COUNT).mapNotNull { rewardFor(it, track) }
}
