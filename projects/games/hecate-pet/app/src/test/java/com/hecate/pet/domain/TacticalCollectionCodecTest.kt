package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class TacticalCollectionCodecTest {
    @Test fun roundTripPreservesCollectionDeckReceiptsHistoryAndMastery() {
        val base = StarterCatalog.creatures.first { it.evolutionId != null }
        val original = TacticalCollectionSave(
            ownedCardIds = TacticalCollectionRules.STARTER_CARD_IDS + "last_moon",
            activeDeckIds = listOf("ash_fang", "ash_fang"),
            claimedBattleIds = setOf("battle-1", "battle-2"),
            matchHistory = listOf(TacticalMatchRecord("battle-1", TacticalWinner.PLAYER, 9)),
            creatureMastery = mapOf("umbra-wolf" to CreatureMastery(240, 12)),
            evolutionHistory = listOf(CreatureEvolutionRecord(base.id, base.evolutionId!!, base.evolutionItem))
        )
        val decoded = TacticalCollectionCodec.decode(TacticalCollectionCodec.encode(original))
        assertEquals(original.ownedCardIds, decoded.ownedCardIds)
        assertEquals(original.activeDeckIds, decoded.activeDeckIds)
        assertEquals(original.claimedBattleIds, decoded.claimedBattleIds)
        assertEquals(original.matchHistory, decoded.matchHistory)
        assertEquals(original.creatureMastery, decoded.creatureMastery)
        assertEquals(original.evolutionHistory, decoded.evolutionHistory)
    }

    @Test fun corruptOrUnknownDataFallsBackToSafeStarterSave() {
        val decoded = TacticalCollectionCodec.decode("not-a-hecate-save")
        assertEquals(TacticalCollectionRules.CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(TacticalCollectionRules.STARTER_CARD_IDS, decoded.ownedCardIds)
        assertTrue(decoded.activeDeckIds.isEmpty())
    }

    @Test fun decoderSanitizesUnknownIdsAndMalformedRows() {
        val raw = listOf(
            "HECATE_TACTICAL|2",
            "O|ash_fang,not-a-card",
            "D|ash_fang,not-a-card,ash_fang,ash_fang",
            "C|battle-1,,",
            "H|battle-1~PLAYER~3;broken-row",
            "M|umbra-wolf~150~4;fake-creature~999~999"
        ).joinToString("\n")
        val decoded = TacticalCollectionCodec.decode(raw)
        assertEquals(setOf("ash_fang"), decoded.ownedCardIds)
        assertEquals(listOf("ash_fang", "ash_fang"), decoded.activeDeckIds)
        assertEquals(1, decoded.matchHistory.size)
        assertEquals(setOf("umbra-wolf"), decoded.creatureMastery.keys)
    }

    @Test fun unsupportedFutureSchemaDoesNotLoadUntrustedPayload() {
        val decoded = TacticalCollectionCodec.decode("HECATE_TACTICAL|999\nO|last_moon")
        assertEquals(TacticalCollectionRules.STARTER_CARD_IDS, decoded.ownedCardIds)
    }
}
