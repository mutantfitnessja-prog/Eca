package com.hecate.pet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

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
    var response by remember { mutableStateOf<JSONObject?>(null) }
    var message by remember { mutableStateOf("Configura el servidor y accede con tu cuenta.") }
    var busy by remember { mutableStateOf(false) }
    var authenticated by remember { mutableStateOf(client.isAuthenticated()) }
    var queueState by remember { mutableStateOf("SIN CONECTAR") }

    fun runRequest(block: suspend () -> JSONObject) {
        if (busy) return
        scope.launch {
            busy = true
            try {
                response = block()
                message = "Conexión PvP actualizada."
                response?.optString("matchId")?.takeIf { it.isNotBlank() }?.let { matchId = it }
                response?.optJSONObject("match")?.optString("matchId")?.takeIf { it.isNotBlank() }?.let { matchId = it }
                response?.optString("status")?.takeIf { it.isNotBlank() }?.let { queueState = it }
            } catch (error: Exception) {
                message = error.message ?: "No se pudo completar la operación."
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(authenticated, matchId) {
        if (authenticated && matchId.isNotBlank()) {
            while (true) {
                try {
                    val heartbeat = client.heartbeat(matchId)
                    response = heartbeat.optJSONObject("match") ?: heartbeat
                    queueState = heartbeat.optString("status", queueState)
                    if (queueState != "ACTIVE") break
                    delay(20_000)
                } catch (_: Exception) {
                    message = "Conexión interrumpida. Puedes reanudar la partida al recuperar la red."
                    delay(20_000)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("ARENA ONLINE · JUGADORES REALES", color = accentColor, fontSize = 11.sp)
        Text("El servidor valida turnos, resultados, rating y recompensas. Necesitas conexión a internet o un servidor local.", color = mutedColor, fontSize = 10.sp)
        OutlinedTextField(
            value = baseUrl, onValueChange = { baseUrl = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("URL del servidor PvP") },
            placeholder = { Text("https://tu-servidor") }
        )
        OutlinedTextField(
            value = username, onValueChange = { username = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Usuario") }
        )
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            label = { Text("Contraseña") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy && username.isNotBlank() && password.length >= 10, onClick = {
                runRequest {
                    client.configureBaseUrl(baseUrl)
                    val result = client.login(username.trim(), password)
                    authenticated = client.isAuthenticated()
                    result
                }
            }, modifier = Modifier.weight(1f)) { Text("Iniciar sesión") }
            OutlinedButton(enabled = !busy && username.isNotBlank() && password.length >= 10, onClick = {
                runRequest {
                    client.configureBaseUrl(baseUrl)
                    client.register(username.trim(), password)
                }
            }, modifier = Modifier.weight(1f)) { Text("Crear cuenta") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy && authenticated && selectedCreatureIds.size == 3, onClick = {
                runRequest { client.setTeam(selectedCreatureIds) }
            }, modifier = Modifier.weight(1f)) { Text("Guardar equipo 3v3") }
            Button(enabled = !busy && authenticated, onClick = {
                runRequest { client.joinQueue() }
            }, modifier = Modifier.weight(1f)) { Text("Buscar rival") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled = !busy && authenticated, onClick = {
                runRequest { client.queueStatus() }
            }, modifier = Modifier.weight(1f)) { Text("Actualizar cola") }
            OutlinedButton(enabled = !busy && authenticated && matchId.isNotBlank(), onClick = {
                runRequest { client.reconnect(matchId) }
            }, modifier = Modifier.weight(1f)) { Text("Reconectar") }
        }
        if (matchId.isNotBlank()) {
            Text("PARTIDA: $matchId", color = accentColor, fontSize = 9.sp)
            OutlinedButton(enabled = !busy && authenticated, onClick = {
                runRequest {
                    client.submitAction(matchId, UUID.randomUUID().toString(),
                        response?.optInt("revision", 0) ?: 0, "SURRENDER")
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Rendirse") }
        }
        Text("Estado: $queueState", color = textColor, fontSize = 12.sp)
        Text(message, color = mutedColor, fontSize = 10.sp)
        if (!authenticated) Text("Sesión no iniciada", color = mutedColor, fontSize = 9.sp)
        else Text("Sesión autenticada · heartbeat activo durante la partida", color = accentColor, fontSize = 9.sp)
    }
}
