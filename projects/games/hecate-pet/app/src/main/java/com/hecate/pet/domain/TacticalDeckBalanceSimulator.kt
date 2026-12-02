package com.hecate.pet.domain

/** Simulador determinista de enfrentamientos para comparar los mazos de referencia. */
object TacticalDeckBalanceSimulator {
    data class Matchup(
        val firstDeck: String,
        val secondDeck: String,
        val firstWins: Int,
        val secondWins: Int,
        val draws: Int,
        val totalTurns: Int
    ) {
        val matches: Int get() = firstWins + secondWins + draws
    }

    private data class SingleResult(val winner: TacticalWinner, val turns: Int)

    fun simulateAll(
        presets: Map<String, List<String>> = TacticalDeckPresets.all,
        cards: Map<String, TacticalDeckCard> = TacticalCardCatalog.byId
    ): List<Matchup> {
        require(presets.size >= 2) { "Se necesitan al menos dos mazos para comparar." }
        presets.forEach { (name, deck) ->
            require(name.isNotBlank())
            TacticalCardEngine.validateDeck(deck, cards.keys, cards)
        }
        val names = presets.keys.toList()
        return buildList {
            for (i in 0 until names.lastIndex) {
                for (j in i + 1 until names.size) {
                    val first = names[i]
                    val second = names[j]
                    val forward = simulateOne(presets.getValue(first), presets.getValue(second), cards)
                    val reverse = simulateOne(presets.getValue(second), presets.getValue(first), cards)
                    add(
                        Matchup(
                            firstDeck = first,
                            secondDeck = second,
                            firstWins = (if (forward.winner == TacticalWinner.PLAYER) 1 else 0) +
                                (if (reverse.winner == TacticalWinner.RIVAL) 1 else 0),
                            secondWins = (if (forward.winner == TacticalWinner.RIVAL) 1 else 0) +
                                (if (reverse.winner == TacticalWinner.PLAYER) 1 else 0),
                            draws = (if (forward.winner == TacticalWinner.DRAW) 1 else 0) +
                                (if (reverse.winner == TacticalWinner.DRAW) 1 else 0),
                            totalTurns = forward.turns + reverse.turns
                        )
                    )
                }
            }
        }
    }

    private fun simulateOne(
        firstDeck: List<String>,
        secondDeck: List<String>,
        cards: Map<String, TacticalDeckCard>
    ): SingleResult {
        var first = TacticalCardEngine.createBattle(
            allies = List(3) { TacticalFighter(30) },
            enemies = List(3) { TacticalFighter(30) },
            orderedDeck = firstDeck
        )
        var second = TacticalCardEngine.createBattle(
            allies = List(3) { TacticalFighter(30) },
            enemies = List(3) { TacticalFighter(30) },
            orderedDeck = secondDeck
        )
        while (!TacticalBattleOutcome.isFinished(first)) {
            first = TacticalRivalAi.playTurn(first, cards)
            second = second.copy(allies = first.enemies, enemies = first.allies)
            if (TacticalBattleOutcome.isFinished(first)) break

            second = TacticalRivalAi.playTurn(second, cards)
            first = first.copy(allies = second.enemies, enemies = second.allies)
        }
        return SingleResult(TacticalBattleOutcome.winner(first), first.turn)
    }
}
