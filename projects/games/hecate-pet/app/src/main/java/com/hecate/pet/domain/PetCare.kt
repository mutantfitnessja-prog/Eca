package com.hecate.pet.domain

/** Needs for the currently bonded companion. Values are percentages in the 0..100 range. */
data class PetCareState(
    val creatureId: String = "umbra-wolf",
    val hunger: Int = 78,
    val cleanliness: Int = 82,
    val rest: Int = 76,
    val happiness: Int = 84,
    val energy: Int = 80,
    val bond: Int = 12,
    val lastUpdatedEpochMillis: Long = 0L,
    val lastCareActionEpochMillis: Long = 0L
)

enum class PetCareAction { FEED, CLEAN, REST, PLAY, PET }

enum class PetMood { JOYFUL, CONTENT, HUNGRY, DIRTY, EXHAUSTED, LONELY }

data class PetCareResult(
    val state: PetCareState,
    val message: String
)
