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

    @Test fun premiumMilestoneGrantsUniqueSeasonRelic() {
        val reward = BattlePassRules.rewardFor(100, BattlePassRules.Track.PREMIUM)!!
        assertEquals("reliquia_temporada_100", reward.itemId)
        assertEquals(1, reward.itemQuantity)
        assertTrue(reward.pvpPoints > 0)
    }

    @Test fun claimRejectsWalletOverflowWithoutConsumingReward() {
        val xp = BattlePassRules.requiredXpForTier(1)
        assertNull(BattlePassRules.claim(
            PlayerProgress(inventory = mapOf("coins" to SaveRules.MAX_ITEM_STACK)),
            xp, 1, BattlePassRules.Track.FREE, false, emptySet()
        ))
        assertNull(BattlePassRules.claim(
            PlayerProgress(pvpPoints = Int.MAX_VALUE),
            xp, 10, BattlePassRules.Track.PREMIUM, true, emptySet()
        ))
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
}
