package com.hecate.pet.domain

object Progression {
    const val MAX_LEVEL = 100

    fun experienceRequiredForNextLevel(level: Int): Int? =
        if (level in 1 until MAX_LEVEL) 100 + (level * 25) else null

    fun addExperience(progress: PlayerProgress, amount: Int): PlayerProgress {
        require(amount >= 0) { "La experiencia no puede ser negativa." }
        var level = progress.level.coerceIn(1, MAX_LEVEL)
        var experience = progress.experience + amount
        while (level < MAX_LEVEL) {
            val required = experienceRequiredForNextLevel(level) ?: break
            if (experience < required) break
            experience -= required
            level++
        }
        if (level == MAX_LEVEL) experience = 0
        return progress.copy(level = level, experience = experience)
    }
}
