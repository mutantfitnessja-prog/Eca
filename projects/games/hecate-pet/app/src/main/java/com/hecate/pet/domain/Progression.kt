package com.hecate.pet.domain

object Progression {
    const val MAX_LEVEL = 100

    fun experienceRequiredForNextLevel(level: Int): Int? =
        if (level in 1 until MAX_LEVEL) 100 + (level * 25) else null

    fun addExperience(progress: PlayerProgress, amount: Int): PlayerProgress {
        require(amount >= 0) { "La experiencia no puede ser negativa." }

        // Never propagate forged save values through a legitimate progression update.
        val safeProgress = SaveRules.sanitizeProgress(progress)
        var level = safeProgress.level
        var experience = safeProgress.experience.toLong() + amount.toLong()

        while (level < MAX_LEVEL) {
            val required = experienceRequiredForNextLevel(level) ?: break
            if (experience < required.toLong()) break
            experience -= required.toLong()
            level++
        }

        if (level == MAX_LEVEL) experience = 0L
        return safeProgress.copy(level = level, experience = experience.toInt())
    }
}
