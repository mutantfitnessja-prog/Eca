package com.hecate.pet

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Thin Android transport for the authoritative human-vs-human PvP service.
 * Configure an HTTPS URL for remote servers; loopback HTTP is allowed for local Termux testing.
 */
class PvpApiClient(context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context.applicationContext,
        "hecate_pvp_connection_secure",
        MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    init {
        // A staging URL supplied by the build is used only when the player has not
        // already saved a server address on this device.
        if (configuredBaseUrl().isBlank() && BuildConfig.HECATE_PVP_BASE_URL.isNotBlank()) {
            runCatching { configureBaseUrl(BuildConfig.HECATE_PVP_BASE_URL) }
        }
    }

    fun configureBaseUrl(value: String) {
        val normalized = value.trim().trimEnd('/')
        val uri = runCatching { URI(normalized) }.getOrNull()
        val secureRemote = uri?.scheme.equals("https", ignoreCase = true)
        val localLoopback = uri?.scheme.equals("http", ignoreCase = true) &&
            (uri?.host?.lowercase()?.let { it == "127.0.0.1" || it == "localhost" } == true)
        require(
            uri != null &&
                uri.userInfo == null &&
                uri.query == null &&
                uri.fragment == null &&
                (uri.path.isNullOrBlank() || uri.path == "/") &&
                (secureRemote || localLoopback)
        ) {
            "El servidor remoto debe usar HTTPS. HTTP solo se permite en localhost."
        }
        preferences.edit().putString("base_url", normalized).apply()
    }

    fun configuredBaseUrl(): String = preferences.getString("base_url", "") ?: ""

    fun isAuthenticated(): Boolean = !preferences.getString("access_token", null).isNullOrBlank()

    fun signOut() {
        preferences.edit().remove("access_token").apply()
    }

    suspend fun register(username: String, password: String): JSONObject =
        request("POST", "/v1/auth/register", JSONObject().put("username", username).put("password", password), authenticated = false)

    suspend fun login(username: String, password: String): JSONObject {
        // Never leave a previous account token active if the next login fails.
        signOut()
        val response = request(
            "POST", "/v1/auth/login",
            JSONObject().put("username", username).put("password", password),
            authenticated = false
        )
        val token = response.optString("accessToken")
        require(token.isNotBlank()) { "El servidor no devolvió un token de acceso." }
        preferences.edit().putString("access_token", token).apply()
        return response
    }

    suspend fun identity(): JSONObject = request("GET", "/v1/auth/me")

    /** Clasificación pública paginada; el servidor calcula el puesto y rating oficiales. */
    suspend fun leaderboard(limit: Int = 10, offset: Int = 0, mode: String = "3v3"): JSONObject {
        require(limit in 1..100) { "El tamaño de la clasificación debe estar entre 1 y 100." }
        require(offset in 0..100_000) { "El desplazamiento de la clasificación no es válido." }
        require(mode in setOf("1v1", "3v3")) { "Modo de clasificación no válido." }
        return request(
            "GET",
            "/v1/pvp/leaderboard?limit=$limit&offset=$offset&mode=$mode",
            authenticated = false
        )
    }

    /** Perfil competitivo autenticado con rating, resultados y puesto global. */
    suspend fun competitiveProfile(mode: String = "3v3"): JSONObject {
        require(mode in setOf("1v1", "3v3")) { "Modo de perfil no válido." }
        return request("GET", "/v1/pvp/profile?mode=$mode")
    }

    /** Historial oficial de partidas liquidadas, filtrable por resultado. */
    suspend fun matchHistory(limit: Int = 20, offset: Int = 0, outcome: String = "ALL"): JSONObject {
        require(limit in 1..50) { "El tamaño del historial debe estar entre 1 y 50." }
        require(offset in 0..100_000) { "El desplazamiento del historial no es válido." }
        require(outcome in setOf("ALL", "WIN", "LOSS")) { "Filtro de resultado no válido." }
        return request("GET", "/v1/pvp/history?limit=$limit&offset=$offset&outcome=$outcome")
    }

    /** Catálogo de tienda servido por backend; nunca se toman precios del cliente como autoridad. */
    suspend fun storeCatalog(): JSONObject = request("GET", "/v1/store/catalog", authenticated = false)

    /** Compras verificadas asociadas a la cuenta autenticada. */
    suspend fun storeEntitlements(): JSONObject = request("GET", "/v1/store/entitlements")

    /** Inventario de objetos concedidos por el servidor a la cuenta autenticada. */
    suspend fun storeInventory(): JSONObject = request("GET", "/v1/store/inventory")

    /** Misiones diarias y semanales calculadas desde resultados PvP del servidor. */
    suspend fun missions(): JSONObject = request("GET", "/v1/missions")

    /** Reclama una misión completada; el servidor controla periodo, saldo e idempotencia. */
    suspend fun claimMission(period: String, missionId: String): JSONObject {
        require(period in setOf("daily", "weekly")) { "Periodo de misión no válido." }
        require(missionId.matches(Regex("[a-z0-9_-]{1,40}"))) { "Misión no válida." }
        return request("POST", "/v1/missions/claim",
            JSONObject().put("period", period).put("missionId", missionId))
    }

    /** Estado del pase calculado por el servidor para una temporada. */
    suspend fun battlePassStatus(seasonId: String): JSONObject =
        request("GET", "/v1/battle-pass/${pathSegment(seasonId)}")

    /** Reclama una recompensa gratuita; el servidor valida XP e idempotencia. */
    suspend fun claimFreeBattlePassReward(seasonId: String, tier: Int): JSONObject {
        require(tier in 1..100) { "Nivel del pase no válido." }
        return request(
            "POST", "/v1/battle-pass/claim",
            JSONObject().put("seasonId", seasonId).put("tier", tier).put("track", "FREE")
        )
    }

    suspend fun getTeam(mode: String): JSONObject {
        require(mode in setOf("1v1", "3v3")) { "Modo de equipo no válido." }
        return request("GET", "/v1/pvp/team?mode=$mode")
    }

    suspend fun setTeam(creatureIds: List<String>, mode: String): JSONObject {
        require(mode in setOf("1v1", "3v3")) { "Modo de equipo no válido." }
        val expected = if (mode == "1v1") 1 else 3
        require(creatureIds.size == expected && creatureIds.distinct().size == expected) {
            "El equipo de $mode debe contener $expected criaturas diferentes."
        }
        val ids = JSONArray().apply { creatureIds.forEach { put(it) } }
        return request("PUT", "/v1/pvp/team?mode=$mode", JSONObject().put("creatureIds", ids))
    }

    suspend fun joinQueue(mode: String): JSONObject {
        require(mode in setOf("1v1", "3v3")) { "Modo PvP no válido." }
        return request("POST", "/v1/pvp/queue?mode=$mode", JSONObject())
    }

    suspend fun queueStatus(): JSONObject = request("GET", "/v1/pvp/queue/status")

    suspend fun cancelQueue() {
        request("DELETE", "/v1/pvp/queue", null)
    }

    suspend fun match(matchId: String): JSONObject =
        request("GET", "/v1/pvp/matches/${pathSegment(matchId)}")

    suspend fun heartbeat(matchId: String): JSONObject =
        request("POST", "/v1/pvp/matches/${pathSegment(matchId)}/heartbeat", JSONObject())

    suspend fun reconnect(matchId: String): JSONObject =
        request("POST", "/v1/pvp/matches/${pathSegment(matchId)}/reconnect", JSONObject())

    suspend fun submitAction(
        matchId: String,
        actionId: String,
        expectedRevision: Int,
        type: String,
        targetSlot: Int? = null,
        switchTo: Int? = null
    ): JSONObject {
        require(actionId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "actionId debe ser UUID." }
        require(expectedRevision >= 0) { "La revisión de partida no es válida." }
        require(type in setOf("BASIC_ATTACK", "ELEMENTAL_SKILL", "GUARD", "SWITCH", "SURRENDER")) {
            "Tipo de acción PvP no admitido."
        }
        val body = JSONObject()
            .put("actionId", actionId)
            .put("expectedRevision", expectedRevision)
            .put("type", type)
        targetSlot?.let { body.put("targetSlot", it) }
        switchTo?.let { body.put("switchTo", it) }
        return request("POST", "/v1/pvp/matches/${pathSegment(matchId)}/actions", body)
    }

    private suspend fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        authenticated: Boolean = true
    ): JSONObject = withContext(Dispatchers.IO) {
        val base = configuredBaseUrl()
        require(base.isNotBlank()) { "Configura primero la dirección del servidor PvP." }
        val connection = (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 12_000
            // Do not follow redirects with a bearer token: the configured API origin
            // must answer directly over the validated HTTPS/loopback connection.
            instanceFollowRedirects = false
            useCaches = false
            setRequestProperty("Cache-Control", "no-store")
            setRequestProperty("Accept", "application/json")
            if (authenticated) {
                val token = preferences.getString("access_token", null)
                require(!token.isNullOrBlank()) { "Inicia sesión para continuar." }
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status == HttpURLConnection.HTTP_UNAUTHORIZED && authenticated) {
                // Expired/revoked sessions must not remain marked as authenticated.
                signOut()
            }
            if (status !in 200..299) {
                val detail = runCatching { JSONObject(raw).optString("detail") }.getOrDefault("")
                val safeDetail = detail.take(240)
                throw PvpApiException(
                    status,
                    safeDetail.ifBlank { "Error de conexión PvP ($status)." }
                )
            }
            if (raw.isBlank()) JSONObject() else JSONObject(raw)
        } finally {
            connection.disconnect()
        }
    }

    private fun pathSegment(value: String): String {
        require(value.matches(Regex("[A-Za-z0-9-]{1,80}"))) { "Identificador de partida no válido." }
        return value
    }
}

class PvpApiException(val statusCode: Int, message: String) : Exception(message)
