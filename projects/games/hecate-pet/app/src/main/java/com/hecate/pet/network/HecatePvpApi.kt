package com.hecate.pet.network

import com.hecate.pet.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Thin HTTP client for the authoritative human-vs-human PvP API.
 * The app never simulates or awards competitive outcomes locally.
 */
class HecatePvpApi(
    private val baseUrl: String = BuildConfig.HECATE_PVP_BASE_URL
) {
    data class Session(val accessToken: String, val tokenType: String)
    data class QueueState(val status: String, val ticketId: String?, val matchId: String?)
    data class PlayerProfile(
        val username: String,
        val rating: Int,
        val wins: Int,
        val losses: Int,
        val pvpPoints: Int,
        val matchesPlayed: Int
    )

    class ApiException(val statusCode: Int, message: String) : Exception(message)

    private fun endpoint(path: String): URL {
        val configured = baseUrl.trim().trimEnd('/')
        require(configured.startsWith("https://", ignoreCase = true)) {
            "Configura HECATE_PVP_BASE_URL con una URL HTTPS real antes de conectar PvP."
        }
        require(!configured.contains("example.invalid")) { "La URL del servidor PvP no es válida." }
        return URL(configured + path)
    }

    private suspend fun request(
        method: String,
        path: String,
        token: String? = null,
        body: JSONObject? = null
    ): JSONObject = withContext(Dispatchers.IO) {
        val connection = endpoint(path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching { JSONObject(response).optString("detail") }.getOrNull()
                throw ApiException(status, detail?.takeIf { it.isNotBlank() } ?: "Error del servidor PvP ($status).")
            }
            if (response.isBlank()) JSONObject() else JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun register(username: String, password: String): String {
        val result = request("POST", "/v1/auth/register", body = credentials(username, password))
        return result.getString("playerId")
    }

    suspend fun login(username: String, password: String): Session {
        val result = request("POST", "/v1/auth/login", body = credentials(username, password))
        return Session(result.getString("accessToken"), result.optString("tokenType", "bearer"))
    }

    suspend fun profile(token: String): PlayerProfile {
        val result = request("GET", "/v1/pvp/profile", token)
        return PlayerProfile(
            username = result.getString("username"),
            rating = result.getInt("rating"),
            wins = result.getInt("wins"),
            losses = result.getInt("losses"),
            pvpPoints = result.getInt("pvpPoints"),
            matchesPlayed = result.getInt("matchesPlayed")
        )
    }

    suspend fun saveTeam(token: String, creatureIds: List<String>) {
        require(creatureIds.size == 3 && creatureIds.distinct().size == 3) {
            "El equipo PvP debe contener tres criaturas diferentes."
        }
        request(
            "PUT",
            "/v1/pvp/team",
            token,
            JSONObject().put("creatureIds", JSONArray(creatureIds))
        )
    }

    suspend fun joinQueue(token: String): QueueState = queueState(
        request("POST", "/v1/pvp/queue", token)
    )

    suspend fun getQueueStatus(token: String): QueueState = queueState(
        request("GET", "/v1/pvp/queue/status", token)
    )

    suspend fun leaveQueue(token: String) {
        request("DELETE", "/v1/pvp/queue", token)
    }

    suspend fun matchSnapshot(token: String, matchId: String): JSONObject {
        require(matchId.matches(Regex("^[A-Za-z0-9-]{16,64}$"))) { "Identificador de partida no válido." }
        return request("GET", "/v1/pvp/matches/$matchId", token)
    }

    /**
     * Submit a server-validated turn. actionId must be retained by the caller
     * when retrying the same request after a network timeout.
     */
    suspend fun submitAction(
        token: String,
        matchId: String,
        actionId: String,
        expectedRevision: Int,
        type: String,
        targetSlot: Int? = null,
        switchTo: Int? = null
    ): JSONObject {
        require(actionId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "actionId debe ser UUID." }
        require(type in setOf("BASIC_ATTACK", "ELEMENTAL_SKILL", "GUARD", "SWITCH", "SURRENDER")) {
            "Tipo de acción PvP no válido."
        }
        require(expectedRevision >= 0) { "La revisión de partida no es válida." }
        require(matchId.matches(Regex("^[A-Za-z0-9-]{16,64}$"))) { "Identificador de partida no válido." }
        val body = JSONObject()
            .put("actionId", actionId)
            .put("expectedRevision", expectedRevision)
            .put("type", type)
        if (targetSlot != null) body.put("targetSlot", targetSlot)
        if (switchTo != null) body.put("switchTo", switchTo)
        return request("POST", "/v1/pvp/matches/$matchId/actions", token, body)
    }

    suspend fun heartbeat(token: String, matchId: String): JSONObject {
        require(matchId.matches(Regex("^[A-Za-z0-9-]{16,64}$"))) { "Identificador de partida no válido." }
        return request("POST", "/v1/pvp/matches/$matchId/heartbeat", token)
    }

    suspend fun reconnect(token: String, matchId: String): JSONObject {
        require(matchId.matches(Regex("^[A-Za-z0-9-]{16,64}$"))) { "Identificador de partida no válido." }
        return request("POST", "/v1/pvp/matches/$matchId/reconnect", token)
    }

    private fun credentials(username: String, password: String) =
        JSONObject().put("username", username).put("password", password)

    private fun queueState(json: JSONObject) = QueueState(
        status = json.getString("status"),
        ticketId = json.optString("ticketId").takeIf { it.isNotBlank() },
        matchId = json.optString("matchId").takeIf { it.isNotBlank() }
    )
}
