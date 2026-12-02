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
}
