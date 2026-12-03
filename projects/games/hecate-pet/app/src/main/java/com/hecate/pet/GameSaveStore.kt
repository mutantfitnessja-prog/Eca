package com.hecate.pet

import android.content.Context
import com.hecate.pet.domain.PlayerProgress
import com.hecate.pet.domain.SaveRules
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local save slot for the Android prototype.
 * Stores only game progress and owned creature IDs; no account or network secrets.
 */
data class LocalGameSave(
    val progress: PlayerProgress = PlayerProgress(),
    val ownedCreatureIds: Set<String> = setOf(
        "umbra-wolf", "moon-raven", "ash-kitten",
        "frost-lynx", "thorn-fawn", "storm-fox"
    )
)

object GameSaveStore {
    private const val PREFS = "hecate_pet_save_v1"
    private const val SAVE_KEY = "local_save"
    private const val DAILY_TRAINING_KEY = "daily_training_date"
    private const val DAILY_MISSION_KEY = "daily_mission_date"
    private const val DAILY_CRYSTAL_KEY = "daily_lunar_crystal_date"
    private const val DAILY_EXPEDITION_PREFIX = "daily_expedition_"
    private const val DEFEATED_GUARDIANS_KEY = "defeated_guardians"

    private const val SELECTED_DECK_KEY = "selected_card_deck_v1"

    /** Recupera un mazo inicial guardado; los valores desconocidos vuelven al mazo seguro. */
    fun loadSelectedDeck(context: Context): String {
        val selected = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(SELECTED_DECK_KEY, "agresion")
        return selected?.takeIf { it in com.hecate.pet.domain.CardCatalog.starterDecks } ?: "agresion"
    }

    /** Solo persiste identificadores presentes en el catálogo local validado. */
    @Synchronized
    fun saveSelectedDeck(context: Context, deckId: String): Boolean {
        if (deckId !in com.hecate.pet.domain.CardCatalog.starterDecks) return false
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(SELECTED_DECK_KEY, deckId)
            .commit()
    }

    fun hasDefeatedGuardian(context: Context, guardianId: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(DEFEATED_GUARDIANS_KEY, emptySet())?.contains(guardianId) == true

    /** Marca una victoria permanente; commit evita confirmar el premio si no se guardó. */
    @Synchronized
    fun claimGuardianVictory(context: Context, guardianId: String, rewardedProgress: PlayerProgress): Boolean {
        if (guardianId !in setOf("veil-watcher", "ash-colossus", "frost-matriarch", "eclipse-oracle", "thunder-leviathan", "black-crown")) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val defeated = prefs.getStringSet(DEFEATED_GUARDIANS_KEY, emptySet()).orEmpty().toMutableSet()
        if (!defeated.add(guardianId)) return false

        val safeProgress = SaveRules.sanitizeProgress(rewardedProgress)
        val existing = runCatching { JSONObject(prefs.getString(SAVE_KEY, null) ?: "{}") }.getOrDefault(JSONObject())
        val inventory = JSONObject()
        safeProgress.inventory.forEach { (item, quantity) -> inventory.put(item, quantity) }
        val root = JSONObject(existing.toString())
            .put("level", safeProgress.level)
            .put("experience", safeProgress.experience)
            .put("pvpPoints", safeProgress.pvpPoints)
            .put("inventory", inventory)

        // La reliquia, la experiencia y el registro de victoria se escriben en una sola operación.
        return prefs.edit()
            .putString(SAVE_KEY, root.toString())
            .putStringSet(DEFEATED_GUARDIANS_KEY, defeated)
            .commit()
    }

    fun hasClaimedDailyCrystal(context: Context): Boolean {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(DAILY_CRYSTAL_KEY, null) == today
    }

    /** Recompensa diaria del cristal: progreso y marca de reclamación se guardan juntos. */
    @Synchronized
    fun claimDailyCrystal(
        context: Context,
        rewardedProgress: PlayerProgress,
        ownedCreatureIds: Set<String>
    ): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (prefs.getString(DAILY_CRYSTAL_KEY, null) == today) return false
        val safeProgress = SaveRules.sanitizeProgress(rewardedProgress)
        val safeOwnedIds = SaveRules.sanitizeOwnedCreatureIds(ownedCreatureIds)
        val inventory = JSONObject()
        safeProgress.inventory.forEach { (item, quantity) -> inventory.put(item, quantity) }
        val owned = org.json.JSONArray()
        safeOwnedIds.sorted().forEach(owned::put)
        val save = JSONObject()
            .put("level", safeProgress.level)
            .put("experience", safeProgress.experience)
            .put("pvpPoints", safeProgress.pvpPoints)
            .put("inventory", inventory)
            .put("owned", owned)
        return prefs.edit()
            .putString(SAVE_KEY, save.toString())
            .putString(DAILY_CRYSTAL_KEY, today)
            .commit()
    }

    @Synchronized
    fun claimDailyTraining(
        context: Context,
        rewardedProgress: PlayerProgress,
        ownedCreatureIds: Set<String>
    ): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (prefs.getString(DAILY_TRAINING_KEY, null) == today) return false
        return prefs.edit()
            .putString(SAVE_KEY, serializeSave(rewardedProgress, ownedCreatureIds))
            .putString(DAILY_TRAINING_KEY, today)
            .commit()
    }

    @Synchronized
    fun claimDailyMission(
        context: Context,
        rewardedProgress: PlayerProgress,
        ownedCreatureIds: Set<String>
    ): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (prefs.getString(DAILY_MISSION_KEY, null) == today) return false
        return prefs.edit()
            .putString(SAVE_KEY, serializeSave(rewardedProgress, ownedCreatureIds))
            .putString(DAILY_MISSION_KEY, today)
            .commit()
    }

    fun hasClaimedDailyMission(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return prefs.getString(DAILY_MISSION_KEY, null) == today
    }

    fun hasClaimedDailyTraining(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return prefs.getString(DAILY_TRAINING_KEY, null) == today
    }


    /**
     * Guarda el progreso de la expedición y su marca diaria en una sola transacción.
     * Así un cierre inesperado no consume la expedición sin conservar su recompensa.
     */
    @Synchronized
    fun claimDailyExpedition(
        context: Context,
        islandId: String,
        rewardedProgress: PlayerProgress,
        ownedCreatureIds: Set<String>
    ): Boolean {
        if (islandId !in setOf("veil", "ashes", "frost", "eclipse", "thunder", "crown")) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = DAILY_EXPEDITION_PREFIX + islandId
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (prefs.getString(key, null) == today) return false
        val safeProgress = SaveRules.sanitizeProgress(rewardedProgress)
        val safeOwnedIds = SaveRules.sanitizeOwnedCreatureIds(ownedCreatureIds)
        val inventory = JSONObject()
        safeProgress.inventory.forEach { (item, quantity) -> inventory.put(item, quantity) }
        val owned = org.json.JSONArray()
        safeOwnedIds.sorted().forEach(owned::put)
        val save = JSONObject()
            .put("level", safeProgress.level)
            .put("experience", safeProgress.experience)
            .put("pvpPoints", safeProgress.pvpPoints)
            .put("inventory", inventory)
            .put("owned", owned)
        return prefs.edit()
            .putString(SAVE_KEY, save.toString())
            .putString(key, today)
            .commit()
    }

    fun hasClaimedDailyExpedition(context: Context, islandId: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return prefs.getString(DAILY_EXPEDITION_PREFIX + islandId, null) == today
    }

    private fun serializeSave(progress: PlayerProgress, ownedCreatureIds: Set<String>): String {
        val safeProgress = SaveRules.sanitizeProgress(progress)
        val inventory = JSONObject()
        safeProgress.inventory.forEach { (item, quantity) -> inventory.put(item, quantity) }
        val owned = org.json.JSONArray()
        SaveRules.sanitizeOwnedCreatureIds(ownedCreatureIds).sorted().forEach(owned::put)
        return JSONObject()
            .put("level", safeProgress.level)
            .put("experience", safeProgress.experience)
            .put("pvpPoints", safeProgress.pvpPoints)
            .put("inventory", inventory)
            .put("owned", owned)
            .toString()
    }

    fun load(context: Context): LocalGameSave {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(SAVE_KEY, null) ?: return LocalGameSave()
        return runCatching {
            val root = JSONObject(raw)
            val inventoryJson = root.optJSONObject("inventory") ?: JSONObject()
            val inventory = buildMap {
                val keys = inventoryJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, inventoryJson.optInt(key, 0).coerceAtLeast(0))
                }
            }
            val idsJson = root.optJSONArray("owned")
            val owned = buildSet {
                if (idsJson != null) {
                    for (i in 0 until idsJson.length()) {
                        idsJson.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
            }
            LocalGameSave(
                progress = SaveRules.sanitizeProgress(
                    PlayerProgress(
                        level = root.optInt("level", 1),
                        experience = root.optInt("experience", 0),
                        pvpPoints = root.optInt("pvpPoints", 0),
                        inventory = inventory
                    )
                ),
                ownedCreatureIds = SaveRules.sanitizeOwnedCreatureIds(owned)
            )
        }.getOrElse { LocalGameSave() }
    }

    @Synchronized
    fun save(context: Context, progress: PlayerProgress, ownedCreatureIds: Set<String>) {
        val safeProgress = SaveRules.sanitizeProgress(progress)
        val safeOwnedIds = SaveRules.sanitizeOwnedCreatureIds(ownedCreatureIds)
        val inventory = JSONObject()
        safeProgress.inventory.forEach { (item, quantity) ->
            inventory.put(item, quantity)
        }
        val owned = org.json.JSONArray()
        safeOwnedIds.sorted().forEach(owned::put)
        val root = JSONObject()
            .put("level", safeProgress.level)
            .put("experience", safeProgress.experience)
            .put("pvpPoints", safeProgress.pvpPoints)
            .put("inventory", inventory)
            .put("owned", owned)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(SAVE_KEY, root.toString())
            .apply()
    }

    /**
     * Reinicia por completo la partida local: progreso, guardianes derrotados y
     * marcas de recompensas diarias. Evita que una partida nueva herede bloqueos
     * o victorias de la partida anterior.
     */
    @Synchronized
    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
