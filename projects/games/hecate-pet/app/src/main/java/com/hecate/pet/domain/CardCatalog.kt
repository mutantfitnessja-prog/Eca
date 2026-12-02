package com.hecate.pet.domain

/**
 * Catálogo inicial de 40 cartas tácticas. Los IDs son estables para guardar
 * colecciones, mazos y futuras migraciones. Los valores son prototipo de balance.
 */
object CardCatalog {
    val all: List<TacticalCard> = listOf(
        // ASALTO — 10
        card("as-001", "Corte de Obsidiana", CardFamily.ASSAULT, CardRarity.COMMON, 1, CardEffect.DAMAGE, 8, enemy = true, text = "Inflige 8 de daño."),
        card("as-002", "Zarpazo Umbrío", CardFamily.ASSAULT, CardRarity.COMMON, 1, CardEffect.DAMAGE, 10, enemy = true, text = "Inflige 10 de daño."),
        card("as-003", "Flecha Lunar", CardFamily.ASSAULT, CardRarity.COMMON, 2, CardEffect.DAMAGE, 16, enemy = true, text = "Inflige 16 de daño."),
        card("as-004", "Impacto de Ceniza", CardFamily.ASSAULT, CardRarity.COMMON, 2, CardEffect.DAMAGE, 18, enemy = true, text = "Inflige 18 de daño."),
        card("as-005", "Colmillo del Eclipse", CardFamily.ASSAULT, CardRarity.RARE, 2, CardEffect.DAMAGE, 22, enemy = true, text = "Inflige 22 de daño."),
        card("as-006", "Lanza Astral", CardFamily.ASSAULT, CardRarity.RARE, 3, CardEffect.DAMAGE, 30, enemy = true, text = "Inflige 30 de daño."),
        card("as-007", "Ruptura del Velo", CardFamily.ASSAULT, CardRarity.RARE, 3, CardEffect.DAMAGE, 34, enemy = true, text = "Inflige 34 de daño."),
        card("as-008", "Juicio de Hécate", CardFamily.ASSAULT, CardRarity.EPIC, 4, CardEffect.DAMAGE, 46, enemy = true, text = "Inflige 46 de daño."),
        card("as-009", "Eclipse Devastador", CardFamily.ASSAULT, CardRarity.EPIC, 5, CardEffect.DAMAGE, 60, enemy = true, text = "Inflige 60 de daño."),
        card("as-010", "Último Presagio", CardFamily.ASSAULT, CardRarity.LEGENDARY, 6, CardEffect.DAMAGE, 78, enemy = true, text = "Inflige 78 de daño."),

        // GUARDIA — 10
        card("gu-001", "Piel de Piedra", CardFamily.GUARD, CardRarity.COMMON, 1, CardEffect.SHIELD, 10, ally = true, text = "Otorga 10 de escudo."),
        card("gu-002", "Manto de Bruma", CardFamily.GUARD, CardRarity.COMMON, 1, CardEffect.SHIELD, 12, ally = true, text = "Otorga 12 de escudo."),
        card("gu-003", "Barrera Lunar", CardFamily.GUARD, CardRarity.COMMON, 2, CardEffect.SHIELD, 18, ally = true, text = "Otorga 18 de escudo."),
        card("gu-004", "Caparazón Rúnico", CardFamily.GUARD, CardRarity.COMMON, 2, CardEffect.SHIELD, 20, ally = true, text = "Otorga 20 de escudo."),
        card("gu-005", "Guardia del Astrolabio", CardFamily.GUARD, CardRarity.RARE, 2, CardEffect.SHIELD, 25, ally = true, text = "Otorga 25 de escudo."),
        card("gu-006", "Muralla de Obsidiana", CardFamily.GUARD, CardRarity.RARE, 3, CardEffect.SHIELD, 34, ally = true, text = "Otorga 34 de escudo."),
        card("gu-007", "Velo Inquebrantable", CardFamily.GUARD, CardRarity.RARE, 3, CardEffect.SHIELD, 38, ally = true, text = "Otorga 38 de escudo."),
        card("gu-008", "Santuario Dorado", CardFamily.GUARD, CardRarity.EPIC, 4, CardEffect.SHIELD, 50, ally = true, text = "Otorga 50 de escudo."),
        card("gu-009", "Fortaleza de las Tres Lunas", CardFamily.GUARD, CardRarity.EPIC, 5, CardEffect.SHIELD, 64, ally = true, text = "Otorga 64 de escudo."),
        card("gu-010", "Juramento Inmortal", CardFamily.GUARD, CardRarity.LEGENDARY, 6, CardEffect.SHIELD, 82, ally = true, text = "Otorga 82 de escudo."),

        // VÍNCULO — 8
        card("vi-001", "Vínculo Vital", CardFamily.BOND, CardRarity.COMMON, 1, CardEffect.HEAL, 10, ally = true, text = "Recupera 10 PS."),
        card("vi-002", "Aliento de Plata", CardFamily.BOND, CardRarity.COMMON, 2, CardEffect.HEAL, 18, ally = true, text = "Recupera 18 PS."),
        card("vi-003", "Lazo Protector", CardFamily.BOND, CardRarity.COMMON, 2, CardEffect.SHIELD, 18, ally = true, text = "Otorga 18 de escudo."),
        card("vi-004", "Eco Compartido", CardFamily.BOND, CardRarity.RARE, 2, CardEffect.DRAW, 1, text = "Roba 1 carta."),
        card("vi-005", "Pulso de Manada", CardFamily.BOND, CardRarity.RARE, 3, CardEffect.HEAL, 28, ally = true, text = "Recupera 28 PS."),
        card("vi-006", "Resonancia Arcana", CardFamily.BOND, CardRarity.RARE, 3, CardEffect.ENERGY, 2, text = "Recupera hasta 2 de energía."),
        card("vi-007", "Pacto de Sangre Lunar", CardFamily.BOND, CardRarity.EPIC, 4, CardEffect.HEAL, 42, ally = true, text = "Recupera 42 PS."),
        card("vi-008", "Llamada de los Antiguos", CardFamily.BOND, CardRarity.LEGENDARY, 5, CardEffect.DRAW, 2, text = "Roba hasta 2 cartas."),

        // RITUAL — 8
        card("ri-001", "Marca Ponzoñosa", CardFamily.RITUAL, CardRarity.COMMON, 1, CardEffect.POISON, 5, enemy = true, text = "Aplica 5 de veneno."),
        card("ri-002", "Humo de Cripta", CardFamily.RITUAL, CardRarity.COMMON, 2, CardEffect.POISON, 8, enemy = true, text = "Aplica 8 de veneno."),
        card("ri-003", "Sello del Silencio", CardFamily.RITUAL, CardRarity.RARE, 2, CardEffect.DAMAGE, 16, enemy = true, text = "Inflige 16 de daño."),
        card("ri-004", "Runa de Drenaje", CardFamily.RITUAL, CardRarity.RARE, 3, CardEffect.POISON, 12, enemy = true, text = "Aplica 12 de veneno."),
        card("ri-005", "Círculo de Ceniza", CardFamily.RITUAL, CardRarity.RARE, 3, CardEffect.DAMAGE, 28, enemy = true, text = "Inflige 28 de daño."),
        card("ri-006", "Ritual del Eclipse", CardFamily.RITUAL, CardRarity.EPIC, 4, CardEffect.POISON, 18, enemy = true, text = "Aplica 18 de veneno."),
        card("ri-007", "Condena Astral", CardFamily.RITUAL, CardRarity.EPIC, 4, CardEffect.DAMAGE, 42, enemy = true, text = "Inflige 42 de daño."),
        card("ri-008", "Maldición Primordial", CardFamily.RITUAL, CardRarity.LEGENDARY, 5, CardEffect.POISON, 24, enemy = true, text = "Aplica 24 de veneno."),

        // RELIQUIA — 4
        card("re-001", "Moneda de la Sibila", CardFamily.RELIC, CardRarity.COMMON, 1, CardEffect.DRAW, 1, text = "Roba 1 carta."),
        card("re-002", "Fragmento de Astrolabio", CardFamily.RELIC, CardRarity.RARE, 2, CardEffect.ENERGY, 1, text = "Recupera 1 de energía."),
        card("re-003", "Llave de las Tres Puertas", CardFamily.RELIC, CardRarity.EPIC, 3, CardEffect.DRAW, 2, text = "Roba hasta 2 cartas."),
        card("re-004", "Corazón del Primer Eclipse", CardFamily.RELIC, CardRarity.LEGENDARY, 4, CardEffect.ENERGY, 2, text = "Recupera hasta 2 de energía.")
    )

    private fun card(
        id: String,
        name: String,
        family: CardFamily,
        rarity: CardRarity,
        cost: Int,
        effect: CardEffect,
        value: Int,
        enemy: Boolean = false,
        ally: Boolean = false,
        text: String
    ) = TacticalCard(
        id = id, name = name, family = family, rarity = rarity,
        energyCost = cost, effect = effect, value = value,
        requiresEnemyTarget = enemy, requiresAllyTarget = ally, description = text
    )

    private fun family(family: CardFamily) = all.filter { it.family == family }

    /** Cuatro mazos completos de 20 cartas para pruebas y tutorial. */
    val starterDecks: Map<String, List<TacticalCard>> = mapOf(
        "agresion" to family(CardFamily.ASSAULT).take(10) + family(CardFamily.RITUAL).take(4) +
            family(CardFamily.BOND).take(3) + family(CardFamily.GUARD).take(2) + family(CardFamily.RELIC).take(1),
        "control" to family(CardFamily.ASSAULT).take(5) + family(CardFamily.RITUAL).take(4) +
            family(CardFamily.GUARD).take(4) + family(CardFamily.BOND).take(4) + family(CardFamily.RELIC).take(3),
        "defensa" to family(CardFamily.ASSAULT).take(4) + family(CardFamily.RITUAL).take(3) +
            family(CardFamily.GUARD).take(7) + family(CardFamily.BOND).take(4) + family(CardFamily.RELIC).take(2),
        "sinergia" to family(CardFamily.ASSAULT).take(6) + family(CardFamily.RITUAL).take(4) +
            family(CardFamily.GUARD).take(4) + family(CardFamily.BOND).take(4) + family(CardFamily.RELIC).take(2)
    )
}
