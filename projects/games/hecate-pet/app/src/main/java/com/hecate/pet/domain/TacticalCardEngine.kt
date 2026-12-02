package com.hecate.pet.domain

/**
 * Motor determinista de cartas tácticas para la Arena 3 contra 3.
 * No concede recompensas competitivas: el servidor deberá validar las partidas online.
 */
enum class TacticalCardFamily { ASSAULT, GUARD, BOND, RITUAL, RELIC }
enum class TacticalRarity { COMMON, RARE, EPIC, LEGENDARY }
enum class TacticalTarget { ALLY, ENEMY }
enum class TacticalEffect { DAMAGE, PIERCING_DAMAGE, SHIELD, HEAL }

data class TacticalDeckCard(
    val id: String,
    val name: String,
    val family: TacticalCardFamily,
    val rarity: TacticalRarity,
    val affinity: String,
    val energyCost: Int,
    val target: TacticalTarget,
    val effect: TacticalEffect,
    val power: Int,
    val balanceVersion: Int = 1
) {
    init {
        require(id.isNotBlank())
        require(name.isNotBlank())
        require(affinity.isNotBlank())
        require(energyCost in 0..6)
        require(power > 0)
        require(balanceVersion > 0)
        require(
            (effect == TacticalEffect.DAMAGE || effect == TacticalEffect.PIERCING_DAMAGE) == (target == TacticalTarget.ENEMY)
        ) { "El tipo de efecto no coincide con el objetivo permitido." }
    }
}

data class TacticalFighter(
    val maxHealth: Int,
    val health: Int = maxHealth,
    val shield: Int = 0
) {
    init {
        require(maxHealth > 0)
        require(health in 0..maxHealth)
        require(shield in 0..TacticalCardEngine.MAX_SHIELD) { "El escudo debe estar entre 0 y ${TacticalCardEngine.MAX_SHIELD}." }
    }

    val isDefeated: Boolean get() = health <= 0
}

data class TacticalBattleState(
    val allies: List<TacticalFighter>,
    val enemies: List<TacticalFighter>,
    val energy: Int = 3,
    val hand: List<String> = emptyList(),
    val drawPile: List<String> = emptyList(),
    val discardPile: List<String> = emptyList(),
    val turn: Int = 1
) {
    init {
        require(allies.size == 3 && enemies.size == 3) { "La Arena requiere equipos de tres." }
        require(energy in 0..6)
        require(hand.size <= 7)
        require(turn > 0)
        require((hand + drawPile + discardPile).all { it.isNotBlank() }) {
            "Las pilas no pueden contener identificadores vacíos."
        }
    }
}

enum class TacticalEventKind { DAMAGE, PIERCING_DAMAGE, SHIELD_GAINED, HEALTH_RESTORED }
enum class TacticalTeam { ALLIES, ENEMIES }

data class TacticalBattleEvent(
    val cardId: String,
    val effect: TacticalEffect,
    val team: TacticalTeam,
    val targetIndex: Int,
    val appliedPower: Int,
    val healthBefore: Int,
    val healthAfter: Int,
    val shieldBefore: Int,
    val shieldAfter: Int,
    val defeatedTarget: Boolean
) {
    val kind: TacticalEventKind
        get() = when (effect) {
            TacticalEffect.DAMAGE -> TacticalEventKind.DAMAGE
            TacticalEffect.PIERCING_DAMAGE -> TacticalEventKind.PIERCING_DAMAGE
            TacticalEffect.SHIELD -> TacticalEventKind.SHIELD_GAINED
            TacticalEffect.HEAL -> TacticalEventKind.HEALTH_RESTORED
        }
}

data class TacticalPlayResult(
    val state: TacticalBattleState,
    val appliedPower: Int,
    val defeatedTarget: Boolean,
    val event: TacticalBattleEvent
)

object TacticalCardEngine {
    const val DECK_SIZE = 20
    const val STARTING_HAND = 5
    const val MAX_HAND = 7
    const val MAX_ENERGY = 6
    const val STARTING_ENERGY = 3
    const val MAX_SHIELD = 30

    /** Máximo dos copias por carta no legendaria; una por carta legendaria. */
    fun validateDeck(deck: List<String>, collection: Set<String>, cards: Map<String, TacticalDeckCard>) {
        require(deck.size == DECK_SIZE) { "El mazo debe contener exactamente 20 cartas." }
        require(deck.all { it in collection }) { "El mazo contiene cartas que no pertenecen a la colección." }
        require(deck.all { it in cards }) { "El mazo contiene identificadores desconocidos." }
        require(cards.all { (key, card) -> key == card.id }) {
            "El catálogo contiene una clave que no coincide con el ID de su carta."
        }

        val counts = deck.groupingBy { it }.eachCount()
        counts.forEach { (id, count) ->
            val limit = if (cards.getValue(id).rarity == TacticalRarity.LEGENDARY) 1 else 2
            require(count <= limit) { "Límite de copias superado para $id (máximo $limit)." }
        }
    }

    /** Baraja fuera del motor; recibe un orden ya aleatorizado para poder reproducir partidas. */
    fun createBattle(
        allies: List<TacticalFighter>,
        enemies: List<TacticalFighter>,
        orderedDeck: List<String>
    ): TacticalBattleState {
        require(allies.size == 3 && enemies.size == 3)
        require(orderedDeck.size >= STARTING_HAND)
        require(orderedDeck.all { it.isNotBlank() }) { "El mazo contiene identificadores vacíos." }
        return TacticalBattleState(
            allies = allies,
            enemies = enemies,
            energy = STARTING_ENERGY,
            hand = orderedDeck.take(STARTING_HAND),
            drawPile = orderedDeck.drop(STARTING_HAND)
        )
    }

    /** Inicio de turno: +1 energía (hasta 6), robo de una carta y mano máxima de 7. */
    fun beginTurn(state: TacticalBattleState): TacticalBattleState {
        if (TacticalBattleOutcome.isFinished(state)) return state
        val nextEnergy = (state.energy + 1).coerceAtMost(MAX_ENERGY)
        if (state.hand.size >= MAX_HAND) {
            return state.copy(energy = nextEnergy, turn = state.turn + 1)
        }
        // Cuando se agota el mazo, recicla el descarte en orden inverso.
        // La aleatoriedad se aplica antes de crear la batalla; esta regla mantiene
        // las repeticiones y pruebas completamente deterministas.
        val recycledDiscard = state.drawPile.isEmpty() && state.discardPile.isNotEmpty()
        val availablePile = if (recycledDiscard) state.discardPile.asReversed() else state.drawPile
        if (availablePile.isEmpty()) {
            return state.copy(energy = nextEnergy, turn = state.turn + 1)
        }
        return state.copy(
            energy = nextEnergy,
            hand = state.hand + availablePile.first(),
            drawPile = availablePile.drop(1),
            discardPile = if (recycledDiscard) emptyList() else state.discardPile,
            turn = state.turn + 1
        )
    }

    /** Comprueba si una carta tiene un objetivo vivo y útil. */
    fun canTarget(state: TacticalBattleState, card: TacticalDeckCard, targetIndex: Int): Boolean {
        val targetTeam = if (card.target == TacticalTarget.ALLY) state.allies else state.enemies
        if (targetIndex !in targetTeam.indices) return false
        val target = targetTeam[targetIndex]
        if (target.isDefeated) return false
        if (card.effect == TacticalEffect.HEAL && target.health >= target.maxHealth) return false
        if (card.effect == TacticalEffect.SHIELD && target.shield >= MAX_SHIELD) return false
        return true
    }

    /** Resuelve una carta de forma determinista. Las acciones inválidas no modifican el estado. */
    fun play(
        state: TacticalBattleState,
        cardId: String,
        targetIndex: Int,
        cards: Map<String, TacticalDeckCard>
    ): TacticalPlayResult {
        require(!TacticalBattleOutcome.isFinished(state)) { "La partida ya ha terminado." }
        require(cardId in state.hand) { "La carta no está en la mano." }
        require(cards.all { (key, value) -> key == value.id }) {
            "El catálogo contiene identificadores inconsistentes."
        }
        val card = cards[cardId] ?: throw IllegalArgumentException("Carta desconocida.")
        require(card.id == cardId) { "El catálogo no coincide con el identificador de la carta." }
        require(state.energy >= card.energyCost) { "Energía insuficiente." }

        val targetTeam = if (card.target == TacticalTarget.ALLY) state.allies else state.enemies
        require(targetIndex in targetTeam.indices) { "Objetivo no válido." }
        val target = targetTeam[targetIndex]
        require(canTarget(state, card, targetIndex)) { "Ese objetivo no puede recibir este efecto." }

        var applied = 0
        val updatedTarget = when (card.effect) {
            TacticalEffect.DAMAGE -> {
                val absorbed = minOf(target.shield, card.power)
                val remaining = card.power - absorbed
                applied = absorbed + minOf(target.health, remaining)
                target.copy(health = (target.health - remaining).coerceAtLeast(0), shield = target.shield - absorbed)
            }
            TacticalEffect.PIERCING_DAMAGE -> {
                applied = minOf(target.health, card.power)
                target.copy(health = (target.health - card.power).coerceAtLeast(0))
            }
            TacticalEffect.SHIELD -> {
                applied = minOf(card.power, MAX_SHIELD - target.shield)
                target.copy(shield = target.shield + applied)
            }
            TacticalEffect.HEAL -> {
                applied = minOf(card.power, target.maxHealth - target.health)
                target.copy(health = (target.health + card.power).coerceAtMost(target.maxHealth))
            }
        }

        val updatedAllies = if (card.target == TacticalTarget.ALLY) {
            state.allies.toMutableList().also { it[targetIndex] = updatedTarget }
        } else state.allies
        val updatedEnemies = if (card.target == TacticalTarget.ENEMY) {
            state.enemies.toMutableList().also { it[targetIndex] = updatedTarget }
        } else state.enemies

        val next = state.copy(
            allies = updatedAllies,
            enemies = updatedEnemies,
            energy = state.energy - card.energyCost,
            hand = state.hand - cardId,
            discardPile = state.discardPile + cardId
        )
        val event = TacticalBattleEvent(
            cardId = card.id,
            effect = card.effect,
            team = if (card.target == TacticalTarget.ALLY) TacticalTeam.ALLIES else TacticalTeam.ENEMIES,
            targetIndex = targetIndex,
            appliedPower = applied,
            healthBefore = target.health,
            healthAfter = updatedTarget.health,
            shieldBefore = target.shield,
            shieldAfter = updatedTarget.shield,
            defeatedTarget = updatedTarget.isDefeated
        )
        return TacticalPlayResult(next, applied, updatedTarget.isDefeated, event)
    }
}
