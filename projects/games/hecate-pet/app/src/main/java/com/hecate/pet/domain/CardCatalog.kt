package com.hecate.pet.domain

/**
 * Catálogo de 90 cartas tácticas. Los IDs son estables para guardar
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
        card("re-004", "Corazón del Primer Eclipse", CardFamily.RELIC, CardRarity.LEGENDARY, 4, CardEffect.ENERGY, 2, text = "Recupera hasta 2 de energía."),

        // ASALTO — expansión de 10 cartas
        card("as-011", "Garra de Medianoche", CardFamily.ASSAULT, CardRarity.COMMON, 1, CardEffect.DAMAGE, 9, enemy = true, text = "Inflige 9 de daño."),
        card("as-012", "Astilla Carmesí", CardFamily.ASSAULT, CardRarity.COMMON, 2, CardEffect.DAMAGE, 15, enemy = true, text = "Inflige 15 de daño."),
        card("as-013", "Ráfaga del Cuervo", CardFamily.ASSAULT, CardRarity.COMMON, 2, CardEffect.DAMAGE, 17, enemy = true, text = "Inflige 17 de daño."),
        card("as-014", "Mordida de Escarcha", CardFamily.ASSAULT, CardRarity.RARE, 2, CardEffect.DAMAGE, 24, enemy = true, text = "Inflige 24 de daño."),
        card("as-015", "Lluvia de Meteoros", CardFamily.ASSAULT, CardRarity.RARE, 3, CardEffect.DAMAGE, 31, enemy = true, text = "Inflige 31 de daño."),
        card("as-016", "Filo del Umbral", CardFamily.ASSAULT, CardRarity.RARE, 3, CardEffect.DAMAGE, 36, enemy = true, text = "Inflige 36 de daño."),
        card("as-017", "Rugido de la Manada", CardFamily.ASSAULT, CardRarity.EPIC, 4, CardEffect.DAMAGE, 49, enemy = true, text = "Inflige 49 de daño."),
        card("as-018", "Luna Quebrantada", CardFamily.ASSAULT, CardRarity.EPIC, 5, CardEffect.DAMAGE, 63, enemy = true, text = "Inflige 63 de daño."),
        card("as-019", "Ejecución del Vacío", CardFamily.ASSAULT, CardRarity.EPIC, 5, CardEffect.DAMAGE, 66, enemy = true, text = "Inflige 66 de daño."),
        card("as-020", "Colmillo del Fin", CardFamily.ASSAULT, CardRarity.LEGENDARY, 6, CardEffect.DAMAGE, 84, enemy = true, text = "Inflige 84 de daño."),

        // GUARDIA — expansión de 10 cartas
        card("gu-011", "Escamas de Nácar", CardFamily.GUARD, CardRarity.COMMON, 1, CardEffect.SHIELD, 9, ally = true, text = "Otorga 9 de escudo."),
        card("gu-012", "Manto del Vigía", CardFamily.GUARD, CardRarity.COMMON, 2, CardEffect.SHIELD, 16, ally = true, text = "Otorga 16 de escudo."),
        card("gu-013", "Placas de Basalto", CardFamily.GUARD, CardRarity.COMMON, 2, CardEffect.SHIELD, 19, ally = true, text = "Otorga 19 de escudo."),
        card("gu-014", "Cúpula del Alba", CardFamily.GUARD, CardRarity.RARE, 2, CardEffect.SHIELD, 26, ally = true, text = "Otorga 26 de escudo."),
        card("gu-015", "Baluarte del Cuervo", CardFamily.GUARD, CardRarity.RARE, 3, CardEffect.SHIELD, 33, ally = true, text = "Otorga 33 de escudo."),
        card("gu-016", "Armadura del Guardián", CardFamily.GUARD, CardRarity.RARE, 3, CardEffect.SHIELD, 39, ally = true, text = "Otorga 39 de escudo."),
        card("gu-017", "Santuario de Marfil", CardFamily.GUARD, CardRarity.EPIC, 4, CardEffect.SHIELD, 53, ally = true, text = "Otorga 53 de escudo."),
        card("gu-018", "Bóveda de las Lunas", CardFamily.GUARD, CardRarity.EPIC, 5, CardEffect.SHIELD, 67, ally = true, text = "Otorga 67 de escudo."),
        card("gu-019", "Pacto Inquebrantable", CardFamily.GUARD, CardRarity.EPIC, 5, CardEffect.SHIELD, 70, ally = true, text = "Otorga 70 de escudo."),
        card("gu-020", "Égida de la Reina", CardFamily.GUARD, CardRarity.LEGENDARY, 6, CardEffect.SHIELD, 88, ally = true, text = "Otorga 88 de escudo."),

        // VÍNCULO — expansión de 10 cartas
        card("vi-009", "Caricia del Alba", CardFamily.BOND, CardRarity.COMMON, 1, CardEffect.HEAL, 8, ally = true, text = "Recupera 8 PS."),
        card("vi-010", "Lazo de Plata", CardFamily.BOND, CardRarity.COMMON, 2, CardEffect.HEAL, 16, ally = true, text = "Recupera 16 PS."),
        card("vi-011", "Promesa del Refugio", CardFamily.BOND, CardRarity.COMMON, 2, CardEffect.SHIELD, 17, ally = true, text = "Otorga 17 de escudo."),
        card("vi-012", "Eco de la Manada", CardFamily.BOND, CardRarity.RARE, 2, CardEffect.DRAW, 1, text = "Roba 1 carta."),
        card("vi-013", "Pulso Gemelo", CardFamily.BOND, CardRarity.RARE, 3, CardEffect.HEAL, 26, ally = true, text = "Recupera 26 PS."),
        card("vi-014", "Armonía de Cristal", CardFamily.BOND, CardRarity.RARE, 3, CardEffect.ENERGY, 1, text = "Recupera hasta 1 de energía."),
        card("vi-015", "Alma Compartida", CardFamily.BOND, CardRarity.RARE, 3, CardEffect.SHIELD, 36, ally = true, text = "Otorga 36 de escudo."),
        card("vi-016", "Abrazo de la Luna", CardFamily.BOND, CardRarity.EPIC, 4, CardEffect.HEAL, 44, ally = true, text = "Recupera 44 PS."),
        card("vi-017", "Llamado del Linaje", CardFamily.BOND, CardRarity.EPIC, 4, CardEffect.DRAW, 2, text = "Roba hasta 2 cartas."),
        card("vi-018", "Juramento Eterno", CardFamily.BOND, CardRarity.LEGENDARY, 5, CardEffect.ENERGY, 2, text = "Recupera hasta 2 de energía."),

        // RITUAL — expansión de 10 cartas
        card("ri-009", "Espina del Pantano", CardFamily.RITUAL, CardRarity.COMMON, 1, CardEffect.POISON, 4, enemy = true, text = "Aplica 4 de veneno."),
        card("ri-010", "Polvo de Cripta", CardFamily.RITUAL, CardRarity.COMMON, 2, CardEffect.POISON, 7, enemy = true, text = "Aplica 7 de veneno."),
        card("ri-011", "Sombra Marchita", CardFamily.RITUAL, CardRarity.COMMON, 2, CardEffect.DAMAGE, 17, enemy = true, text = "Inflige 17 de daño."),
        card("ri-012", "Sello de la Ruina", CardFamily.RITUAL, CardRarity.RARE, 2, CardEffect.POISON, 10, enemy = true, text = "Aplica 10 de veneno."),
        card("ri-013", "Aguja Espectral", CardFamily.RITUAL, CardRarity.RARE, 3, CardEffect.DAMAGE, 29, enemy = true, text = "Inflige 29 de daño."),
        card("ri-014", "Niebla Devoradora", CardFamily.RITUAL, CardRarity.RARE, 3, CardEffect.POISON, 13, enemy = true, text = "Aplica 13 de veneno."),
        card("ri-015", "Cántico de Ceniza", CardFamily.RITUAL, CardRarity.EPIC, 4, CardEffect.DAMAGE, 43, enemy = true, text = "Inflige 43 de daño."),
        card("ri-016", "Maldición del Eclipse", CardFamily.RITUAL, CardRarity.EPIC, 4, CardEffect.POISON, 19, enemy = true, text = "Aplica 19 de veneno."),
        card("ri-017", "Suplicio Astral", CardFamily.RITUAL, CardRarity.EPIC, 5, CardEffect.DAMAGE, 58, enemy = true, text = "Inflige 58 de daño."),
        card("ri-018", "Veredicto de la Sibila", CardFamily.RITUAL, CardRarity.LEGENDARY, 6, CardEffect.POISON, 26, enemy = true, text = "Aplica 26 de veneno."),

        // RELIQUIA — expansión de 10 cartas
        card("re-005", "Dado del Destino", CardFamily.RELIC, CardRarity.COMMON, 1, CardEffect.ENERGY, 1, text = "Recupera 1 de energía."),
        card("re-006", "Mapa de Ceniza", CardFamily.RELIC, CardRarity.COMMON, 2, CardEffect.DRAW, 1, text = "Roba 1 carta."),
        card("re-007", "Brújula del Velo", CardFamily.RELIC, CardRarity.COMMON, 2, CardEffect.ENERGY, 1, text = "Recupera 1 de energía."),
        card("re-008", "Espejo de Ónice", CardFamily.RELIC, CardRarity.RARE, 2, CardEffect.DRAW, 2, text = "Roba hasta 2 cartas."),
        card("re-009", "Reloj de las Mareas", CardFamily.RELIC, CardRarity.RARE, 3, CardEffect.ENERGY, 2, text = "Recupera hasta 2 de energía."),
        card("re-010", "Llave del Santuario", CardFamily.RELIC, CardRarity.RARE, 3, CardEffect.DRAW, 2, text = "Roba hasta 2 cartas."),
        card("re-011", "Orbe de Medianoche", CardFamily.RELIC, CardRarity.EPIC, 3, CardEffect.ENERGY, 2, text = "Recupera hasta 2 de energía."),
        card("re-012", "Astrolabio Viviente", CardFamily.RELIC, CardRarity.EPIC, 4, CardEffect.DRAW, 2, text = "Roba hasta 2 cartas."),
        card("re-013", "Corona de los Ecos", CardFamily.RELIC, CardRarity.EPIC, 4, CardEffect.ENERGY, 2, text = "Recupera hasta 2 de energía."),
        card("re-014", "Reliquia del Primer Lobo", CardFamily.RELIC, CardRarity.LEGENDARY, 5, CardEffect.DRAW, 3, text = "Roba hasta 3 cartas.")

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

    /**
     * Selección circular para que los mazos de inicio incluyan también las
     * expansiones recientes, en vez de quedarse siempre con las primeras cartas.
     */
    private fun rotated(family: CardFamily, count: Int, offset: Int): List<TacticalCard> {
        val cards = family(family)
        if (cards.isEmpty() || count <= 0) return emptyList()
        require(count <= cards.size) { "La selección supera el tamaño de la familia $family." }
        val start = offset.mod(cards.size)
        return List(count) { index -> cards[(start + index) % cards.size] }
    }

    /** Cuatro mazos completos de 20 cartas con rotaciones distintas del catálogo. */
    val starterDecks: Map<String, List<TacticalCard>> = mapOf(
        "agresion" to rotated(CardFamily.ASSAULT, 10, 0) + rotated(CardFamily.RITUAL, 4, 8) +
            rotated(CardFamily.BOND, 3, 9) + rotated(CardFamily.GUARD, 2, 10) + rotated(CardFamily.RELIC, 1, 7),
        "control" to rotated(CardFamily.ASSAULT, 5, 10) + rotated(CardFamily.RITUAL, 4, 12) +
            rotated(CardFamily.GUARD, 4, 8) + rotated(CardFamily.BOND, 4, 14) + rotated(CardFamily.RELIC, 3, 9),
        "defensa" to rotated(CardFamily.ASSAULT, 4, 16) + rotated(CardFamily.RITUAL, 3, 15) +
            rotated(CardFamily.GUARD, 7, 13) + rotated(CardFamily.BOND, 4, 3) + rotated(CardFamily.RELIC, 2, 11),
        "sinergia" to rotated(CardFamily.ASSAULT, 6, 6) + rotated(CardFamily.RITUAL, 4, 3) +
            rotated(CardFamily.GUARD, 4, 16) + rotated(CardFamily.BOND, 4, 6) + rotated(CardFamily.RELIC, 2, 5)
    )
}
