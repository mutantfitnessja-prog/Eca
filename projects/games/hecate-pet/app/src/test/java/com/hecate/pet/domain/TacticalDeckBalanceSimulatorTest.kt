package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TacticalDeckBalanceSimulatorTest {
    @Test fun simulatesEveryPairInBothStartingOrders() {
        val results = TacticalDeckBalanceSimulator.simulateAll()
        assertEquals(6, results.size)
        assertTrue(results.all { it.matches == 2 })
        assertTrue(results.all { it.firstWins + it.secondWins + it.draws == 2 })
    }

    @Test fun simulationIsDeterministic() {
        val first = TacticalDeckBalanceSimulator.simulateAll()
        val second = TacticalDeckBalanceSimulator.simulateAll()
        assertEquals(first, second)
    }

    @Test fun matchupNamesCoverAllReferenceDecks() {
        val results = TacticalDeckBalanceSimulator.simulateAll()
        val names = results.flatMap { listOf(it.firstDeck, it.secondDeck) }.toSet()
        assertEquals(TacticalDeckPresets.all.keys, names)
    }

    @Test fun invalidPresetIsRejectedBeforeSimulation() {
        var rejected = false
        try {
            TacticalDeckBalanceSimulator.simulateAll(
                presets = mapOf(
                    "Mazo A" to TacticalDeckPresets.all.getValue("Asalto"),
                    "Mazo roto" to listOf("missing")
                )
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }
}
