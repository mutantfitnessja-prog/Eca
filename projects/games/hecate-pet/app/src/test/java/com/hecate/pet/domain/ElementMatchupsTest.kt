package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ElementMatchupsTest {
    @Test
    fun everyElementPairHasAValidMultiplier() {
        Element.values().forEach { attacker ->
            Element.values().forEach { defender ->
                assertEquals(
                    "Unexpected matchup for $attacker vs $defender",
                    true,
                    ElementMatchups.multiplier(attacker, defender) in setOf(0.8, 1.0, 1.25)
                )
            }
        }
    }

    @Test
    fun everyAdvantageHasTheReciprocalDisadvantage() {
        Element.values().forEach { attacker ->
            Element.values().forEach { defender ->
                val forward = ElementMatchups.multiplier(attacker, defender)
                val reverse = ElementMatchups.multiplier(defender, attacker)
                when (forward) {
                    1.25 -> assertEquals(0.80, reverse, 0.0)
                    0.80 -> assertEquals(1.25, reverse, 0.0)
                    else -> assertEquals(1.0, reverse, 0.0)
                }
            }
        }
    }

    @Test
    fun sameElementIsAlwaysNeutral() {
        Element.values().forEach { element ->
            assertEquals(1.0, ElementMatchups.multiplier(element, element), 0.0)
        }
    }
}
