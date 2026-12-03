package com.hecate.pet.domain

/** Habilidades activas de las seis afinidades del archipiélago. */
data class CreatureSkill(
    val id: String,
    val name: String,
    val element: Element,
    val description: String,
    val powerMultiplier: Double,
    val heal: Int = 0,
    val guardBonus: Int = 0,
    val guardPierce: Double = 0.0
)

object SkillCatalog {
    val byElement = mapOf(
        Element.SHADOW to CreatureSkill("shadow-rend", "Desgarro umbrío", Element.SHADOW, "Golpe preciso que atraviesa parte de la guardia.", 1.35, guardPierce = 0.5),
        Element.MOON to CreatureSkill("moon-pulse", "Pulso lunar", Element.MOON, "Daño moderado y recuperación de vitalidad.", 0.95, heal = 16),
        Element.FIRE to CreatureSkill("ember-storm", "Tormenta de brasas", Element.FIRE, "Ataque de gran potencia.", 1.55),
        Element.FROST to CreatureSkill("frost-wall", "Muralla glacial", Element.FROST, "Ataque ligero que refuerza la defensa.", 0.8, guardBonus = 22),
        Element.NATURE to CreatureSkill("root-awakening", "Raíces del alba", Element.NATURE, "Ataque y recuperación equilibrados.", 1.0, heal = 22),
        Element.STORM to CreatureSkill("thunder-crash", "Impacto celeste", Element.STORM, "Ataque veloz de potencia elevada.", 1.4)
    )
}

data class BattleFighter(
    val creatureId: String,
    val name: String,
    val element: Element,
    val power: Int,
    val maxHp: Int,
    val hp: Int = maxHp,
    val guard: Int = 0,
    val skillUsed: Boolean = false
) {
    val isKnockedOut: Boolean get() = hp <= 0
}

data class BattleTeam(val name: String, val fighters: List<BattleFighter>, val activeIndex: Int = 0) {
    val active: BattleFighter get() = fighters[activeIndex]
    val isDefeated: Boolean get() = fighters.all { it.isKnockedOut }
}

enum class BattleSide { CHALLENGER, RIVAL }
enum class BattleAction { BASIC_ATTACK, ELEMENTAL_SKILL, GUARD, SWITCH }

data class BattleState(
    val challenger: BattleTeam,
    val rival: BattleTeam,
    val turn: BattleSide = BattleSide.CHALLENGER,
    val round: Int = 1,
    val log: List<String> = listOf("¡Comienza el duelo!"),
    val winner: BattleSide? = null
) {
    fun team(side: BattleSide): BattleTeam = if (side == BattleSide.CHALLENGER) challenger else rival
}

/** Motor determinista: el servidor podrá reutilizar estas reglas y validar cada acción. */
object BattleEngine {
    fun createTeam(name: String, creatures: List<Creature>): BattleTeam {
        require(creatures.size == 3) { "Cada equipo debe tener exactamente tres criaturas." }
        require(creatures.map { it.id }.distinct().size == 3) { "No se permiten criaturas repetidas en el equipo." }
        val officialCreatures = creatures.map { supplied ->
            StarterCatalog.creatures.firstOrNull { it.id == supplied.id }
                ?.takeIf { it == supplied }
                ?: throw IllegalArgumentException("El equipo contiene una criatura no oficial o modificada.")
        }
        return BattleTeam(name, officialCreatures.map {
            val hp = 90 + it.basePower / 2
            BattleFighter(it.id, it.name, it.element, it.basePower, hp)
        })
    }

    fun createMatch(challenger: List<Creature>, rival: List<Creature>): BattleState =
        BattleState(createTeam("Tu equipo", challenger), createTeam("Rival local", rival))

    /** Encuentro de jefe: equipo del jugador 3v1 contra el guardián de la isla. */
    fun createGuardianMatch(challenger: List<Creature>, guardian: IslandGuardianRules.Guardian): BattleState {
        require(IslandGuardianRules.guardians.any { it == guardian }) {
            "El guardián no pertenece al catálogo oficial."
        }
        val player = createTeam("Tu equipo", challenger)
        val bossHp = 420 + guardian.requiredLevel * 18
        val bossPower = 42 + guardian.requiredLevel * 2
        val boss = BattleFighter(
            creatureId = guardian.id,
            name = guardian.name,
            element = guardian.element,
            power = bossPower,
            maxHp = bossHp
        )
        return BattleState(
            challenger = player,
            rival = BattleTeam("Guardián", listOf(boss)),
            log = listOf("¡${guardian.name} protege este territorio!")
        )
    }

    fun act(state: BattleState, side: BattleSide, action: BattleAction, switchTo: Int? = null): BattleState {
        require(isValidState(state)) { "El estado del combate no es válido." }
        require(state.winner == null) { "El combate ya ha terminado." }
        require(state.turn == side) { "No es el turno de este equipo." }
        require(action == BattleAction.SWITCH || switchTo == null) {
            "El índice de cambio solo se admite al cambiar de criatura."
        }
        require(state.turn != BattleSide.RIVAL || state.round < Int.MAX_VALUE) {
            "El contador de rondas ha alcanzado su límite."
        }
        val team = state.team(side)
        val enemySide = if (side == BattleSide.CHALLENGER) BattleSide.RIVAL else BattleSide.CHALLENGER
        val enemy = state.team(enemySide)
        val actor = team.active
        require(!actor.isKnockedOut) { "La criatura activa está fuera de combate." }

        val updatedTeam: BattleTeam
        val updatedEnemy: BattleTeam
        val message: String
        when (action) {
            BattleAction.BASIC_ATTACK -> {
                val damage = damage(actor, enemy.active, actor.power, 1.0)
                updatedTeam = team.copy(fighters = team.fighters.replaceAt(team.activeIndex, actor.copy(guard = 0)))
                updatedEnemy = enemy.copy(fighters = enemy.fighters.replaceAt(enemy.activeIndex, enemy.active.copy(hp = (enemy.active.hp - damage).coerceAtLeast(0), guard = 0)))
                message = "${actor.name} golpea: ${damage} de daño."
            }
            BattleAction.ELEMENTAL_SKILL -> {
                require(!actor.skillUsed) { "La habilidad elemental ya se ha usado." }
                val skill = SkillCatalog.byElement.getValue(actor.element)
                val dealt = damage(actor, enemy.active, actor.power, skill.powerMultiplier, skill.guardPierce)
                val healed = skill.heal
                val fighter = actor.copy(hp = (actor.hp + healed).coerceAtMost(actor.maxHp), guard = skill.guardBonus, skillUsed = true)
                updatedTeam = team.copy(fighters = team.fighters.replaceAt(team.activeIndex, fighter))
                updatedEnemy = enemy.copy(fighters = enemy.fighters.replaceAt(enemy.activeIndex, enemy.active.copy(hp = (enemy.active.hp - dealt).coerceAtLeast(0), guard = 0)))
                message = "${actor.name} usa ${skill.name}: ${dealt} de daño" +
                    (if (healed > 0) " y recupera $healed HP." else ".")
            }
            BattleAction.GUARD -> {
                updatedTeam = team.copy(fighters = team.fighters.replaceAt(team.activeIndex, actor.copy(guard = 30)))
                updatedEnemy = enemy
                message = "${actor.name} adopta guardia: reduce el próximo impacto."
            }
            BattleAction.SWITCH -> {
                val target = switchTo ?: throw IllegalArgumentException("Elige una criatura para cambiar.")
                require(target in team.fighters.indices && target != team.activeIndex) { "Cambio no válido." }
                require(!team.fighters[target].isKnockedOut) { "No puedes cambiar a una criatura derrotada." }
                updatedTeam = team.copy(activeIndex = target)
                updatedEnemy = enemy
                message = "${actor.name} deja el campo. Entra ${team.fighters[target].name}."
            }
        }

        val normalizedTeam = updatedTeam.withNextLivingActive()
        val normalizedEnemy = updatedEnemy.withNextLivingActive()
        val newChallenger = if (side == BattleSide.CHALLENGER) normalizedTeam else normalizedEnemy
        val newRival = if (side == BattleSide.RIVAL) normalizedTeam else normalizedEnemy
        val defeated = if (newChallenger.isDefeated) BattleSide.RIVAL else if (newRival.isDefeated) BattleSide.CHALLENGER else null
        val nextSide = if (side == BattleSide.CHALLENGER) BattleSide.RIVAL else BattleSide.CHALLENGER
        val log = (state.log + message + if (defeated != null) "¡${if (defeated == BattleSide.CHALLENGER) "Tu equipo" else "El rival"} ha sido derrotado!" else "") .takeLast(8)
        return BattleState(newChallenger, newRival, nextSide, state.round + if (side == BattleSide.RIVAL) 1 else 0, log, defeated)
    }

    /** Rechaza equipos o estadísticas alterados antes de procesar cualquier acción. */
    private fun isValidState(state: BattleState): Boolean {
        if (state.round < 1) return false
        if (!isValidTeam(state.challenger, allowGuardian = false)) return false
        if (!isValidTeam(state.rival, allowGuardian = true)) return false
        val ids = state.challenger.fighters.map { it.creatureId } +
            state.rival.fighters.map { it.creatureId }
        if (ids.any { it.isBlank() } || ids.distinct().size != ids.size) return false

        val challengerDefeated = state.challenger.isDefeated
        val rivalDefeated = state.rival.isDefeated
        if (challengerDefeated && rivalDefeated) return false
        val expectedWinner = when {
            challengerDefeated -> BattleSide.RIVAL
            rivalDefeated -> BattleSide.CHALLENGER
            else -> null
        }
        return state.winner == expectedWinner
    }

    private fun isValidTeam(team: BattleTeam, allowGuardian: Boolean): Boolean {
        if (team.name.isBlank() || team.activeIndex !in team.fighters.indices) return false
        val isGuardianTeam = allowGuardian
        if (isGuardianTeam && team.fighters.size != 1) return false
        if (!isGuardianTeam && team.fighters.size != 3) return false
        return team.fighters.all { fighter ->
            if (fighter.creatureId.isBlank() || fighter.name.isBlank() ||
                fighter.power <= 0 || fighter.maxHp <= 0 ||
                fighter.hp !in 0..fighter.maxHp || fighter.guard !in 0..100) return@all false

            if (isGuardianTeam) {
                val guardian = IslandGuardianRules.guardians.firstOrNull { it.id == fighter.creatureId }
                    ?: return@all false
                fighter.name == guardian.name &&
                    fighter.element == guardian.element &&
                    fighter.power == 42 + guardian.requiredLevel * 2 &&
                    fighter.maxHp == 420 + guardian.requiredLevel * 18
            } else {
                val creature = StarterCatalog.creatures.firstOrNull { it.id == fighter.creatureId }
                    ?: return@all false
                fighter.name == creature.name &&
                    fighter.element == creature.element &&
                    fighter.power == creature.basePower &&
                    fighter.maxHp == 90 + creature.basePower / 2
            }
        }
    }

    private fun BattleTeam.withNextLivingActive(): BattleTeam {
        if (active.isKnockedOut && !isDefeated) {
            val next = fighters.indexOfFirst { !it.isKnockedOut }
            if (next >= 0) return copy(activeIndex = next)
        }
        return this
    }

    private fun damage(attacker: BattleFighter, defender: BattleFighter, power: Int, multiplier: Double, guardPierce: Double = 0.0): Int {
        val elemental = ElementMatchups.multiplier(attacker.element, defender.element)
        val raw = (power * multiplier * elemental).toInt().coerceAtLeast(1)
        val effectiveGuard = (defender.guard * (1.0 - guardPierce.coerceIn(0.0, 1.0))).toInt()
        return (raw - effectiveGuard).coerceAtLeast(1)
    }

    private fun <T> List<T>.replaceAt(index: Int, value: T): List<T> =
        mapIndexed { i, old -> if (i == index) value else old }
}
