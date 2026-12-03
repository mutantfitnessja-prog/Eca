package com.hecate.pet.domain

/** Construye y mantiene una formación de tamaño fijo sin duplicados. */
object TeamSelection {
    fun initial(availableIds: List<String>, teamSize: Int = 3): Set<String> {
        require(teamSize > 0) { "El tamaño del equipo debe ser positivo." }
        val unique = availableIds.filter { it.isNotBlank() }.distinct()
        require(unique.size >= teamSize) { "No hay suficientes criaturas para formar el equipo." }
        return unique.take(teamSize).toSet()
    }

    fun update(
        current: Set<String>,
        creatureId: String,
        checked: Boolean,
        availableIds: List<String>,
        teamSize: Int = 3
    ): Set<String> {
        require(teamSize > 0) { "El tamaño del equipo debe ser positivo." }
        val available = availableIds.filter { it.isNotBlank() }.distinct()
        require(available.size >= teamSize) { "No hay suficientes criaturas para formar el equipo." }
        require(creatureId in available) { "La criatura no está disponible." }

        // Ordenar según el roster evita que un Set con iteración variable cambie
        // qué criatura sale al seleccionar una cuarta.
        val selected = available.filter { it in current }.take(teamSize).toMutableList()
        if (checked) {
            if (creatureId !in selected) {
                if (selected.size == teamSize) selected.removeAt(0)
                selected.add(creatureId)
            }
        } else if (creatureId in selected) {
            selected.remove(creatureId)
        }

        while (selected.size < teamSize) {
            val next = available.firstOrNull { it !in selected && (checked || it != creatureId) } ?: break
            selected.add(next)
        }
        return selected.toSet()
    }
}
