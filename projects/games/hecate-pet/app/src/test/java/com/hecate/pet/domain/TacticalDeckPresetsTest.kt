package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class TacticalDeckPresetsTest {
    @Test fun allPresetsHaveTwentyLegalCards() {
        TacticalDeckPresets.validate(TacticalCardCatalog.byId)
        TacticalDeckPresets.all.values.forEach { deck ->
            assertEquals(TacticalCardEngine.DECK_SIZE, deck.size)
            assertNotNull(TacticalDeckRules.validationMessage(deck, TacticalCardCatalog.byId.keys, TacticalCardCatalog.byId).let { if (it == null) Unit else null })
        }
    }

    @Test fun presetNamesAreStableAndComplete() {
        assertEquals(listOf("Asalto", "Control", "Defensa", "Luna"), TacticalDeckPresets.all.keys.toList())
    }
}
