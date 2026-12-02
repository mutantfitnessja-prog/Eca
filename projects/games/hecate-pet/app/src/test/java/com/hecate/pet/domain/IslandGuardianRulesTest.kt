package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandGuardianRulesTest {
    @Test
    fun allSixIslandsHaveOneGuardianWithIncreasingChallenge() {
        assertEquals(StarterCatalog.islands.map { it.id }.toSet(), IslandGuardianRules.guardians.map { it.islandId }.toSet())
        assertEquals(6, IslandGuardianRules.guardians.map { it.id }.distinct().size)
        assertTrue(IslandGuardianRules.guardians.zipWithNext().all { (a, b) -> a.requiredLevel < b.requiredLevel })
    }

    @Test
    fun victoryGrantsExperienceAndGuardianRelic() {
        val guardian = IslandGuardianRules.guardians.first()
        val reward = IslandGuardianRules.rewardForVictory(
            guardian.id, guardian.requiredLevel, PlayerProgress(level = guardian.requiredLevel), true
        )
        requireNotNull(reward)
        assertEquals(guardian.rewardQuantity, reward.progress.inventory[guardian.rewardItem])
        assertEquals(guardian.rewardExperience, reward.progress.experience)
    }

    @Test
    fun defeatLockedLevelAndUnknownGuardianGrantNothing() {
        val guardian = IslandGuardianRules.guardians[1]
        assertNull(IslandGuardianRules.rewardForVictory(guardian.id, guardian.requiredLevel, PlayerProgress(level = guardian.requiredLevel), false))
        assertNull(IslandGuardianRules.rewardForVictory(guardian.id, 1, PlayerProgress(level = 1), true))
        assertNull(IslandGuardianRules.rewardForVictory("unknown", 100, PlayerProgress(level = 100), true))
    }

    @Test
    fun defeatedGuardianCannotGrantTheSameRewardAgain() {
        val guardian = IslandGuardianRules.guardians.first()
        val progress = PlayerProgress(level = guardian.requiredLevel)
        val first = IslandGuardianRules.rewardForVictory(guardian.id, guardian.requiredLevel, progress, true)
        requireNotNull(first)
        assertTrue(guardian.id in first.defeatedGuardianIds)
        assertNull(IslandGuardianRules.rewardForVictory(
            guardian.id, guardian.requiredLevel, first.progress, true, first.defeatedGuardianIds
        ))
    }

    @Test
    fun invalidPlayerLevelAndMalformedDefeatLedgerAreRejected() {
        val guardian = IslandGuardianRules.guardians.first()
        assertNull(IslandGuardianRules.rewardForVictory(guardian.id, 101,
            PlayerProgress(level = 100), true))
        assertNull(IslandGuardianRules.rewardForVictory(guardian.id, guardian.requiredLevel,
            PlayerProgress(level = guardian.requiredLevel), true, setOf("")))
    }

    @Test
    fun guardianRewardRejectsUnknownDefeatedIds() {
        val guardian = IslandGuardianRules.guardians.first()
        assertNull(IslandGuardianRules.rewardForVictory(
            guardian.id, guardian.requiredLevel,
            PlayerProgress(level = guardian.requiredLevel), true, setOf("unknown-guardian")
        ))
    }

    @Test
    fun rewardRejectsPlayerLevelThatDiffersFromAuthoritativeSave() {
        val guardian = IslandGuardianRules.guardians.first()
        assertNull(IslandGuardianRules.rewardForVictory(
            guardian.id, guardian.requiredLevel, PlayerProgress(level = 1), true
        ))
    }

    @Test
    fun victoryRewardDoesNotRestoreCorruptInventoryOrPvpPoints() {
        val guardian = IslandGuardianRules.guardians.first()
        val corrupted = PlayerProgress(
            level = guardian.requiredLevel, pvpPoints = -50,
            inventory = mapOf(guardian.rewardItem to 1, " " to 100)
        )
        val result = IslandGuardianRules.rewardForVictory(
            guardian.id, guardian.requiredLevel, corrupted, true
        )
        requireNotNull(result)
        assertEquals(0, result.progress.pvpPoints)
        assertEquals(2, result.progress.inventory[guardian.rewardItem])
        assertEquals(null, result.progress.inventory[" "])
    }

    @Test
    fun fullRelicStackDoesNotOverflowOrGrantReward() {
        val guardian = IslandGuardianRules.guardians.first()
        val progress = PlayerProgress(inventory = mapOf(guardian.rewardItem to SaveRules.MAX_ITEM_STACK))
        assertNull(IslandGuardianRules.rewardForVictory(guardian.id, guardian.requiredLevel, progress.copy(level = guardian.requiredLevel), true))
    }
}
