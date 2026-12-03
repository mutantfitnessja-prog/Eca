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

    @Test
    fun oneHundredMetricProgressCasesRespectThresholdsAndSaturateSafely() {
        val amounts = listOf(1L, 2L, 3L, 7L, 10L, 99L, 1_000L, 1_000_000L, Long.MAX_VALUE - 1, Long.MAX_VALUE)
        AchievementRules.Metric.values().forEach { metric ->
            amounts.forEach { amount ->
                val state = AchievementRules.State()
                val updated = requireNotNull(AchievementRules.addProgress(state, metric, amount))
                assertEquals("metric=$metric amount=$amount", amount, updated.counters[metric])
                assertTrue("progress cannot unlock unrelated achievements for $metric/$amount",
                    AchievementRules.catalogue.filter { it.metric != metric }
                        .none { AchievementRules.isUnlocked(it, updated) })
                assertTrue("original state remains unchanged for $metric/$amount", state.counters.isEmpty())
            }
        }
    }

    @Test
    fun allOfficialAchievementsCanBeClaimedOnceWithoutChangingTheirDefinitions() {
        var state = AchievementRules.State()
        var player = PlayerProgress()
        AchievementRules.catalogue.forEach { definition ->
            val unlocked = AchievementRules.State(counters = mapOf(definition.metric to definition.target))
            val before = player
            val result = requireNotNull(AchievementRules.claim(definition, unlocked, player))
            assertTrue("claim ledger contains ${definition.id}", definition.id in result.state.claimedIds)
            assertEquals("definition remains official ${definition.id}",
                definition, AchievementRules.catalogue.first { it.id == definition.id })
            assertNull("duplicate claim rejected ${definition.id}",
                AchievementRules.claim(definition, result.state, result.progress))
            assertEquals("input player remains immutable ${definition.id}", before, player)
            player = result.progress
            state = state.copy(claimedIds = state.claimedIds + result.state.claimedIds)
        }
        assertEquals(AchievementRules.catalogue.map { it.id }.toSet(), state.claimedIds)
    }

    @Test
    fun invalidRewardDefinitionsCannotAppearUnlocked() {
        val validProgress = AchievementRules.State(mapOf(first.metric to first.target))
        val invalidDefinitions = listOf(
            first.copy(rewardCoins = -1),
            first.copy(rewardPvpPoints = -1),
            first.copy(rewardExperience = -1),
            first.copy(target = 0),
            first.copy(id = "")
        )
        invalidDefinitions.forEach { definition ->
            assertFalse(AchievementRules.isUnlocked(definition, validProgress))
        }
    }

    @Test fun invalidDuplicateDefinitionsAreRejected() {
        assertTrue(AchievementRules.validate(listOf(first, first)).isNotEmpty())
        assertEquals(0, AchievementRules.unlockedCount(listOf(first, first), AchievementRules.State()))
    }

    @Test
    fun achievementClaimsRejectCorruptWalletsWithoutSanitizingOrConsuming() {
        val state = AchievementRules.State(mapOf(first.metric to first.target))
        val invalidInventories = listOf(
            mapOf("coins" to -1),
            mapOf("" to 5),
            mapOf("coins" to SaveRules.MAX_ITEM_STACK + 1)
        )
        invalidInventories.forEachIndexed { index, inventory ->
            val player = PlayerProgress(inventory = inventory)
            assertNull("corrupt wallet rejected #$index", AchievementRules.claim(first, state, player))
            assertEquals("input wallet remains untouched #$index", inventory, player.inventory)
            assertFalse("achievement remains unclaimed #$index", first.id in state.claimedIds)
        }
    }

    @Test
    fun achievementClaimsRejectCorruptLevelAndExperienceWithoutConsuming() {
        val state = AchievementRules.State(mapOf(first.metric to first.target))
        val invalidProgress = listOf(
            PlayerProgress(level = 0),
            PlayerProgress(level = 1, experience = -1),
            PlayerProgress(level = 1, experience = 126),
            PlayerProgress(level = Progression.MAX_LEVEL, experience = 1)
        )
        invalidProgress.forEachIndexed { index, player ->
            assertNull("invalid progression rejected #$index", AchievementRules.claim(first, state, player))
            assertFalse("achievement remains unclaimed #$index", first.id in state.claimedIds)
        }
    }

    @Test
    fun achievementClaimsRejectNegativePvpPointsWithoutMutation() {
        val state = AchievementRules.State(mapOf(first.metric to first.target))
        val player = PlayerProgress(pvpPoints = -1)
        assertNull(AchievementRules.claim(first, state, player))
        assertEquals(-1, player.pvpPoints)
        assertFalse(first.id in state.claimedIds)
    }
}
