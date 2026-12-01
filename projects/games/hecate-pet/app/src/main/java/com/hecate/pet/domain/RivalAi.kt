package com.hecate.pet.domain

/**
 * Política determinista del rival local. Prioriza la supervivencia cuando
 * una habilidad puede curar o reforzar la defensa, sin renunciar al ataque.
 */
object RivalAi {
    fun chooseAction(team: BattleTeam): BattleAction {
        val active = team.active
        val skill = SkillCatalog.byElement.getValue(active.element)
        val healthRatio = active.hp.toDouble() / active.maxHp.coerceAtLeast(1)

        return when {
            !active.skillUsed && skill.heal > 0 && healthRatio <= 0.70 ->
                BattleAction.ELEMENTAL_SKILL
            !active.skillUsed && skill.guardBonus > 0 && healthRatio <= 0.60 ->
                BattleAction.ELEMENTAL_SKILL
            active.hp <= active.maxHp / 4 && active.guard == 0 ->
                BattleAction.GUARD
            !active.skillUsed -> BattleAction.ELEMENTAL_SKILL
            else -> BattleAction.BASIC_ATTACK
        }
    }
}
