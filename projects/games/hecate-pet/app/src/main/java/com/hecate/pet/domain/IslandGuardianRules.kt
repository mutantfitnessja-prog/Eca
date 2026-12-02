package com.hecate.pet.domain

/** Guardianes únicos del archipiélago. La recompensa solo se entrega tras una victoria real. */
object IslandGuardianRules {
    data class Guardian(
        val id: String,
        val islandId: String,
        val name: String,
        val element: Element,
        val requiredLevel: Int,
        val rewardExperience: Int,
        val rewardItem: String,
        val rewardQuantity: Int
    )

    data class VictoryReward(
        val progress: PlayerProgress,
        val guardianId: String,
        val defeatedGuardianIds: Set<String>
    )

    val guardians = listOf(
        Guardian("veil-watcher", "veil", "Vigía del Velo", Element.SHADOW, 5, 80, "ojo-del-velo", 1),
        Guardian("ash-colossus", "ashes", "Coloso de las Cenizas", Element.FIRE, 20, 140, "corazon-de-brasa", 1),
        Guardian("frost-matriarch", "frost", "Matriarca Boreal", Element.FROST, 35, 220, "nucleo-permafrost", 1),
        Guardian("eclipse-oracle", "eclipse", "Oráculo del Eclipse", Element.MOON, 55, 320, "lagrima-eclipse", 1),
        Guardian("thunder-leviathan", "thunder", "Leviatán del Trueno", Element.STORM, 75, 450, "escama-tempestad", 1),
        Guardian("black-crown", "crown", "Soberano de la Corona Negra", Element.NATURE, 95, 600, "semilla-del-trono", 1)
    )

    fun rewardForVictory(
        guardianId: String,
        playerLevel: Int,
        progress: PlayerProgress,
        victory: Boolean,
        defeatedGuardianIds: Set<String> = emptySet()
    ): VictoryReward? {
        val guardian = guardians.firstOrNull { it.id == guardianId } ?: return null
        if (playerLevel !in 1..100 ||
            defeatedGuardianIds.any { it.isBlank() } || guardianId in defeatedGuardianIds) return null
        val safeProgress = SaveRules.sanitizeProgress(progress)
        if (playerLevel != safeProgress.level) return null
        val knownGuardianIds = guardians.map { it.id }.toSet()
        if (defeatedGuardianIds.any { it !in knownGuardianIds }) return null
        if (!victory || playerLevel < guardian.requiredLevel || safeProgress.level < guardian.requiredLevel) return null

        val inventory = safeProgress.inventory.toMutableMap()
        val current = inventory[guardian.rewardItem] ?: 0
        if (current.toLong() + guardian.rewardQuantity.toLong() > SaveRules.MAX_ITEM_STACK.toLong()) return null
        inventory[guardian.rewardItem] = current + guardian.rewardQuantity

        return VictoryReward(
            progress = Progression.addExperience(safeProgress.copy(inventory = inventory), guardian.rewardExperience),
            guardianId = guardian.id,
            defeatedGuardianIds = defeatedGuardianIds + guardian.id
        )
    }
}
