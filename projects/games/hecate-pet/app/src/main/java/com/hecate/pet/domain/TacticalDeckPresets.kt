package com.hecate.pet.domain

/** Mazos de referencia para aprender estilos y probar el balance del set inicial. */
object TacticalDeckPresets {
    val all: Map<String, List<String>> = linkedMapOf(
        "Asalto" to listOf(
            "ash_fang", "umbra_cut", "storm_lance", "frost_bite", "moon_spear",
            "wild_thorns", "eclipse_break", "inferno_claw", "thunder_mark", "last_moon",
            "ritual_cinder", "ritual_void", "ritual_tempest", "ritual_thaw",
            "ritual_nightfall", "ritual_horizon", "relic_wolf_fang", "relic_first_flame",
            "bark_skin", "pack_bond"
        ),
        "Control" to listOf(
            "bark_skin", "ice_wall", "ash_mantle", "night_aegis", "storm_guard",
            "moon_shell", "root_fortress", "obsidian_guard", "glacier_heart", "phoenix_ward",
            "ritual_void", "ritual_tempest", "ritual_thaw", "ritual_moon",
            "ritual_bloom", "ritual_nightfall", "ritual_horizon", "ritual_cinder",
            "pack_bond", "shadow_thread"
        ),
        "Defensa" to listOf(
            "bark_skin", "ice_wall", "ash_mantle", "night_aegis", "storm_guard",
            "moon_shell", "root_fortress", "obsidian_guard", "glacier_heart", "phoenix_ward",
            "pack_bond", "lunar_breath", "ember_pact", "frost_recall",
            "wild_heart", "shadow_thread", "storm_resonance", "eternal_bond",
            "relic_moon_eye", "relic_world_root"
        ),
        "Luna" to listOf(
            "moon_spear", "last_moon", "moon_shell", "lunar_breath", "eternal_bond",
            "ritual_moon", "relic_moon_eye", "ash_fang", "frost_bite", "storm_lance",
            "bark_skin", "ice_wall", "pack_bond", "ember_pact",
            "ritual_cinder", "ritual_thaw", "relic_world_root", "shadow_thread",
            "wild_thorns", "storm_guard"
        )
    )

    fun get(name: String): List<String>? = all[name]

    fun validate(cards: Map<String, TacticalDeckCard>) {
        all.forEach { (name, deck) ->
            require(deck.size == TacticalCardEngine.DECK_SIZE) { "El mazo $name debe tener 20 cartas." }
            TacticalCardEngine.validateDeck(deck, cards.keys, cards)
        }
    }
}
