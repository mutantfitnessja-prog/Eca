package com.hecate.pet.domain

/** Deterministic care rules. Adapted from the needs/mood loop in Pixel-Fish-Tank (MIT). */
object PetCareEngine {
    private const val HOUR_MS = 60L * 60L * 1000L
    private const val MAX_OFFLINE_HOURS = 72L
    private const val ACTION_COOLDOWN_MS = 3_000L

    fun update(state: PetCareState, nowMillis: Long): PetCareState {
        if (state.lastUpdatedEpochMillis <= 0L) {
            return sanitize(state.copy(lastUpdatedEpochMillis = nowMillis))
        }
        if (nowMillis <= state.lastUpdatedEpochMillis) return sanitize(state)
        val elapsedHours = ((nowMillis - state.lastUpdatedEpochMillis) / HOUR_MS)
            .coerceIn(0L, MAX_OFFLINE_HOURS).toInt()
        if (elapsedHours == 0) return sanitize(state)
        val hunger = (state.hunger - elapsedHours * 5).coerceAtLeast(0)
        val cleanliness = (state.cleanliness - elapsedHours * 3).coerceAtLeast(0)
        val rest = (state.rest - elapsedHours * 4).coerceAtLeast(0)
        val energy = (state.energy - elapsedHours * 4).coerceAtLeast(0)
        var happinessLoss = elapsedHours * 2
        if (hunger < 30) happinessLoss += elapsedHours * 2
        if (cleanliness < 30) happinessLoss += elapsedHours * 2
        if (rest < 25) happinessLoss += elapsedHours
        return sanitize(
            state.copy(
                hunger = hunger,
                cleanliness = cleanliness,
                rest = rest,
                energy = energy,
                happiness = (state.happiness - happinessLoss).coerceAtLeast(0),
                lastUpdatedEpochMillis = nowMillis
            )
        )
    }

    fun apply(state: PetCareState, action: PetCareAction, nowMillis: Long): PetCareResult {
        val current = update(state, nowMillis)
        if (current.lastCareActionEpochMillis > 0L &&
            nowMillis >= current.lastCareActionEpochMillis &&
            nowMillis - current.lastCareActionEpochMillis < ACTION_COOLDOWN_MS
        ) {
            return PetCareResult(current, "Tu compañero necesita un momento. Inténtalo de nuevo en unos segundos.")
        }
        if (current.lastCareActionEpochMillis > 0L &&
            nowMillis < current.lastCareActionEpochMillis
        ) {
            return PetCareResult(current, "El reloj del dispositivo ha cambiado. La interacción está protegida.")
        }
        val changed = when (action) {
            PetCareAction.FEED -> current.copy(hunger = (current.hunger + 32).coerceAtMost(100),
                happiness = (current.happiness + 3).coerceAtMost(100))
            PetCareAction.CLEAN -> current.copy(cleanliness = (current.cleanliness + 42).coerceAtMost(100),
                happiness = (current.happiness + 5).coerceAtMost(100))
            PetCareAction.REST -> current.copy(rest = (current.rest + 38).coerceAtMost(100),
                energy = (current.energy + 30).coerceAtMost(100))
            PetCareAction.PLAY -> current.copy(happiness = (current.happiness + 18).coerceAtMost(100),
                bond = (current.bond + 5).coerceAtMost(100),
                energy = (current.energy - 8).coerceAtLeast(0),
                rest = (current.rest - 5).coerceAtLeast(0))
            PetCareAction.PET -> current.copy(happiness = (current.happiness + 8).coerceAtMost(100),
                bond = (current.bond + 2).coerceAtMost(100))
        }.copy(
            lastUpdatedEpochMillis = maxOf(nowMillis, current.lastUpdatedEpochMillis),
            lastCareActionEpochMillis = maxOf(nowMillis, current.lastCareActionEpochMillis)
        )
        val safe = sanitize(changed)
        val message = when (action) {
            PetCareAction.FEED -> "Tu criatura ha comido. El hambre disminuye."
            PetCareAction.CLEAN -> "Santuario limpio. Tu criatura vuelve a brillar."
            PetCareAction.REST -> "Descanso completado. La energía se recupera."
            PetCareAction.PLAY -> "Habéis jugado juntos. El vínculo se fortalece."
            PetCareAction.PET -> "Un gesto de cariño fortalece vuestro vínculo."
        }
        return PetCareResult(safe, message)
    }

    fun mood(state: PetCareState): PetMood = when {
        state.happiness <= 18 || state.bond <= 5 -> PetMood.LONELY
        state.hunger <= 25 -> PetMood.HUNGRY
        state.cleanliness <= 25 -> PetMood.DIRTY
        state.rest <= 20 || state.energy <= 20 -> PetMood.EXHAUSTED
        state.happiness >= 75 && state.bond >= 35 -> PetMood.JOYFUL
        else -> PetMood.CONTENT
    }

    fun sanitize(state: PetCareState): PetCareState = state.copy(
        creatureId = state.creatureId.take(80).ifBlank { "umbra-wolf" },
        hunger = state.hunger.coerceIn(0, 100),
        cleanliness = state.cleanliness.coerceIn(0, 100),
        rest = state.rest.coerceIn(0, 100),
        happiness = state.happiness.coerceIn(0, 100),
        energy = state.energy.coerceIn(0, 100),
        bond = state.bond.coerceIn(0, 100),
        lastUpdatedEpochMillis = state.lastUpdatedEpochMillis.coerceAtLeast(0L),
        lastCareActionEpochMillis = state.lastCareActionEpochMillis.coerceAtLeast(0L)
    )
}
