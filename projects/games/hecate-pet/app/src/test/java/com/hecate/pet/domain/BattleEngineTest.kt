package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleEngineTest {
    private val roster = StarterCatalog.creatures


    @Test
    fun islandGuardianStartsAsOneBossAgainstTheThreeCreaturePlayerTeam() {
        val guardian = IslandGuardianRules.guardians.first()
        val match = BattleEngine.createGuardianMatch(roster.take(3), guardian)

        assertEquals(3, match.challenger.fighters.size)
        assertEquals(1, match.rival.fighters.size)
        assertEquals(guardian.id, match.rival.active.creatureId)
        assertEquals(guardian.name, match.rival.active.name)
        assertTrue(match.rival.active.maxHp > match.challenger.active.maxHp)
    }

    @Test
    fun defeatingTheGuardianEndsTheBossBattleImmediately() {
        val guardian = IslandGuardianRules.guardians.first()
        val match = BattleEngine.createGuardianMatch(roster.take(3), guardian)
        val weakenedBoss = match.rival.active.copy(hp = 1)
        val prepared = match.copy(rival = match.rival.copy(fighters = listOf(weakenedBoss)))

        val finished = BattleEngine.act(prepared, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK)

        assertEquals(BattleSide.CHALLENGER, finished.winner)
        assertTrue(finished.rival.isDefeated)
    }

    @Test
    fun guardianCanUseItsElementalSkillAgainstThePlayer() {
        val guardian = IslandGuardianRules.guardians.first()
        val match = BattleEngine.createGuardianMatch(roster.take(3), guardian)
        val afterPlayer = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.GUARD)
        val afterGuardian = BattleEngine.act(
            afterPlayer, BattleSide.RIVAL, BattleAction.ELEMENTAL_SKILL
        )

        assertTrue(afterGuardian.rival.active.skillUsed)
        assertTrue(afterGuardian.challenger.active.hp < afterPlayer.challenger.active.hp)
    }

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

    @Test
    fun switchTargetIsRejectedWhenActionIsNotSwitch() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK, switchTo = 1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.GUARD, switchTo = 2)
        }
    }

    @Test
    fun wrongSideCannotTakeTheCurrentTurn() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(match, BattleSide.RIVAL, BattleAction.BASIC_ATTACK)
        }
    }

    @Test
    fun guardReducesTheNextIncomingHit() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val guarded = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.GUARD)
        val hpBefore = guarded.challenger.active.hp
        val afterHit = BattleEngine.act(guarded, BattleSide.RIVAL, BattleAction.BASIC_ATTACK)
        val damageTaken = hpBefore - afterHit.challenger.active.hp

        assertTrue(damageTaken > 0)
        assertTrue(damageTaken < (guarded.rival.active.power * 1.25).toInt())
        assertEquals(0, afterHit.challenger.active.guard)
    }

    @Test
    fun knockedOutActiveCreatureIsReplacedAutomatically() {
        val challenger = BattleEngine.createTeam("Tu equipo", roster.take(3))
        val rival = BattleEngine.createTeam("Rival", roster.drop(3).take(3))
            .copy(fighters = BattleEngine.createTeam("Rival", roster.drop(3).take(3)).fighters
                .mapIndexed { index, fighter -> if (index == 0) fighter.copy(hp = 1) else fighter })
        val match = BattleState(challenger, rival)

        val after = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK)

        assertEquals(1, after.rival.activeIndex)
        assertTrue(after.rival.active.hp > 0)
    }

    @Test
    fun matchEndsWhenAllRivalCreaturesAreKnockedOutAndRejectsFurtherActions() {
        val challenger = BattleEngine.createTeam("Tu equipo", roster.take(3))
        val rivalBase = BattleEngine.createTeam("Rival", roster.drop(3).take(3))
        val rival = rivalBase.copy(fighters = rivalBase.fighters.mapIndexed { index, fighter ->
            if (index == 0) fighter.copy(hp = 1) else fighter.copy(hp = 0)
        })
        val match = BattleState(challenger, rival)

        val finished = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK)

        assertEquals(BattleSide.CHALLENGER, finished.winner)
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(finished, BattleSide.RIVAL, BattleAction.BASIC_ATTACK)
        }
    }

    @Test
    fun switchingRejectsKnockedOutAndCurrentCreature() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.SWITCH, 0)
        }
        val knockedOut = match.challenger.copy(fighters = match.challenger.fighters.mapIndexed { index, fighter ->
            if (index == 1) fighter.copy(hp = 0) else fighter
        })
        val state = match.copy(challenger = knockedOut)
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(state, BattleSide.CHALLENGER, BattleAction.SWITCH, 1)
        }
    }

    @Test
    fun moonSkillHealingNeverExceedsMaximumHealth() {
        val moon = roster.first { it.element == Element.MOON }
        val others = roster.filter { it.id != moon.id }.take(2)
        val team = BattleEngine.createTeam("Luna", listOf(moon) + others)
        val wounded = team.active.copy(hp = team.active.maxHp - 3)
        val challenger = team.copy(fighters = team.fighters.toMutableList().also { it[0] = wounded })
        val rival = BattleEngine.createTeam("Rival", roster.drop(3).take(3))
        val after = BattleEngine.act(BattleState(challenger, rival), BattleSide.CHALLENGER, BattleAction.ELEMENTAL_SKILL)

        assertEquals(wounded.maxHp, after.challenger.active.hp)
    }

    @Test
    fun rivalCannotUseASingleStarterCreatureAsAForgedGuardian() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val singleStarter = match.rival.fighters.first()
        val forgedGuardianMatch = match.copy(
            rival = BattleTeam("Guardián falso", listOf(singleStarter))
        )
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(
                forgedGuardianMatch, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK
            )
        }
    }

    @Test
    fun combatRejectsForgedHealthPowerAndDuplicateCreatureIdsBeforeAction() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val forgedHp = match.copy(challenger = match.challenger.copy(
            fighters = match.challenger.fighters.mapIndexed { index, fighter ->
                if (index == 0) fighter.copy(hp = fighter.maxHp + 1) else fighter
            }
        ))
        val forgedPower = match.copy(rival = match.rival.copy(
            fighters = match.rival.fighters.mapIndexed { index, fighter ->
                if (index == 0) fighter.copy(power = fighter.power + 1) else fighter
            }
        ))
        val duplicateIds = match.copy(rival = match.rival.copy(
            fighters = match.rival.fighters.mapIndexed { index, fighter ->
                if (index == 0) fighter.copy(creatureId = match.challenger.fighters[0].creatureId) else fighter
            }
        ))

        listOf(forgedHp, forgedPower, duplicateIds).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) {
                BattleEngine.act(invalid, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK)
            }
        }
    }

    @Test
    fun combatRejectsInvalidActiveIndexRoundAndForgedGuardian() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val invalidIndex = match.copy(challenger = match.challenger.copy(activeIndex = 3))
        val invalidRound = match.copy(round = 0)
        val guardian = IslandGuardianRules.guardians.first()
        val bossMatch = BattleEngine.createGuardianMatch(roster.take(3), guardian)
        val forgedBoss = bossMatch.copy(rival = bossMatch.rival.copy(
            fighters = listOf(bossMatch.rival.active.copy(power = bossMatch.rival.active.power + 1))
        ))

        listOf(invalidIndex, invalidRound, forgedBoss).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) {
                BattleEngine.act(invalid, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK)
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.createGuardianMatch(roster.take(3), guardian.copy(name = "Jefe falso"))
        }
    }

    @Test
    fun elementalSkillCannotBeReusedAfterSwitchingAwayAndBack() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val used = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.ELEMENTAL_SKILL)
        val rivalTurn = BattleEngine.act(used, BattleSide.RIVAL, BattleAction.GUARD)
        val switched = BattleEngine.act(rivalTurn, BattleSide.CHALLENGER, BattleAction.SWITCH, 1)
        val rivalReply = BattleEngine.act(switched, BattleSide.RIVAL, BattleAction.GUARD)
        val returned = BattleEngine.act(rivalReply, BattleSide.CHALLENGER, BattleAction.SWITCH, 0)
        val finalRivalReply = BattleEngine.act(returned, BattleSide.RIVAL, BattleAction.GUARD)

        assertTrue(finalRivalReply.challenger.fighters[0].skillUsed)
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(finalRivalReply, BattleSide.CHALLENGER, BattleAction.ELEMENTAL_SKILL)
        }
    }

    @Test
    fun guardIsConsumedByExactlyOneIncomingAttack() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val guarded = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.GUARD)
        assertEquals(30, guarded.challenger.active.guard)

        val firstHit = BattleEngine.act(guarded, BattleSide.RIVAL, BattleAction.BASIC_ATTACK)
        assertEquals(0, firstHit.challenger.active.guard)

        val secondGuard = BattleEngine.act(firstHit, BattleSide.CHALLENGER, BattleAction.GUARD)
        val secondHit = BattleEngine.act(secondGuard, BattleSide.RIVAL, BattleAction.BASIC_ATTACK)
        assertEquals(0, secondHit.challenger.active.guard)
    }

    @Test
    fun roundCounterAdvancesOnlyAfterRivalTurnAndRejectsOverflow() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val afterChallenger = BattleEngine.act(match, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK)
        assertEquals(1, afterChallenger.round)
        val afterRival = BattleEngine.act(afterChallenger, BattleSide.RIVAL, BattleAction.BASIC_ATTACK)
        assertEquals(2, afterRival.round)

        val overflow = afterChallenger.copy(round = Int.MAX_VALUE)
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.act(overflow, BattleSide.RIVAL, BattleAction.BASIC_ATTACK)
        }
    }

    @Test
    fun combatRejectsWinnerFlagsThatDoNotMatchKnockoutState() {
        val match = BattleEngine.createMatch(roster.take(3), roster.drop(3).take(3))
        val falseWinner = match.copy(winner = BattleSide.CHALLENGER)
        val bothDefeated = match.copy(
            challenger = match.challenger.copy(fighters = match.challenger.fighters.map { it.copy(hp = 0) }),
            rival = match.rival.copy(fighters = match.rival.fighters.map { it.copy(hp = 0) })
        )

        listOf(falseWinner, bothDefeated).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) {
                BattleEngine.act(invalid, BattleSide.CHALLENGER, BattleAction.BASIC_ATTACK)
            }
        }
    }

    @Test
    fun teamsRejectForgedCreatureStatsAndUnknownCreatureIds() {
        val forged = roster.take(3).toMutableList().also { list ->
            list[0] = list[0].copy(basePower = 9999)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.createTeam("Equipo manipulado", forged)
        }
        val unknown = roster.take(3).toMutableList().also { list ->
            list[0] = list[0].copy(id = "creature-admin")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BattleEngine.createTeam("Equipo falso", unknown)
        }
    }

}
