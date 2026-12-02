package com.hecate.pet.domain

/**
 * Primer set de 40 cartas originales. Los efectos usan exclusivamente el motor
 * determinista; cada entrada tiene ID estable para guardados y futuras repeticiones.
 */
object TacticalCardCatalog {
    private data class CardSpec(
        val id: String,
        val name: String,
        val family: TacticalCardFamily,
        val rarity: TacticalRarity,
        val affinity: String,
        val cost: Int,
        val target: TacticalTarget,
        val effect: TacticalEffect,
        val power: Int
    )

    private val specs = listOf(
        // 10 Asalto
        CardSpec("ash_fang", "Colmillo de ceniza", TacticalCardFamily.ASSAULT, TacticalRarity.COMMON, "fuego", 1, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 4),
        CardSpec("umbra_cut", "Tajo umbrío", TacticalCardFamily.ASSAULT, TacticalRarity.COMMON, "sombra", 2, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 7),
        CardSpec("storm_lance", "Lanza de tormenta", TacticalCardFamily.ASSAULT, TacticalRarity.RARE, "tormenta", 2, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 5),
        CardSpec("frost_bite", "Mordisco glacial", TacticalCardFamily.ASSAULT, TacticalRarity.COMMON, "hielo", 1, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 4),
        CardSpec("moon_spear", "Pica lunar", TacticalCardFamily.ASSAULT, TacticalCardFamily.ASSAULT.let { TacticalRarity.RARE }, "luna", 2, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 6),
        CardSpec("wild_thorns", "Espinas salvajes", TacticalCardFamily.ASSAULT, TacticalRarity.COMMON, "naturaleza", 2, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 6),
        CardSpec("eclipse_break", "Ruptura del eclipse", TacticalCardFamily.ASSAULT, TacticalRarity.EPIC, "sombra", 3, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 9),
        CardSpec("inferno_claw", "Garra infernal", TacticalCardFamily.ASSAULT, TacticalRarity.RARE, "fuego", 2, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 7),
        CardSpec("thunder_mark", "Marca del trueno", TacticalCardFamily.ASSAULT, TacticalRarity.EPIC, "tormenta", 3, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 8),
        CardSpec("last_moon", "Última luna", TacticalCardFamily.ASSAULT, TacticalRarity.LEGENDARY, "luna", 4, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 12),

        // 10 Guardia
        CardSpec("bark_skin", "Piel de corteza", TacticalCardFamily.GUARD, TacticalRarity.COMMON, "naturaleza", 1, TacticalTarget.ALLY, TacticalEffect.SHIELD, 4),
        CardSpec("ice_wall", "Muralla de hielo", TacticalCardFamily.GUARD, TacticalRarity.RARE, "hielo", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 8),
        CardSpec("ash_mantle", "Manto de ceniza", TacticalCardFamily.GUARD, TacticalRarity.COMMON, "fuego", 1, TacticalTarget.ALLY, TacticalEffect.SHIELD, 5),
        CardSpec("night_aegis", "Égida nocturna", TacticalCardFamily.GUARD, TacticalRarity.EPIC, "sombra", 3, TacticalTarget.ALLY, TacticalEffect.SHIELD, 11),
        CardSpec("storm_guard", "Guardia de tormenta", TacticalCardFamily.GUARD, TacticalRarity.RARE, "tormenta", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 7),
        CardSpec("moon_shell", "Caparazón lunar", TacticalCardFamily.GUARD, TacticalRarity.COMMON, "luna", 1, TacticalTarget.ALLY, TacticalEffect.SHIELD, 4),
        CardSpec("root_fortress", "Fortaleza de raíces", TacticalCardFamily.GUARD, TacticalRarity.EPIC, "naturaleza", 3, TacticalTarget.ALLY, TacticalEffect.SHIELD, 10),
        CardSpec("obsidian_guard", "Guardia de obsidiana", TacticalCardFamily.GUARD, TacticalRarity.RARE, "sombra", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 8),
        CardSpec("glacier_heart", "Corazón glaciar", TacticalCardFamily.GUARD, TacticalRarity.LEGENDARY, "hielo", 4, TacticalTarget.ALLY, TacticalEffect.SHIELD, 14),
        CardSpec("phoenix_ward", "Amparo del fénix", TacticalCardFamily.GUARD, TacticalRarity.RARE, "fuego", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 7),

        // 8 Vínculo
        CardSpec("pack_bond", "Lazo de manada", TacticalCardFamily.BOND, TacticalRarity.COMMON, "naturaleza", 1, TacticalTarget.ALLY, TacticalEffect.HEAL, 4),
        CardSpec("lunar_breath", "Aliento lunar", TacticalCardFamily.BOND, TacticalRarity.RARE, "luna", 2, TacticalTarget.ALLY, TacticalEffect.HEAL, 7),
        CardSpec("ember_pact", "Pacto de brasas", TacticalCardFamily.BOND, TacticalRarity.COMMON, "fuego", 1, TacticalTarget.ALLY, TacticalEffect.HEAL, 5),
        CardSpec("frost_recall", "Recuerdo de escarcha", TacticalCardFamily.BOND, TacticalRarity.RARE, "hielo", 2, TacticalTarget.ALLY, TacticalEffect.HEAL, 6),
        CardSpec("wild_heart", "Corazón indómito", TacticalCardFamily.BOND, TacticalRarity.EPIC, "naturaleza", 3, TacticalTarget.ALLY, TacticalEffect.HEAL, 10),
        CardSpec("shadow_thread", "Hilo de sombras", TacticalCardFamily.BOND, TacticalCardRarity.COMMON, "sombra", 1, TacticalTarget.ALLY, TacticalEffect.HEAL, 3),
        CardSpec("storm_resonance", "Resonancia eléctrica", TacticalCardFamily.BOND, TacticalCardRarity.RARE, "tormenta", 2, TacticalTarget.ALLY, TacticalEffect.HEAL, 7),
        CardSpec("eternal_bond", "Vínculo eterno", TacticalCardFamily.BOND, TacticalCardRarity.LEGENDARY, "luna", 4, TacticalTarget.ALLY, TacticalEffect.HEAL, 13),

        // 8 Ritual
        CardSpec("ritual_cinder", "Ritual de la brasa", TacticalCardFamily.RITUAL, TacticalCardRarity.COMMON, "fuego", 1, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 4),
        CardSpec("ritual_void", "Rito del vacío", TacticalCardFamily.RITUAL, TacticalCardRarity.RARE, "sombra", 2, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 6),
        CardSpec("ritual_tempest", "Círculo de tempestad", TacticalCardFamily.RITUAL, TacticalCardRarity.EPIC, "tormenta", 3, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 8),
        CardSpec("ritual_thaw", "Deshielo ancestral", TacticalCardFamily.RITUAL, TacticalCardRarity.COMMON, "hielo", 1, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 4),
        CardSpec("ritual_moon", "Invocación de luna", TacticalCardFamily.RITUAL, TacticalCardRarity.RARE, "luna", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 7),
        CardSpec("ritual_bloom", "Floración espectral", TacticalCardFamily.RITUAL, TacticalCardRarity.COMMON, "naturaleza", 1, TacticalTarget.ALLY, TacticalEffect.HEAL, 4),
        CardSpec("ritual_nightfall", "Caída de la noche", TacticalCardFamily.RITUAL, TacticalCardRarity.EPIC, "sombra", 3, TacticalTarget.ENEMY, TacticalEffect.DAMAGE, 10),
        CardSpec("ritual_horizon", "Horizonte quebrado", TacticalCardFamily.RITUAL, TacticalCardRarity.LEGENDARY, "tormenta", 4, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 12),

        // 4 Reliquias
        CardSpec("relic_moon_eye", "Ojo de la luna", TacticalCardFamily.RELIC, TacticalCardRarity.RARE, "luna", 2, TacticalTarget.ALLY, TacticalEffect.SHIELD, 7),
        CardSpec("relic_wolf_fang", "Colmillo del lobo", TacticalCardFamily.RELIC, TacticalCardRarity.EPIC, "sombra", 3, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 9),
        CardSpec("relic_world_root", "Raíz del mundo", TacticalCardFamily.RELIC, TacticalCardRarity.RARE, "naturaleza", 2, TacticalTarget.ALLY, TacticalEffect.HEAL, 7),
        CardSpec("relic_first_flame", "Primera llama", TacticalCardFamily.RELIC, TacticalCardRarity.LEGENDARY, "fuego", 4, TacticalTarget.ENEMY, TacticalEffect.PIERCING_DAMAGE, 13)
    )

    val cards: List<TacticalCard> = specs.map { spec ->
        TacticalCard(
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

    val byId: Map<String, TacticalCard> = cards.associateBy { it.id }

    init {
        require(cards.size == 40) { "El catálogo inicial debe contener 40 cartas." }
        require(byId.size == cards.size) { "Los identificadores de cartas deben ser únicos." }
        require(cards.groupingBy { it.family }.eachCount() == mapOf(
            TacticalCardFamily.ASSAULT to 10,
            TacticalCardFamily.GUARD to 10,
            TacticalCardFamily.BOND to 8,
            TacticalCardFamily.RITUAL to 8,
            TacticalCardFamily.RELIC to 4
        ))
    }
}
