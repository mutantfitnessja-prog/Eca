package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetCareEngineTest {
    private val hour = 60L * 60L * 1000L

    @Test fun rapidCareActionsAreRateLimitedWithoutIncreasingBond() {
        val state = PetCareState(happiness = 50, bond = 10, lastUpdatedEpochMillis = 10_000L)
        val first = PetCareEngine.apply(state, PetCareAction.PET, 10_000L)
        assertEquals(12, first.state.bond)
        val rapid = PetCareEngine.apply(first.state, PetCareAction.PET, 11_000L)
        assertEquals(12, rapid.state.bond)
        assertTrue(rapid.message.contains("unos segundos"))
        val afterCooldown = PetCareEngine.apply(first.state, PetCareAction.PET, 13_001L)
        assertEquals(14, afterCooldown.state.bond)
    }

    @Test fun careActionTimestampIsSanitized() {
        val result = PetCareEngine.sanitize(PetCareState(lastCareActionEpochMillis = -100L))
        assertEquals(0L, result.lastCareActionEpochMillis)
    }

    @Test fun offlineDecayUpdatesNeedsAndMood() {
        val start = PetCareState(hunger = 80, cleanliness = 80, rest = 80, energy = 80,
            happiness = 80, bond = 40, lastUpdatedEpochMillis = 10L * hour)
        val result = PetCareEngine.update(start, 14L * hour)
        assertEquals(60, result.hunger)
        assertEquals(68, result.cleanliness)
        assertEquals(64, result.rest)
        assertEquals(64, result.energy)
        assertEquals(72, result.happiness)
        assertEquals(14L * hour, result.lastUpdatedEpochMillis)
    }

    @Test fun feedingRestoresHungerAndNeverExceedsMaximum() {
        val state = PetCareState(hunger = 95, lastUpdatedEpochMillis = 100L)
        val result = PetCareEngine.apply(state, PetCareAction.FEED, 100L).state
        assertEquals(100, result.hunger)
    }

    @Test fun playingImprovesBondButConsumesEnergyAndRest() {
        val state = PetCareState(happiness = 50, bond = 10, energy = 50, rest = 50, lastUpdatedEpochMillis = 100L)
        val result = PetCareEngine.apply(state, PetCareAction.PLAY, 100L).state
        assertEquals(68, result.happiness)
        assertEquals(15, result.bond)
        assertEquals(42, result.energy)
        assertEquals(45, result.rest)
    }

    @Test fun negativeAndOversizedSaveValuesAreClamped() {
        val result = PetCareEngine.sanitize(PetCareState(hunger = -10, cleanliness = 150, bond = 200))
        assertEquals(0, result.hunger)
        assertEquals(100, result.cleanliness)
        assertEquals(100, result.bond)
    }

    @Test fun clockRollbackNeverIncreasesNeedsOrRewindsTimestamp() {
        val state = PetCareState(hunger = 40, lastUpdatedEpochMillis = 5L * hour)
        val result = PetCareEngine.update(state, 4L * hour)
        assertEquals(40, result.hunger)
        assertEquals(5L * hour, result.lastUpdatedEpochMillis)
    }

    @Test fun careActionDoesNotRewindTimestampAfterClockRollback() {
        val state = PetCareState(hunger = 40, lastUpdatedEpochMillis = 5L * hour)
        val result = PetCareEngine.apply(state, PetCareAction.PET, 4L * hour).state
        assertEquals(5L * hour, result.lastUpdatedEpochMillis)
    }

    @Test fun offlineDecayIsCappedToSeventyTwoHours() {
        val state = PetCareState(hunger = 100, lastUpdatedEpochMillis = hour)
        val result = PetCareEngine.update(state, 200L * hour)
        assertEquals(0, result.hunger)
        assertEquals(200L * hour, result.lastUpdatedEpochMillis)
        assertTrue(result.happiness in 0..100)
    }
}
