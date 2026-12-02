package com.hecate.pet.domain

/**
 * Primer set de 40 cartas originales. Los efectos usan exclusivamente el motor
 * determinista; cada entrada tiene ID estable para guardados y futuras repeticiones.
 */
object TacticalDeckCardCatalog {
    private data class CardSpec(
        val id: String,
        val name: String,
        val family: TacticalDeckCardFamily,
        val rarity: TacticalRarity,
        val affinity: String,
        val cost: Int,
        val target: TacticalTarget,
        val effect: TacticalEffect,
        val power: Int
    )

    private val specs = listOf(
        // 10 Asalto
        CardSpec("ash_fang", "Colmillo de ceniza", TacticalDeckCardFamily.ASSAULT, TacticalRarity.COMMON, "fuego", 1, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 4),
        CardSpec("umbra_cut", "Tajo umbrío", TacticalDeckCardFamily.ASSAULT, TacticalRarity.COMMON, "sombra", 2, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 7),
        CardSpec("storm_lance", "Lanza de tormenta", TacticalDeckCardFamily.ASSAULT, TacticalRarity.RARE, "tormenta", 2, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 5),
        CardSpec("frost_bite", "Mordisco glacial", TacticalDeckCardFamily.ASSAULT, TacticalRarity.COMMON, "hielo", 1, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 4),
        CardSpec("moon_spear", "Pica lunar", TacticalDeckCardFamily.ASSAULT, TacticalRarity.RARE, "luna", 2, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 6),
        CardSpec("wild_thorns", "Espinas salvajes", TacticalDeckCardFamily.ASSAULT, TacticalRarity.COMMON, "naturaleza", 2, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 6),
        CardSpec("eclipse_break", "Ruptura del eclipse", TacticalDeckCardFamily.ASSAULT, TacticalRarity.EPIC, "sombra", 3, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 9),
        CardSpec("inferno_claw", "Garra infernal", TacticalDeckCardFamily.ASSAULT, TacticalRarity.RARE, "fuego", 2, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 7),
        CardSpec("thunder_mark", "Marca del trueno", TacticalDeckCardFamily.ASSAULT, TacticalRarity.EPIC, "tormenta", 3, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 8),
        CardSpec("last_moon", "Última luna", TacticalDeckCardFamily.ASSAULT, TacticalRarity.LEGENDARY, "luna", 4, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 12),

        // 10 Guardia
        CardSpec("bark_skin", "Piel de corteza", TacticalDeckCardFamily.GUARD, TacticalRarity.COMMON, "naturaleza", 1, TacticalTarget.ALLY, TacticalEffect.SHIELD, 4),
        CardSpec("ice_wall", "Muralla de hielo", TacticalDeckCardFamily.GUARD, TacticalRarity.RARE, "hielo", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 8),
        CardSpec("ash_mantle", "Manto de ceniza", TacticalDeckCardFamily.GUARD, TacticalRarity.COMMON, "fuego", 1, TacticalTarget.ALLY, TacticalEffect.SHIELD, 5),
        CardSpec("night_aegis", "Égida nocturna", TacticalDeckCardFamily.GUARD, TacticalRarity.EPIC, "sombra", 3, TacticalTarget.ALLY, TacticalEffect.SHIELD, 11),
        CardSpec("storm_guard", "Guardia de tormenta", TacticalDeckCardFamily.GUARD, TacticalRarity.RARE, "tormenta", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 7),
        CardSpec("moon_shell", "Caparazón lunar", TacticalDeckCardFamily.GUARD, TacticalRarity.COMMON, "luna", 1, TacticalTarget.ALLY, TacticalEffect.SHIELD, 4),
        CardSpec("root_fortress", "Fortaleza de raíces", TacticalDeckCardFamily.GUARD, TacticalRarity.EPIC, "naturaleza", 3, TacticalTarget.ALLY, TacticalEffect.SHIELD, 10),
        CardSpec("obsidian_guard", "Guardia de obsidiana", TacticalDeckCardFamily.GUARD, TacticalRarity.RARE, "sombra", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 8),
        CardSpec("glacier_heart", "Corazón glaciar", TacticalDeckCardFamily.GUARD, TacticalRarity.LEGENDARY, "hielo", 4, TacticalTarget.ALLY, TacticalEffect.SHIELD, 14),
        CardSpec("phoenix_ward", "Amparo del fénix", TacticalDeckCardFamily.GUARD, TacticalRarity.RARE, "fuego", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 7),

        // 8 Vínculo
        CardSpec("pack_bond", "Lazo de manada", TacticalDeckCardFamily.BOND, TacticalRarity.COMMON, "naturaleza", 1, TacticalTarget.ALLY, TacticalEffect.HEAL, 4),
        CardSpec("lunar_breath", "Aliento lunar", TacticalDeckCardFamily.BOND, TacticalRarity.RARE, "luna", 2, TacticalTarget.ALLY, TacticalEffect.HEAL, 7),
        CardSpec("ember_pact", "Pacto de brasas", TacticalDeckCardFamily.BOND, TacticalRarity.COMMON, "fuego", 1, TacticalTarget.ALLY, TacticalEffect.HEAL, 5),
        CardSpec("frost_recall", "Recuerdo de escarcha", TacticalDeckCardFamily.BOND, TacticalRarity.RARE, "hielo", 2, TacticalTarget.ALLY, TacticalEffect.HEAL, 6),
        CardSpec("wild_heart", "Corazón indómito", TacticalDeckCardFamily.BOND, TacticalRarity.EPIC, "naturaleza", 3, TacticalTarget.ALLY, TacticalEffect.HEAL, 10),
        CardSpec("shadow_thread", "Hilo de sombras", TacticalDeckCardFamily.BOND, TacticalRarity.COMMON, "sombra", 1, TacticalTarget.ALLY, TacticalEffect.HEAL, 3),
        CardSpec("storm_resonance", "Resonancia eléctrica", TacticalDeckCardFamily.BOND, TacticalRarity.RARE, "tormenta", 2, TacticalTarget.ALLY, TacticalEffect.HEAL, 7),
        CardSpec("eternal_bond", "Vínculo eterno", TacticalDeckCardFamily.BOND, TacticalRarity.LEGENDARY, "luna", 4, TacticalTarget.ALLY, TacticalEffect.HEAL, 13),

        // 8 Ritual
        CardSpec("ritual_cinder", "Ritual de la brasa", TacticalDeckCardFamily.RITUAL, TacticalRarity.COMMON, "fuego", 1, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 4),
        CardSpec("ritual_void", "Rito del vacío", TacticalDeckCardFamily.RITUAL, TacticalRarity.RARE, "sombra", 2, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 6),
        CardSpec("ritual_tempest", "Círculo de tempestad", TacticalDeckCardFamily.RITUAL, TacticalRarity.EPIC, "tormenta", 3, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 8),
        CardSpec("ritual_thaw", "Deshielo ancestral", TacticalDeckCardFamily.RITUAL, TacticalRarity.COMMON, "hielo", 1, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 4),
        CardSpec("ritual_moon", "Invocación de luna", TacticalDeckCardFamily.RITUAL, TacticalRarity.RARE, "luna", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 7),
        CardSpec("ritual_bloom", "Floración espectral", TacticalDeckCardFamily.RITUAL, TacticalRarity.COMMON, "naturaleza", 1, TacticalTarget.ALLY, TacticalEffect.HEAL, 4),
        CardSpec("ritual_nightfall", "Caída de la noche", TacticalDeckCardFamily.RITUAL, TacticalRarity.EPIC, "sombra", 3, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 10),
        CardSpec("ritual_horizon", "Horizonte quebrado", TacticalDeckCardFamily.RITUAL, TacticalRarity.LEGENDARY, "tormenta", 4, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 12),

        // 4 Reliquias
        CardSpec("relic_moon_eye", "Ojo de la luna", TacticalDeckCardFamily.RELIC, TacticalRarity.RARE, "luna", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 7),
        CardSpec("relic_wolf_fang", "Colmillo del lobo", TacticalDeckCardFamily.RELIC, TacticalRarity.EPIC, "sombra", 3, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 9),
        CardSpec("relic_world_root", "Raíz del mundo", TacticalDeckCardFamily.RELIC, TacticalRarity.RARE, "naturaleza", 2, TacticalTarget.ALLY, TacticalEffect.HEAL, 7),
        CardSpec("relic_first_flame", "Primera llama", TacticalDeckCardFamily.RELIC, TacticalRarity.LEGENDARY, "fuego", 4, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 13)
    )

    val cards: List<TacticalDeckCard> = specs.map { spec ->
        TacticalDeckCard(
            id = spec.id,
            name = spec.name,
            family = spec.family,
            rarity = spec.rarity,
            affinity = spec.affinity,
            energyCost = spec.cost,
            target = spec.target,
            effect = spec.effect,
            power = spec.power
        )
    }

    val byId: Map<String, TacticalDeckCard> = cards.associateBy { it.id }

    init {
        require(cards.size == 40) { "El catálogo inicial debe contener 40 cartas." }
        require(byId.size == cards.size) { "Los identificadores de cartas deben ser únicos." }
        require(cards.groupingBy { it.family }.eachCount() == mapOf(
            TacticalDeckCardFamily.ASSAULT to 10,
            TacticalDeckCardFamily.GUARD to 10,
            TacticalDeckCardFamily.BOND to 8,
            TacticalDeckCardFamily.RITUAL to 8,
            TacticalDeckCardFamily.RELIC to 4
        ))
    }
}
