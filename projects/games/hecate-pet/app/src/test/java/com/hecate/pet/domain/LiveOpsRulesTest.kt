package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class LiveOpsRulesTest {
    @Test fun energyRegenerationHandlesOfflineTimeAndClockRollback() {
        val state = EnergyRules.EnergyState(2, 1_000)
        assertEquals(EnergyRules.EnergyState(5, 1_900), EnergyRules.regenerate(state, 2_000, 10, 300))
        assertEquals(state, EnergyRules.regenerate(state, 900, 10, 300))
        assertEquals(EnergyRules.EnergyState(10, 2_000), EnergyRules.regenerate(EnergyRules.EnergyState(10, 100), 2_000, 10, 300))
    }

    @Test fun energyRegenerationRejectsNegativeClockAndCorruptTimestamp() {
        val corrupt = EnergyRules.EnergyState(4, Long.MIN_VALUE)
        assertEquals(EnergyRules.EnergyState(4, 0), EnergyRules.regenerate(corrupt, -1, 10, 300))
        assertEquals(EnergyRules.EnergyState(4, 0), EnergyRules.regenerate(corrupt, 10, 10, 300).copy(updatedAtEpochSeconds = 0))
    }

    @Test
    fun energyRegenerationHandlesExtremeTimestampsWithoutOverflow() {
        val almostMax = EnergyRules.EnergyState(0, Long.MAX_VALUE - 5)
        assertEquals(almostMax, EnergyRules.regenerate(
            almostMax, Long.MAX_VALUE, cap = 10, secondsPerPoint = 10
        ))

        val hugeOfflinePeriod = EnergyRules.EnergyState(0, 0)
        assertEquals(EnergyRules.EnergyState(1, 1), EnergyRules.regenerate(
            hugeOfflinePeriod, Long.MAX_VALUE, cap = 1, secondsPerPoint = 1
        ))
    }

    @Test
    fun energyRegenerationBoundsExtremeCapsAndIntervals() {
        val extreme = EnergyRules.regenerate(
            EnergyRules.EnergyState(0, 0),
            nowEpochSeconds = 20_000,
            cap = Int.MAX_VALUE,
            secondsPerPoint = Long.MIN_VALUE
        )
        assertEquals(EnergyRules.EnergyState(10_000, 10_000), extreme)

        val minimumCap = EnergyRules.regenerate(
            EnergyRules.EnergyState(0, 0),
            nowEpochSeconds = 5,
            cap = Int.MIN_VALUE,
            secondsPerPoint = Long.MIN_VALUE
        )
        assertEquals(EnergyRules.EnergyState(1, 1), minimumCap)
    }

    @Test fun energySpendingIsAtomicAndRejectsInvalidAmounts() {
        val state = EnergyRules.EnergyState(5, 100)
        assertEquals(2, EnergyRules.spend(state, 3)!!.value)
        assertNull(EnergyRules.spend(state, 0))
        assertNull(EnergyRules.spend(state, 6))
    }

    @Test fun energySpendingUsesBoundedCapAndRejectsCorruptEnergyWithoutMutation() {
        val overCap = EnergyRules.EnergyState(11, 100)
        assertNull(EnergyRules.spend(overCap, 1, cap = 10))
        val valid = EnergyRules.EnergyState(10, 100)
        assertEquals(9, EnergyRules.spend(valid, 1, cap = Int.MAX_VALUE)!!.value)
        assertNull(EnergyRules.spend(valid, 1, cap = Int.MIN_VALUE))
    }

    @Test fun questProgressCapsAtTargetAndCannotBeClaimedTwice() {
        val quest = DailyQuestRules.Quest("wins", 3, 50, 20)
        val initial = DailyQuestRules.Progress("wins", 0, false)
        val complete = DailyQuestRules.advance(quest, initial, 99)!!
        assertEquals(3, complete.count)
        val claimed = DailyQuestRules.markClaimed(quest, complete)!!
        assertNull(DailyQuestRules.markClaimed(quest, claimed))
    }

    @Test fun dailyQuestRejectsCorruptProgressAndRequiresExactCompletion() {
        val quest = DailyQuestRules.Quest("wins", 3, 50, 20)
        assertNull(DailyQuestRules.advance(quest, DailyQuestRules.Progress("wins", -1, false), 1))
        assertNull(DailyQuestRules.advance(quest, DailyQuestRules.Progress("wins", 4, false), 1))
        assertFalse(DailyQuestRules.canClaim(quest, DailyQuestRules.Progress("wins", 4, false)))
        assertTrue(DailyQuestRules.canClaim(quest, DailyQuestRules.Progress("wins", 3, false)))
        assertNull(DailyQuestRules.markClaimed(quest, DailyQuestRules.Progress("wins", 3, true)))
    }

    @Test
    fun dailyQuestProgressRejectsNegativeRewardDefinitionsWithoutMutation() {
        val progress = DailyQuestRules.Progress("daily-win", 2, false)
        val invalidCoinReward = DailyQuestRules.Quest("daily-win", 5, -1, 10)
        val invalidExperienceReward = DailyQuestRules.Quest("daily-win", 5, 10, -1)

        assertNull(DailyQuestRules.advance(invalidCoinReward, progress, 1))
        assertNull(DailyQuestRules.advance(invalidExperienceReward, progress, 1))
        assertEquals(2, progress.count)
        assertFalse(progress.claimed)
    }

    @Test
    fun dailyQuestClaimRejectsNegativeRewardsEvenWhenObjectiveIsComplete() {
        val complete = DailyQuestRules.Progress("daily-win", 5, false)
        val negativeCoins = DailyQuestRules.Quest("daily-win", 5, -1, 10)
        val negativeExperience = DailyQuestRules.Quest("daily-win", 5, 10, -1)

        assertFalse(DailyQuestRules.canClaim(negativeCoins, complete))
        assertFalse(DailyQuestRules.canClaim(negativeExperience, complete))
        assertNull(DailyQuestRules.markClaimed(negativeCoins, complete))
        assertNull(DailyQuestRules.markClaimed(negativeExperience, complete))
        assertFalse(complete.claimed)
    }

    @Test fun craftingConsumesInputsAndAddsOutputAtomically() {
        val recipe = CraftingRules.Recipe("amulet", mapOf("shard" to 3, "herb" to 2), "shard", 1)
        assertNull(CraftingRules.craft(mapOf("shard" to 3, "herb" to 2), recipe))
        val valid = recipe.copy(outputId = "lunar-amulet")
        val result = CraftingRules.craft(mapOf("shard" to 3, "herb" to 2), valid)!!
        assertEquals(mapOf("lunar-amulet" to 1), result)
        assertNull(CraftingRules.craft(mapOf("shard" to 1), valid))
    }

    @Test fun craftingAndShopRejectCorruptInventoryWithoutNormalizingIt() {
        val recipe = CraftingRules.Recipe("potion", mapOf("herb" to 1), "potion", 1)
        assertNull(CraftingRules.craft(mapOf("herb" to -1), recipe))
        assertNull(CraftingRules.craft(mapOf("" to 2, "herb" to 1), recipe))
        val offer = ShopRules.Offer("skin", "skin", 5, 0, 1)
        assertNull(ShopRules.purchase(mapOf("coins" to -5), offer))
        assertNull(ShopRules.purchase(mapOf("coins" to 10, "" to 1), offer))
    }

    @Test fun evolutionRequiresLevelPvpAndMaterials() {
        val player = LegacyEvolutionRules.Player(30, 100, mapOf("moonstone" to 2), setOf("wolf"))
        val req = LegacyEvolutionRules.Requirement(25, 80, mapOf("moonstone" to 2))
        val evolved = LegacyEvolutionRules.evolve(player, "wolf", "dire-wolf", req)!!
        assertEquals(setOf("dire-wolf"), evolved.ownedIds)
        assertEquals(20, evolved.pvpPoints)
        assertTrue(evolved.inventory.isEmpty())
        assertNull(LegacyEvolutionRules.evolve(player, "wolf", "dire-wolf", req.copy(level = 31)))
    }

    @Test fun lootPityGuaranteesAfterConfiguredMisses() {
        val drops = listOf(LootRules.Drop("common", 1, 90), LootRules.Drop("legendary", 1, 10, pityPriority = 1))
        assertEquals("common", LootRules.draw(drops, 0, 0, 3)!!.itemId)
        assertEquals("legendary", LootRules.draw(drops, 0, 2, 3)!!.itemId)
        assertNull(LootRules.draw(drops, 100, 0))
    }

    @Test fun lootReturnsConfiguredQuantityAndRejectsCorruptDropData() {
        val drops = listOf(LootRules.Drop("shard", 4, 100))
        val result = LootRules.draw(drops, 0, 0)!!
        assertEquals("shard", result.itemId)
        assertEquals(4, result.quantity)
        assertNull(LootRules.draw(listOf(LootRules.Drop("shard", 0, 100)), 0, 0))
        assertNull(LootRules.draw(listOf(LootRules.Drop("shard", 1, 100, pityPriority = -1)), 0, 0))
        assertNull(LootRules.draw(drops, 0, -1))
        assertNull(LootRules.draw(drops, 0, 0, -1))
    }

    @Test fun shopDiscountAndPurchaseAreBoundedAndAtomic() {
        val offer = ShopRules.Offer("sale", "skin", 101, 20, 1)
        assertEquals(80, ShopRules.finalPrice(offer))
        assertEquals(mapOf("coins" to 20, "skin" to 1), ShopRules.purchase(mapOf("coins" to 100), offer))
        assertNull(ShopRules.purchase(mapOf("coins" to 79), offer))
    }

    @Test fun shopCannotConvertCoinsIntoCoinsOrExceedSafeStackLimit() {
        val coinOffer = ShopRules.Offer("coin-loop", "coins", 1, 0, 10)
        assertNull(ShopRules.purchase(mapOf("coins" to 100), coinOffer))
        val normalOffer = ShopRules.Offer("skin", "skin", 1, 0, 1)
        assertNull(ShopRules.purchase(mapOf("coins" to 100), normalOffer, maxStack = Int.MAX_VALUE))
    }

    @Test fun surrenderedMatchRequiresAnExplicitWinnerAndDrawsAreNotRewardEligible() {
        val base = PvpIntegrityRules.MatchReport("m2", "p1", "p2", null, 5, 12)
        assertFalse(PvpIntegrityRules.isRewardEligible(base))
        assertTrue(PvpIntegrityRules.validate(base.copy(surrenderedBy = "p2")).isNotEmpty())
    }

    @Test fun losingPlayerCannotClaimWinnerRewardsFromOpponentVictory() {
        val opponentWon = PvpIntegrityRules.MatchReport("m-loss", "p1", "p2", "p2", 5, 12)
        assertTrue(PvpIntegrityRules.validate(opponentWon).isEmpty())
        assertFalse(PvpIntegrityRules.isRewardEligible(opponentWon))
        val playerWon = opponentWon.copy(winnerId = "p1")
        assertTrue(PvpIntegrityRules.isRewardEligible(playerWon))
    }

    @Test fun pvpReportRejectsImpossibleWinnerAndSelfMatch() {
        val valid = PvpIntegrityRules.MatchReport("m1", "p1", "p2", "p1", 5, 12)
        assertTrue(PvpIntegrityRules.validate(valid).isEmpty())
        assertTrue(PvpIntegrityRules.isRewardEligible(valid))
        val invalid = valid.copy(winnerId = "intruder")
        assertTrue(PvpIntegrityRules.validate(invalid).isNotEmpty())
        assertFalse(PvpIntegrityRules.isRewardEligible(invalid))
    }

    @Test fun seasonUsesHalfOpenTimeWindow() {
        val season = SeasonRules.Season("s1", 100, 200)
        assertFalse(SeasonRules.isActive(season, 99))
        assertTrue(SeasonRules.isActive(season, 100))
        assertFalse(SeasonRules.isActive(season, 200))
        assertEquals(1, SeasonRules.daysRemaining(season, 199))
    }

    @Test fun seasonCountdownRoundsPartialDaysUpAndNeverGoesNegative() {
        val season = SeasonRules.Season("season-2", 1_000, 1_000 + 86_400L + 1L)
        assertEquals(2, SeasonRules.daysRemaining(season, 1_000))
        assertEquals(1, SeasonRules.daysRemaining(season, 1_001))
        assertEquals(0, SeasonRules.daysRemaining(season, season.endsAt))
        assertEquals(0, SeasonRules.daysRemaining(season, season.endsAt + 1))
    }

    @Test fun malformedSeasonWindowsCannotActivateOrProduceCountdowns() {
        val blankId = SeasonRules.Season(" ", 100, 200)
        val reversed = SeasonRules.Season("s", 200, 100)
        val zeroLength = SeasonRules.Season("s", 100, 100)
        val negativeStart = SeasonRules.Season("s", -1, 100)
        listOf(blankId, reversed, zeroLength, negativeStart).forEach { season ->
            assertFalse(SeasonRules.isActive(season, 150))
            assertEquals(0, SeasonRules.daysRemaining(season, 150))
        }
    }

    @Test fun seasonCountdownHandlesVeryLargeValidWindowsWithoutIntegerOverflow() {
        val season = SeasonRules.Season("long-season", 0, Long.MAX_VALUE)
        assertTrue(SeasonRules.isActive(season, 0))
        assertEquals(Int.MAX_VALUE, SeasonRules.daysRemaining(season, 0))
    }

    @Test fun rewardLedgerPreventsDuplicateAndDailyOverflow() {
        val first = RewardLedgerRules.claim(RewardLedgerRules.Ledger(emptySet(), 0), "daily-1")!!
        assertNull(RewardLedgerRules.claim(first, "daily-1"))
        assertNull(RewardLedgerRules.claim(first.copy(totalClaimed = 10), "daily-2"))
        assertNull(RewardLedgerRules.claim(first.copy(claimedIds = first.claimedIds + ""), "daily-2"))
        assertNull(RewardLedgerRules.claim(first, "daily-2", dailyLimit = Int.MAX_VALUE))
        assertNull(RewardLedgerRules.claim(first.copy(totalClaimed = 0), "daily-2"))
        assertNull(RewardLedgerRules.claim(first.copy(totalClaimed = 2), "daily-2"))
        assertNull(RewardLedgerRules.claim(first.copy(claimedIds = first.claimedIds + "forged-a" + "forged-b"), "daily-2"))
    }

    @Test fun trainingRejectsCorruptStatsAndLevelCapsAboveGameMaximum() {
        val valid = CreatureTrainingRules.CreatureStats(10, 5, 4, 100, 10)
        assertNull(CreatureTrainingRules.train(valid, "attack", 1, maxLevel = 101))
        assertNull(CreatureTrainingRules.train(valid.copy(attack = 1_000_001), "attack", 1))
        assertNull(CreatureTrainingRules.train(valid.copy(trainingPoints = -1), "health", 1))
        assertNull(CreatureTrainingRules.train(valid.copy(health = 0), "health", 1))
    }

    @Test fun trainingConsumesPointsAndClampsStats() {
        val creature = CreatureTrainingRules.CreatureStats(10, 5, 4, 100, 10)
        val trained = CreatureTrainingRules.train(creature, "health", 3)!!
        assertEquals(115, trained.health)
        assertEquals(7, trained.trainingPoints)
        assertNull(CreatureTrainingRules.train(creature, "unknown", 1))
    }
}
