package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillCatalogTest {
    private val roster = StarterCatalog.creatures

    @Test
    fun everyElementHasOneDistinctAndUsableSkill() {
        assertEquals(Element.values().toSet(), SkillCatalog.byElement.keys)
        assertEquals(Element.values().size, SkillCatalog.byElement.values.map { it.id }.distinct().size)

        SkillCatalog.byElement.forEach { (element, skill) ->
            assertEquals(element, skill.element)
            assertTrue(skill.id.isNotBlank())
            assertTrue(skill.name.isNotBlank())
            assertTrue(skill.description.isNotBlank())
            assertTrue(skill.powerMultiplier > 0.0)
            assertTrue(skill.heal >= 0)
            assertTrue(skill.guardBonus >= 0)
            assertTrue(skill.guardPierce in 0.0..1.0)
        }
    }

    @Test
    fun everyElementalSkillCanBeUsedInBattleAndDealsDamage() {
        Element.values().forEach { element ->
            val creature = roster.first { it.element == element }
            val teamCreatures = listOf(creature) + roster.filter { it.id != creature.id }.take(2)
            val rivalCreatures = roster.filter { it.id !in teamCreatures.map(Creature::id) }.take(3)
            val match = BattleEngine.createMatch(teamCreatures, rivalCreatures)
            val enemyHp = match.rival.fighters.sumOf { it.hp }

            val result = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.ELEMENTAL_SKILL)

            assertTrue("${element} skill should be marked as used", result.challenger.active.skillUsed)
            assertTrue("${element} skill should damage the rival", result.rival.fighters.sumOf { it.hp } < enemyHp)
            assertNotNull(SkillCatalog.byElement[element])
        }
    }

    @Test
    fun frostSkillLeavesItsDefensiveBonusOnTheActiveCreature() {
        val frost = roster.first { it.element == Element.FROST }
        val team = listOf(frost) + roster.filter { it.id != frost.id }.take(2)
        val rival = roster.filter { it.id !in team.map(Creature::id) }.take(3)
        val result = BattleEngine.act(
            BattleEngine.createMatch(team, rival),
            BattleSide.CHALLENGER,
            BattleAction.ELEMENTAL_SKILL
        )

        assertEquals(22, result.challenger.active.guard)
    } 
    @Test
    fun shadowSkillIgnoresHalfOfTheTargetGuard() {
        val shadow = roster.first { it.element == Element.SHADOW }
        val moon = roster.first { it.element == Element.MOON }
        val team = listOf(shadow) + roster.filter { it.element == Element.FIRE || it.element == Element.FROST }.take(2)
        val rivals = listOf(moon) + roster.filter { it.id != moon.id && it.id !in team.map(Creature::id) }.take(2)
        val match = BattleEngine.createMatch(team, rivals)
        val guardedRival = match.rival.copy(
            fighters = match.rival.fighters.toMutableList().also {
                it[0] = it[0].copy(guard = 40)
            }
        )
        val state = match.copy(rival = guardedRival)

        val result = BattleEngine.act(state, BattleSide.CHALLENGER, BattleAction.ELEMENTAL_SKILL)

        val rawDamage = (match.challenger.active.power * 1.35 * 1.25).toInt()
        val actualDamage = match.rival.fighters.sumOf { it.hp } - result.rival.fighters.sumOf { it.hp }
        assertEquals((rawDamage - 20).coerceAtLeast(1), actualDamage)
    }

}
