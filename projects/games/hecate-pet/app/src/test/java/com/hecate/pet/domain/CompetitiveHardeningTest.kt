package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

/** Regression matrix: edge cases across the ranked queue, ladder and economy. */
class CompetitiveHardeningTest {
    @Test
    fun ratingEnginePassesFiftyDeterministicWinLossRegressionCases() {
        val matchups = listOf(
            0 to 0, 0 to 1000, 0 to 10000, 1 to 9999, 100 to 9000,
            500 to 5000, 999 to 1001, 1000 to 1000, 1001 to 999, 1199 to 1200,
            1200 to 1199, 1499 to 1500, 1500 to 1499, 1799 to 1800, 1800 to 1799,
            1999 to 2000, 2000 to 1999, 2100 to 2400, 2400 to 2100, 3000 to 7000,
            5000 to 5000, 7000 to 3000, 9000 to 100, 9999 to 1, 10000 to 10000
        )
        assertEquals(50, matchups.size * 2)
        matchups.forEach { (own, rival) ->
            val win = CompetitiveSystems.calculateRating(own, rival, won = true)
            val loss = CompetitiveSystems.calculateRating(own, rival, won = false)
            assertTrue("win $own vs $rival must stay bounded", win in 0..10_000)
            assertTrue("loss $own vs $rival must stay bounded", loss in 0..10_000)
            assertTrue("win $own vs $rival must not reduce rating", win >= own)
            assertTrue("loss $own vs $rival must not increase rating", loss <= own)
            assertEquals("win result must be deterministic", win,
                CompetitiveSystems.calculateRating(own, rival, won = true))
            assertEquals("loss result must be deterministic", loss,
                CompetitiveSystems.calculateRating(own, rival, won = false))
        }
    }

    @Test
    fun matchmakingWindowHasTenStableBoundaryCases() {
        val cases = listOf(
            0 to 100, 4 to 100, 5 to 175, 9 to 175, 10 to 275,
            19 to 275, 20 to 400, 29 to 400, 30 to 600, Int.MAX_VALUE to 600
        )
        cases.forEach { (wait, expected) ->
            assertEquals("wait=$wait", expected, CompetitiveSystems.matchmakingWindow(wait))
        }
    }

    @Test
    fun ratingNeverEscapesBoundsAcrossTwentyFourExtremeMatchups() {
        val ratings = listOf(0, 1, 50, 100, 500, 999, 1000, 1001, 1200, 1500, 1999, 2000, 2400, 5000, 9999, 10000)
        ratings.forEach { own ->
            ratings.forEach { opponent ->
                val win = CompetitiveSystems.calculateRating(own, opponent, won = true)
                val loss = CompetitiveSystems.calculateRating(own, opponent, won = false)
                assertTrue("win $own vs $opponent", win in 0..10000)
                assertTrue("loss $own vs $opponent", loss in 0..10000)
                assertTrue("win should not lower rating $own vs $opponent", win >= own)
                assertTrue("loss should not raise rating $own vs $opponent", loss <= own)
            }
        }
    }

    @Test
    fun rankThresholdsAreConsistentAtBothSidesOfEveryBoundary() {
        val cases = listOf(
            0 to CompetitiveSystems.RankTier.BRONZE,
            1199 to CompetitiveSystems.RankTier.BRONZE,
            1200 to CompetitiveSystems.RankTier.SILVER,
            1499 to CompetitiveSystems.RankTier.SILVER,
            1500 to CompetitiveSystems.RankTier.GOLD,
            1799 to CompetitiveSystems.RankTier.GOLD,
            1800 to CompetitiveSystems.RankTier.PLATINUM,
            2099 to CompetitiveSystems.RankTier.PLATINUM,
            2100 to CompetitiveSystems.RankTier.DIAMOND,
            2399 to CompetitiveSystems.RankTier.DIAMOND,
            2400 to CompetitiveSystems.RankTier.MYTHIC,
            10000 to CompetitiveSystems.RankTier.MYTHIC
        )
        cases.forEach { (rating, tier) -> assertEquals("rating=$rating", tier, CompetitiveSystems.rankTier(rating)) }
    }

    @Test
    fun rewardAndWalletRulesRejectNegativeAndOverflowInputs() {
        val base = PlayerProgress(inventory = mapOf("coins" to 100))
        assertNull(CompetitiveSystems.purchase(base, CompetitiveSystems.ShopItem("skin", -1)))
        assertNull(CompetitiveSystems.purchase(base, CompetitiveSystems.ShopItem("", 1)))
        assertNull(CompetitiveSystems.purchase(base, CompetitiveSystems.ShopItem("coins", 1)))
        assertNull(CompetitiveSystems.purchase(base, CompetitiveSystems.ShopItem("skin", 101)))
        assertNull(CompetitiveSystems.purchase(base, CompetitiveSystems.ShopItem("skin", 1, 0)))
        assertNull(CompetitiveSystems.grantItem(base, "", 1))
        assertNull(CompetitiveSystems.grantItem(base, "shard", 0))
        assertNull(CompetitiveSystems.spendItem(base, "shard", 1))
        assertNull(CompetitiveSystems.spendItem(base, "shard", 0))
        assertNull(CompetitiveSystems.claimDailyReward(base, -1, 1, 1))
        assertNull(CompetitiveSystems.claimDailyReward(base, 0, -1, 1))
        assertNull(CompetitiveSystems.claimDailyReward(base, 0, 1, -1))
        assertEquals(0, CompetitiveSystems.matchReward(true, surrendered = true, verifiedTurnCount = 99).coins)
        assertEquals(0, CompetitiveSystems.matchReward(true, verifiedTurnCount = 0).coins)
        assertEquals(0, CompetitiveSystems.winStreakReward(-100).pvpPoints)
        assertEquals(10, CompetitiveSystems.winStreakReward(100).pvpPoints)
    }

    @Test
    fun teamSelectionAlwaysReturnsThreeDistinctAvailableIds() {
        val available = (1..12).map { "creature-$it" }
        var selected = TeamSelection.initial(available)
        assertEquals(3, selected.size)
        assertTrue(selected.all { it in available })
        repeat(12) { index ->
            val id = available[(index + 3) % available.size]
            selected = TeamSelection.update(selected, id, true, available)
            assertEquals(3, selected.size)
            assertEquals(3, selected.distinct().size)
            assertTrue(selected.all { it in available })
        }
        repeat(12) { index ->
            val id = available[index]
            selected = TeamSelection.update(selected, id, false, available)
            assertEquals(3, selected.size)
            assertTrue(selected.all { it in available })
        }
    }

    @Test
    fun matchmakingRejectsSelfInvalidAndCrossRegionCandidates() {
        val player = CompetitiveSystems.MatchProfile("player", 1000, 20, "es")
        val invalids = listOf(
            CompetitiveSystems.MatchProfile("", 1000, 20, "es"),
            CompetitiveSystems.MatchProfile("bad-rating", -1, 20, "es"),
            CompetitiveSystems.MatchProfile("bad-level", 1000, 101, "es"),
            CompetitiveSystems.MatchProfile("blank-region", 1000, 20, " "),
            CompetitiveSystems.MatchProfile("other-region", 1000, 20, "us"),
            CompetitiveSystems.MatchProfile("too-far", 5000, 20, "es"),
            player,
            CompetitiveSystems.MatchProfile("recent", 1000, 20, "es", "player")
        )
        assertNull(CompetitiveSystems.findOpponent(player, invalids, 60))
    }

    @Test
    fun safeBattleStateAlwaysProducesValidatorCompatibleEnergyAndHandLimits() {
        val state = CardBattleState(
            turn = Int.MIN_VALUE,
            energy = Int.MAX_VALUE,
            maxEnergy = Int.MAX_VALUE,
            handLimit = Int.MAX_VALUE,
            hand = emptyList(),
            drawPile = emptyList(),
            discardPile = emptyList(),
            allies = emptyList(),
            enemies = emptyList()
        )

        val safe = CompetitiveSystems.safeBattleState(state)

        assertEquals(1, safe.turn)
        assertEquals(6, safe.maxEnergy)
        assertEquals(6, safe.energy)
        assertEquals(7, safe.handLimit)
        assertTrue(safe.hand.size <= safe.handLimit)
        assertTrue(CompetitiveSystems.validateBattleState(safe).none {
            it.contains("energía") || it.contains("límite de mano") || it.contains("supera su límite")
        })
    }

    @Test
    fun pvpReportsRejectForgedWinnerSelfMatchesAndImpossibleSurrenders() {
        val valid = PvpIntegrityRules.MatchReport(
            matchId = "m-1", playerId = "p1", opponentId = "p2",
            winnerId = "p1", turns = 3, actionCount = 5
        )
        assertTrue(PvpIntegrityRules.validate(valid).isEmpty())
        assertTrue(PvpIntegrityRules.isRewardEligible(valid))
        assertFalse(PvpIntegrityRules.isRewardEligible(valid.copy(winnerId = "p2")))
        assertTrue(PvpIntegrityRules.validate(valid.copy(winnerId = "intruder")).isNotEmpty())
        assertTrue(PvpIntegrityRules.validate(valid.copy(opponentId = "p1")).isNotEmpty())
        assertTrue(PvpIntegrityRules.validate(valid.copy(surrenderedBy = "p1")).isNotEmpty())
        assertTrue(PvpIntegrityRules.validate(valid.copy(surrenderedBy = "intruder")).isNotEmpty())
        assertFalse(PvpIntegrityRules.isRewardEligible(valid.copy(turns = 1)))
        assertFalse(PvpIntegrityRules.isRewardEligible(valid.copy(actionCount = 1)))
    }

    @Test
    fun pvpReportsRejectOutOfRangeCountersAndSurrenderWinnerConflict() {
        val valid = PvpIntegrityRules.MatchReport("m", "p1", "p2", "p1", 2, 2)
        assertTrue(PvpIntegrityRules.validate(valid.copy(turns = 501)).isNotEmpty())
        assertTrue(PvpIntegrityRules.validate(valid.copy(actionCount = 5001)).isNotEmpty())
        assertTrue(PvpIntegrityRules.validate(valid.copy(winnerId = "p1", surrenderedBy = "p1")).isNotEmpty())
        assertTrue(PvpIntegrityRules.validate(valid.copy(winnerId = null, surrenderedBy = "p2")).isNotEmpty())
    }
}
