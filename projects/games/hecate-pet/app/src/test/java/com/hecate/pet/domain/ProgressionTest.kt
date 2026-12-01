package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ProgressionTest {
    @Test
    fun experienceCanAdvanceMultipleLevelsAndCarryRemainder() {
        val result = Progression.addExperience(PlayerProgress(level = 1, experience = 0), 255)

        assertEquals(2, result.level)
        assertEquals(30, result.experience)
    }

    @Test
    fun maximumLevelHasNoNextLevelAndStoresNoOverflowExperience() {
        val result = Progression.addExperience(PlayerProgress(level = 99, experience = 0), Int.MAX_VALUE)

        assertEquals(100, result.level)
        assertEquals(0, result.experience)
        assertEquals(null, Progression.experienceRequiredForNextLevel(100))
    }

    @Test
    fun negativeExperienceIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            Progression.addExperience(PlayerProgress(), -1)
        }
    }

    @Test
    fun invalidSavedLevelIsClampedBeforeProgression() {
        val result = Progression.addExperience(PlayerProgress(level = 0, experience = 0), 0)

        assertEquals(1, result.level)
        assertEquals(0, result.experience)
    }
}
