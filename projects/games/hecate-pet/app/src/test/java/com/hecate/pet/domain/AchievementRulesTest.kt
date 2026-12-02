package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class AchievementRulesTest {
    private val first = AchievementRules.catalogue.first()
    private fun progress(coins: Int = 0) = PlayerProgress(inventory = if (coins == 0) emptyMap() else mapOf("coins" to coins))

    @Test fun catalogueContainsTenUniqueValidMilestones() {
        assertEquals(10, AchievementRules.catalogue.size)
        assertTrue(AchievementRules.validate(AchievementRules.catalogue).isEmpty())
        assertEquals(10, AchievementRules.catalogue.map { it.id }.distinct().size)
    }

    @Test fun progressIsPositiveAndSaturatesWithoutOverflow() {
        assertNull(AchievementRules.addProgress(AchievementRules.State(), first.metric, 0))
        val almostMax = AchievementRules.State(mapOf(first.metric to Long.MAX_VALUE - 1))
        assertEquals(Long.MAX_VALUE, AchievementRules.addProgress(almostMax, first.metric, 10)!!.counters[first.metric])
    }

    @Test fun invalidExistingStateCannotBeAdvanced() {
        val invalid = AchievementRules.State(mapOf(first.metric to -1))
        assertNull(AchievementRules.addProgress(invalid, first.metric, 1))
    }

    @Test fun achievementUnlocksAtThreshold() {
        val before = AchievementRules.State(mapOf(first.metric to 0))
        val after = AchievementRules.addProgress(before, first.metric, 1)!!
        assertFalse(AchievementRules.isUnlocked(first, before))
        assertTrue(AchievementRules.isUnlocked(first, after))
    }

    @Test fun claimGrantsRewardsAndMarksIdExactlyOnce() {
        val state = AchievementRules.State(mapOf(first.metric to 1))
        val claimed = AchievementRules.claim(first, state, progress())!!
        assertEquals(50, claimed.progress.inventory["coins"])
        assertEquals(5, claimed.progress.pvpPoints)
        assertTrue(first.id in claimed.state.claimedIds)
        assertNull(AchievementRules.claim(first, claimed.state, claimed.progress))
    }

    @Test fun lockedOrInvalidAchievementsCannotBeClaimed() {
        assertNull(AchievementRules.claim(first, AchievementRules.State(), progress()))
        assertNull(AchievementRules.claim(first.copy(rewardCoins = -1),
            AchievementRules.State(mapOf(first.metric to 1)), progress()))
    }

    @Test fun claimRejectsForgedRewardsEvenWhenAmountsAreWithinLimits() {
        val forged = first.copy(rewardCoins = 1, rewardPvpPoints = 1, rewardExperience = 1)
        val state = AchievementRules.State(mapOf(first.metric to first.target))
        assertNull(AchievementRules.claim(forged, state, progress()))
        assertTrue(state.claimedIds.isEmpty())
    }

    @Test fun rewardOverflowRejectsClaimWithoutMutatingOriginalState() {
        val state = AchievementRules.State(mapOf(first.metric to 1))
        val player = progress(SaveRules.MAX_ITEM_STACK)
        assertNull(AchievementRules.claim(first, state, player))
        assertFalse(first.id in state.claimedIds)
    }

    @Test fun pvpOverflowRejectsClaim() {
        val definition = first.copy(rewardPvpPoints = 10)
        val state = AchievementRules.State(mapOf(definition.metric to definition.target))
        assertNull(AchievementRules.claim(definition, state, PlayerProgress(pvpPoints = Int.MAX_VALUE)))
    }

    @Test fun completionPercentageUsesDefinitionsAndUnlockState() {
        val oneUnlocked = AchievementRules.State(mapOf(first.metric to first.target))
        assertEquals(10, AchievementRules.completionPercent(AchievementRules.catalogue, oneUnlocked))
        assertEquals(0, AchievementRules.completionPercent(emptyList(), oneUnlocked))
        assertEquals(0, AchievementRules.completionPercent(
            listOf(first, first), oneUnlocked
        ))
    }

    @Test fun invalidDuplicateDefinitionsAreRejected() {
        assertTrue(AchievementRules.validate(listOf(first, first)).isNotEmpty())
        assertEquals(0, AchievementRules.unlockedCount(listOf(first, first), AchievementRules.State()))
    }
}
