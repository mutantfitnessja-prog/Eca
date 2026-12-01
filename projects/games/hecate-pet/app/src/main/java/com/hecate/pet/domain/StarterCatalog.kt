package com.hecate.pet.domain

/**
 * Initial sample roster. The production catalogue will be data-driven and expanded
 * beyond 500 original creatures after art, lore and balance review.
 */
object StarterCatalog {
    val creatures = listOf(
        Creature("umbra-wolf", "Lobo Umbrío", Element.SHADOW, "Rara", 120, "umbra-alpha", 20, "colmillo-lunar", 80),
        Creature("umbra-alpha", "Alfa de la Penumbra", Element.SHADOW, "Épica", 185),
        Creature("moon-raven", "Cuervo Lunar", Element.MOON, "Rara", 105, "eclipse-raven", 18, "pluma-de-eclipse", 70),
        Creature("eclipse-raven", "Cuervo del Eclipse", Element.MOON, "Épica", 170),
        Creature("ash-kitten", "Gato de Ceniza", Element.FIRE, "Común", 75, "cinder-panther", 15, "brasa-antigua", 50),
        Creature("cinder-panther", "Pantera de Brasas", Element.FIRE, "Rara", 145),
        Creature("frost-lynx", "Lince de Escarcha", Element.FROST, "Común", 80, "glacier-lynx", 16, "corazon-de-hielo", 55),
        Creature("glacier-lynx", "Lince Glacial", Element.FROST, "Rara", 150),
        Creature("thorn-fawn", "Cervatillo Espina", Element.NATURE, "Común", 70, "thorn-stag", 14, "semilla-ancestral", 45),
        Creature("thorn-stag", "Ciervo Ancestral", Element.NATURE, "Rara", 140),
        Creature("storm-fox", "Zorro de Tormenta", Element.STORM, "Rara", 115, "tempest-fox", 19, "nucleo-de-tormenta", 75),
        Creature("tempest-fox", "Zorro Tempestad", Element.STORM, "Épica", 180)
    )

    val islands = listOf(
        Island("veil", "Isla del Velo", "Bosques cubiertos por niebla y ruinas antiguas.", 1),
        Island("ashes", "Isla de las Cenizas", "Volcanes dormidos y santuarios de fuego.", 15),
        Island("frost", "Isla del Invierno Eterno", "Glaciares, cuevas y corrientes heladas.", 30),
        Island("eclipse", "Isla del Eclipse", "Un observatorio bajo una luna perpetua.", 50),
        Island("thunder", "Isla del Trueno", "Acantilados azotados por tormentas mágicas.", 70),
        Island("crown", "Isla de la Corona Negra", "El bastión final de las antiguas casas.", 90)
    )
}
