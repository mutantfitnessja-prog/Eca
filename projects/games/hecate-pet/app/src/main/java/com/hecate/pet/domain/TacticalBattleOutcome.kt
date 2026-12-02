package com.hecate.pet.domain

enum class TacticalWinner { PLAYER, RIVAL, DRAW, NONE }

object TacticalBattleOutcome {
    fun winner(state: TacticalBattleState): TacticalWinner {
        val playerAlive = state.allies.any { !it.isDefeated }
        val rivalAlive = state.enemies.any { !it.isDefeated }
        return when {
            playerAlive && rivalAlive -> TacticalWinner.NONE
            playerAlive -> TacticalWinner.PLAYER
            rivalAlive -> TacticalWinner.RIVAL
            else -> TacticalWinner.DRAW
        }
    }

    fun isFinished(state: TacticalBattleState): Boolean = winner(state) != TacticalWinner.NONE
}
