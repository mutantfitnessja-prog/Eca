package com.hecate.pet.domain

/**
 * Política determinista del rival local. Se mantiene en dominio para poder
 * probar el comportamiento sin depender de Compose ni de la interfaz.
 */
object RivalAi {
    fun chooseAction(team: BattleTeam): BattleAction {
        val active = team.active
        return when {
            active.hp <= active.maxHp / 4 && active.guard == 0 -> BattleAction.GUARD
            !active.skillUsed -> BattleAction.ELEMENTAL_SKILL
            else -> BattleAction.BASIC_ATTACK
        }
    }
}
