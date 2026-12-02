package com.hecate.pet.domain

data class TacticalCardPurchase(
    val collection: TacticalCollectionSave,
    val progress: PlayerProgress,
    val price: Int
)

/** Tienda local de cartas: compra atómica y sin posibilidad de duplicar desbloqueos. */
object TacticalCardShopRules {
    const val CURRENCY_KEY = "moon-coins"

    fun price(card: TacticalDeckCard): Int = when (card.rarity) {
        TacticalRarity.COMMON -> 20
        TacticalRarity.RARE -> 35
        TacticalRarity.EPIC -> 60
        TacticalRarity.LEGENDARY -> 100
    }

    fun purchase(
        collection: TacticalCollectionSave,
        progress: PlayerProgress,
        cardId: String
    ): TacticalCardPurchase? {
        val card = TacticalCardCatalog.byId[cardId] ?: return null
        val safeCollection = TacticalCollectionRules.sanitize(collection)
        if (cardId in safeCollection.ownedCardIds) return null
        val cost = price(card)
        val balance = progress.inventory[CURRENCY_KEY] ?: 0
        if (balance < cost) return null
        val unlocked = TacticalCollectionRules.unlockCard(safeCollection, cardId) ?: return null
        val inventory = if (balance == cost) {
            progress.inventory - CURRENCY_KEY
        } else {
            progress.inventory + (CURRENCY_KEY to (balance - cost))
        }
        return TacticalCardPurchase(unlocked, progress.copy(inventory = inventory), cost)
    }
}
