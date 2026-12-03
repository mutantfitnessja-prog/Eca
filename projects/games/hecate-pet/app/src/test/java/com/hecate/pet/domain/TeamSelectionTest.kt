package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamSelectionTest {
    private val available = listOf("wolf", "raven", "lynx", "fox", "stag")

    @Test
    fun initialFormationContainsThreeUniqueCreatures() {
        val team = TeamSelection.initial(available)
        assertEquals(3, team.size)
        assertTrue(team.all { it in available })
    }

    @Test
    fun selectingFourthCreatureReplacesOneWithoutChangingTeamSize() {
        val initial = TeamSelection.initial(available)
        val updated = TeamSelection.update(initial, "fox", true, available)
        assertEquals(3, updated.size)
        assertTrue("fox" in updated)
    }

    @Test
    fun replacementUsesRosterOrderRegardlessOfSetInsertionOrder() {
        val firstOrder = linkedSetOf("wolf", "raven", "lynx")
        val reverseOrder = linkedSetOf("lynx", "raven", "wolf")
        val a = TeamSelection.update(firstOrder, "fox", true, available)
        val b = TeamSelection.update(reverseOrder, "fox", true, available)
        assertEquals(a, b)
        assertEquals(setOf("raven", "lynx", "fox"), a)
    }

    @Test
    fun uncheckingCreatureAutomaticallyFillsTheEmptySlot() {
        val initial = TeamSelection.initial(available)
        val updated = TeamSelection.update(initial, "raven", false, available)
        assertEquals(3, updated.size)
        assertTrue("raven" !in updated)
        assertTrue("fox" in updated)
    }

    @Test
    fun cannotSelectUnknownCreatureOrFormTooSmallRoster() {
        assertThrows(IllegalArgumentException::class.java) {
            TeamSelection.update(TeamSelection.initial(available), "dragon", true, available)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TeamSelection.initial(listOf("wolf", "raven"))
        }
    }
    @Test
    fun blankAndDuplicateRosterIdsAreIgnored() {
        val roster = listOf("wolf", "", "wolf", "raven", "lynx", "fox")
        val team = TeamSelection.initial(roster)
        assertEquals(3, team.size)
        assertTrue(team.none { it.isBlank() })
        assertEquals(setOf("wolf", "raven", "lynx"), team)
        val updated = TeamSelection.update(team, "fox", true, roster)
        assertEquals(3, updated.size)
        assertTrue(updated.none { it.isBlank() })
        assertTrue("fox" in updated)
    }

    @Test
    fun updateDropsStaleIdsAndAlwaysKeepsAFullTeam() {
        val stale = linkedSetOf("wolf", "removed-creature", "lynx", "raven")
        val updated = TeamSelection.update(stale, "raven", false, available)
        assertEquals(3, updated.size)
        assertTrue(updated.all { it in available })
        assertTrue("raven" !in updated)
        assertTrue("fox" in updated)
    }

    @Test
    fun rejectsNonPositiveTeamSize() {
        assertThrows(IllegalArgumentException::class.java) {
            TeamSelection.initial(available, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TeamSelection.update(TeamSelection.initial(available), "fox", true, available, 0)
        }
    }

}
