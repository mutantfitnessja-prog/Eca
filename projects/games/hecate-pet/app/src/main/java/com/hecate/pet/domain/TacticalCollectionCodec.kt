package com.hecate.pet.domain

/** Formato de texto compacto y versionado para SharedPreferences; no depende de Android. */
object TacticalCollectionCodec {
    private const val HEADER = "HECATE_TACTICAL"
    private const val FIELD_SEPARATOR = "|"

    fun encode(save: TacticalCollectionSave): String {
        val safe = TacticalCollectionRules.sanitize(save)
        return listOf(
            listOf(HEADER, TacticalCollectionRules.CURRENT_SCHEMA_VERSION).joinToString(FIELD_SEPARATOR),
            "O" + FIELD_SEPARATOR + safe.ownedCardIds.sorted().joinToString(","),
            "D" + FIELD_SEPARATOR + safe.activeDeckIds.joinToString(","),
            "C" + FIELD_SEPARATOR + safe.claimedBattleIds.sorted().joinToString(","),
            "H" + FIELD_SEPARATOR + safe.matchHistory.joinToString(";") {
                listOf(it.battleId, it.winner.name, it.turns).joinToString("~")
            },
            "M" + FIELD_SEPARATOR + safe.creatureMastery.toSortedMap().entries.joinToString(";") {
                listOf(it.key, it.value.experience, it.value.battlesUsed).joinToString("~")
            },
            "E" + FIELD_SEPARATOR + safe.evolutionHistory.joinToString(";") {
                listOf(it.baseCreatureId, it.evolvedCreatureId, it.itemId.orEmpty()).joinToString("~")
            }
        ).joinToString("\n")
    }

    fun decode(raw: String?): TacticalCollectionSave {
        if (raw.isNullOrBlank()) return TacticalCollectionRules.sanitize(TacticalCollectionSave())
        return runCatching {
            val lines = raw.lineSequence().toList()
            val header = lines.first().split(FIELD_SEPARATOR)
            require(header.size == 2 && header[0] == HEADER)
            val version = header[1].toInt()
            require(version in 1..TacticalCollectionRules.CURRENT_SCHEMA_VERSION)
            val fields = lines.drop(1).mapNotNull { line ->
                val split = line.split(FIELD_SEPARATOR, limit = 2)
                if (split.size == 2) split[0] to split[1] else null
            }.toMap()
            fun ids(key: String) = fields[key].orEmpty().split(",").filter { it.isNotBlank() }.toSet()
            val history = fields["H"].orEmpty().split(";").filter { it.isNotBlank() }.mapNotNull { row ->
                val parts = row.split("~")
                if (parts.size != 3) null else runCatching {
                    TacticalMatchRecord(parts[0], TacticalWinner.valueOf(parts[1]), parts[2].toInt())
                }.getOrNull()
            }
            val mastery = fields["M"].orEmpty().split(";").filter { it.isNotBlank() }.mapNotNull { row ->
                val parts = row.split("~")
                if (parts.size != 3) null else runCatching {
                    parts[0] to CreatureMastery(parts[1].toInt(), parts[2].toInt())
                }.getOrNull()
            }.toMap()
            val evolutions = fields["E"].orEmpty().split(";").filter { it.isNotBlank() }.mapNotNull { row ->
                val parts = row.split("~")
                if (parts.size != 3) null else CreatureEvolutionRecord(parts[0], parts[1], parts[2].ifBlank { null })
            }
            TacticalCollectionRules.sanitize(
                TacticalCollectionSave(
                    schemaVersion = version,
                    ownedCardIds = ids("O"),
                    activeDeckIds = fields["D"].orEmpty().split(",").filter { it.isNotBlank() },
                    claimedBattleIds = ids("C"),
                    matchHistory = history,
                    creatureMastery = mastery,
                    evolutionHistory = evolutions
                )
            )
        }.getOrElse { TacticalCollectionRules.sanitize(TacticalCollectionSave()) }
    }
}
