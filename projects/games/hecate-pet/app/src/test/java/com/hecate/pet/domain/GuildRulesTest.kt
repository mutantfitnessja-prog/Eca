package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class GuildRulesTest {
    private fun leader() = GuildRules.Member("leader", "Líder", joinedAt = 1)
    private fun guild() = GuildRules.create("g1", "Lobos", leader())!!

    @Test fun createRejectsInvalidIdentityAndCreatesSingleLeader() {
        assertNull(GuildRules.create("", "Clan", leader()))
        assertNull(GuildRules.create("g-space", "   ", leader()))
        assertNull(GuildRules.create("g-long", "  " + "x".repeat(25) + "  ", leader()))
        assertNull(GuildRules.create("g", "x".repeat(25), leader()))
        assertEquals(GuildRules.Role.LEADER, guild().members.single().role)
        assertTrue(GuildRules.validate(guild()).isEmpty())
    }

    @Test fun joinRejectsDuplicatesAndEnforcesMemberCap() {
        val joined = GuildRules.join(guild(), GuildRules.Member("p2", "Jugador", joinedAt = 2))!!
        assertEquals(2, joined.members.size)
        assertNull(GuildRules.join(joined, GuildRules.Member("p2", "Duplicado")))
        val full = guild().copy(members = (1..29).map { GuildRules.Member("p$it", "P$it") } + leader())
        assertNull(GuildRules.join(full, GuildRules.Member("last", "Último")))
    }

    @Test fun leaderMustTransferLeadershipBeforeLeaving() {
        val withMember = GuildRules.join(guild(), GuildRules.Member("p2", "Jugador"))!!
        assertNull(GuildRules.leave(withMember, "leader"))
        val transferred = GuildRules.leave(withMember, "leader", "p2")!!
        assertEquals("p2", transferred.leaderId)
        assertEquals(GuildRules.Role.LEADER, transferred.members.single().role)
    }

    @Test fun ordinaryMemberCanLeaveWithoutChangingLeader() {
        val joined = GuildRules.join(guild(), GuildRules.Member("p2", "Jugador"))!!
        val result = GuildRules.leave(joined, "p2")!!
        assertEquals("leader", result.leaderId)
        assertEquals(1, result.members.size)
    }

    @Test fun onlyLeaderCanChangeOfficerRoles() {
        val joined = GuildRules.join(guild(), GuildRules.Member("p2", "Jugador"))!!
        assertNull(GuildRules.changeRole(joined, "p2", "leader", GuildRules.Role.OFFICER))
        assertNull(GuildRules.changeRole(joined, "leader", "p2", GuildRules.Role.LEADER))
        assertEquals(GuildRules.Role.OFFICER, GuildRules.changeRole(joined, "leader", "p2", GuildRules.Role.OFFICER)!!.members.last().role)
        assertNull(GuildRules.changeRole(joined, "leader", "missing", GuildRules.Role.MEMBER))
    }

    @Test fun donationsAreAtomicAndTrackContribution() {
        val joined = GuildRules.join(guild(), GuildRules.Member("p2", "Jugador"))!!
        assertNull(GuildRules.donate(joined, "p2", 0))
        val donated = GuildRules.donate(joined, "p2", 50)!!
        assertEquals(50, donated.treasury)
        assertEquals(50L, donated.members.last().contribution)
        assertNull(GuildRules.donate(donated.copy(treasury = GuildRules.MAX_TREASURY), "p2", 1))
    }

    @Test fun treasurySpendingRequiresOfficerOrLeaderAndSufficientFunds() {
        val funded = GuildRules.donate(guild(), "leader", 100)!!
        assertNull(GuildRules.spendTreasury(funded, "unknown", 10))
        assertNull(GuildRules.spendTreasury(funded, "leader", 101))
        assertEquals(60, GuildRules.spendTreasury(funded, "leader", 40)!!.treasury)
    }

    @Test fun contributionLeaderboardIsStableAndLimited() {
        val g = guild()
        val withMembers = GuildRules.join(GuildRules.join(g, GuildRules.Member("b", "B", contribution = 5))!!,
            GuildRules.Member("a", "A", contribution = 5))!!
        assertEquals(listOf("a", "b", "leader"), GuildRules.contributionLeaderboard(withMembers).map { it.playerId })
        assertEquals(1, GuildRules.contributionLeaderboard(withMembers, 1).size)
    }

    @Test fun warCooldownRequiresThreeMembersAndElapsedTime() {
        assertFalse(GuildRules.canStartWar(guild(), 100))
        val three = GuildRules.join(GuildRules.join(guild(), GuildRules.Member("p2", "P2"))!!, GuildRules.Member("p3", "P3"))!!
        assertTrue(GuildRules.canStartWar(three, 100))
        val afterWar = GuildRules.recordWarResult(three, true, 100, 25)!!
        assertFalse(GuildRules.canStartWar(afterWar, 86_499))
        assertTrue(GuildRules.canStartWar(afterWar, 86_500))
    }

    @Test fun warResultsUpdateRecordAndRejectTimeRollbackOrOverflow() {
        val three = GuildRules.join(GuildRules.join(guild(), GuildRules.Member("p2", "P2"))!!,
            GuildRules.Member("p3", "P3"))!!
        val result = GuildRules.recordWarResult(three, false, 100)!!
        assertEquals(1, result.warLosses)
        assertNull(GuildRules.recordWarResult(result, true, 100))
        assertNull(GuildRules.recordWarResult(result, true, 99))
        val fullTreasury = result.copy(treasury = GuildRules.MAX_TREASURY)
        assertNull(GuildRules.recordWarResult(fullTreasury, true, 86_500, 1))
    }

    @Test fun corruptedGuildsAreRejectedBeforeMutation() {
        val invalid = guild().copy(leaderId = "missing")
        assertTrue(GuildRules.validate(invalid).isNotEmpty())
        assertNull(GuildRules.join(invalid, GuildRules.Member("p2", "P2")))
        assertTrue(GuildRules.contributionLeaderboard(invalid).isEmpty())
    }

    @Test fun onlyLeaderAndOfficersCanSpendTreasury() {
        val joined = GuildRules.join(guild(), GuildRules.Member("officer", "Oficial"))!!
        val funded = GuildRules.donate(joined, "leader", 100)!!
        assertNull(GuildRules.spendTreasury(funded, "officer", 10))
        val promoted = GuildRules.changeRole(funded, "leader", "officer", GuildRules.Role.OFFICER)!!
        assertEquals(90, GuildRules.spendTreasury(promoted, "officer", 10)!!.treasury)
        assertNull(GuildRules.spendTreasury(promoted, "member-not-in-guild", 1))
        assertNull(GuildRules.spendTreasury(promoted, "leader", 101))
    }

    @Test
    fun fiftyDonationAmountsPreserveTreasuryAndContributionExactly() {
        (1..50).forEach { amount ->
            val start = guild()
            val result = GuildRules.donate(start, "leader", amount)
            requireNotNull(result)
            assertEquals("treasury for donation $amount", amount, result.treasury)
            assertEquals("contribution for donation $amount", amount.toLong(),
                result.members.single().contribution)
            assertTrue("guild remains valid after donation $amount",
                GuildRules.validate(result).isEmpty())
            assertEquals("source guild remains unchanged for $amount", 0, start.treasury)
        }
    }

    @Test
    fun fiftyTreasurySpendsEnforceExactBalanceAndRejectUnauthorizedActors() {
        (1..50).forEach { amount ->
            val funded = guild().copy(treasury = amount + 50)
            val result = GuildRules.spendTreasury(funded, "leader", amount)
            requireNotNull(result)
            assertEquals("remaining treasury after spend $amount", 50, result.treasury)
            assertNull("outsider cannot spend for amount $amount",
                GuildRules.spendTreasury(funded, "outsider", amount))
            assertNull("zero spend is rejected for amount $amount",
                GuildRules.spendTreasury(funded, "leader", 0))
            assertEquals("source treasury unchanged for amount $amount", amount + 50, funded.treasury)
        }
    }

    @Test
    fun contributionAndWarCountersSaturateInsteadOfOverflowing() {
        val nearLimit = guild().copy(
            members = listOf(leader().copy(role = GuildRules.Role.LEADER, contribution = Long.MAX_VALUE - 2))
        )
        val donated = GuildRules.donate(nearLimit, "leader", 10)
        requireNotNull(donated)
        assertEquals(Long.MAX_VALUE, donated.members.single().contribution)
        assertTrue(GuildRules.validate(donated).isEmpty())

        val three = GuildRules.join(
            GuildRules.join(guild(), GuildRules.Member("p2", "P2"))!!,
            GuildRules.Member("p3", "P3")
        )!!.copy(warWins = Int.MAX_VALUE)
        val recorded = GuildRules.recordWarResult(three, true, 100)
        requireNotNull(recorded)
        assertEquals(Int.MAX_VALUE, recorded.warWins)
        assertTrue(GuildRules.validate(recorded).isEmpty())
    }

    @Test fun warStartRejectsNegativeTimeAndInvalidCooldown() {
        val three = GuildRules.join(GuildRules.join(guild(), GuildRules.Member("p2", "P2"))!!,
            GuildRules.Member("p3", "P3"))!!
        assertFalse(GuildRules.canStartWar(three, -1))
        assertFalse(GuildRules.canStartWar(three, 100, -1))
        assertNull(GuildRules.recordWarResult(three, true, -1))
    }
    @Test
    fun leadershipTransferRejectsSelfAndUnknownTargetsWithoutChangingGuild() {
        val joined = GuildRules.join(guild(), GuildRules.Member("p2", "Jugador"))!!
        assertNull(GuildRules.leave(joined, "leader", "leader"))
        assertNull(GuildRules.leave(joined, "leader", "missing"))
        assertEquals("leader", joined.leaderId)
        assertEquals(2, joined.members.size)
        assertTrue(GuildRules.validate(joined).isEmpty())
    }

    @Test
    fun leadershipTransferPromotesExactlyOneLeaderAndPreservesOtherRoles() {
        val withOfficer = GuildRules.join(guild(), GuildRules.Member("officer", "Oficial"))!!
        val promoted = GuildRules.changeRole(withOfficer, "leader", "officer", GuildRules.Role.OFFICER)!!
        val withMember = GuildRules.join(promoted, GuildRules.Member("member", "Miembro"))!!
        val transferred = GuildRules.leave(withMember, "leader", "member")!!
        assertEquals("member", transferred.leaderId)
        assertEquals(1, transferred.members.count { it.role == GuildRules.Role.LEADER })
        assertEquals(GuildRules.Role.OFFICER, transferred.members.single { it.playerId == "officer" }.role)
        assertTrue(GuildRules.validate(transferred).isEmpty())
    }

}
