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
    @Test fun claimingLocalWinAddsExperienceAndSoftCurrencyOnly() {
        val initial = PlayerProgress(level = 1, experience = 0, pvpPoints = 17)
        val updated = TacticalPracticeRewards.applyToProgress(initial, TacticalWinner.PLAYER)
        assertEquals(25, updated.experience)
        assertEquals(15, updated.inventory["moon-coins"])
        assertEquals(17, updated.pvpPoints)
    }

    @Test fun claimingLossAndDrawAddsTheirReducedRewards() {
        val loss = TacticalPracticeRewards.applyToProgress(PlayerProgress(), TacticalWinner.RIVAL)
        val draw = TacticalPracticeRewards.applyToProgress(PlayerProgress(), TacticalWinner.DRAW)
        assertEquals(8, loss.experience)
        assertEquals(4, loss.inventory["moon-coins"])
        assertEquals(12, draw.experience)
        assertEquals(7, draw.inventory["moon-coins"])
    }

    @Test fun unfinishedMatchCannotGrantRewards() {
        val initial = PlayerProgress(level = 3, experience = 12, pvpPoints = 5, inventory = mapOf("moon-coins" to 9))
        assertEquals(initial, TacticalPracticeRewards.applyToProgress(initial, TacticalWinner.NONE))
    }

    @Test fun malformedProgressIsSanitizedBeforeRewardCredit() {
        val malformed = PlayerProgress(
            level = 0, experience = -10, pvpPoints = -4,
            inventory = mapOf("moon-coins" to -20, "" to 3)
        )
        val updated = TacticalPracticeRewards.applyToProgress(malformed, TacticalWinner.PLAYER)
        assertEquals(1, updated.level)
        assertEquals(25, updated.experience)
        assertEquals(0, updated.pvpPoints)
        assertEquals(15, updated.inventory["moon-coins"])
        assertTrue("" !in updated.inventory)
    }

    @Test fun softCurrencyRespectsInventoryStackLimit() {
        val initial = PlayerProgress(inventory = mapOf("moon-coins" to SaveRules.MAX_ITEM_STACK - 2))
        val updated = TacticalPracticeRewards.applyToProgress(initial, TacticalWinner.PLAYER)
        assertEquals(SaveRules.MAX_ITEM_STACK, updated.inventory["moon-coins"])
    }

    @Test fun lossAndDrawAreSmallerThanWin() {
        assertTrue(TacticalPracticeRewards.forResult(TacticalWinner.RIVAL).experience < TacticalPracticeRewards.forResult(TacticalWinner.PLAYER).experience)
        assertTrue(TacticalPracticeRewards.forResult(TacticalWinner.DRAW).experience < TacticalPracticeRewards.forResult(TacticalWinner.PLAYER).experience)
    }
}
