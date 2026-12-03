package com.hecate.pet.domain

import kotlin.random.Random

enum class CardRarity { COMMON, RARE, EPIC, LEGENDARY }
enum class CardFamily { ASSAULT, GUARD, BOND, RITUAL, RELIC }
enum class CardEffect { DAMAGE, SHIELD, HEAL, POISON, DRAW, ENERGY }

data class TacticalCard(
    val id: String, val name: String, val family: CardFamily, val rarity: CardRarity,
    val energyCost: Int, val effect: CardEffect, val value: Int,
    val requiresEnemyTarget: Boolean = false, val requiresAllyTarget: Boolean = false,
    val description: String
)

data class CardUnit(
    val id: String, val name: String, val maxHealth: Int,
    val health: Int = maxHealth, val shield: Int = 0, val poison: Int = 0
)

data class CardBattleState(
    val turn: Int = 1, val energy: Int = 3, val maxEnergy: Int = 6,
    val handLimit: Int = 7, val hand: List<TacticalCard>, val drawPile: List<TacticalCard>,
    val discardPile: List<TacticalCard> = emptyList(),
    val allies: List<CardUnit>, val enemies: List<CardUnit>, val finished: Boolean = false,
    /** Marca persistente para que cada acción vuelva a aplicar las reglas oficiales de Arena. */
    val competitive: Boolean = false
)

data class CardActionResult(val state: CardBattleState, val accepted: Boolean, val message: String)

/** Motor puro y determinista; la autoridad competitiva final corresponderá al servidor. */
object CardBattleEngine {
    const val DECK_SIZE = 20
    const val STARTING_HAND = 5
    const val STARTING_ENERGY = 3
    const val MAX_ENERGY = 6
    const val MAX_HAND = 7

    fun validateDeck(deck: List<TacticalCard>): List<String> {
        val errors = mutableListOf<String>()
        if (deck.size != DECK_SIZE) errors += "El mazo debe contener exactamente 20 cartas."
        deck.groupBy { it.id }.forEach { (id, copies) ->
            val card = copies.first()
            val limit = if (card.rarity == CardRarity.LEGENDARY) 1 else 2
            if (copies.size > limit) errors += "La carta " + id + " supera el límite de " + limit + " copia(s)."
            if (copies.any { it != card }) errors += "Las copias de " + id + " tienen definiciones distintas."
        }
        if (deck.any { it.id.isBlank() || it.name.isBlank() || it.description.isBlank() || it.energyCost !in 0..6 || it.value < 0 }) {
            errors += "Hay cartas con identificador, nombre, descripción, coste o valor no válido."
        }
        deck.forEach { card ->
            val targetingValid = when (card.effect) {
                CardEffect.DAMAGE, CardEffect.POISON -> card.requiresEnemyTarget && !card.requiresAllyTarget
                CardEffect.SHIELD, CardEffect.HEAL -> card.requiresAllyTarget && !card.requiresEnemyTarget
                CardEffect.DRAW, CardEffect.ENERGY -> !card.requiresEnemyTarget && !card.requiresAllyTarget
            }
            if (!targetingValid) errors += "Los objetivos no coinciden con el efecto de la carta " + card.id + "."
        }
        return errors
    }

    /**
     * Validador estricto para mazos competitivos: además de la estructura,
     * exige que cada carta coincida exactamente con la definición oficial.
     * El motor puro conserva validateDeck para fixtures y modos de prueba.
     */
    fun validateCompetitiveDeck(deck: List<TacticalCard>): List<String> {
        val errors = validateDeck(deck).toMutableList()
        val officialCards = CardCatalog.all.associateBy { it.id }
        deck.forEach { card ->
            val official = officialCards[card.id]
            if (official == null || official != card) {
                errors += "La carta ${card.id} no coincide con el catálogo oficial."
            }
        }
        return errors.distinct()
    }

    fun startBattle(
        deck: List<TacticalCard>,
        allies: List<CardUnit>,
        enemies: List<CardUnit>,
        shuffleSeed: Long? = null
    ): CardBattleState? {
        if (validateDeck(deck).isNotEmpty() || CompetitiveSystems.validateBattleUnits(allies, enemies).isNotEmpty()) return null
        // Un seed permite partidas reproducibles en pruebas; la app usa uno nuevo por duelo.
        val orderedDeck = if (shuffleSeed == null) deck else deck.shuffled(Random(shuffleSeed))
        return CardBattleState(
            hand = orderedDeck.take(STARTING_HAND),
            drawPile = orderedDeck.drop(STARTING_HAND),
            allies = allies,
            enemies = enemies
        )
    }

    /** Entrada exclusiva para cola competitiva: solo admite cartas oficiales sin modificaciones. */
    fun startCompetitiveBattle(
        deck: List<TacticalCard>,
        allies: List<CardUnit>,
        enemies: List<CardUnit>,
        shuffleSeed: Long? = null
    ): CardBattleState? {
        if (validateCompetitiveDeck(deck).isNotEmpty() ||
            CompetitiveSystems.validateCompetitiveBattleUnits(allies, enemies).isNotEmpty()) return null
        val orderedDeck = if (shuffleSeed == null) deck else deck.shuffled(Random(shuffleSeed))
        return CardBattleState(
            hand = orderedDeck.take(STARTING_HAND),
            drawPile = orderedDeck.drop(STARTING_HAND),
            allies = allies,
            enemies = enemies,
            competitive = true
        )
    }

    fun playCard(state: CardBattleState, cardId: String, targetId: String? = null): CardActionResult {
        if (state.finished) return CardActionResult(state, false, "El combate ya ha terminado.")
        if (CompetitiveSystems.validateBattleState(state, competitive = state.competitive).isNotEmpty()) {
            return CardActionResult(state, false, "La integridad del combate no es válida.")
        }
        val safeState = CompetitiveSystems.safeBattleState(state)
        if (CompetitiveSystems.validateBattleUnits(safeState.allies, safeState.enemies).isNotEmpty()) {
            return CardActionResult(state, false, "El estado del combate no es válido.")
        }
        val card = safeState.hand.firstOrNull { it.id == cardId }
            ?: return CardActionResult(state, false, "La carta no está en tu mano.")
        if (safeState.energy < card.energyCost) return CardActionResult(state, false, "No tienes energía suficiente.")
        if (!validateDeckDefinition(card)) {
            return CardActionResult(state, false, "La definición de la carta no es válida.")
        }
        if (card.requiresEnemyTarget && card.requiresAllyTarget) {
            return CardActionResult(state, false, "La carta tiene objetivos incompatibles.")
        }
        if (!card.requiresEnemyTarget && !card.requiresAllyTarget && targetId != null) {
            return CardActionResult(state, false, "Esta carta no admite un objetivo.")
        }

        val enemyIndex = if (card.requiresEnemyTarget) safeState.enemies.indexOfFirst { it.id == targetId && it.health > 0 } else -1
        val allyIndex = if (card.requiresAllyTarget) safeState.allies.indexOfFirst { it.id == targetId && it.health > 0 } else -1
        if (card.requiresEnemyTarget && enemyIndex < 0) return CardActionResult(state, false, "Selecciona un objetivo rival válido.")
        if (card.requiresAllyTarget && allyIndex < 0) return CardActionResult(state, false, "Selecciona una criatura aliada válida.")

        var allies = safeState.allies
        var enemies = safeState.enemies
        var drawPile = safeState.drawPile
        var hand = safeState.hand.toMutableList().also { it.removeAt(safeState.hand.indexOf(card)) }
        val discard = safeState.discardPile + card
        var energy = safeState.energy - card.energyCost
        var message = "Carta " + card.name + " jugada."

        when (card.effect) {
            CardEffect.DAMAGE -> {
                val target = enemies[enemyIndex]
                val absorbed = minOf(target.shield, card.value)
                enemies = enemies.toMutableList().also { it[enemyIndex] = target.copy(shield = target.shield - absorbed, health = (target.health - (card.value - absorbed)).coerceAtLeast(0)) }
                message = card.name + ": " + card.value + " de daño."
            }
            CardEffect.SHIELD -> {
                val target = allies[allyIndex]
                allies = allies.toMutableList().also { it[allyIndex] = target.copy(shield = (target.shield.toLong() + card.value).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()) }
                message = card.name + ": +" + card.value + " de escudo."
            }
            CardEffect.HEAL -> {
                val target = allies[allyIndex]
                allies = allies.toMutableList().also { it[allyIndex] = target.copy(health = (target.health.toLong() + card.value).coerceAtMost(target.maxHealth.toLong()).toInt()) }
                message = card.name + ": recupera " + card.value + " PS."
            }
            CardEffect.POISON -> {
                val target = enemies[enemyIndex]
                enemies = enemies.toMutableList().also { it[enemyIndex] = target.copy(poison = (target.poison.toLong() + card.value).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()) }
                message = card.name + ": aplica " + card.value + " de veneno."
            }
            CardEffect.DRAW -> {
                val amount = minOf(card.value, safeState.handLimit - hand.size, drawPile.size)
                hand = (hand + drawPile.take(amount)).toMutableList()
                drawPile = drawPile.drop(amount)
                message = card.name + ": robas " + amount + " carta(s)."
            }
            CardEffect.ENERGY -> {
                val gained = minOf(card.value, safeState.maxEnergy - energy)
                energy += gained
                message = card.name + ": recuperas " + gained + " de energía."
            }
        }

        val finished = enemies.none { it.health > 0 } || allies.none { it.health > 0 }
        val next = safeState.copy(energy = energy, hand = hand, drawPile = drawPile, discardPile = discard, allies = allies, enemies = enemies, finished = finished)
        return CardActionResult(next, true, message)
    }

    /**
     * Resuelve el turno del rival únicamente en el campo de prácticas local.
     * El motor competitivo permanece neutral: el servidor decidirá las acciones
     * del oponente real y no se simula una IA dentro de una partida clasificada.
     */
    fun endPracticeTurn(state: CardBattleState): CardBattleState {
        if (state.competitive || state.finished) return state
        val afterTurn = endTurn(state)
        if (afterTurn == state || afterTurn.finished) return afterTurn

        var allies = afterTurn.allies
        val attackDamage = (6 + (afterTurn.turn / 5)).coerceAtMost(12)
        for (enemy in afterTurn.enemies.filter { it.health > 0 }) {
            val targetIndex = allies.indices
                .filter { allies[it].health > 0 }
                .minByOrNull { index ->
                    allies[index].health.toDouble() / allies[index].maxHealth.coerceAtLeast(1)
                } ?: break
            val target = allies[targetIndex]
            val absorbed = minOf(target.shield, attackDamage)
            allies = allies.toMutableList().also { units ->
                units[targetIndex] = target.copy(
                    shield = target.shield - absorbed,
                    health = (target.health - (attackDamage - absorbed)).coerceAtLeast(0)
                )
            }
        }
        val finished = allies.none { it.health > 0 }
        return afterTurn.copy(allies = allies, finished = finished)
    }

    private fun validateDeckDefinition(card: TacticalCard): Boolean {
        if (card.id.isBlank() || card.name.isBlank() || card.description.isBlank() || card.energyCost !in 0..6 || card.value < 0) return false
        return when (card.effect) {
            CardEffect.DAMAGE, CardEffect.POISON -> card.requiresEnemyTarget && !card.requiresAllyTarget
            CardEffect.SHIELD, CardEffect.HEAL -> card.requiresAllyTarget && !card.requiresEnemyTarget
            CardEffect.DRAW, CardEffect.ENERGY -> !card.requiresEnemyTarget && !card.requiresAllyTarget
        }
    }

    fun endTurn(state: CardBattleState): CardBattleState {
        if (state.finished) return state
        // No normalizar silenciosamente un turno corrupto: rechazarlo evita que
        // clientes distintos resuelvan la misma partida con estados diferentes.
        if (CompetitiveSystems.validateBattleState(state, competitive = state.competitive).isNotEmpty()) return state
        val safe = CompetitiveSystems.safeBattleState(state)
        // No avanzar turnos ni aplicar efectos sobre equipos o estadísticas corruptas.
        if (CompetitiveSystems.validateBattleUnits(safe.allies, safe.enemies).isNotEmpty()) return state
        val enemies = safe.enemies.map { unit ->
            if (unit.health <= 0 || unit.poison <= 0) unit
            else unit.copy(health = (unit.health - unit.poison).coerceAtLeast(0), poison = (unit.poison - 1).coerceAtLeast(0))
        }
        val allies = safe.allies.map { unit ->
            if (unit.health <= 0 || unit.poison <= 0) unit
            else unit.copy(health = (unit.health - unit.poison).coerceAtLeast(0), poison = (unit.poison - 1).coerceAtLeast(0))
        }
        val finished = enemies.none { it.health > 0 } || allies.none { it.health > 0 }
        // El veneno puede decidir el combate al final del turno: no se roba ni se regenera energía después.
        if (finished) {
            return safe.copy(allies = allies, enemies = enemies, finished = true)
        }
        val canDraw = safe.hand.size < safe.handLimit
        val recycleDiscard = safe.drawPile.isEmpty()
        val source = if (recycleDiscard) safe.discardPile else safe.drawPile
        val draw = if (canDraw) source.take(1) else emptyList()
        val nextDrawPile = if (recycleDiscard) emptyList() else safe.drawPile.drop(draw.size)
        val nextDiscard = if (recycleDiscard) source.drop(draw.size) else safe.discardPile
        return safe.copy(
            turn = if (safe.turn == Int.MAX_VALUE) Int.MAX_VALUE else safe.turn + 1,
            energy = minOf(safe.maxEnergy, safe.energy + 1),
            hand = (safe.hand + draw).take(safe.handLimit),
            drawPile = nextDrawPile,
            discardPile = nextDiscard,
            allies = allies,
            enemies = enemies,
            finished = finished
        )
    }
}
