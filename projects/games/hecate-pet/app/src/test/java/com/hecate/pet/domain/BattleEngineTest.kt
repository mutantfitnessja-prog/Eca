package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleEngineTest {
    private val roster = StarterCatalog.creatures

    @Test
    fun teamsMustContainThreeDistinctCreatures() {
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.createTeam("Equipo incompleto", roster.take(2))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.createTeam("Equipo repetido", listOf(roster[0], roster[0], roster[1]))
        }
    }

    @Test
    fun basicAttackAlternatesTurnAndDealsDamage() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val rivalHp = match.rival.active.hp
        val after = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK)

        assertEquals(BattleSide.RIVAL, after.turn)
        assertTrue(after.rival.active.hp < rivalHp)
    }

    @Test
    fun elementalSkillCanOnlyBeUsedOncePerCreature() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val first = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.ELEMENTAL_SKILL)
        val second = BattleEngine.act(first, BattleSide.RIVAL, BattleAction.BASIC_ATTACK)

        assertTrue(second.challenger.active.skillUsed)
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(second, BattleSide.CHALLENGER, BattleAction.ELEMENTAL_SKILL)
        }
    }
}
