package com.hecate.pet

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.height
import com.hecate.pet.domain.StarterCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
import kotlin.random.Random

private fun pvpRetryDelayMillis(attempt: Int): Long {
    val exponent = attempt.coerceIn(0, 5)
    val backoff = (1_000L shl exponent).coerceAtMost(30_000L)
    return backoff + Random.nextLong(0L, 1_000L)
}

@Composable
internal fun PvpOnlinePanel(
    client: PvpApiClient,
    selectedCreatureIds: List<String>,
    accentColor: Color,
    textColor: Color,
    mutedColor: Color
) {
    val scope = rememberCoroutineScope()
    var baseUrl by remember { mutableStateOf(client.configuredBaseUrl()) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var matchId by remember { mutableStateOf("") }
    var matchSnapshot by remember { mutableStateOf<JSONObject?>(null) }
    var leaderboardSnapshot by remember { mutableStateOf<JSONObject?>(null) }
    var leaderboardOffset by remember { mutableStateOf(0) }
    var leaderboardHasMore by remember { mutableStateOf(false) }
    var profileSnapshot by remember { mutableStateOf<JSONObject?>(null) }
    var message by remember { mutableStateOf("Configura el servidor y accede con tu cuenta.") }
    var busy by remember { mutableStateOf(false) }
    var authenticated by remember { mutableStateOf(client.isAuthenticated()) }
    var queueState by remember { mutableStateOf("SIN CONECTAR") }
    var connectionLatencyMs by remember { mutableStateOf<Long?>(null) }
    var connectionStatus by remember { mutableStateOf("SIN MEDIR") }
    var playerId by remember { mutableStateOf("") }
    var pendingActionId by remember { mutableStateOf<String?>(null) }
    var combatEffect by remember { mutableStateOf("") }
    var combatEffectColor by remember { mutableStateOf(Color(0xFFFFC56B)) }
    var showSurrenderConfirmation by remember { mutableStateOf(false) }

    LaunchedEffect(queueState, matchId) {
        // Never leave a stale confirmation open after the server closes or changes the match.
        if (queueState != "ACTIVE" || matchId.isBlank()) {
            showSurrenderConfirmation = false
        }
    }

    fun markConnectionSuccess(startedAtNanos: Long) {
        connectionLatencyMs = ((System.nanoTime() - startedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        connectionStatus = "CONECTADO"
    }

    fun runRequest(block: suspend () -> JSONObject) {
        if (busy) return
        scope.launch {
            busy = true
            val startedAtNanos = System.nanoTime()
            try {
                val result = block()
                markConnectionSuccess(startedAtNanos)
                message = "Operación completada."
                result.optString("matchId").takeIf { it.isNotBlank() }?.let { matchId = it }
                result.optString("status").takeIf { it.isNotBlank() }?.let { queueState = it }
                result.optJSONObject("state")?.let { matchSnapshot = it }
                result.optJSONObject("match")?.let { matchSnapshot = it }
                if (result.has("entries")) {
                    leaderboardSnapshot = result
                    leaderboardOffset = result.optInt("offset", 0)
                    leaderboardHasMore = result.optBoolean("hasMore", false)
                }
                if (result.has("rating") && result.has("rank")) profileSnapshot = result
            } catch (error: Exception) {
                connectionStatus = "SIN CONEXIÓN"
                connectionLatencyMs = null
                if (error is PvpApiException && error.statusCode == 401) {
                    client.signOut()
                    authenticated = false
                    matchId = ""
                    matchSnapshot = null
                    queueState = "SIN CONECTAR"
                    message = "La sesión ha caducado. Inicia sesión de nuevo."
                } else {
                    message = error.message ?: "No se pudo completar la operación."
                }
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(authenticated) {
        if (authenticated) {
            try {
                playerId = client.identity().optString("playerId")
                if (playerId.isNotBlank()) {
                    message = "Sesión verificada."
                    // Restore queue/match state when Android recreates the screen or process.
                    val queue = client.queueStatus()
                    queueState = queue.optString("status", "CANCELLED")
                    queue.optString("matchId").takeIf { it.isNotBlank() }?.let { matchId = it }
                }
            } catch (error: Exception) {
                if (error is PvpApiException && error.statusCode == 401) {
                    client.signOut()
                    authenticated = false
                    message = "La sesión ha caducado. Inicia sesión de nuevo."
                } else {
                    message = error.message ?: "No se pudo verificar la sesión."
                }
            }
        } else {
            playerId = ""
        }
    }

    LaunchedEffect(authenticated, queueState) {
        if (authenticated && queueState == "QUEUED") {
            var retryAttempt = 0
            while (queueState == "QUEUED") {
                delay(3_000)
                val startedAtNanos = System.nanoTime()
                try {
                    val status = client.queueStatus()
                    markConnectionSuccess(startedAtNanos)
                    retryAttempt = 0
                    val newStatus = status.optString("status", "QUEUED")
                    queueState = newStatus
                    status.optString("matchId").takeIf { it.isNotBlank() }?.let { matchId = it }
                } catch (error: Exception) {
                    connectionStatus = "RECONECTANDO"
                    connectionLatencyMs = null
                    retryAttempt++
                    message = error.message ?: "No se pudo actualizar la cola."
                    delay(pvpRetryDelayMillis(retryAttempt))
                }
            }
        }
    }

    LaunchedEffect(authenticated, matchId) {
        if (authenticated && matchId.isNotBlank()) {
            var heartbeatCounter = 0
            var retryAttempt = 0
            var reconnectOnNextSync = true
            while (true) {
                val startedAtNanos = System.nanoTime()
                try {
                    // A restored match may belong to a process that was closed while
                    // the player was offline. Re-register presence before normal polling.
                    val latest = if (reconnectOnNextSync) {
                        reconnectOnNextSync = false
                        val resumed = client.reconnect(matchId)
                        resumed.optJSONObject("match") ?: client.match(matchId)
                    } else {
                        client.match(matchId)
                    }
                    markConnectionSuccess(startedAtNanos)
                    retryAttempt = 0
                    matchSnapshot = latest
                    queueState = latest.optString("status", queueState)
                    if (queueState != "ACTIVE") break
                    heartbeatCounter++
                    if (heartbeatCounter >= 7) {
                        val heartbeat = client.heartbeat(matchId)
                        matchSnapshot = heartbeat.optJSONObject("match") ?: latest
                        queueState = heartbeat.optString("status", queueState)
                        heartbeatCounter = 0
                    }
                    delay(3_000)
                } catch (error: Exception) {
                    connectionStatus = "RECONECTANDO"
                    connectionLatencyMs = null
                    if (error is PvpApiException && error.statusCode == 401) {
                        client.signOut()
                        authenticated = false
                        message = "La sesión ha caducado. Inicia sesión de nuevo."
                        break
                    }
                    retryAttempt++
                    message = error.message ?: "Conexión interrumpida; intentando recuperar la partida."
                    delay(pvpRetryDelayMillis(retryAttempt))
                    try {
                        // Explicitly notify the server when this device returns after a
                        // transport interruption. The endpoint is idempotent presence
                        // metadata and returns the authoritative match snapshot.
                        val resumed = client.reconnect(matchId)
                        val resumedMatch = resumed.optJSONObject("match")
                        if (resumedMatch != null) {
                            matchSnapshot = resumedMatch
                            queueState = resumed.optString("status", resumedMatch.optString("status", queueState))
                        }
                        if (queueState != "ACTIVE") break
                        connectionStatus = "CONECTADO"
                        retryAttempt = 0
                        message = "Partida recuperada. Estado sincronizado con el servidor."
                    } catch (reconnectError: Exception) {
                        if (reconnectError is PvpApiException && reconnectError.statusCode == 401) {
                            client.signOut()
                            authenticated = false
                            message = "La sesión ha caducado. Inicia sesión de nuevo."
                            break
                        }
                        retryAttempt++
                        message = reconnectError.message ?: "No se pudo recuperar todavía; se volverá a intentar."
                    }
                }
            }
        }
    }

    val snapshot = matchSnapshot
    val teams = snapshot?.optJSONArray("teams")
    val ownTeam = if (teams != null && playerId.isNotBlank()) {
        (0 until teams.length()).map { teams.optJSONObject(it) }
            .firstOrNull { it?.optString("playerId") == playerId }
    } else null
    val rivalTeam = if (teams != null && playerId.isNotBlank()) {
        (0 until teams.length()).map { teams.optJSONObject(it) }
            .firstOrNull { it?.optString("playerId") != playerId }
    } else null
    val ownFighters = ownTeam?.optJSONArray("fighters")
    val rivalFighters = rivalTeam?.optJSONArray("fighters")
    val ownActive = ownTeam?.optInt("activeIndex", 0) ?: 0
    val rivalActive = rivalTeam?.optInt("activeIndex", 0) ?: 0
    val activeFighter = ownFighters?.optJSONObject(ownActive)
    val rivalActiveFighter = rivalFighters?.optJSONObject(rivalActive)
    val myTurn = snapshot != null &&
        snapshot.optString("status") == "ACTIVE" &&
        snapshot.optString("turnPlayerId") == playerId && playerId.isNotBlank()
    val revision = snapshot?.optInt("revision", 0) ?: 0

    fun sendAction(type: String, switchTo: Int? = null) {
        val id = matchId
        if (id.isBlank() || !myTurn || busy) return
        // Reuse the same UUID after a timeout so the server can deduplicate retries.
        val actionId = pendingActionId ?: UUID.randomUUID().toString().also { pendingActionId = it }
        scope.launch {
            busy = true
            try {
                val result = client.submitAction(
                    matchId = id,
                    actionId = actionId,
                    expectedRevision = revision,
                    type = type,
                    switchTo = switchTo
                )
                result.optJSONObject("state")?.let { matchSnapshot = it }
                result.optJSONObject("match")?.let { matchSnapshot = it }
                pendingActionId = null
                combatEffect = when (type) {
                    "BASIC_ATTACK" -> "⚔ IMPACTO CONFIRMADO"
                    "ELEMENTAL_SKILL" -> "✦ HABILIDAD ELEMENTAL"
                    "GUARD" -> "⬡ DEFENSA ACTIVADA"
                    "SWITCH" -> "↗ CAMBIO DE CRIATURA"
                    "SURRENDER" -> "RENDICIÓN CONFIRMADA"
                    else -> "ACCIÓN CONFIRMADA"
                }
                combatEffectColor = when (type) {
                    "BASIC_ATTACK" -> Color(0xFFFF7188)
                    "ELEMENTAL_SKILL" -> Color(0xFFC6A0FF)
                    "GUARD" -> Color(0xFF8FD9F4)
                    "SWITCH" -> Color(0xFF9AD9A7)
                    else -> accentColor
                }
                message = "Acción confirmada por el servidor."
                launch {
                    delay(1_250)
                    combatEffect = ""
                }
            } catch (error: Exception) {
                // A stale revision means the rival's turn or a reconnect advanced the server state.
                // Refresh the authoritative snapshot before allowing another action.
                if (error is PvpApiException && error.statusCode == 409) {
                    pendingActionId = null
                    try {
                        val fresh = client.match(id)
                        matchSnapshot = fresh
                        queueState = fresh.optString("status", queueState)
                        message = "Combate sincronizado: el servidor actualizó el turno."
                    } catch (refreshError: Exception) {
                        message = refreshError.message ?: "No se pudo sincronizar el combate."
                    }
                } else {
                    // Keep actionId for uncertain transport failures; discard it for definitive API rejection.
                    if (error is PvpApiException && error.statusCode in 400..499) {
                        pendingActionId = null
                    }
                    message = error.message ?: "No se pudo confirmar la acción; puedes reintentar."
                }
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF100B19), RoundedCornerShape(22.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(color = Color(0xFF21162F), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("ARENA DEL ECLIPSE", color = accentColor, fontSize = 10.sp, letterSpacing = 2.sp)
                Text("COMBATE 3 VS 3", color = textColor, fontSize = 21.sp)
                Text("JUGADORES REALES · CLASIFICATORIA ONLINE", color = mutedColor, fontSize = 9.sp)
            }
        }
        Text("El servidor valida daño, turnos, resultado, rating y recompensas.", color = mutedColor, fontSize = 10.sp)
        if (busy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = accentColor,
                trackColor = Color(0xFF30283A)
            )
        }
        OutlinedTextField(
            value = baseUrl, onValueChange = { baseUrl = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            shape = RoundedCornerShape(13.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = textColor, unfocusedTextColor = textColor,
                focusedBorderColor = accentColor, unfocusedBorderColor = Color(0xFF49375F),
                focusedLabelColor = accentColor, unfocusedLabelColor = mutedColor,
                cursorColor = accentColor
            ),
            label = { Text("URL del servidor PvP") },
            placeholder = { Text("https://tu-servidor") }
        )
        OutlinedButton(
            enabled = !busy && baseUrl.isNotBlank(),
            onClick = {
                scope.launch {
                    busy = true
                    val startedAtNanos = System.nanoTime()
                    try {
                        client.configureBaseUrl(baseUrl)
                        val ready = client.serverReadiness()
                        markConnectionSuccess(startedAtNanos)
                        message = "SERVIDOR LISTO · ${ready.optString("database", "BD OK")} · autenticación configurada."
                    } catch (error: Exception) {
                        connectionStatus = "ERROR"
                        message = error.message ?: "No se pudo comprobar el servidor."
                    } finally {
                        busy = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("⌁  COMPROBAR SERVIDOR PvP") }
        OutlinedTextField(
            value = username, onValueChange = { username = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            shape = RoundedCornerShape(13.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = textColor, unfocusedTextColor = textColor,
                focusedBorderColor = accentColor, unfocusedBorderColor = Color(0xFF49375F),
                focusedLabelColor = accentColor, unfocusedLabelColor = mutedColor,
                cursorColor = accentColor
            ),
            label = { Text("Usuario") }
        )
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            shape = RoundedCornerShape(13.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = textColor, unfocusedTextColor = textColor,
                focusedBorderColor = accentColor, unfocusedBorderColor = Color(0xFF49375F),
                focusedLabelColor = accentColor, unfocusedLabelColor = mutedColor,
                cursorColor = accentColor
            ),
            visualTransformation = PasswordVisualTransformation(),
            label = { Text("Contraseña") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy && username.isNotBlank() && password.length >= 10, onClick = {
                runRequest {
                    client.configureBaseUrl(baseUrl)
                    val result = client.login(username.trim(), password)
                    authenticated = client.isAuthenticated()
                    password = ""
                    result
                }
            }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Iniciar sesión") }
            OutlinedButton(enabled = !busy && username.isNotBlank() && password.length >= 10, onClick = {
                runRequest {
                    client.configureBaseUrl(baseUrl)
                    val created = client.register(username.trim(), password)
                    // Registration does not issue a token; authenticate the new account immediately.
                    val login = client.login(username.trim(), password)
                    authenticated = client.isAuthenticated()
                    password = ""
                    message = "Cuenta creada y sesión iniciada."
                    login.put("registeredPlayerId", created.optString("playerId"))
                    login
                }
            }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Crear cuenta") }
        }
        if (authenticated) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = Color(0xFF211B35),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "◉  CUENTA · ${username.ifBlank { "AUTENTICADA" }}",
                        Modifier.padding(10.dp),
                        color = accentColor,
                        fontSize = 9.sp,
                        letterSpacing = .8.sp
                    )
                }
                OutlinedButton(
                    enabled = !busy && queueState != "ACTIVE",
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                if (queueState == "QUEUED") client.cancelQueue()
                                client.signOut()
                                authenticated = false
                                matchId = ""
                                matchSnapshot = null
                                queueState = "SIN CONECTAR"
                                connectionStatus = "SIN MEDIR"
                                connectionLatencyMs = null
                                playerId = ""
                                pendingActionId = null
                                combatEffect = ""
                                message = "Sesión cerrada de forma segura."
                            } catch (error: Exception) {
                                message = error.message ?: "No se pudo cerrar la sesión."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) { Text(if (queueState == "ACTIVE") "Partida activa" else "Cerrar sesión") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy && selectedCreatureIds.size == 3, onClick = {
                    runRequest { client.setTeam(selectedCreatureIds) }
                }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Guardar equipo 3v3") }
                Button(enabled = !busy, onClick = {
                    runRequest { client.joinQueue() }
                }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Buscar rival") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = !busy, onClick = {
                    runRequest { client.queueStatus() }
                }, modifier = Modifier.weight(1f)) { Text("Actualizar cola") }
                OutlinedButton(enabled = !busy && queueState == "QUEUED", onClick = {
                    scope.launch {
                        busy = true
                        try {
                            client.cancelQueue()
                            queueState = "CANCELLED"
                            message = "Búsqueda cancelada."
                        } catch (error: Exception) {
                            message = error.message ?: "No se pudo cancelar la búsqueda."
                        } finally {
                            busy = false
                        }
                    }
                }, modifier = Modifier.weight(1f)) { Text("Cancelar búsqueda") }
                OutlinedButton(enabled = !busy && matchId.isNotBlank(), onClick = {
                    runRequest { client.reconnect(matchId) }
                }, modifier = Modifier.weight(1f)) { Text("Reconectar") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = if (queueState == "ACTIVE") Color(0xFF20352A) else Color(0xFF2A2038),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("ESTADO · $queueState", Modifier.padding(9.dp), color = textColor, fontSize = 9.sp)
            }
            val latency = connectionLatencyMs
            val connectionColor = when {
                connectionStatus == "CONECTADO" && latency != null && latency > 450L -> Color(0xFFFFC16B)
                connectionStatus == "CONECTADO" -> Color(0xFF9AD9A7)
                connectionStatus == "RECONECTANDO" -> Color(0xFFFFC16B)
                connectionStatus == "SIN CONEXIÓN" -> Color(0xFFFF7188)
                else -> mutedColor
            }
            Surface(
                color = connectionColor.copy(alpha = .13f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    connectionStatus + (latency?.let { " · ${it} ms" } ?: ""),
                    Modifier.padding(9.dp),
                    color = connectionColor,
                    fontSize = 9.sp
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                enabled = !busy,
                onClick = { runRequest { client.competitiveProfile() } },
                modifier = Modifier.weight(1f)
            ) { Text("Mi perfil") }
            OutlinedButton(
                enabled = !busy,
                onClick = {
                    leaderboardOffset = 0
                    runRequest { client.leaderboard(limit = 10, offset = 0) }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Clasificación") }
        }
        profileSnapshot?.let { profile ->
            Surface(
                color = Color(0xFF21162F),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("TU PERFIL COMPETITIVO", color = accentColor, fontSize = 10.sp)
                    Text(
                        "${profile.optString("username")}  ·  #${profile.optInt("rank")}",
                        color = textColor,
                        fontSize = 13.sp
                    )
                    Text(
                        "${profile.optInt("rating")} ELO  ·  ${profile.optInt("wins")} victorias  ·  ${profile.optInt("losses")} derrotas",
                        color = mutedColor,
                        fontSize = 10.sp
                    )
                }
            }
        }
        leaderboardSnapshot?.let { board ->
            val entries = board.optJSONArray("entries")
            Surface(
                color = Color(0xFF21162F),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text("CLASIFICACIÓN DEL ARCHIPIÉLAGO", color = accentColor, fontSize = 10.sp)
                    if (entries == null || entries.length() == 0) {
                        Text("Todavía no hay jugadores clasificados.", color = mutedColor, fontSize = 10.sp)
                    } else {
                        for (index in 0 until minOf(entries.length(), 10)) {
                            val entry = entries.optJSONObject(index) ?: continue
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "#${entry.optInt("rank")}  ${entry.optString("username")}",
                                    color = if (entry.optString("playerId") == playerId) accentColor else textColor,
                                    fontSize = 11.sp
                                )
                                Text(
                                    "${entry.optInt("rating")} ELO",
                                    color = accentColor,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            enabled = !busy && leaderboardOffset > 0,
                            onClick = {
                                val previous = (leaderboardOffset - 10).coerceAtLeast(0)
                                runRequest { client.leaderboard(limit = 10, offset = previous) }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Anterior") }
                        OutlinedButton(
                            enabled = !busy && leaderboardHasMore,
                            onClick = {
                                runRequest { client.leaderboard(limit = 10, offset = leaderboardOffset + 10) }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Siguiente") }
                    }
                    Text(
                        "Jugadores ${leaderboardOffset + 1}–${leaderboardOffset + (entries?.length() ?: 0)}",
                        color = mutedColor,
                        fontSize = 9.sp
                    )
                }
            }
        }
        if (queueState == "QUEUED") Text("Buscando otra persona conectada…", color = mutedColor, fontSize = 10.sp)

        if (matchId.isNotBlank()) {
            Text("PARTIDA · $matchId", color = accentColor, fontSize = 9.sp)
        }
        if (snapshot != null && teams != null && teams.length() == 2) {
            Text("RONDA ONLINE · revisión $revision", color = accentColor, fontSize = 10.sp)
            // Resumen calculado desde el snapshot autoritativo: no altera HP ni reglas del servidor.
            val ownHpTotal = if (ownFighters != null) (0 until ownFighters.length()).sumOf {
                ownFighters.optJSONObject(it)?.optInt("hp")?.coerceAtLeast(0) ?: 0
            } else 0
            val ownMaxHpTotal = if (ownFighters != null) (0 until ownFighters.length()).sumOf {
                ownFighters.optJSONObject(it)?.optInt("maxHp")?.coerceAtLeast(0) ?: 0
            } else 0
            val ownSurvivors = if (ownFighters != null) (0 until ownFighters.length()).count {
                (ownFighters.optJSONObject(it)?.optInt("hp") ?: 0) > 0
            } else 0
            val rivalHpTotal = if (rivalFighters != null) (0 until rivalFighters.length()).sumOf {
                rivalFighters.optJSONObject(it)?.optInt("hp")?.coerceAtLeast(0) ?: 0
            } else 0
            val rivalMaxHpTotal = if (rivalFighters != null) (0 until rivalFighters.length()).sumOf {
                rivalFighters.optJSONObject(it)?.optInt("maxHp")?.coerceAtLeast(0) ?: 0
            } else 0
            val rivalSurvivors = if (rivalFighters != null) (0 until rivalFighters.length()).count {
                (rivalFighters.optJSONObject(it)?.optInt("hp") ?: 0) > 0
            } else 0
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    Modifier.weight(1f).background(Color(0xFF211B35), RoundedCornerShape(12.dp)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("TU ESCUADRÓN", color = accentColor, fontSize = 8.sp, letterSpacing = 1.sp)
                    Text("$ownHpTotal / $ownMaxHpTotal HP", color = textColor, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { if (ownMaxHpTotal > 0) (ownHpTotal.toFloat() / ownMaxHpTotal).coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = Color(0xFF9AD9A7), trackColor = Color(0xFF49313D)
                    )
                    Text("$ownSurvivors / 3 en pie", color = mutedColor, fontSize = 9.sp)
                }
                Column(
                    Modifier.weight(1f).background(Color(0xFF321D2A), RoundedCornerShape(12.dp)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("ESCUADRÓN RIVAL", color = Color(0xFFFF8296), fontSize = 8.sp, letterSpacing = 1.sp)
                    Text("$rivalHpTotal / $rivalMaxHpTotal HP", color = textColor, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { if (rivalMaxHpTotal > 0) (rivalHpTotal.toFloat() / rivalMaxHpTotal).coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = Color(0xFFFF8296), trackColor = Color(0xFF49313D)
                    )
                    Text("$rivalSurvivors / 3 en pie", color = mutedColor, fontSize = 9.sp)
                }
            }
            val effectAlpha by animateFloatAsState(
                targetValue = if (combatEffect.isBlank()) 0f else 1f,
                animationSpec = tween(durationMillis = 180),
                label = "combat-effect-alpha"
            )
            if (combatEffect.isNotBlank()) {
                Surface(
                    color = combatEffectColor.copy(alpha = .13f * effectAlpha),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        combatEffect,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        color = combatEffectColor.copy(alpha = effectAlpha),
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp
                    )
                }
            }
            LiveCombatStage(
                ownCreature = StarterCatalog.creatures.firstOrNull { it.name.equals(activeFighter?.optString("name"), ignoreCase = true) },
                rivalCreature = StarterCatalog.creatures.firstOrNull { it.name.equals(rivalActiveFighter?.optString("name"), ignoreCase = true) },
                ownHp = activeFighter?.optInt("hp") ?: 0,
                ownMaxHp = (activeFighter?.optInt("maxHp") ?: 1).coerceAtLeast(1),
                rivalHp = rivalActiveFighter?.optInt("hp") ?: 0,
                rivalMaxHp = (rivalActiveFighter?.optInt("maxHp") ?: 1).coerceAtLeast(1),
                effect = combatEffect
            )
            if (queueState == "FINISHED") {
                val won = snapshot?.optString("winnerPlayerId") == playerId
                val settlement = snapshot?.optJSONObject("settlement")
                val ratingDelta = settlement?.optInt(if (won) "winnerRatingDelta" else "loserRatingDelta") ?: 0
                val points = settlement?.optInt(if (won) "winnerPoints" else "loserPoints") ?: 0
                MatchResultBanner(isVictory = won, ratingDelta = ratingDelta, points = points)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                val ownPortrait = StarterCatalog.creatures.firstOrNull {
                    it.name.equals(activeFighter?.optString("name"), ignoreCase = true)
                }
                val rivalPortrait = StarterCatalog.creatures.firstOrNull {
                    it.name.equals(rivalActiveFighter?.optString("name"), ignoreCase = true)
                }
                Surface(color = Color(0xFF211B35), shape = RoundedCornerShape(15.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("TU COMBATIENTE", color = accentColor, fontSize = 8.sp, letterSpacing = 1.1.sp)
                        if (ownPortrait != null) CreaturePortrait(ownPortrait, Modifier.fillMaxWidth().height(116.dp))
                        Text(activeFighter?.optString("name") ?: "—", color = textColor, fontSize = 12.sp)
                        val hp = activeFighter?.optInt("hp") ?: 0
                        val maxHp = (activeFighter?.optInt("maxHp") ?: 1).coerceAtLeast(1)
                        LinearProgressIndicator(
                            progress = { (hp.toFloat() / maxHp).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp),
                            color = when {
                                hp <= 0 -> Color(0xFF77717F)
                                hp.toFloat() / maxHp <= .25f -> Color(0xFFFF657A)
                                hp.toFloat() / maxHp <= .5f -> Color(0xFFFFC16B)
                                else -> Color(0xFF8FD9A8)
                            }, trackColor = Color(0xFF49313D)
                        )
                        Text("$hp / $maxHp HP", color = mutedColor, fontSize = 9.sp)
                    }
                }
                Surface(color = Color(0xFF321D2A), shape = RoundedCornerShape(15.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("RIVAL ACTIVO", color = Color(0xFFFF8296), fontSize = 8.sp, letterSpacing = 1.1.sp)
                        if (rivalPortrait != null) CreaturePortrait(rivalPortrait, Modifier.fillMaxWidth().height(116.dp))
                        Text(rivalActiveFighter?.optString("name") ?: "—", color = textColor, fontSize = 12.sp)
                        val hp = rivalActiveFighter?.optInt("hp") ?: 0
                        val maxHp = (rivalActiveFighter?.optInt("maxHp") ?: 1).coerceAtLeast(1)
                        LinearProgressIndicator(
                            progress = { (hp.toFloat() / maxHp).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp),
                            color = when {
                                hp <= 0 -> Color(0xFF77717F)
                                hp.toFloat() / maxHp <= .25f -> Color(0xFFFF657A)
                                hp.toFloat() / maxHp <= .5f -> Color(0xFFFFC16B)
                                else -> Color(0xFFFF8296)
                            }, trackColor = Color(0xFF49313D)
                        )
                        Text("$hp / $maxHp HP", color = mutedColor, fontSize = 9.sp)
                    }
                }
            }
            val turnBannerColor by animateColorAsState(
                targetValue = when {
                    queueState == "FINISHED" -> Color(0xFF253326)
                    myTurn -> Color(0xFF493018)
                    else -> Color(0xFF251E32)
                },
                animationSpec = tween(320),
                label = "pvp-turn-banner"
            )
            Surface(
                color = turnBannerColor,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)
                ) {
                    if (queueState == "ACTIVE") {
                        Box(
                            Modifier.size(8.dp).background(
                                if (myTurn) Color(0xFFFFD98A) else Color(0xFFB79ACF),
                                RoundedCornerShape(50)
                            )
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            when {
                                queueState == "FINISHED" -> "✦  COMBATE FINALIZADO"
                                myTurn -> "⚔  TU TURNO · ELIGE TU ACCIÓN"
                                else -> "◷  TURNO DEL RIVAL"
                            },
                            color = if (myTurn) Color(0xFFFFD98A) else textColor,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        if (queueState == "ACTIVE") {
                            Text(
                                if (myTurn) "Acciones disponibles sincronizadas" else "Esperando movimiento del oponente",
                                color = mutedColor,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
            Surface(color = Color(0xFF211B35), shape = RoundedCornerShape(9.dp), modifier = Modifier.fillMaxWidth()) {
                Text("TU ESCUADRÓN · 3 COMBATIENTES", Modifier.padding(9.dp), color = accentColor, fontSize = 9.sp, letterSpacing = 1.1.sp)
            }
            if (ownFighters != null) {
                for (index in 0 until ownFighters.length()) {
                    val fighter = ownFighters.optJSONObject(index) ?: continue
                    val activeMark = if (index == ownActive) "▶ " else "  "
                    FighterStatusRow(
                        name = activeMark + fighter.optString("name"),
                        hp = fighter.optInt("hp"),
                        maxHp = fighter.optInt("maxHp"),
                        detail = fighter.optString("element") +
                            if (fighter.optInt("hp") <= 0) " · DERROTADA" else "",
                        accentColor = accentColor,
                        textColor = textColor,
                        mutedColor = mutedColor
                    )
                }
            }
            Surface(color = Color(0xFF321D2A), shape = RoundedCornerShape(9.dp), modifier = Modifier.fillMaxWidth()) {
                Text("ESCUADRÓN RIVAL · 3 COMBATIENTES", Modifier.padding(9.dp), color = Color(0xFFFF8296), fontSize = 9.sp, letterSpacing = 1.1.sp)
            }
            if (rivalFighters != null) {
                for (index in 0 until rivalFighters.length()) {
                    val fighter = rivalFighters.optJSONObject(index) ?: continue
                    val activeMark = if (index == rivalActive) "▶ " else "  "
                    FighterStatusRow(
                        name = activeMark + fighter.optString("name"),
                        hp = fighter.optInt("hp"),
                        maxHp = fighter.optInt("maxHp"),
                        detail = "RIVAL",
                        accentColor = accentColor,
                        textColor = textColor,
                        mutedColor = mutedColor
                    )
                }
            }
            if (myTurn && queueState == "ACTIVE" && !busy) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { sendAction("BASIC_ATTACK") }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Ataque")
                    }
                    Button(
                        onClick = { sendAction("ELEMENTAL_SKILL") },
                        enabled = activeFighter?.optBoolean("skillUsed", false) != true,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Habilidad") }
                    OutlinedButton(onClick = { sendAction("GUARD") }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Defender")
                    }
                }
                if (ownFighters != null) {
                    for (index in 0 until ownFighters.length()) {
                        val fighter = ownFighters.optJSONObject(index) ?: continue
                        if (index != ownActive && fighter.optInt("hp") > 0) {
                            OutlinedButton(
                                onClick = { sendAction("SWITCH", index) },
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) { Text("Cambiar a ${fighter.optString("name")}") }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showSurrenderConfirmation = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Rendirse") }
            }
            if (queueState == "FINISHED") {
                val winner = snapshot.optString("winnerPlayerId")
                val settlement = snapshot.optJSONObject("settlement")
                Text(
                    if (winner == playerId) "VICTORIA · recompensas liquidadas por el servidor"
                    else "DERROTA · resultado registrado por el servidor",
                    color = accentColor,
                    fontSize = 11.sp
                )
                if (settlement != null) {
                    val won = winner == playerId
                    val ratingDelta = settlement.optInt(
                        if (won) "winnerRatingDelta" else "loserRatingDelta", 0
                    )
                    val points = settlement.optInt(
                        if (won) "winnerPoints" else "loserPoints", 0
                    )
                    Text(
                        "Rating " + (if (ratingDelta >= 0) "+" else "") + ratingDelta + " · +" + points + " puntos PvP",
                        color = textColor,
                        fontSize = 10.sp
                    )
                } else {
                    Text("Liquidación recibida; actualiza el perfil para consultar el rating.", color = mutedColor, fontSize = 9.sp)
                }
            }
        }
        Surface(color = Color(0xFF211B35), shape = RoundedCornerShape(11.dp), modifier = Modifier.fillMaxWidth()) {
            Text(message, Modifier.padding(11.dp), color = mutedColor, fontSize = 10.sp)
        }
        if (!authenticated) Text("Sesión no iniciada", color = mutedColor, fontSize = 9.sp)
        else {
            Text("Sesión autenticada · sincronización automática y heartbeat", color = accentColor, fontSize = 9.sp)
            OutlinedButton(enabled = !busy, onClick = {
                client.signOut()
                authenticated = false
                matchId = ""
                matchSnapshot = null
                queueState = "SIN CONECTAR"
                pendingActionId = null
                message = "Sesión cerrada."
            }, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
        }
    }
    if (showSurrenderConfirmation) {
        AlertDialog(
            onDismissRequest = { showSurrenderConfirmation = false },
            title = { Text("¿Abandonar el combate?") },
            text = {
                Text("La rendición contará como derrota y el servidor registrará el resultado de esta partida.")
            },
            confirmButton = {
                Button(onClick = {
                    showSurrenderConfirmation = false
                    sendAction("SURRENDER")
                }) { Text("Confirmar rendición") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSurrenderConfirmation = false }) {
                    Text("Seguir luchando")
                }
            },
            containerColor = Color(0xFF21182E),
            titleContentColor = textColor,
            textContentColor = mutedColor
        )
    }
}


@Composable
private fun FighterStatusRow(
    name: String,
    hp: Int,
    maxHp: Int,
    detail: String,
    accentColor: Color,
    textColor: Color,
    mutedColor: Color
) {
    val safeMax = maxHp.coerceAtLeast(1)
    val ratio = (hp.coerceIn(0, safeMax).toFloat() / safeMax).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "fighter_hp"
    )
    var previousHp by remember(name) { mutableStateOf(hp) }
    var hpDelta by remember(name) { mutableStateOf<Int?>(null) }
    LaunchedEffect(hp) {
        if (hp != previousHp) {
            hpDelta = hp - previousHp
            previousHp = hp
            delay(950)
            hpDelta = null
        }
    }
    val hpBarColor by animateColorAsState(
        targetValue = if (hp <= safeMax / 4) Color(0xFFE05A72) else accentColor,
        animationSpec = tween(durationMillis = 300),
        label = "fighter-hp-color"
    )
    val deltaScale by animateFloatAsState(
        targetValue = if (hpDelta == null) .85f else 1.12f,
        animationSpec = tween(durationMillis = 220),
        label = "fighter-hp-delta-scale"
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxWidth()
            .background(Color(0xFF1A1424), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, color = if (hp <= 0) mutedColor else textColor, fontSize = 10.sp)
                hpDelta?.let { delta ->
                    Text(
                        if (delta < 0) "−${-delta} HP" else "+$delta HP",
                        color = if (delta < 0) Color(0xFFFF7188) else Color(0xFF8FE0A8),
                        fontSize = 9.sp,
                        modifier = Modifier.graphicsLayer {
                            scaleX = deltaScale
                            scaleY = deltaScale
                        }
                    )
                }
            }
            Text("$hp/$maxHp HP", color = mutedColor, fontSize = 9.sp)
        }
        LinearProgressIndicator(
            progress = { animatedRatio },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = hpBarColor,
            trackColor = Color(0xFF30283A)
        )
        if (detail.isNotBlank()) Text(detail.uppercase(), color = mutedColor, fontSize = 8.sp, letterSpacing = .7.sp)
    }
}


@Composable
private fun LiveCombatStage(
    ownCreature: com.hecate.pet.domain.Creature?,
    rivalCreature: com.hecate.pet.domain.Creature?,
    ownHp: Int,
    ownMaxHp: Int,
    rivalHp: Int,
    rivalMaxHp: Int,
    effect: String
) {
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "arena-stage")
    val energy by pulse.animateFloat(
        initialValue = .35f,
        targetValue = .9f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "arena-energy"
    )
    var impact by remember { mutableStateOf(false) }
    val isAttack = effect.contains("IMPACTO", ignoreCase = true)
    val isElemental = effect.contains("ELEMENTAL", ignoreCase = true)
    val isGuard = effect.contains("DEFENSA", ignoreCase = true)
    val isSwitch = effect.contains("CAMBIO", ignoreCase = true)
    val actionTint = when {
        isAttack -> Color(0xFFFF7188)
        isElemental -> Color(0xFFC6A0FF)
        isGuard -> Color(0xFF8FD9F4)
        isSwitch -> Color(0xFF9AD9A7)
        else -> Color(0xFFFFD98A)
    }
    LaunchedEffect(effect) {
        if (effect.isNotBlank()) {
            impact = true
            delay(360)
            impact = false
        }
    }
    val impactScale by animateFloatAsState(
        targetValue = if (impact) 1.07f else 1f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "combat-impact-scale"
    )
    val flashAlpha by animateFloatAsState(
        targetValue = if (impact) .22f else 0f,
        animationSpec = tween(if (impact) 70 else 260),
        label = "combat-impact-flash"
    )
    val ownRatio = (ownHp.toFloat() / ownMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val rivalRatio = (rivalHp.toFloat() / rivalMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val ownHpColor = when {
        ownHp <= 0 -> Color(0xFF77717F)
        ownRatio <= .25f -> Color(0xFFFF657A)
        ownRatio <= .5f -> Color(0xFFFFC16B)
        else -> Color(0xFF8FD9A8)
    }
    val rivalHpColor = when {
        rivalHp <= 0 -> Color(0xFF77717F)
        rivalRatio <= .25f -> Color(0xFFFF657A)
        rivalRatio <= .5f -> Color(0xFFFFC16B)
        else -> Color(0xFFFF8296)
    }
    Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().height(238.dp)
                .background(Color(0xFF100B1C), RoundedCornerShape(20.dp))
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF35204D), Color(0xFF171126), Color(0xFF090812))))
                drawCircle(Color(0xFFB88CFF).copy(alpha = .09f * energy), w * .34f, Offset(w * .5f, h * .46f))
                drawCircle(Color(0xFFD8B66D).copy(alpha = .18f), w * .17f, Offset(w * .5f, h * .52f))
                val horizon = Path().apply {
                    moveTo(0f, h * .68f)
                    quadraticTo(w * .5f, h * .53f, w, h * .68f)
                    lineTo(w, h); lineTo(0f, h); close()
                }
                drawPath(horizon, Color(0xFF171326))
                for (i in 0..10) {
                    val x = w * (i / 10f)
                    drawLine(Color(0xFFB68CFF).copy(alpha = .12f), Offset(x, h * .68f), Offset(w * .5f + (x - w * .5f) * .22f, h), 1.2f)
                }
                drawLine(Color(0xFFD8B66D).copy(alpha = .5f), Offset(w * .5f, h * .56f), Offset(w * .5f, h * .94f), 1.5f)
                drawCircle(Color(0xFF9B70F5).copy(alpha = .28f * energy), w * .06f, Offset(w * .5f, h * .66f))
                for (i in 0..18) {
                    val x = ((i * 67 + 19) % 997) / 997f * w
                    val y = ((i * 41 + 7) % 503) / 503f * h * .55f
                    drawCircle(Color(0xFFE9D9FF).copy(alpha = .25f + .35f * energy), if (i % 4 == 0) 2.2f else 1.1f, Offset(x, y))
                }
                if (impact) {
                    val center = Offset(w * .5f, h * .57f)
                    when {
                        isGuard -> {
                            drawCircle(Color(0xFF8FD9F4).copy(alpha = .78f), w * .21f, center,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6.dp.toPx()))
                            drawArc(Color(0xFFBDEEFF).copy(alpha = .72f), 205f, 130f, false,
                                Offset(w * .5f - w * .23f, h * .57f - w * .23f),
                                androidx.compose.ui.geometry.Size(w * .46f, w * .46f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx()))
                        }
                        isElemental -> {
                            drawCircle(Color(0xFFC6A0FF).copy(alpha = .68f), w * .24f, center,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 7.dp.toPx()))
                            drawCircle(Color(0xFF8B5CF6).copy(alpha = .24f), w * .16f, center)
                            for (i in 0..7) {
                                val angle = i * (Math.PI.toFloat() / 4f)
                                drawLine(Color(0xFFE6D5FF).copy(alpha = .8f),
                                    Offset(center.x + kotlin.math.cos(angle) * w * .18f, center.y + kotlin.math.sin(angle) * w * .18f),
                                    Offset(center.x + kotlin.math.cos(angle) * w * .25f, center.y + kotlin.math.sin(angle) * w * .25f),
                                    strokeWidth = 2.dp.toPx())
                            }
                        }
                        isSwitch -> {
                            drawCircle(Color(0xFF9AD9A7).copy(alpha = .7f), w * .22f, center,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5.dp.toPx()))
                            drawCircle(Color(0xFF9AD9A7).copy(alpha = .2f), w * .15f, center)
                        }
                        else -> {
                            drawCircle(Color(0xFFFF7188).copy(alpha = .78f), w * .19f, center,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5.dp.toPx()))
                            drawCircle(Color.White.copy(alpha = .32f), w * .11f, center)
                            drawLine(Color(0xFFFFD98A), Offset(center.x - w * .12f, center.y - h * .1f),
                                Offset(center.x + w * .12f, center.y + h * .1f), 3.dp.toPx())
                        }
                    }
                }
            }
            if (ownCreature != null) {
                CreaturePortrait(
                    ownCreature,
                    Modifier.size(150.dp).align(Alignment.BottomStart).padding(start = 9.dp, bottom = 5.dp)
                        .graphicsLayer {
                            alpha = if (ownHp <= 0) .32f else 1f
                            scaleX = if (isSwitch && impact) .94f else impactScale
                            scaleY = if (isGuard && impact) 1.04f else impactScale
                            translationX = when {
                                impact && isAttack -> 18f
                                impact && isElemental -> 7f
                                impact && isSwitch -> -13f
                                else -> 0f
                            }
                            translationY = if (impact && isGuard) -5f else 0f
                        }
                )
            }
            if (ownHp <= 0 && ownCreature != null) {
                Surface(
                    color = Color(0xE625172D),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 45.dp, bottom = 16.dp)
                ) {
                    Text("KO", color = Color(0xFFFF8296), fontSize = 12.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }
            if (rivalCreature != null) {
                CreaturePortrait(
                    rivalCreature,
                    Modifier.size(150.dp).align(Alignment.BottomEnd).graphicsLayer {
                        // El rival recibe el retroceso; los cambios y la guardia pertenecen al jugador local.
                        alpha = if (rivalHp <= 0) .32f else 1f
                        scaleX = -impactScale
                        scaleY = impactScale
                        translationX = when {
                            impact && isAttack -> 22f
                            impact && isElemental -> 13f
                            else -> 0f
                        }
                        translationY = 0f
                    }.padding(start = 9.dp, bottom = 5.dp)
                )
            }
            if (rivalHp <= 0 && rivalCreature != null) {
                Surface(
                    color = Color(0xE625172D),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 45.dp, bottom = 16.dp)
                ) {
                    Text("KO", color = Color(0xFFFF8296), fontSize = 12.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }
            Box(Modifier.fillMaxSize().background(actionTint.copy(alpha = flashAlpha * if (isGuard) .55f else 1f)))
            Surface(
                color = Color(0xCC120D1C),
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD8B66D).copy(alpha = .65f)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text("VS", color = Color(0xFFFFD98A), fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black, modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp))
            }
            Text("TU GUARDIÁN", color = Color(0xFFBFA6FF), fontSize = 8.sp, letterSpacing = 1.5.sp, modifier = Modifier.align(Alignment.TopStart).padding(12.dp))
            Text("RIVAL", color = Color(0xFFFF9BAA), fontSize = 8.sp, letterSpacing = 1.5.sp, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp))
            if (effect.isNotBlank()) {
                Surface(
                    color = Color(0xDD24172F),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 34.dp)
                ) {
                    Text(effect, color = Color(0xFFFFD98A), fontSize = 9.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(if (ownHp <= 0) "FUERA DE COMBATE" else "HP $ownHp / $ownMaxHp", color = ownHpColor, fontSize = 9.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                LinearProgressIndicator(progress = { ownRatio }, modifier = Modifier.fillMaxWidth().height(7.dp), color = ownHpColor, trackColor = Color(0xFF49313D))
            }
            Column(Modifier.weight(1f)) {
                Text(if (rivalHp <= 0) "FUERA DE COMBATE" else "HP $rivalHp / $rivalMaxHp", color = rivalHpColor, fontSize = 9.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                LinearProgressIndicator(progress = { rivalRatio }, modifier = Modifier.fillMaxWidth().height(7.dp), color = rivalHpColor, trackColor = Color(0xFF49313D))
            }
        }
    }
}

@Composable
private fun MatchResultBanner(isVictory: Boolean, ratingDelta: Int, points: Int) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "match-result")
    val glow by transition.animateFloat(
        initialValue = .22f,
        targetValue = .62f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "result-glow"
    )
    val gold = Color(0xFFFFD98A)
    val title = if (isVictory) "VICTORIA" else "DERROTA"
    val subtitle = if (isVictory) "La arena reconoce tu fuerza" else "La próxima batalla decidirá tu leyenda"
    Box(
        modifier = Modifier.fillMaxWidth().height(104.dp)
            .background(
                Brush.verticalGradient(
                    if (isVictory) listOf(Color(0xFF382A20), Color(0xFF191326))
                    else listOf(Color(0xFF351D2A), Color(0xFF191326))
                ),
                RoundedCornerShape(18.dp)
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(gold.copy(alpha = glow * .22f), size.minDimension * .43f, center)
            for (i in 0..15) {
                val angle = (i / 16f) * (2f * Math.PI.toFloat())
                val radius = size.minDimension * if (i % 2 == 0) .38f else .31f
                val point = Offset(
                    center.x + kotlin.math.cos(angle) * radius,
                    center.y + kotlin.math.sin(angle) * radius
                )
                drawCircle(gold.copy(alpha = glow), if (i % 3 == 0) 2.2f else 1.2f, point)
            }
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                if (isVictory) "✦  $title  ✦" else "☾  $title  ☾",
                color = if (isVictory) gold else Color(0xFFFF9BAA),
                fontSize = 20.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                letterSpacing = 2.sp
            )
            Text(subtitle, color = Color(0xFFE7DDF2), fontSize = 9.sp)
            Text(
                "RATING ${(if (ratingDelta >= 0) "+" else "") + ratingDelta}  ·  +$points PUNTOS PvP",
                color = Color(0xFFBFA6FF),
                fontSize = 9.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
        }
    }
}
