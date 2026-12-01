package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RivalAiTest {
    private fun team(
        hp: Int,
        element: Element = Element.FIRE,
        skillUsed: Boolean = false,
        guard: Int = 0
    ): BattleTeam {
        val fighter = BattleFighter(
            creatureId = "rival",
            name = "Rival",
            element = element,
            power = 100,
            maxHp = 100,
            hp = hp,
            guard = guard,
            skillUsed = skillUsed
        )
        return BattleTeam("Rival", listOf(fighter))
    }

    @Test
    fun usesGuardWhenHealthIsCriticalAndNoGuardIsActive() {
        assertEquals(BattleAction.GUARD, RivalAi.chooseAction(team(hp = 20, skillUsed = true)))
    }

    @Test
    fun usesElementalSkillBeforeBasicAttack() {
        assertEquals(BattleAction.ELEMENTAL_SKILL, RivalAi.chooseAction(team(hp = 80)))
    }

    @Test
    fun usesBasicAttackAfterSkillHasBeenSpent() {
        assertEquals(BattleAction.BASIC_ATTACK, RivalAi.chooseAction(team(hp = 80, skillUsed = true)))
    }

    @Test
    fun healingElementUsesSkillWhenHealthIsLow() {
        assertEquals(
            BattleAction.ELEMENTAL_SKILL,
            RivalAi.chooseAction(team(hp = 65, element = Element.NATURE))
        )
    }

    @Test
    fun defensiveElementUsesSkillBeforeCriticalHealth() {
        assertEquals(
            BattleAction.ELEMENTAL_SKILL,
            RivalAi.chooseAction(team(hp = 55, element = Element.FROST))
        )
    }

    @Test
    fun doesNotWasteGuardWhenAlreadyGuarding() {
        assertEquals(
            BattleAction.ELEMENTAL_SKILL,
            RivalAi.chooseAction(team(hp = 20, skillUsed = false, guard = 30))
        )
    }
}
