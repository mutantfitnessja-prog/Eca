package com.hecate.pet.domain

import kotlin.math.max
import kotlin.math.min

/** Diez módulos puros de economía, progresión y operación en vivo. */
object EnergyRules {
    data class EnergyState(val value: Int, val updatedAtEpochSeconds: Long)

    fun regenerate(state: EnergyState, nowEpochSeconds: Long, cap: Int = 100, secondsPerPoint: Long = 300): EnergyState {
        val safeCap = cap.coerceIn(1, 10_000)
        val current = state.value.coerceIn(0, safeCap)
        val interval = secondsPerPoint.coerceAtLeast(1)
        if (nowEpochSeconds < 0 || nowEpochSeconds <= state.updatedAtEpochSeconds) {
            return EnergyState(current, state.updatedAtEpochSeconds.coerceAtLeast(0))
        }
        if (current >= safeCap) {
            return EnergyState(current, nowEpochSeconds.coerceAtLeast(0))
        }
        val baseTimestamp = state.updatedAtEpochSeconds.coerceAtLeast(0)
        val elapsed = nowEpochSeconds - baseTimestamp
        val gained = min((elapsed / interval).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), safeCap - current)
        val maxAdvance = Long.MAX_VALUE - baseTimestamp
        val advance = if (gained.toLong() > maxAdvance / interval) maxAdvance else gained.toLong() * interval
        return EnergyState(current + gained, baseTimestamp + advance)
    }

    fun spend(state: EnergyState, amount: Int, cap: Int = 100): EnergyState? {
        val safeCap = cap.coerceIn(1, 10_000)
        if (amount <= 0 || state.value !in 0..safeCap || state.value < amount) return null
        return state.copy(value = state.value - amount)
    }
}

object DailyQuestRules {
    data class Quest(val id: String, val target: Int, val coins: Int, val experience: Int)
    data class Progress(val questId: String, val count: Int, val claimed: Boolean)

    fun advance(quest: Quest, progress: Progress, amount: Int): Progress? {
        if (quest.id.isBlank() || progress.questId != quest.id || quest.target <= 0 ||
            quest.coins < 0 || quest.experience < 0 ||
            progress.count !in 0..quest.target || amount <= 0 || progress.claimed) return null
        return progress.copy(count = (progress.count.toLong() + amount.toLong())
            .coerceAtMost(quest.target.toLong()).toInt())
    }

    fun canClaim(quest: Quest, progress: Progress): Boolean =
        quest.id.isNotBlank() && progress.questId == quest.id && quest.target > 0 &&
            quest.coins >= 0 && quest.experience >= 0 &&
            progress.count == quest.target && !progress.claimed

    fun markClaimed(quest: Quest, progress: Progress): Progress? =
        if (canClaim(quest, progress)) progress.copy(claimed = true) else null
}

object CraftingRules {
    data class Recipe(val id: String, val ingredients: Map<String, Int>, val outputId: String, val outputQuantity: Int)

    fun craft(inventory: Map<String, Int>, recipe: Recipe, maxStack: Int = 9999): Map<String, Int>? {
        if (recipe.id.isBlank() || recipe.outputId.isBlank() || recipe.outputId in recipe.ingredients ||
            recipe.outputQuantity !in 1..maxStack || maxStack <= 0 ||
            recipe.ingredients.isEmpty() || recipe.ingredients.any { (id, qty) -> id.isBlank() || qty <= 0 } ||
            inventory.any { (id, qty) -> id.isBlank() || qty !in 0..maxStack }) return null
        val safe = inventory.filterValues { it > 0 }
        if (recipe.ingredients.any { (id, qty) -> (safe[id] ?: 0) < qty }) return null
        val outputCurrent = safe[recipe.outputId] ?: 0
        if (outputCurrent.toLong() + recipe.outputQuantity > maxStack) return null
        val next = safe.toMutableMap()
        recipe.ingredients.forEach { (id, qty) ->
            val left = (next[id] ?: 0) - qty
            if (left == 0) next.remove(id) else next[id] = left
        }
        next[recipe.outputId] = outputCurrent + recipe.outputQuantity
        return next.toMap()
    }
}

object LegacyEvolutionRules {
    data class Requirement(val level: Int, val pvpPoints: Int, val items: Map<String, Int>)
    data class Player(val level: Int, val pvpPoints: Int, val inventory: Map<String, Int>, val ownedIds: Set<String>)

    fun evolve(player: Player, fromId: String, toId: String, requirement: Requirement): Player? {
        if (fromId.isBlank() || toId.isBlank() || fromId == toId || fromId !in player.ownedIds ||
            toId in player.ownedIds || requirement.level !in 1..100 || requirement.pvpPoints < 0 ||
            requirement.items.any { (id, qty) -> id.isBlank() || qty <= 0 } ||
            player.level !in 1..100 || player.pvpPoints < 0 || player.inventory.any { (id, qty) -> id.isBlank() || qty < 0 } ||
            player.ownedIds.any { it.isBlank() }) return null
        if (player.level < requirement.level || player.pvpPoints < requirement.pvpPoints) return null
        if (requirement.items.any { (id, qty) -> (player.inventory[id] ?: 0) < qty }) return null
        val inventory = player.inventory.toMutableMap()
        requirement.items.forEach { (id, qty) ->
            val left = (inventory[id] ?: 0) - qty
            if (left == 0) inventory.remove(id) else inventory[id] = left
        }
        return player.copy(
            pvpPoints = player.pvpPoints - requirement.pvpPoints,
            inventory = inventory,
            ownedIds = (player.ownedIds - fromId) + toId
        )
    }
}

object LootRules {
    data class Drop(val itemId: String, val quantity: Int, val weight: Int, val pityPriority: Int = 0)
    data class Result(val itemId: String, val pityCounter: Int, val quantity: Int = 1)

    /** roll debe proceder del servidor; rango [0,totalWeight). */
    fun draw(drops: List<Drop>, roll: Int, pityCounter: Int, guaranteedEvery: Int = 20): Result? {
        if (drops.isEmpty() || pityCounter < 0 || guaranteedEvery < 0 ||
            drops.any { it.itemId.isBlank() || it.quantity !in 1..9999 || it.weight <= 0 || it.pityPriority < 0 }) return null
        val total = drops.sumOf { it.weight.toLong() }
        if (total <= 0 || total > Int.MAX_VALUE || roll !in 0 until total.toInt()) return null
        val safePity = pityCounter
        val guaranteed = guaranteedEvery > 0 && safePity >= guaranteedEvery - 1
        val selected = if (guaranteed) drops.maxWithOrNull(
            compareBy<Drop> { it.pityPriority }.thenBy { it.weight }
        )!! else {
            var cursor = roll
            drops.first { drop -> cursor -= drop.weight; cursor < 0 }
        }
        return Result(selected.itemId, if (guaranteed) 0 else if (safePity == Int.MAX_VALUE) Int.MAX_VALUE else safePity + 1, selected.quantity)
    }
}

object ShopRules {
    data class Offer(val id: String, val itemId: String, val basePrice: Int, val discountPercent: Int, val quantity: Int)

    fun finalPrice(offer: Offer): Int? {
        if (offer.id.isBlank() || offer.itemId.isBlank() || offer.basePrice <= 0 ||
            offer.discountPercent !in 0..90 || offer.quantity !in 1..9999) return null
        val discounted = offer.basePrice.toLong() * (100 - offer.discountPercent) / 100
        return discounted.coerceAtLeast(1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    fun purchase(inventory: Map<String, Int>, offer: Offer, maxStack: Int = 9999): Map<String, Int>? {
        val price = finalPrice(offer) ?: return null
        if (maxStack !in 1..9999 || offer.itemId == "coins" ||
            inventory.any { (id, qty) -> id.isBlank() || qty !in 0..maxStack }) return null
        val safe = inventory.filterValues { it > 0 }
        val coins = safe["coins"] ?: 0
        val owned = safe[offer.itemId] ?: 0
        if (coins < price || owned.toLong() + offer.quantity > maxStack) return null
        val next = safe.toMutableMap()
        if (coins == price) next.remove("coins") else next["coins"] = coins - price
        next[offer.itemId] = owned + offer.quantity
        return next.toMap()
    }
}

object PvpIntegrityRules {
    data class MatchReport(
        val matchId: String, val playerId: String, val opponentId: String,
        val winnerId: String?, val turns: Int, val actionCount: Int,
        val surrenderedBy: String? = null
    )

    fun validate(report: MatchReport): List<String> = buildList {
        if (report.matchId.isBlank() || report.playerId.isBlank() || report.opponentId.isBlank()) add("Identidad de partida incompleta.")
        if (report.playerId == report.opponentId) add("Un jugador no puede enfrentarse a sí mismo.")
        if (report.winnerId != null && report.winnerId != report.playerId && report.winnerId != report.opponentId) add("Ganador ajeno a la partida.")
        if (report.surrenderedBy != null && report.surrenderedBy != report.playerId && report.surrenderedBy != report.opponentId) add("Abandono ajeno a la partida.")
        if (report.turns !in 1..500 || report.actionCount !in 0..5000) add("Estadísticas de partida fuera de rango.")
        if (report.winnerId != null && report.surrenderedBy == report.winnerId) add("El jugador que abandona no puede figurar como ganador.")
        if (report.surrenderedBy != null && report.winnerId == null) add("Una rendición debe identificar al ganador.")
    }

    fun isRewardEligible(report: MatchReport): Boolean =
        validate(report).isEmpty() && report.winnerId == report.playerId && report.turns >= 2 && report.actionCount >= 2 && report.surrenderedBy != report.playerId
}

object SeasonRules {
    data class Season(val id: String, val startsAt: Long, val endsAt: Long)

    fun isActive(season: Season, now: Long): Boolean =
        season.id.isNotBlank() && season.startsAt >= 0 && season.endsAt > season.startsAt &&
            now >= season.startsAt && now < season.endsAt

    fun daysRemaining(season: Season, now: Long): Int {
        if (!isActive(season, now)) return 0
        val seconds = season.endsAt - now
        val days = seconds / 86_400L + if (seconds % 86_400L == 0L) 0L else 1L
        return days.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
}

object RewardLedgerRules {
    data class Ledger(val claimedIds: Set<String>, val totalClaimed: Int)

    fun claim(ledger: Ledger, rewardId: String, dailyLimit: Int = 10): Ledger? {
        if (rewardId.isBlank() || dailyLimit !in 1..100 || ledger.totalClaimed !in 0 until dailyLimit ||
            ledger.claimedIds.any { it.isBlank() } || ledger.totalClaimed != ledger.claimedIds.size ||
            ledger.claimedIds.size >= dailyLimit || rewardId in ledger.claimedIds) return null
        return Ledger(ledger.claimedIds + rewardId, ledger.totalClaimed + 1)
    }
}

object CreatureTrainingRules {
    data class CreatureStats(val level: Int, val attack: Int, val defense: Int, val health: Int, val trainingPoints: Int)

    fun train(stats: CreatureStats, stat: String, points: Int, maxLevel: Int = 100): CreatureStats? {
        if (maxLevel !in 1..100 || stats.level !in 1..maxLevel || points <= 0 ||
            stats.trainingPoints !in points..1_000_000 || stats.attack !in 0..1_000_000 ||
            stats.defense !in 0..1_000_000 || stats.health !in 1..1_000_000) return null
        val gain = points.toLong()
        return when (stat) {
            "attack" -> stats.copy(attack = (stats.attack.toLong() + gain).coerceAtMost(1_000_000).toInt(), trainingPoints = stats.trainingPoints - points)
            "defense" -> stats.copy(defense = (stats.defense.toLong() + gain).coerceAtMost(1_000_000).toInt(), trainingPoints = stats.trainingPoints - points)
            "health" -> stats.copy(health = (stats.health.toLong() + gain * 5).coerceAtMost(1_000_000).toInt(), trainingPoints = stats.trainingPoints - points)
            else -> null
        }
    }
}
