package com.hecate.pet.domain

/** Matriz única de afinidades: ventaja 1.25x, desventaja 0.80x y resto neutral. */
object ElementMatchups {
    private val advantages = setOf(
        Element.FIRE to Element.NATURE,
        Element.NATURE to Element.STORM,
        Element.STORM to Element.FROST,
        Element.FROST to Element.FIRE,
        Element.SHADOW to Element.MOON
    )

    fun multiplier(attacker: Element, defender: Element): Double = when {
        attacker to defender in advantages -> 1.25
        defender to attacker in advantages -> 0.80
        else -> 1.0
    }
}
