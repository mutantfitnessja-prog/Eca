package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class SeasonSettlementRulesTest {
    private fun result(id: String, rating: Int, wins: Int = 0, losses: Int = 0, matches: Int = wins + losses) =
        SeasonSettlementRules.Result(id, rating, wins, losses, matches)

    @Test fun rankingIsDeterministicAndUsesTieBreakers() {
        val ranked = SeasonSettlementRules.ranking(listOf(
            result("z", 1500, 8, 2), result("b", 1500, 9, 1), result("a", 1500, 9, 1),
            result("lower", 1499, 10, 0)
        ))
        assertEquals(listOf("a", "b", "z", "lower"), ranked.map { it.playerId })
    }

    @Test fun invalidOrDuplicateResultsInvalidateWholeRanking() {
        assertTrue(SeasonSettlementRules.ranking(listOf(result("x", -1))).isEmpty())
        assertTrue(SeasonSettlementRules.ranking(listOf(result("x", 1000), result("x", 900))).isEmpty())
        assertTrue(SeasonSettlementRules.validateResults(listOf(result("x", 1000, 3, 0, 2))).isNotEmpty())
    }

    @Test fun leaderboardLimitIsApplied() {
        val results = (1..20).map { result("p$it", it * 10) }
        assertEquals(5, SeasonSettlementRules.ranking(results, 5).size)
        assertTrue(SeasonSettlementRules.ranking(results, 0).isEmpty())
    }

    @Test fun placementRewardsHaveDefinedTiers() {
        assertEquals(9999, SeasonSettlementRules.rewardForPlacement(1)?.coins)
        assertEquals("season-elite", SeasonSettlementRules.rewardForPlacement(2)?.titleId)
        assertEquals("season-veteran", SeasonSettlementRules.rewardForPlacement(10)?.titleId)
        assertNull(SeasonSettlementRules.rewardForPlacement(101))
        assertNull(SeasonSettlementRules.rewardForPlacement(0))
    }

    @Test fun settlementAssignsPlacementAfterStableRanking() {
        val settled = SeasonSettlementRules.settle("season-1", listOf(
            result("second", 1200), result("first", 1500), result("outside", 800)
        ))
        assertEquals(listOf("first", "second", "outside"), settled.map { it.playerId })
        assertEquals(listOf(1, 2, 3), settled.map { it.placement })
    }

    @Test fun blankSeasonOrInvalidResultsCannotSettle() {
        assertTrue(SeasonSettlementRules.settle("", listOf(result("p", 1000))).isEmpty())
        assertTrue(SeasonSettlementRules.settle("s1", listOf(result("p", 1000), result("p", 900))).isEmpty())
    }

    @Test fun claimGrantsSeasonRewardAndCannotBeRepeated() {
        val settlement = SeasonSettlementRules.settle("s1", listOf(result("p", 2000))).single()
        val claimed = SeasonSettlementRules.claim(settlement, SeasonSettlementRules.ClaimState(), PlayerProgress())!!
        assertEquals(9999, claimed.second.inventory["coins"])
        assertEquals(500, claimed.second.pvpPoints)
        assertNull(SeasonSettlementRules.claim(settlement, claimed.first, claimed.second))
    }

    @Test fun claimRejectsForgedRewardAndInvalidKeyState() {
        val settlement = SeasonSettlementRules.settle("s1", listOf(result("p", 2000))).single()
        assertNull(SeasonSettlementRules.claim(settlement.copy(reward = settlement.reward.copy(coins = 1)),
            SeasonSettlementRules.ClaimState(), PlayerProgress()))
        assertNull(SeasonSettlementRules.claim(settlement, SeasonSettlementRules.ClaimState(setOf("")), PlayerProgress()))
    }

    @Test fun claimKeysCannotCollideWhenIdsContainSeparators() {
        val first = SeasonSettlementRules.Settlement(
            "season:alpha", "player", 1, SeasonSettlementRules.rewardForPlacement(1)!!
        )
        val second = SeasonSettlementRules.Settlement(
            "season", "alpha:player", 1, SeasonSettlementRules.rewardForPlacement(1)!!
        )
        val firstClaim = SeasonSettlementRules.claim(first, SeasonSettlementRules.ClaimState(), PlayerProgress())!!
        assertNotNull(SeasonSettlementRules.claim(second, firstClaim.first, PlayerProgress()))
    }

    @Test fun claimRejectsCurrencyOverflowWithoutChangingClaimState() {
        val settlement = SeasonSettlementRules.settle("s1", listOf(result("p", 2000))).single()
        val state = SeasonSettlementRules.ClaimState()
        val player = PlayerProgress(inventory = mapOf("coins" to SaveRules.MAX_ITEM_STACK))
        assertNull(SeasonSettlementRules.claim(settlement, state, player))
        assertTrue(state.claimedKeys.isEmpty())
    }

    @Test fun claimRejectsPvpOverflow() {
        val settlement = SeasonSettlementRules.settle("s1", listOf(result("p", 2000))).single()
        assertNull(SeasonSettlementRules.claim(settlement, SeasonSettlementRules.ClaimState(),
            PlayerProgress(pvpPoints = Int.MAX_VALUE)))
    }
    @Test
    fun seasonClaimsRejectCorruptWalletsWithoutSanitizingOrConsuming() {
        val settlement = SeasonSettlementRules.settle("s1", listOf(result("p", 2000))).single()
        val state = SeasonSettlementRules.ClaimState()
        val invalidInventories = listOf(
            mapOf("coins" to -1),
            mapOf("" to 5),
            mapOf("coins" to SaveRules.MAX_ITEM_STACK + 1)
        )
        invalidInventories.forEachIndexed { index, inventory ->
            val player = PlayerProgress(inventory = inventory)
            assertNull("corrupt wallet rejected #$index",
                SeasonSettlementRules.claim(settlement, state, player))
            assertEquals("wallet remains unchanged #$index", inventory, player.inventory)
            assertTrue("claim ledger remains empty #$index", state.claimedKeys.isEmpty())
        }
    }

    @Test
    fun seasonClaimsRejectCorruptLevelAndExperienceWithoutConsumingClaim() {
        val settlement = SeasonSettlementRules.settle("s1", listOf(result("p", 2000))).single()
        val state = SeasonSettlementRules.ClaimState()
        val invalidProgress = listOf(
            PlayerProgress(level = 0),
            PlayerProgress(level = 1, experience = -1),
            PlayerProgress(level = 1, experience = 126),
            PlayerProgress(level = Progression.MAX_LEVEL, experience = 1)
        )
        invalidProgress.forEachIndexed { index, player ->
            assertNull("invalid progression rejected #$index",
                SeasonSettlementRules.claim(settlement, state, player))
            assertTrue("claim ledger remains empty #$index", state.claimedKeys.isEmpty())
        }
    }

    @Test
    fun seasonClaimsRejectNegativePvpPointsWithoutMutation() {
        val settlement = SeasonSettlementRules.settle("s1", listOf(result("p", 2000))).single()
        val state = SeasonSettlementRules.ClaimState()
        val player = PlayerProgress(pvpPoints = -1)
        assertNull(SeasonSettlementRules.claim(settlement, state, player))
        assertEquals(-1, player.pvpPoints)
        assertTrue(state.claimedKeys.isEmpty())
    }

}
