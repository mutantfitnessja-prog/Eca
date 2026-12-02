package com.hecate.pet.domain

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
    val allies: List<CardUnit>, val enemies: List<CardUnit>, val finished: Boolean = false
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
        if (deck.any { it.id.isBlank() || it.energyCost !in 0..6 || it.value < 0 }) {
            errors += "Hay cartas con identificador, coste o valor no válido."
        }
        return errors
    }

    fun startBattle(deck: List<TacticalCard>, allies: List<CardUnit>, enemies: List<CardUnit>): CardBattleState? {
        if (validateDeck(deck).isNotEmpty() || CompetitiveSystems.validateBattleUnits(allies, enemies).isNotEmpty()) return null
        return CardBattleState(hand = deck.take(STARTING_HAND), drawPile = deck.drop(STARTING_HAND), allies = allies, enemies = enemies)
    }

    fun playCard(state: CardBattleState, cardId: String, targetId: String? = null): CardActionResult {
        if (state.finished) return CardActionResult(state, false, "El combate ya ha terminado.")
        val card = state.hand.firstOrNull { it.id == cardId }
            ?: return CardActionResult(state, false, "La carta no está en tu mano.")
        if (state.energy < card.energyCost) return CardActionResult(state, false, "No tienes energía suficiente.")
        if (card.requiresEnemyTarget && card.requiresAllyTarget) {
            return CardActionResult(state, false, "La carta tiene objetivos incompatibles.")
        }

        val enemyIndex = if (card.requiresEnemyTarget) state.enemies.indexOfFirst { it.id == targetId && it.health > 0 } else -1
        val allyIndex = if (card.requiresAllyTarget) state.allies.indexOfFirst { it.id == targetId && it.health > 0 } else -1
        if (card.requiresEnemyTarget && enemyIndex < 0) return CardActionResult(state, false, "Selecciona un objetivo rival válido.")
        if (card.requiresAllyTarget && allyIndex < 0) return CardActionResult(state, false, "Selecciona una criatura aliada válida.")

        var allies = state.allies
        var enemies = state.enemies
        var drawPile = state.drawPile
        var hand = state.hand.toMutableList().also { it.removeAt(state.hand.indexOf(card)) }
        val discard = state.discardPile + card
        var energy = state.energy - card.energyCost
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
                allies = allies.toMutableList().also { it[allyIndex] = target.copy(shield = target.shield + card.value) }
                message = card.name + ": +" + card.value + " de escudo."
            }
            CardEffect.HEAL -> {
                val target = allies[allyIndex]
                allies = allies.toMutableList().also { it[allyIndex] = target.copy(health = (target.health + card.value).coerceAtMost(target.maxHealth)) }
                message = card.name + ": recupera " + card.value + " PS."
            }
            CardEffect.POISON -> {
                val target = enemies[enemyIndex]
                enemies = enemies.toMutableList().also { it[enemyIndex] = target.copy(poison = target.poison + card.value) }
                message = card.name + ": aplica " + card.value + " de veneno."
            }
            CardEffect.DRAW -> {
                val amount = minOf(card.value, MAX_HAND - hand.size, drawPile.size)
                hand = (hand + drawPile.take(amount)).toMutableList()
                drawPile = drawPile.drop(amount)
                message = card.name + ": robas " + amount + " carta(s)."
            }
            CardEffect.ENERGY -> {
                val gained = minOf(card.value, MAX_ENERGY - energy)
                energy += gained
                message = card.name + ": recuperas " + gained + " de energía."
            }
        }

        val finished = enemies.none { it.health > 0 } || allies.none { it.health > 0 }
        val next = state.copy(energy = energy, hand = hand, drawPile = drawPile, discardPile = discard, allies = allies, enemies = enemies, finished = finished)
        return CardActionResult(next, true, message)
    }

    fun endTurn(state: CardBattleState): CardBattleState {
        if (state.finished) return state
        val enemies = state.enemies.map { unit ->
            if (unit.health <= 0 || unit.poison <= 0) unit
            else unit.copy(health = (unit.health - unit.poison).coerceAtLeast(0), poison = (unit.poison - 1).coerceAtLeast(0))
        }
        val allies = state.allies.map { unit ->
            if (unit.health <= 0 || unit.poison <= 0) unit
            else unit.copy(health = (unit.health - unit.poison).coerceAtLeast(0), poison = (unit.poison - 1).coerceAtLeast(0))
        }
        val finished = enemies.none { it.health > 0 } || allies.none { it.health > 0 }
        val source = if (state.drawPile.isEmpty()) state.discardPile else state.drawPile
        val draw = if (state.hand.size < MAX_HAND) source.take(1) else emptyList()
        val nextDrawPile = if (state.drawPile.isEmpty()) source.drop(draw.size) else state.drawPile.drop(draw.size)
        val nextDiscard = if (state.drawPile.isEmpty()) emptyList() else state.discardPile
        return state.copy(
            turn = state.turn + 1,
            energy = minOf(state.maxEnergy, state.energy + 1),
            hand = state.hand + draw,
            drawPile = nextDrawPile,
            discardPile = nextDiscard,
            allies = allies,
            enemies = enemies,
            finished = finished
        )
    }
}
