package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TacticalBattleOutcomeTest {
    private fun state(allyHp: Int, enemyHp: Int) = TacticalBattleState(
        allies = listOf(TacticalFighter(30, allyHp), TacticalFighter(30, 0), TacticalFighter(30, 0)),
        enemies = listOf(TacticalFighter(30, enemyHp), TacticalFighter(30, 0), TacticalFighter(30, 0))
    )

    @Test fun playerWinsWhenAllRivalsFall() {
        assertEquals(TacticalWinner.PLAYER, TacticalBattleOutcome.winner(state(10, 0)))
    }
    @Test fun rivalWinsWhenAllAlliesFall() {
        assertEquals(TacticalWinner.RIVAL, TacticalBattleOutcome.winner(state(0, 10)))
    }
    @Test fun bothTeamsFallingIsDraw() {
        assertEquals(TacticalWinner.DRAW, TacticalBattleOutcome.winner(state(0, 0)))
    }
    @Test fun matchContinuesWhileBothTeamsHaveSurvivors() {
        assertEquals(TacticalWinner.NONE, TacticalBattleOutcome.winner(state(10, 12)))
    }
}
