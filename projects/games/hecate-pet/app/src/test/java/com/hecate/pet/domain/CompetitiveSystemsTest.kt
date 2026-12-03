package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class CompetitiveSystemsTest {
    private fun progress(coins: Int = 100) = PlayerProgress(inventory = mapOf("coins" to coins))

    @Test fun matchmakingWidensGraduallyAndSelectsClosestEligibleRival() {
        val me = CompetitiveSystems.MatchProfile("me", 1000, 10)
        val candidates = listOf(
            CompetitiveSystems.MatchProfile("far", 1500, 10),
            CompetitiveSystems.MatchProfile("near", 1040, 10)
        )
        assertEquals("near", CompetitiveSystems.findOpponent(me, candidates, 0)?.profile?.playerId)
        assertNull(CompetitiveSystems.findOpponent(me, candidates, 0)?.takeIf { it.profile.playerId == "far" })
        assertEquals(600, CompetitiveSystems.matchmakingWindow(30))
    }

    @Test fun matchmakingAvoidsImmediateRematchesAndOtherRegions() {
        val me = CompetitiveSystems.MatchProfile("me", 1000, 5, "es", "rival")
        val candidates = listOf(
            CompetitiveSystems.MatchProfile("rival", 1000, 5, "es"),
            CompetitiveSystems.MatchProfile("other-region", 1000, 5, "us")
        )
        assertNull(CompetitiveSystems.findOpponent(me, candidates, 60))
    }

    @Test fun ratingChangesAreBoundedAndDrawsAreSupported() {
        assertTrue(CompetitiveSystems.calculateRating(1000, 1000, true) > 1000)
        assertTrue(CompetitiveSystems.calculateRating(1000, 1000, false) < 1000)
        assertEquals(1000, CompetitiveSystems.calculateRating(1000, 1000, false, draw = true))
        assertEquals(10000, CompetitiveSystems.calculateRating(10000, 0, true))
        assertEquals(0, CompetitiveSystems.calculateRating(0, 10000, false))
    }

    @Test fun surrenderAndTooShortMatchesGiveNoReward() {
        assertEquals(0, CompetitiveSystems.matchReward(true, surrendered = true, verifiedTurnCount = 8).coins)
        assertEquals(0, CompetitiveSystems.matchReward(true, verifiedTurnCount = 1).experience)
        assertTrue(CompetitiveSystems.matchReward(true, verifiedTurnCount = 3).pvpPoints >
            CompetitiveSystems.matchReward(false, verifiedTurnCount = 3).pvpPoints)
    }

    @Test fun purchaseIsAtomicAndRejectsOverspendingOrOverflow() {
        val before = progress(10)
        assertNull(CompetitiveSystems.purchase(before, CompetitiveSystems.ShopItem("skin", 11)))
        assertEquals(before, CompetitiveSystems.purchase(before, CompetitiveSystems.ShopItem("skin", 0)) ?: before)
        val bought = CompetitiveSystems.purchase(before, CompetitiveSystems.ShopItem("skin", 5, 2))!!
        assertEquals(5, bought.inventory["coins"])
        assertEquals(2, bought.inventory["skin"])
        assertNull(CompetitiveSystems.purchase(
            PlayerProgress(inventory = mapOf("coins" to 10, "skin" to SaveRules.MAX_ITEM_STACK)),
            CompetitiveSystems.ShopItem("skin", 1)
        ))
    }

    @Test fun purchaseRejectsCorruptInventoryInsteadOfSilentlySanitizingIt() {
        val offer = CompetitiveSystems.ShopItem("skin", 5, 1)
        assertNull(CompetitiveSystems.purchase(
            PlayerProgress(inventory = mapOf("coins" to -1, "skin" to 0)), offer
        ))
        assertNull(CompetitiveSystems.purchase(
            PlayerProgress(inventory = mapOf("coins" to 10, "" to 1)), offer
        ))
        assertNull(CompetitiveSystems.purchase(
            PlayerProgress(inventory = mapOf("coins" to 10, "shard" to SaveRules.MAX_ITEM_STACK + 1)), offer
        ))
    }

    @Test
    fun purchaseRejectsNegativePvpBalanceWithoutNormalizingPlayerProgress() {
        val corrupted = PlayerProgress(
            pvpPoints = -7,
            inventory = mapOf("coins" to 100)
        )
        val result = CompetitiveSystems.purchase(
            corrupted,
            CompetitiveSystems.ShopItem("skin", 10)
        )

        assertNull(result)
        assertEquals(-7, corrupted.pvpPoints)
        assertEquals(100, corrupted.inventory["coins"])
    }

    @Test
    fun purchaseRejectsInvalidLevelAndExperienceWithoutChangingWallet() {
        val invalidStates = listOf(
            PlayerProgress(level = 0, inventory = mapOf("coins" to 100)),
            PlayerProgress(level = 1, experience = -1, inventory = mapOf("coins" to 100)),
            PlayerProgress(level = 1, experience = 125, inventory = mapOf("coins" to 100)),
            PlayerProgress(level = Progression.MAX_LEVEL, experience = 1, inventory = mapOf("coins" to 100))
        )
        invalidStates.forEachIndexed { index, invalid ->
            assertNull("purchase rejects corrupt progression #$index",
                CompetitiveSystems.purchase(invalid, CompetitiveSystems.ShopItem("skin", 10)))
            assertEquals("wallet remains unchanged #$index", 100, invalid.inventory["coins"])
        }
    }

    @Test
    fun inventoryMutationsRejectCorruptProgressionWithoutChangingWallet() {
        val invalidStates = listOf(
            PlayerProgress(level = 0, inventory = mapOf("coins" to 100)),
            PlayerProgress(level = 1, experience = -1, inventory = mapOf("coins" to 100)),
            PlayerProgress(level = 1, experience = 125, inventory = mapOf("coins" to 100)),
            PlayerProgress(level = Progression.MAX_LEVEL, experience = 1, inventory = mapOf("coins" to 100)),
            PlayerProgress(pvpPoints = -1, inventory = mapOf("coins" to 100))
        )
        invalidStates.forEachIndexed { index, invalid ->
            assertNull("grant rejects invalid progress #$index",
                CompetitiveSystems.grantItem(invalid, "shard", 1))
            assertNull("spend rejects invalid progress #$index",
                CompetitiveSystems.spendItem(invalid, "coins", 1))
            assertNull("purchase rejects invalid progress #$index",
                CompetitiveSystems.purchase(invalid, CompetitiveSystems.ShopItem("skin", 1)))
            assertEquals("source wallet unchanged #$index", 100, invalid.inventory["coins"])
        }
    }

    @Test fun inventoryGrantsAndSpendingNeverCreateNegativeBalances() {
        assertNull(CompetitiveSystems.grantItem(progress(), "shard", -1))
        assertNull(CompetitiveSystems.spendItem(progress(), "missing", 1))
        val granted = CompetitiveSystems.grantItem(progress(), "shard", 3)!!
        assertEquals(3, granted.inventory["shard"])
        val spent = CompetitiveSystems.spendItem(granted, "shard", 3)!!
        assertFalse(spent.inventory.containsKey("shard"))
    }

    @Test fun dailyRewardHasExplicitCap() {
        assertNull(CompetitiveSystems.claimDailyReward(progress(), 10, 5, 5))
        assertNotNull(CompetitiveSystems.claimDailyReward(progress(), 9, 5, 5))
    }

    @Test fun battleUnitValidationRejectsDuplicateIdsAndInvalidStats() {
        assertTrue(CompetitiveSystems.validateBattleUnits(
            listOf(CardUnit("same", "A", 10)),
            listOf(CardUnit("same", "B", 10))
        ).isNotEmpty())
        assertTrue(CompetitiveSystems.validateBattleUnits(
            listOf(CardUnit("a", "A", 10, health = 11)),
            listOf(CardUnit("e", "E", 10))
        ).isNotEmpty())
        assertTrue(CompetitiveSystems.validateBattleUnits(
            listOf(CardUnit("a", "A", 10)),
            listOf(CardUnit("e", "E", 10))
        ).isEmpty())
    }

    @Test fun safeBattleStateClampsCorruptValues() {
        val safe = CompetitiveSystems.safeBattleState(
            CardBattleState(energy = 99, maxEnergy = 4, handLimit = 2,
                hand = emptyList(), drawPile = emptyList(), allies = emptyList(), enemies = emptyList())
        )
        assertEquals(4, safe.energy)
        assertEquals(2, safe.handLimit)
    }

    @Test fun rankTiersHaveClearBoundariesAndClampExtremeRatings() {
        assertEquals(CompetitiveSystems.RankTier.BRONZE, CompetitiveSystems.rankTier(1199))
        assertEquals(CompetitiveSystems.RankTier.SILVER, CompetitiveSystems.rankTier(1200))
        assertEquals(CompetitiveSystems.RankTier.GOLD, CompetitiveSystems.rankTier(1500))
        assertEquals(CompetitiveSystems.RankTier.PLATINUM, CompetitiveSystems.rankTier(1800))
        assertEquals(CompetitiveSystems.RankTier.DIAMOND, CompetitiveSystems.rankTier(2100))
        assertEquals(CompetitiveSystems.RankTier.MYTHIC, CompetitiveSystems.rankTier(2400))
        assertEquals(CompetitiveSystems.RankTier.BRONZE, CompetitiveSystems.rankTier(-100))
    }

    @Test fun seasonResetPreservesProgressButCompressesExtremeRatings() {
        assertEquals(1000, CompetitiveSystems.seasonResetRating(1000))
        assertEquals(1500, CompetitiveSystems.seasonResetRating(2000))
        assertEquals(500, CompetitiveSystems.seasonResetRating(0))
        assertEquals(3250, CompetitiveSystems.seasonResetRating(5500))
    }

    @Test fun leaderboardIsDeterministicAndRemovesInvalidOrDuplicatePlayers() {
        val entries = listOf(
            CompetitiveSystems.LeaderboardEntry("b", "Beta", 1500, 10, 3),
            CompetitiveSystems.LeaderboardEntry("a", "Alpha", 1500, 12, 4),
            CompetitiveSystems.LeaderboardEntry("b", "Beta duplicate", 1900, 99, 0),
            CompetitiveSystems.LeaderboardEntry("", "Invalid", 3000, 1, 0),
            CompetitiveSystems.LeaderboardEntry("c", "Gamma", -50, 0, 2)
        )
        val ranked = CompetitiveSystems.leaderboard(entries)
        assertEquals(listOf("b", "a", "c"), ranked.map { it.playerId })
        assertEquals(1900, ranked.first().rating)
        assertEquals(3, ranked.size)
        assertEquals(ranked, CompetitiveSystems.leaderboard(entries.reversed()))
        assertEquals("b", CompetitiveSystems.leaderboard(entries, 1).single().playerId)
        assertTrue(CompetitiveSystems.leaderboard(entries, 0).isEmpty())
    }

    @Test fun ratingCalculationClampsInputsAndNeverEscapesLegalRange() {
        assertTrue(CompetitiveSystems.calculateRating(Int.MIN_VALUE, Int.MAX_VALUE, false) in 0..10_000)
        assertTrue(CompetitiveSystems.calculateRating(Int.MAX_VALUE, Int.MIN_VALUE, true) in 0..10_000)
        assertEquals(0, CompetitiveSystems.calculateRating(Int.MIN_VALUE, Int.MAX_VALUE, false))
        assertEquals(10_000, CompetitiveSystems.calculateRating(Int.MAX_VALUE, Int.MIN_VALUE, true))
    }

    @Test fun seasonResetIsStableAtBothRatingExtremes() {
        assertEquals(500, CompetitiveSystems.seasonResetRating(Int.MIN_VALUE))
        assertEquals(5_500, CompetitiveSystems.seasonResetRating(Int.MAX_VALUE))
        assertEquals(1_000, CompetitiveSystems.seasonResetRating(1_000))
    }

    @Test fun leaderboardSanitizesNegativeCountersAndKeepsBestDuplicateProfile() {
        val entries = listOf(
            CompetitiveSystems.LeaderboardEntry("p1", "Zulu", 1200, -4, -2),
            CompetitiveSystems.LeaderboardEntry("p1", "Alpha", 1200, 3, 1),
            CompetitiveSystems.LeaderboardEntry("p2", "Beta", 1199, 0, 0)
        )
        val ranked = CompetitiveSystems.leaderboard(entries)
        assertEquals(listOf("p1", "p2"), ranked.map { it.playerId })
        assertEquals("Alpha", ranked.first().displayName)
        assertEquals(3, ranked.first().wins)
        assertEquals(1, ranked.first().losses)
        assertEquals(ranked, CompetitiveSystems.leaderboard(entries.reversed()))
    }

    @Test fun winStreakRewardsAreCappedAndNeverNegative() {
        assertEquals(0, CompetitiveSystems.winStreakReward(-3).coins)
        assertEquals(25, CompetitiveSystems.winStreakReward(5).coins)
        assertEquals(25, CompetitiveSystems.winStreakReward(99).coins)
    }
    @Test fun battleValidationRejectsTeamsWithNoLivingCreatures() {
        val defeatedAlly = CardUnit("a", "Aliada", 20, health = 0)
        val defeatedEnemy = CardUnit("e", "Rival", 20, health = 0)

        assertTrue(CompetitiveSystems.validateBattleUnits(
            listOf(defeatedAlly), listOf(CardUnit("e2", "Rival vivo", 20))
        ).isNotEmpty())
        assertTrue(CompetitiveSystems.validateBattleUnits(
            listOf(CardUnit("a2", "Aliada viva", 20)), listOf(defeatedEnemy)
        ).isNotEmpty())
    }

    @Test fun matchmakingRejectsInvalidProfilesAndDeduplicatesCandidates() {
        val me = CompetitiveSystems.MatchProfile("me", 1000, 10, " ES ")
        val candidates = listOf(
            CompetitiveSystems.MatchProfile("bad-level", 1000, 101, "es"),
            CompetitiveSystems.MatchProfile("bad-rating", 10001, 10, "es"),
            CompetitiveSystems.MatchProfile("bad-region", 1000, 10, " "),
            CompetitiveSystems.MatchProfile("rival", 1050, 20, "es"),
            CompetitiveSystems.MatchProfile("rival", 1001, 20, "es")
        )

        val selected = CompetitiveSystems.findOpponent(me, candidates, 0)

        assertEquals("rival", selected?.profile?.playerId)
        assertEquals(1, selected?.ratingGap)
        assertEquals(selected, CompetitiveSystems.findOpponent(me, candidates.reversed(), 0))
        assertNull(CompetitiveSystems.findOpponent(
            CompetitiveSystems.MatchProfile("me", 1000, 0, "es"), candidates, 30
        ))
    }

    @Test fun matchmakingWindowHasStableBoundariesAndNeverNarrowsForLongWaits() {
        assertEquals(100, CompetitiveSystems.matchmakingWindow(-10))
        assertEquals(100, CompetitiveSystems.matchmakingWindow(4))
        assertEquals(175, CompetitiveSystems.matchmakingWindow(5))
        assertEquals(275, CompetitiveSystems.matchmakingWindow(10))
        assertEquals(400, CompetitiveSystems.matchmakingWindow(20))
        assertEquals(600, CompetitiveSystems.matchmakingWindow(30))
        assertEquals(600, CompetitiveSystems.matchmakingWindow(Int.MAX_VALUE))
    }

    @Test fun matchmakingAcceptsExactRatingBoundaryAndRejectsOnePointBeyond() {
        val player = CompetitiveSystems.MatchProfile("me", 1000, 25, "es")
        val exact = CompetitiveSystems.MatchProfile("exact", 1100, 25, "ES")
        val outside = CompetitiveSystems.MatchProfile("outside", 1101, 25, "es")

        assertEquals("exact", CompetitiveSystems.findOpponent(player, listOf(outside, exact), 0)?.profile?.playerId)
        assertNull(CompetitiveSystems.findOpponent(player, listOf(outside), 0))
        assertEquals("outside", CompetitiveSystems.findOpponent(player, listOf(outside), 5)?.profile?.playerId)
    }

    @Test fun matchmakingNeverPairsAPlayerWithItselfEvenWhenCandidateIdsRepeat() {
        val player = CompetitiveSystems.MatchProfile("same-id", 1000, 10)
        val candidates = listOf(
            CompetitiveSystems.MatchProfile("same-id", 1000, 10),
            CompetitiveSystems.MatchProfile("opponent", 1000, 10)
        )
        assertEquals("opponent", CompetitiveSystems.findOpponent(player, candidates, 0)?.profile?.playerId)
    }


    @Test
    fun oneHundredInventoryGrantAndSpendCasesRemainAtomicAndBounded() {
        val itemIds = (1..10).map { "material-$it" }
        val quantities = listOf(1, 2, 3, 5, 10, 25, 50, 100, 500, 1_000)
        var cases = 0
        itemIds.forEach { itemId ->
            quantities.forEach { quantity ->
                val original = PlayerProgress(inventory = mapOf("coins" to 100))
                val granted = requireNotNull(CompetitiveSystems.grantItem(original, itemId, quantity))
                assertEquals("grant $itemId x$quantity", quantity, granted.inventory[itemId])
                assertEquals("grant preserves coins $itemId x$quantity", 100, granted.inventory["coins"])
                val spent = requireNotNull(CompetitiveSystems.spendItem(granted, itemId, quantity))
                assertFalse("full spend removes stack $itemId x$quantity", spent.inventory.containsKey(itemId))
                assertEquals("full spend preserves coins $itemId x$quantity", 100, spent.inventory["coins"])
                assertEquals("original remains unchanged $itemId x$quantity",
                    mapOf("coins" to 100), original.inventory)
                assertNull("overspend rejected $itemId x$quantity",
                    CompetitiveSystems.spendItem(granted, itemId, quantity + 1))
                cases++
            }
        }
        assertEquals(100, cases)
    }


    @Test
    fun itemGrantAndSpendRejectCorruptInventoryWithoutSanitizingIt() {
        val corruptInventories = listOf(
            mapOf("coins" to -1),
            mapOf("" to 1),
            mapOf("shard" to SaveRules.MAX_ITEM_STACK + 1)
        )
        corruptInventories.forEachIndexed { index, inventory ->
            val corrupt = PlayerProgress(inventory = inventory)
            assertNull("grant rejects corrupt inventory #$index",
                CompetitiveSystems.grantItem(corrupt, "shard", 1))
            assertNull("spend rejects corrupt inventory #$index",
                CompetitiveSystems.spendItem(corrupt, "shard", 1))
            assertNull("daily claim rejects corrupt inventory #$index",
                CompetitiveSystems.claimDailyReward(corrupt, 0, 0, 1))
            assertEquals("source inventory unchanged #$index", inventory, corrupt.inventory)
        }
    }

    @Test
    fun dailyRewardWithZeroCoinsStillGrantsExperienceAndEnforcesDailyLimit() {
        val result = requireNotNull(CompetitiveSystems.claimDailyReward(progress(), 0, 0, 25))
        assertEquals(1, result.claimedCount)
        assertEquals(100, result.progress.inventory["coins"])
        assertEquals(25, result.progress.experience)
        assertNull(CompetitiveSystems.claimDailyReward(result.progress, 10, 0, 25))
    }


    @Test
    fun oneHundredDailyRewardCasesRespectClaimCountAndExactWalletChanges() {
        var cases = 0
        (0 until CompetitiveSystems.MAX_DAILY_REWARDS).forEach { claimed ->
            (1..10).forEach { reward ->
                val before = PlayerProgress(inventory = mapOf("coins" to 100))
                val result = requireNotNull(CompetitiveSystems.claimDailyReward(
                    before, claimed, reward, reward
                ))
                assertEquals("claim counter $claimed reward $reward",
                    claimed + 1, result.claimedCount)
                assertEquals("coin balance $claimed reward $reward",
                    100 + reward, result.progress.inventory["coins"])
                assertEquals("experience $claimed reward $reward",
                    reward, result.progress.experience)
                assertEquals("source remains unchanged $claimed reward $reward",
                    100, before.inventory["coins"])
                cases++
            }
        }
        assertEquals(100, cases)
        assertNull(CompetitiveSystems.claimDailyReward(
            PlayerProgress(), CompetitiveSystems.MAX_DAILY_REWARDS, 1, 1
        ))
    }

    @Test
    fun matchmakingDuplicateProfilesWithEqualRatingGapHaveStableTieBreakers() {
        val player = CompetitiveSystems.MatchProfile("me", 1000, 20, "es")
        val duplicateA = CompetitiveSystems.MatchProfile("rival", 990, 10, "es", "previous-a")
        val duplicateB = CompetitiveSystems.MatchProfile("rival", 1010, 30, "es", "previous-b")
        val candidates = listOf(duplicateB, duplicateA)
        val selected = CompetitiveSystems.findOpponent(player, candidates, 0)
        assertEquals(duplicateA, selected?.profile)
        assertEquals(selected, CompetitiveSystems.findOpponent(player, candidates.reversed(), 0))
    }

    @Test
    fun matchmakingTieBreaksDistinctOpponentsByStablePlayerId() {
        val player = CompetitiveSystems.MatchProfile("me", 1000, 20, "es")
        val candidates = listOf(
            CompetitiveSystems.MatchProfile("z-rival", 990, 10, "es"),
            CompetitiveSystems.MatchProfile("a-rival", 1010, 10, "es")
        )
        val expected = CompetitiveSystems.findOpponent(player, candidates, 0)
        assertEquals("a-rival", expected?.profile?.playerId)
        assertEquals(expected, CompetitiveSystems.findOpponent(player, candidates.reversed(), 0))
    }

    @Test
    fun matchRewardApplicationRejectsCorruptWalletsAndNegativeRewardsAtomically() {
        val invalidStates = listOf(
            PlayerProgress(inventory = mapOf("coins" to -1)),
            PlayerProgress(inventory = mapOf("" to 1)),
            PlayerProgress(inventory = mapOf("coins" to SaveRules.MAX_ITEM_STACK + 1)),
            PlayerProgress(pvpPoints = -1)
        )
        invalidStates.forEach { invalid ->
            val result = CompetitiveSystems.applyMatchReward(
                invalid, CompetitiveSystems.MatchReward(10, 2, 5)
            )
            assertEquals(invalid, result)
        }
        val valid = progress(100)
        val negativeReward = CompetitiveSystems.MatchReward(-1, 2, 5)
        assertEquals(valid, CompetitiveSystems.applyMatchReward(valid, negativeReward))
    }

    @Test
    fun matchRewardApplicationRejectsCurrencyAndPvpOverflowWithoutPartialMutation() {
        val coinOverflow = PlayerProgress(inventory = mapOf("coins" to SaveRules.MAX_ITEM_STACK - 1))
        assertEquals(coinOverflow, CompetitiveSystems.applyMatchReward(
            coinOverflow, CompetitiveSystems.MatchReward(2, 0, 10)
        ))
        val pvpOverflow = PlayerProgress(pvpPoints = Int.MAX_VALUE)
        assertEquals(pvpOverflow, CompetitiveSystems.applyMatchReward(
            pvpOverflow, CompetitiveSystems.MatchReward(0, 1, 10)
        ))
    }

    @Test
    fun validMatchRewardsApplyAllCurrenciesAndExperienceTogether() {
        val before = PlayerProgress(inventory = mapOf("coins" to 100), pvpPoints = 20)
        val after = CompetitiveSystems.applyMatchReward(
            before, CompetitiveSystems.MatchReward(35, 12, 45)
        )
        assertEquals(135, after.inventory["coins"])
        assertEquals(32, after.pvpPoints)
        assertEquals(45, after.experience)
        assertEquals(100, before.inventory["coins"])
        assertEquals(20, before.pvpPoints)
    }

}
