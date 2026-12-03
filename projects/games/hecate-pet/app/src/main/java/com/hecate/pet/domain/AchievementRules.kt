package com.hecate.pet.domain

/** Logros persistentes: el servidor debe validar eventos y guardar claims de forma atómica. */
object AchievementRules {
    enum class Metric {
        PVP_WINS, PVP_MATCHES, CREATURES_COLLECTED, CREATURES_EVOLVED,
        ISLANDS_CLEARED, GUILD_DONATIONS, CRAFTS_COMPLETED, CARDS_PLAYED,
        BATTLES_WON, PLAYER_LEVEL
    }

    data class Definition(
        val id: String,
        val metric: Metric,
        val target: Long,
        val rewardCoins: Int = 0,
        val rewardPvpPoints: Int = 0,
        val rewardExperience: Int = 0
    )

    data class State(
        val counters: Map<Metric, Long> = emptyMap(),
        val claimedIds: Set<String> = emptySet()
    )

    data class ClaimResult(val state: State, val progress: PlayerProgress)

    val catalogue: List<Definition> = listOf(
        Definition("first-victory", Metric.PVP_WINS, 1, 50, 5, 50),
        Definition("arena-veteran", Metric.PVP_MATCHES, 25, 250, 20, 200),
        Definition("collector", Metric.CREATURES_COLLECTED, 10, 300, 10, 250),
        Definition("evolutionist", Metric.CREATURES_EVOLVED, 5, 350, 25, 300),
        Definition("island-explorer", Metric.ISLANDS_CLEARED, 5, 200, 10, 200),
        Definition("clan-supporter", Metric.GUILD_DONATIONS, 100, 150, 5, 100),
        Definition("artisan", Metric.CRAFTS_COMPLETED, 20, 250, 5, 200),
        Definition("card-master", Metric.CARDS_PLAYED, 500, 300, 15, 250),
        Definition("champion", Metric.BATTLES_WON, 100, 1000, 50, 1000),
        Definition("ascendant", Metric.PLAYER_LEVEL, 100, 2000, 100, 1500)
    )

    fun validate(definitions: List<Definition>): List<String> = buildList {
        if (definitions.map { it.id }.distinct().size != definitions.size) add("Hay logros duplicados.")
        if (definitions.any {
            it.id.isBlank() || it.target <= 0 || it.rewardCoins < 0 ||
                it.rewardPvpPoints < 0 || it.rewardExperience < 0
        }) add("Hay definiciones de logros inválidas.")
    }

    fun addProgress(state: State, metric: Metric, amount: Long): State? {
        if (amount <= 0 || state.counters.any { it.value < 0 } || state.claimedIds.any { it.isBlank() }) return null
        val current = state.counters[metric] ?: 0L
        val updated = if (current > Long.MAX_VALUE - amount) Long.MAX_VALUE else current + amount
        return state.copy(counters = state.counters + (metric to updated))
    }

    fun isUnlocked(definition: Definition, state: State): Boolean =
        validate(listOf(definition)).isEmpty() &&
            state.counters.values.none { it < 0 } &&
            (state.counters[definition.metric] ?: 0L) >= definition.target

    fun claim(
        definition: Definition,
        state: State,
        progress: PlayerProgress
    ): ClaimResult? {
        val officialDefinition = catalogue.firstOrNull { it.id == definition.id }
        // Never sanitize a corrupt wallet into a claimable state: reject it atomically.
        val nextLevelXp = Progression.experienceRequiredForNextLevel(progress.level)
        val validProgress = progress.level in 1..Progression.MAX_LEVEL &&
            progress.experience >= 0 &&
            (nextLevelXp == null && progress.experience == 0 ||
                nextLevelXp != null && progress.experience < nextLevelXp) &&
            progress.pvpPoints >= 0 &&
            progress.inventory.all { (id, quantity) ->
                id.isNotBlank() && quantity in 0..SaveRules.MAX_ITEM_STACK
            }
        if (!validProgress || officialDefinition != definition || validate(listOf(definition)).isNotEmpty() ||
            definition.id in state.claimedIds || state.counters.values.any { it < 0 } ||
            state.claimedIds.any { it.isBlank() } || !isUnlocked(definition, state)) return null
        val safe = SaveRules.sanitizeProgress(progress)
        val currentCoins = safe.inventory["coins"] ?: 0
        val nextCoins = currentCoins.toLong() + definition.rewardCoins
        val nextPvp = safe.pvpPoints.toLong() + definition.rewardPvpPoints
        if (nextCoins > SaveRules.MAX_ITEM_STACK || nextPvp > Int.MAX_VALUE) return null
        val inventory = safe.inventory.toMutableMap()
        if (definition.rewardCoins > 0) inventory["coins"] = nextCoins.toInt()
        val updated = Progression.addExperience(
            safe.copy(inventory = inventory, pvpPoints = nextPvp.toInt()),
            definition.rewardExperience
        )
        return ClaimResult(state.copy(claimedIds = state.claimedIds + definition.id), updated)
    }

    fun unlockedCount(definitions: List<Definition>, state: State): Int =
        if (validate(definitions).isNotEmpty()) 0 else definitions.count { isUnlocked(it, state) }

    fun completionPercent(definitions: List<Definition>, state: State): Int {
        if (definitions.isEmpty() || validate(definitions).isNotEmpty()) return 0
        return ((unlockedCount(definitions, state).toLong() * 100L) / definitions.size.toLong()).coerceIn(0L, 100L).toInt()
    }
}
