package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class BattlePassRulesTest {
    @Test fun catalogContainsExactlyOneHundredOrderedTiersPerTrack() {
        val free = BattlePassRules.catalog(BattlePassRules.Track.FREE)
        val premium = BattlePassRules.catalog(BattlePassRules.Track.PREMIUM)
        assertEquals(100, free.size)
        assertEquals(100, premium.size)
        assertEquals((1..100).toList(), free.map { it.tier })
        assertTrue(free.zipWithNext().all { it.first.requiredXp < it.second.requiredXp })
    }

    @Test fun xpThresholdsAreMonotonicAndTierIsBounded() {
        assertEquals(0, BattlePassRules.tierForXp(-100))
        assertEquals(1, BattlePassRules.tierForXp(BattlePassRules.requiredXpForTier(1)))
        assertEquals(100, BattlePassRules.tierForXp(Int.MAX_VALUE))
        for (tier in 2..100) {
            assertEquals(tier - 1, BattlePassRules.tierForXp(BattlePassRules.requiredXpForTier(tier) - 1))
            assertEquals(tier, BattlePassRules.tierForXp(BattlePassRules.requiredXpForTier(tier)))
        }
    }

    @Test fun cannotClaimLockedOrUnownedPremiumReward() {
        val progress = PlayerProgress()
        assertNull(BattlePassRules.claim(progress, 0, 1, BattlePassRules.Track.FREE, false, emptySet()))
        val xp = BattlePassRules.requiredXpForTier(10)
        assertNull(BattlePassRules.claim(progress, xp, 10, BattlePassRules.Track.PREMIUM, false, emptySet()))
    }

    @Test fun claimIsSingleUseAndReturnsUpdatedClaimLedger() {
        val progress = PlayerProgress()
        val xp = BattlePassRules.requiredXpForTier(10)
        val result = BattlePassRules.claim(progress, xp, 10, BattlePassRules.Track.FREE, false, emptySet())
        assertNotNull(result)
        assertTrue(result!!.claimedRewardIds.contains(result.reward.id))
        assertNull(BattlePassRules.claim(result.progress, xp, 10, BattlePassRules.Track.FREE, false, result.claimedRewardIds))
    }

    @Test fun claimRejectsNegativeXpAndMalformedClaimLedger() {
        val progress = PlayerProgress()
        assertNull(BattlePassRules.claim(progress, -1, 1, BattlePassRules.Track.FREE, false, emptySet()))
        assertNull(BattlePassRules.claim(progress, BattlePassRules.requiredXpForTier(1), 1,
            BattlePassRules.Track.FREE, false, setOf("")))
    }

    @Test fun claimRejectsSeasonXpAboveConfiguredMaximumWithoutConsumingReward() {
        val progress = PlayerProgress()
        assertNull(BattlePassRules.claim(
            progress, BattlePassRules.MAX_TRACK_XP + 1, 1,
            BattlePassRules.Track.FREE, false, emptySet()
        ))
        assertNull(BattlePassRules.claim(
            progress, Int.MAX_VALUE, 100,
            BattlePassRules.Track.FREE, false, emptySet()
        ))
    }

    @Test fun premiumMilestoneGrantsUniqueSeasonRelic() {
        val reward = BattlePassRules.rewardFor(100, BattlePassRules.Track.PREMIUM)!!
        assertEquals("reliquia_temporada_100", reward.itemId)
        assertEquals(1, reward.itemQuantity)
        assertEquals(0, reward.pvpPoints)
    }

    @Test fun claimRejectsWalletOverflowWithoutConsumingReward() {
        val xp = BattlePassRules.requiredXpForTier(1)
        assertNull(BattlePassRules.claim(
            PlayerProgress(inventory = mapOf("coins" to SaveRules.MAX_ITEM_STACK)),
            xp, 1, BattlePassRules.Track.FREE, false, emptySet()
        ))
        val premiumClaim = BattlePassRules.claim(
            PlayerProgress(pvpPoints = Int.MAX_VALUE),
            BattlePassRules.requiredXpForTier(10), 10,
            BattlePassRules.Track.PREMIUM, true, emptySet()
        )
        assertNotNull(premiumClaim)
        assertEquals(Int.MAX_VALUE, premiumClaim!!.progress.pvpPoints)
    }

    @Test
    fun oneHundredTrackTierRewardCasesAreValidUniqueAndDeterministic() {
        val cases = (1..50).flatMap { tier ->
            listOf(BattlePassRules.Track.FREE, BattlePassRules.Track.PREMIUM)
                .map { track -> tier to track }
        }
        assertEquals(100, cases.size)
        val ids = mutableSetOf<String>()
        cases.forEach { (tier, track) ->
            val reward = requireNotNull(BattlePassRules.rewardFor(tier, track))
            val repeated = requireNotNull(BattlePassRules.rewardFor(tier, track))
            assertEquals("stable reward id tier=$tier track=$track", reward.id, repeated.id)
            assertTrue("unique reward id tier=$tier track=$track", ids.add(reward.id))
            assertEquals(tier, reward.tier)
            assertEquals(track, reward.track)
            assertEquals(BattlePassRules.requiredXpForTier(tier), reward.requiredXp)
            assertTrue("non-negative coins tier=$tier track=$track", reward.coins >= 0)
            assertEquals("purchases never grant PvP points tier=$tier track=$track", 0, reward.pvpPoints)
            assertTrue("non-negative experience tier=$tier track=$track", reward.experience >= 0)
            assertTrue("valid item quantity tier=$tier track=$track",
                (reward.itemId == null && reward.itemQuantity == 0) ||
                    (!reward.itemId.isNullOrBlank() && reward.itemQuantity in 1..SaveRules.MAX_ITEM_STACK))
        }
        assertEquals(100, ids.size)
    }

    @Test fun invalidTierCannotProduceReward() {
        assertNull(BattlePassRules.rewardFor(0, BattlePassRules.Track.FREE))
        assertNull(BattlePassRules.rewardFor(101, BattlePassRules.Track.PREMIUM))
    }

    @Test fun freeAndPremiumTracksHaveIndependentSingleClaimKeys() {
        val xp = BattlePassRules.requiredXpForTier(10)
        val free = BattlePassRules.claim(
            PlayerProgress(), xp, 10, BattlePassRules.Track.FREE, false, emptySet()
        )!!
        val premium = BattlePassRules.claim(
            free.progress, xp, 10, BattlePassRules.Track.PREMIUM, true, free.claimedRewardIds
        )
        assertNotNull(premium)
        assertNotEquals(free.reward.id, premium!!.reward.id)
        assertEquals(2, premium.claimedRewardIds.size)
        assertNull(BattlePassRules.claim(
            premium.progress, xp, 10, BattlePassRules.Track.PREMIUM, true, premium.claimedRewardIds
        ))
    }

    @Test fun itemStackOverflowRejectsClaimWithoutConsumingLedgerKey() {
        val xp = BattlePassRules.requiredXpForTier(10)
        val itemId = BattlePassRules.rewardFor(10, BattlePassRules.Track.FREE)!!.itemId!!
        val progress = PlayerProgress(inventory = mapOf(itemId to SaveRules.MAX_ITEM_STACK))
        val claimed = BattlePassRules.claim(
            progress, xp, 10, BattlePassRules.Track.FREE, false, emptySet()
        )
        assertNull(claimed)
    }

    @Test
    fun claimsRejectCorruptPlayerProgressionWithoutConsumingReward() {
        val xp = BattlePassRules.requiredXpForTier(1)
        val invalidProgress = listOf(
            PlayerProgress(level = 0),
            PlayerProgress(level = 1, experience = -1),
            PlayerProgress(level = 1, experience = 126),
            PlayerProgress(level = Progression.MAX_LEVEL, experience = 1)
        )
        invalidProgress.forEachIndexed { index, progress ->
            assertNull("invalid progression rejected #$index", BattlePassRules.claim(
                progress, xp, 1, BattlePassRules.Track.FREE, false, emptySet()
            ))
        }
    }

    @Test
    fun claimRejectsCorruptWalletWithoutSanitizingOrConsumingReward() {
        val xp = BattlePassRules.requiredXpForTier(1)
        val invalidInventories = listOf(
            mapOf("coins" to -1),
            mapOf("" to 5),
            mapOf("coins" to SaveRules.MAX_ITEM_STACK + 1)
        )
        invalidInventories.forEachIndexed { index, inventory ->
            val progress = PlayerProgress(inventory = inventory)
            assertNull("corrupt wallet rejected #$index", BattlePassRules.claim(
                progress, xp, 1, BattlePassRules.Track.FREE, false, emptySet()
            ))
            assertEquals("wallet remains untouched #$index", inventory, progress.inventory)
        }
        assertNull(BattlePassRules.claim(
            PlayerProgress(pvpPoints = -1), xp, 1, BattlePassRules.Track.FREE, false, emptySet()
        ))
    }

    @Test
    fun freeAndPremiumCatalogsTogetherContainTwoHundredUniqueTierRewards() {
        val free = BattlePassRules.catalog(BattlePassRules.Track.FREE)
        val premium = BattlePassRules.catalog(BattlePassRules.Track.PREMIUM)
        val all = free + premium

        assertEquals(100, free.size)
        assertEquals(100, premium.size)
        assertEquals(200, all.size)
        assertEquals(200, all.map { it.id }.distinct().size)
        assertTrue(free.all { it.track == BattlePassRules.Track.FREE })
        assertTrue(premium.all { it.track == BattlePassRules.Track.PREMIUM })
        assertEquals((1..100).toList(), free.map { it.tier })
        assertEquals((1..100).toList(), premium.map { it.tier })
    }

}
