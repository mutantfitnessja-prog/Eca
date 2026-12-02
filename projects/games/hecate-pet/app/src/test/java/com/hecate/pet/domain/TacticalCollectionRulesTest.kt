package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class TacticalCollectionRulesTest {
    @Test fun starterCollectionHasEnoughLegalCardsForADeck() {
        assertTrue(TacticalCollectionRules.STARTER_CARD_IDS.size >= 10)
        assertTrue(TacticalCollectionRules.STARTER_CARD_IDS.all { it in TacticalCardCatalog.byId })
    }

    @Test fun sanitizingMigratesOldSchemaAndDropsUnknownCards() {
        val result = TacticalCollectionRules.sanitize(
            TacticalCollectionSave(schemaVersion = 0, ownedCardIds = setOf("ash_fang", "injected"))
        )
        assertEquals(TacticalCollectionRules.CURRENT_SCHEMA_VERSION, result.schemaVersion)
        assertEquals(setOf("ash_fang"), result.ownedCardIds)
    }

    @Test fun invalidDeckEntriesAreRemovedWithoutGrantingOwnership() {
        val result = TacticalCollectionRules.sanitize(
            TacticalCollectionSave(
                ownedCardIds = setOf("ash_fang"),
                activeDeckIds = listOf("ash_fang", "injected", "ash_fang", "ash_fang")
            )
        )
        assertEquals(listOf("ash_fang", "ash_fang"), result.activeDeckIds)
        assertEquals(setOf("ash_fang"), result.ownedCardIds)
    }

    @Test fun unlockIsValidAndIdempotent() {
        val base = TacticalCollectionSave(ownedCardIds = setOf("ash_fang"))
        val unlocked = TacticalCollectionRules.unlockCard(base, "last_moon")!!
        assertTrue("last_moon" in unlocked.ownedCardIds)
        assertNull(TacticalCollectionRules.unlockCard(unlocked, "last_moon"))
        assertNull(TacticalCollectionRules.unlockCard(base, "missing-card"))
    }

    @Test fun deckCanOnlyUseOwnedCardsAndMustFollowRules() {
        val base = TacticalCollectionSave(ownedCardIds = TacticalCollectionRules.STARTER_CARD_IDS)
        val valid = List(10) { TacticalCollectionRules.STARTER_CARD_IDS.elementAt(it) }
            .flatMap { listOf(it, it) }
        assertNotNull(TacticalCollectionRules.setActiveDeck(base, valid))
        assertNull(TacticalCollectionRules.setActiveDeck(base, listOf("last_moon")))
    }

    @Test fun rewardReceiptPreventsDoubleClaim() {
        val save = TacticalCollectionSave()
        val first = TacticalCollectionRules.claimPracticeReward(
            save, PlayerProgress(), "battle-001", TacticalWinner.PLAYER, 8
        )!!
        assertEquals(15, first.reward.coins)
        assertEquals(0, first.progress.pvpPoints)
        assertNull(
            TacticalCollectionRules.claimPracticeReward(
                first.save, first.progress, "battle-001", TacticalWinner.PLAYER, 8
            )
        )
    }

    @Test fun invalidBattleReceiptsAreRejected() {
        assertNull(TacticalCollectionRules.claimPracticeReward(
            TacticalCollectionSave(), PlayerProgress(), "", TacticalWinner.PLAYER, 4
        ))
        assertNull(TacticalCollectionRules.claimPracticeReward(
            TacticalCollectionSave(), PlayerProgress(), "b", TacticalWinner.NONE, 4
        ))
    }

    @Test fun masteryTitlesUnlockAtClearCosmeticMilestones() {
        assertEquals("Novato", TacticalCollectionRules.masteryTitle(CreatureMastery(0, 0)))
        assertEquals("Vinculado", TacticalCollectionRules.masteryTitle(CreatureMastery(900, 0)))
        assertEquals("Despertado", TacticalCollectionRules.masteryTitle(CreatureMastery(2_400, 0)))
        assertEquals("Ascendente", TacticalCollectionRules.masteryTitle(CreatureMastery(4_900, 0)))
        assertEquals("Leyenda", TacticalCollectionRules.masteryTitle(CreatureMastery(9_900, 0)))
    }

    @Test fun creatureMasteryAccumulatesAndCaps() {
        val first = TacticalCollectionRules.recordCreatureBattleUse(TacticalCollectionSave(), "umbra-wolf")!!
        val second = TacticalCollectionRules.recordCreatureBattleUse(first, "umbra-wolf", 95)!!
        val mastery = second.creatureMastery.getValue("umbra-wolf")
        assertEquals(105, mastery.experience)
        assertEquals(2, mastery.battlesUsed)
        assertEquals(2, TacticalCollectionRules.masteryLevel(mastery))
        assertNull(TacticalCollectionRules.recordCreatureBattleUse(second, "unknown"))
    }


    @Test fun evolutionHistoryOnlyAcceptsCataloguedEvolutionPaths() {
        val base = StarterCatalog.creatures.first { it.evolutionId != null }
        val evolvedId = base.evolutionId!!
        val result = TacticalCollectionRules.recordEvolution(
            TacticalCollectionSave(), base.id, evolvedId, base.evolutionItem
        )!!
        assertEquals(1, result.evolutionHistory.size)
        assertEquals(base.id, result.evolutionHistory.single().baseCreatureId)
        assertEquals(evolvedId, result.evolutionHistory.single().evolvedCreatureId)
        assertNull(TacticalCollectionRules.recordEvolution(result, base.id, "not-an-evolution", null))
    }

    @Test fun evolutionHistoryIsDeduplicatedAndBounded() {
        val base = StarterCatalog.creatures.first { it.evolutionId != null }
        val evolvedId = base.evolutionId!!
        val first = TacticalCollectionRules.recordEvolution(TacticalCollectionSave(), base.id, evolvedId, null)!!
        val second = TacticalCollectionRules.recordEvolution(first, base.id, evolvedId, base.evolutionItem)!!
        assertEquals(1, second.evolutionHistory.size)
        assertEquals(base.evolutionItem, second.evolutionHistory.single().itemId)
    }

    @Test fun historyIsUniqueAndBounded() {
        val records = (1..60).map { TacticalMatchRecord("b$it", TacticalWinner.PLAYER, 5) }
        val result = TacticalCollectionRules.sanitize(TacticalCollectionSave(matchHistory = records))
        assertEquals(TacticalCollectionRules.MAX_MATCH_HISTORY, result.matchHistory.size)
        assertEquals("b11", result.matchHistory.first().battleId)
    }
}
