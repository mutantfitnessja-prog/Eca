package com.hecate.pet.domain

/** Reglas puras del constructor de mazos; no modifica la colección del jugador. */
object TacticalDeckRules {
    fun count(deck: List<String>, cardId: String): Int = deck.count { it == cardId }

    fun canAdd(deck: List<String>, card: TacticalDeckCard): Boolean {
        if (card.id.isBlank() || deck.any { it.isBlank() }) return false
        if (deck.size >= TacticalCardEngine.DECK_SIZE) return false
        val copyLimit = if (card.rarity == TacticalRarity.LEGENDARY) 1 else 2
        return count(deck, card.id) < copyLimit
    }

    fun add(deck: List<String>, card: TacticalDeckCard): List<String>? =
        if (canAdd(deck, card)) deck + card.id else null

    fun remove(deck: List<String>, cardId: String): List<String>? {
        if (cardId.isBlank()) return null
        val index = deck.indexOfLast { it == cardId }
        if (index < 0) return null
        return deck.toMutableList().also { it.removeAt(index) }
    }

    fun validationMessage(
        deck: List<String>,
        collection: Set<String>,
        cards: Map<String, TacticalDeckCard>
    ): String? = try {
        TacticalCardEngine.validateDeck(deck, collection, cards)
        null
    } catch (error: IllegalArgumentException) {
        error.message ?: "Mazo no válido."
    }
}
