package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleGuardPierceTest {
    @Test
    fun shadowSkillPiercesExactlyHalfOfTheTargetGuard() {
        val roster = StarterCatalog.creatures
        val attacker = roster.first { it.element == Element.SHADOW }
        val defender = roster.first { it.id != attacker.id }
        val challengerOthers = roster.filter { it.id != attacker.id && it.id != defender.id }.take(2)
        val rivalOthers = roster.filter {
            it.id != attacker.id && it.id != defender.id &&
                it !in challengerOthers
        }.take(2)
        val challenger = BattleEngine.createTeam(
            "Sombras", listOf(attacker) + challengerOthers
        )
        val rival = BattleEngine.createTeam(
            "Defensa", listOf(defender) + rivalOthers
        )
        val guardedRival = rival.copy(
            fighters = rival.fighters.toMutableList().also {
                it[0] = it[0].copy(guard = 20)
            }
        )
        val initial = BattleState(challenger, guardedRival)

        val after = BattleEngine.act(
            initial, BattleSide.CHALLENGER, BattleAction.ELEMENTAL_SKILL
        )

        val rawDamage = (attacker.basePower *
            SkillCatalog.byElement.getValue(Element.SHADOW).powerMultiplier *
            ElementMatchups.multiplier(attacker.element, defender.element)).toInt().coerceAtLeast(1)
        val expectedDamage = (rawDamage - 10).coerceAtLeast(1)
        assertEquals(defender.let { 90 + it.basePower / 2 } - expectedDamage, after.rival.active.hp)
        assertEquals(0, after.rival.active.guard)
        assertTrue(after.challenger.active.skillUsed)
    }

    @Test
    fun invalidGuardCannotBeSmuggledIntoACombatState() {
        val roster = StarterCatalog.creatures
        val challenger = BattleEngine.createTeam("A", roster.take(3))
        val rival = BattleEngine.createTeam("B", roster.drop(3).take(3))
        val forged = rival.copy(
            fighters = rival.fighters.toMutableList().also {
                it[0] = it[0].copy(guard = 101)
            }
        )

        val error = runCatching {
            BattleEngine.act(
                BattleState(challenger, forged),
                BattleSide.CHALLENGER,
                BattleAction.BASIC_ATTACK
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }
}
