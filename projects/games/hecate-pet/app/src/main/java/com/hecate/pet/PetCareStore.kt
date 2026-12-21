package com.hecate.pet

import android.content.Context
import com.hecate.pet.domain.PetCareEngine
import com.hecate.pet.domain.PetCareState
import org.json.JSONObject

/** Separate local care slot; never stores PvP credentials or competitive server state. */
object PetCareStore {
    private const val PREFS = "hecate_pet_care_v1"
    private const val KEY = "bonded_companion"

    @Synchronized
    fun load(context: Context, nowMillis: Long = System.currentTimeMillis()): PetCareState {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return PetCareEngine.update(PetCareState(), nowMillis)
        val restored = runCatching {
            val json = JSONObject(raw)
            PetCareState(
                creatureId = json.optString("creatureId", "umbra-wolf"),
                hunger = json.optInt("hunger", 78),
                cleanliness = json.optInt("cleanliness", 82),
                rest = json.optInt("rest", 76),
                happiness = json.optInt("happiness", 84),
                energy = json.optInt("energy", 80),
                bond = json.optInt("bond", 12),
                lastUpdatedEpochMillis = json.optLong("lastUpdatedEpochMillis", 0L),
                lastCareActionEpochMillis = json.optLong("lastCareActionEpochMillis", 0L)
            )
        }.getOrElse { PetCareState() }
        return PetCareEngine.update(PetCareEngine.sanitize(restored), nowMillis)
    }

    @Synchronized
    fun save(context: Context, state: PetCareState): Boolean {
        val safe = PetCareEngine.sanitize(state)
        val json = JSONObject()
            .put("creatureId", safe.creatureId)
            .put("hunger", safe.hunger)
            .put("cleanliness", safe.cleanliness)
            .put("rest", safe.rest)
            .put("happiness", safe.happiness)
            .put("energy", safe.energy)
            .put("bond", safe.bond)
            .put("lastUpdatedEpochMillis", safe.lastUpdatedEpochMillis)
            .put("lastCareActionEpochMillis", safe.lastCareActionEpochMillis)
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, json.toString()).commit()
    }
}
