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
    fun shadowSkillHasFiftyPercentGuardPiercing() {
        val skill = SkillCatalog.byElement.getValue(Element.SHADOW)
        assertEquals(0.5, skill.guardPierce, 0.0)
    }

}
