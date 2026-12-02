package com.hecate.pet.domain

data class TacticalPracticeReward(val experience: Int, val coins: Int, val pvpPoints: Int)

object TacticalPracticeRewards {
    /** Las partidas de entrenamiento no conceden puntos PvP ni moneda premium. */
    fun forResult(winner: TacticalWinner): TacticalPracticeReward = when (winner) {
        TacticalWinner.PLAYER -> TacticalPracticeReward(experience = 25, coins = 15, pvpPoints = 0)
        TacticalWinner.RIVAL -> TacticalPracticeReward(experience = 8, coins = 4, pvpPoints = 0)
        TacticalWinner.DRAW -> TacticalPracticeReward(experience = 12, coins = 7, pvpPoints = 0)
        TacticalWinner.NONE -> TacticalPracticeReward(experience = 0, coins = 0, pvpPoints = 0)
    }

    /** Abona solo XP y moneda blanda local; nunca concede puntos PvP competitivos. */
    fun applyToProgress(progress: PlayerProgress, winner: TacticalWinner): PlayerProgress {
        val safeProgress = SaveRules.sanitizeProgress(progress)
        val reward = forResult(winner)
        if (winner == TacticalWinner.NONE) return safeProgress
        val withExperience = Progression.addExperience(safeProgress, reward.experience)
        val currentCoins = (withExperience.inventory["moon-coins"] ?: 0).coerceAtLeast(0)
        val nextCoins = (currentCoins.toLong() + reward.coins.toLong())
            .coerceAtMost(SaveRules.MAX_ITEM_STACK.toLong()).toInt()
        return withExperience.copy(
            pvpPoints = safeProgress.pvpPoints,
            inventory = withExperience.inventory + ("moon-coins" to nextCoins)
        )
    }
}
