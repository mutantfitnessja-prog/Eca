package com.hecate.pet.domain

/** Catálogo jugable inicial: 30 criaturas originales en 15 parejas evolutivas. */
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
        Creature("tempest-fox", "Zorro Tempestad", Element.STORM, "Épica", 180),

        Creature("soot-bat", "Murciélago de Hollín", Element.SHADOW, "Común", 68, "umbral-vampire", 22, "ala-de-hollin", 85),
        Creature("umbral-vampire", "Vampiro del Umbral", Element.SHADOW, "Épica", 178),
        Creature("pearl-doe", "Cierva de Nácar", Element.MOON, "Rara", 102, "pearl-queen", 25, "lagrima-nacar", 90),
        Creature("pearl-queen", "Reina de Nácar", Element.MOON, "Épica", 176),
        Creature("crimson-salamander", "Salamandra Carmesí", Element.FIRE, "Común", 82, "slag-dragon", 24, "escama-magmatica", 90),
        Creature("slag-dragon", "Dragón de Escoria", Element.FIRE, "Épica", 190),
        Creature("boreal-owl", "Búho Boreal", Element.FROST, "Rara", 108, "boreal-oracle", 28, "pluma-boreal", 100),
        Creature("boreal-oracle", "Oráculo Boreal", Element.FROST, "Épica", 182),
        Creature("spore-toad", "Sapo de Esporas", Element.NATURE, "Común", 72, "mycelial-sovereign", 20, "espora-ancestral", 75),
        Creature("mycelial-sovereign", "Soberano Micelar", Element.NATURE, "Épica", 172),
        Creature("thunder-ram", "Carnero Fulminante", Element.STORM, "Rara", 118, "sky-battering-ram", 30, "cuerno-celeste", 110),
        Creature("sky-battering-ram", "Ariete del Cielo", Element.STORM, "Épica", 194),
        Creature("onyx-widow", "Viuda de Ónice", Element.SHADOW, "Rara", 112, "onyx-matriarch", 35, "hilo-de-onice", 120),
        Creature("onyx-matriarch", "Matriarca de Ónice", Element.SHADOW, "Épica", 188),
        Creature("astral-moth", "Polilla Astral", Element.MOON, "Común", 66, "dead-moon-butterfly", 22, "polvo-astral", 80),
        Creature("dead-moon-butterfly", "Mariposa de la Luna Muerta", Element.MOON, "Épica", 168),
        Creature("magma-hound", "Sabueso Magmático", Element.FIRE, "Rara", 125, "magma-cerberus", 38, "corazon-de-magma", 130),
        Creature("magma-cerberus", "Cerbero de Magma", Element.FIRE, "Épica", 205)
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
