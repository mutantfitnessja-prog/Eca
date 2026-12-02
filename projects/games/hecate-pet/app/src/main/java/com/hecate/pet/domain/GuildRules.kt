package com.hecate.pet.domain

/**
 * Reglas puras de clanes para el metajuego social y competitivo.
 * La API debe persistir cada resultado de forma transaccional y volver a validar permisos.
 */
object GuildRules {
    const val MAX_MEMBERS = 30
    const val MAX_NAME_LENGTH = 24
    const val MAX_TREASURY = 2_000_000_000

    enum class Role { LEADER, OFFICER, MEMBER }

    data class Member(
        val playerId: String,
        val displayName: String,
        val role: Role = Role.MEMBER,
        val contribution: Long = 0,
        val joinedAt: Long = 0
    )

    data class Guild(
        val id: String,
        val name: String,
        val leaderId: String,
        val members: List<Member>,
        val treasury: Int = 0,
        val warWins: Int = 0,
        val warLosses: Int = 0,
        val lastWarAt: Long = 0
    )

    fun validate(guild: Guild): List<String> = buildList {
        if (guild.id.isBlank() || guild.name.isBlank() || guild.name.length > MAX_NAME_LENGTH) add("Identidad del clan inválida.")
        if (guild.members.isEmpty() || guild.members.size > MAX_MEMBERS) add("Número de miembros fuera de rango.")
        if (guild.members.map { it.playerId }.distinct().size != guild.members.size ||
            guild.members.any { it.playerId.isBlank() || it.displayName.isBlank() || it.contribution < 0 || it.joinedAt < 0 }) {
            add("Hay miembros duplicados o datos inválidos.")
        }
        if (guild.members.count { it.role == Role.LEADER } != 1 ||
            guild.members.none { it.playerId == guild.leaderId && it.role == Role.LEADER }) add("El líder del clan no es válido.")
        if (guild.treasury !in 0..MAX_TREASURY || guild.warWins < 0 || guild.warLosses < 0 || guild.lastWarAt < 0) {
            add("Economía o historial del clan inválido.")
        }
    }

    fun create(id: String, name: String, leader: Member): Guild? {
        val safeName = name.trim()
        if (id.isBlank() || safeName.isBlank() || safeName.length > MAX_NAME_LENGTH ||
            leader.playerId.isBlank() || leader.displayName.isBlank() || leader.contribution < 0 || leader.joinedAt < 0) return null
        return Guild(id, safeName, leader.playerId, listOf(leader.copy(role = Role.LEADER))).takeIf { validate(it).isEmpty() }
    }

    fun join(guild: Guild, member: Member): Guild? {
        if (validate(guild).isNotEmpty() || member.playerId.isBlank() || member.displayName.isBlank() ||
            member.contribution < 0 || member.joinedAt < 0 || guild.members.size >= MAX_MEMBERS ||
            guild.members.any { it.playerId == member.playerId }) return null
        return guild.copy(members = guild.members + member.copy(role = Role.MEMBER)).takeIf { validate(it).isEmpty() }
    }

    /** El líder solo puede salir si transfiere el liderazgo a otro miembro. */
    fun leave(guild: Guild, playerId: String, transferTo: String? = null): Guild? {
        if (validate(guild).isNotEmpty() || guild.members.none { it.playerId == playerId }) return null
        if (playerId == guild.leaderId && (transferTo == null || transferTo == playerId ||
                guild.members.none { it.playerId == transferTo })) return null
        val remaining = guild.members.filterNot { it.playerId == playerId }.map {
            if (it.playerId == transferTo) it.copy(role = Role.LEADER) else it
        }
        val nextLeader = if (playerId == guild.leaderId) transferTo!! else guild.leaderId
        val normalized = remaining.map { if (it.playerId == nextLeader) it.copy(role = Role.LEADER) else if (it.role == Role.LEADER) it.copy(role = Role.MEMBER) else it }
        return guild.copy(leaderId = nextLeader, members = normalized).takeIf { validate(it).isEmpty() }
    }

    fun changeRole(guild: Guild, actorId: String, targetId: String, newRole: Role): Guild? {
        if (validate(guild).isNotEmpty() || actorId != guild.leaderId || targetId == guild.leaderId ||
            newRole == Role.LEADER || guild.members.none { it.playerId == targetId }) return null
        return guild.copy(members = guild.members.map { if (it.playerId == targetId) it.copy(role = newRole) else it })
            .takeIf { validate(it).isEmpty() }
    }

    fun donate(guild: Guild, playerId: String, amount: Int): Guild? {
        if (validate(guild).isNotEmpty() || amount <= 0 || guild.members.none { it.playerId == playerId } ||
            guild.treasury.toLong() + amount > MAX_TREASURY) return null
        return guild.copy(
            treasury = guild.treasury + amount,
            members = guild.members.map { if (it.playerId == playerId) it.copy(contribution = if (it.contribution > Long.MAX_VALUE - amount.toLong()) Long.MAX_VALUE else it.contribution + amount.toLong()) else it }
        )
    }

    fun spendTreasury(guild: Guild, actorId: String, amount: Int): Guild? {
        if (validate(guild).isNotEmpty() || actorId != guild.leaderId && guild.members.none { it.playerId == actorId && it.role == Role.OFFICER } ||
            amount <= 0 || guild.treasury < amount) return null
        return guild.copy(treasury = guild.treasury - amount)
    }

    fun contributionLeaderboard(guild: Guild, limit: Int = MAX_MEMBERS): List<Member> {
        if (validate(guild).isNotEmpty() || limit <= 0) return emptyList()
        return guild.members.sortedWith(compareByDescending<Member> { it.contribution }.thenBy { it.playerId }).take(limit)
    }

    fun canStartWar(guild: Guild, now: Long, cooldownSeconds: Long = 86_400): Boolean {
        if (validate(guild).isNotEmpty() || now < 0 || cooldownSeconds < 0 || guild.members.size < 3) return false
        if (guild.lastWarAt == 0L) return true
        return now >= guild.lastWarAt && now - guild.lastWarAt >= cooldownSeconds
    }

    fun recordWarResult(guild: Guild, won: Boolean, now: Long, reward: Int = 0): Guild? {
        if (!canStartWar(guild, now) || now <= 0 || reward < 0 ||
            guild.treasury.toLong() + reward > MAX_TREASURY) return null
        return guild.copy(
            warWins = if (won && guild.warWins < Int.MAX_VALUE) guild.warWins + 1 else guild.warWins,
            warLosses = if (!won && guild.warLosses < Int.MAX_VALUE) guild.warLosses + 1 else guild.warLosses,
            treasury = guild.treasury + reward,
            lastWarAt = now
        )
    }
}
