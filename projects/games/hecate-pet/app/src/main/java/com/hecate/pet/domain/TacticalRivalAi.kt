package com.hecate.pet.domain

/** Rival determinista para partidas locales: prioriza rematar y después proteger/curar. */
object TacticalRivalAi {
    data class Decision(val cardId: String, val targetIndex: Int)

    fun choose(state: TacticalBattleState, cards: Map<String, TacticalDeckCard>): Decision? {
        if (TacticalBattleOutcome.isFinished(state)) return null
        val options = state.hand.mapNotNull { id ->
            val card = cards[id] ?: return@mapNotNull null
            if (card.id != id) return@mapNotNull null
            if (card.energyCost > state.energy) return@mapNotNull null
            val targets = if (card.target == TacticalTarget.ALLY) state.allies else state.enemies
            val index = targets.indices.filter { TacticalCardEngine.canTarget(state, card, it) }
                .maxByOrNull { targetScore(card, targets[it]) } ?: return@mapNotNull null
            Triple(card, index, targetScore(card, targets[index]))
        }
        val best = options.maxWithOrNull(compareBy<Triple<TacticalDeckCard, Int, Int>> { it.third }
            .thenBy { -it.first.energyCost }
            .thenBy { it.first.id }) ?: return null
        return Decision(best.first.id, best.second)
    }

    /** Ejecuta hasta tres cartas en un turno rival, respetando energía y objetivos. */
    fun playTurn(state: TacticalBattleState, cards: Map<String, TacticalDeckCard>, maxActions: Int = 3): TacticalBattleState {
        require(maxActions in 1..6)
        var current = TacticalCardEngine.beginTurn(state)
        repeat(maxActions) {
            if (TacticalBattleOutcome.isFinished(current)) return current
            val decision = choose(current, cards) ?: return current
            current = TacticalCardEngine.play(current, decision.cardId, decision.targetIndex, cards).state
        }
        return current
    }

    private fun targetScore(card: TacticalDeckCard, target: TacticalFighter): Int = when (card.effect) {
        TacticalEffect.DAMAGE -> minOf(card.power, target.health + target.shield) * 3 +
            if (card.power >= target.health + target.shield) 40 else 0
        TacticalEffect.PIERCING_DAMAGE -> minOf(card.power, target.health) * 3 +
            if (card.power >= target.health) 40 else 0
        TacticalEffect.SHIELD -> minOf(
            card.power,
            TacticalCardEngine.MAX_SHIELD - target.shield,
            (target.maxHealth - target.health) / 2 + 5
        )
        TacticalEffect.HEAL -> minOf(card.power, target.maxHealth - target.health) * 3
    }
}
