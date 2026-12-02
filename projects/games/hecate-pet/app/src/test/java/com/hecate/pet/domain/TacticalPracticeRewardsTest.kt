package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalPracticeRewardsTest {
    @Test fun localWinRewardHasNoCompetitivePoints() {
        val reward = TacticalPracticeRewards.forResult(TacticalWinner.PLAYER)
        assertEquals(25, reward.experience)
        assertEquals(15, reward.coins)
        assertEquals(0, reward.pvpPoints)
    }
    @Test fun unfinishedMatchHasNoReward() {
        assertEquals(0, TacticalPracticeRewards.forResult(TacticalWinner.NONE).experience)
    }
    @Test fun lossAndDrawAreSmallerThanWin() {
        assertTrue(TacticalPracticeRewards.forResult(TacticalWinner.RIVAL).experience < TacticalPracticeRewards.forResult(TacticalWinner.PLAYER).experience)
        assertTrue(TacticalPracticeRewards.forResult(TacticalWinner.DRAW).experience < TacticalPracticeRewards.forResult(TacticalWinner.PLAYER).experience)
    }
}
