package com.hecate.pet.domain

import org.junit.Assert.*
import org.junit.Test

class TacticalCardShopRulesTest {
    @Test fun rarityDefinesStablePrices() {
        val cards = TacticalCardCatalog.cards.associateBy { it.rarity }
        assertEquals(20, TacticalCardShopRules.price(cards.getValue(TacticalRarity.COMMON)))
        assertEquals(35, TacticalCardShopRules.price(cards.getValue(TacticalRarity.RARE)))
        assertEquals(60, TacticalCardShopRules.price(cards.getValue(TacticalRarity.EPIC)))
        assertEquals(100, TacticalCardShopRules.price(cards.getValue(TacticalRarity.LEGENDARY)))
    }

    @Test fun purchaseAtomicallyUnlocksCardAndDeductsCurrency() {
        val card = TacticalCardCatalog.cards.first { it.id !in TacticalCollectionRules.STARTER_CARD_IDS }
        val price = TacticalCardShopRules.price(card)
        val progress = PlayerProgress(inventory = mapOf("moon-coins" to (price + 10)))
        val result = TacticalCardShopRules.purchase(TacticalCollectionSave(), progress, card.id)!!
        assertTrue(card.id in result.collection.ownedCardIds)
        assertEquals(10, result.progress.inventory["moon-coins"])
        assertEquals(price, result.price)
    }

    @Test fun exactBalanceRemovesEmptyCurrencyEntry() {
        val card = TacticalCardCatalog.cards.first { it.id !in TacticalCollectionRules.STARTER_CARD_IDS }
        val progress = PlayerProgress(inventory = mapOf("moon-coins" to TacticalCardShopRules.price(card)))
        val result = TacticalCardShopRules.purchase(TacticalCollectionSave(), progress, card.id)!!
        assertFalse(TacticalCardShopRules.CURRENCY_KEY in result.progress.inventory)
    }

    @Test fun insufficientFundsUnknownAndAlreadyOwnedCardsAreRejected() {
        val card = TacticalCardCatalog.cards.first { it.id !in TacticalCollectionRules.STARTER_CARD_IDS }
        assertNull(TacticalCardShopRules.purchase(TacticalCollectionSave(), PlayerProgress(), card.id))
        assertNull(TacticalCardShopRules.purchase(TacticalCollectionSave(), PlayerProgress(), "missing"))
        assertNull(TacticalCardShopRules.purchase(
            TacticalCollectionSave(ownedCardIds = TacticalCollectionRules.STARTER_CARD_IDS + card.id),
            PlayerProgress(inventory = mapOf("moon-coins" to 999)),
            card.id
        ))
    }

    @Test fun failedPurchaseDoesNotMutateInputs() {
        val save = TacticalCollectionSave()
        val progress = PlayerProgress(inventory = mapOf("moon-coins" to 1))
        assertNull(TacticalCardShopRules.purchase(save, progress, "last_moon"))
        assertEquals(TacticalCollectionRules.STARTER_CARD_IDS, save.ownedCardIds)
        assertEquals(1, progress.inventory["moon-coins"])
    }
}
