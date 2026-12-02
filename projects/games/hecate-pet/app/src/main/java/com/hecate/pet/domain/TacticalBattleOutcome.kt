package com.hecate.pet.domain

enum class TacticalWinner { PLAYER, RIVAL, DRAW, NONE }

object TacticalBattleOutcome {
    const val MAX_TURNS = 40

    fun winner(state: TacticalBattleState): TacticalWinner {
        val playerAlive = state.allies.any { !it.isDefeated }
        val rivalAlive = state.enemies.any { !it.isDefeated }
        return when {
            playerAlive && !rivalAlive -> TacticalWinner.PLAYER
            !playerAlive && rivalAlive -> TacticalWinner.RIVAL
            !playerAlive && !rivalAlive -> TacticalWinner.DRAW
            state.turn > MAX_TURNS -> {
                val playerRemaining = state.allies.sumOf { it.health + it.shield }
                val rivalRemaining = state.enemies.sumOf { it.health + it.shield }
                when {
                    playerRemaining > rivalRemaining -> TacticalWinner.PLAYER
                    rivalRemaining > playerRemaining -> TacticalWinner.RIVAL
                    else -> TacticalWinner.DRAW
                }
            }
            else -> TacticalWinner.NONE
        }
    }

    fun isFinished(state: TacticalBattleState): Boolean = winner(state) != TacticalWinner.NONE
}
