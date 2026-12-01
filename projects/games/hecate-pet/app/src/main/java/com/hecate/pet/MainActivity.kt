package com.hecate.pet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hecate.pet.domain.InventoryRules
import com.hecate.pet.domain.PlayerProgress
import com.hecate.pet.domain.Progression
import com.hecate.pet.domain.StarterCatalog

private val Night = Color(0xFF100B18)
private val Violet = Color(0xFF8B5CF6)
private val Gold = Color(0xFFD6B36A)
private val Panel = Color(0xFF21172E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HecatePetApp() }
    }
}

@Composable
fun HecatePetApp() {
    var progress by remember { mutableStateOf(PlayerProgress()) }
    var ownedIds by remember {
        mutableStateOf(setOf("umbra-wolf", "moon-raven", "ash-kitten", "frost-lynx", "thorn-fawn", "storm-fox"))
    }
    val nextLevel = Progression.experienceRequiredForNextLevel(progress.level)
    val ownedCreatures = StarterCatalog.creatures.filter { it.id in ownedIds }
    val evolutionCandidates = ownedCreatures.filter { it.evolutionId != null }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Night) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("HÉCATE PET", color = Gold, fontSize = 30.sp)
                    Text("El archipiélago despierta", color = Color.White, fontSize = 18.sp)
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tu vínculo", color = Gold, fontSize = 20.sp)
                            Text("Nivel ${progress.level} / ${Progression.MAX_LEVEL}", color = Color.White)
                            Text(
                                if (nextLevel == null) "Nivel máximo alcanzado"
                                else "Experiencia: ${progress.experience} / $nextLevel",
                                color = Color.LightGray
                            )
                            Text("Puntos PvP: ${progress.pvpPoints}", color = Violet)
                            Button(onClick = {
                                progress = Progression.addExperience(progress, 150)
                            }) { Text("Probar +150 experiencia") }
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Mochila", color = Gold, fontSize = 20.sp)
                            Text("Materiales para evolucionar", color = Color.LightGray)
                            val itemCounts = progress.inventory
                            if (itemCounts.isEmpty()) {
                                Text("Todavía no tienes materiales.", color = Color.LightGray)
                            } else {
                                itemCounts.forEach { (item, count) ->
                                    Text("${item.replace('-', ' ')}: $count", color = Color.White)
                                }
                            }
                            Button(onClick = {
                                progress = InventoryRules.grantTestBundle(progress)
                            }) { Text("Reclamar lote de prueba (+materiales y 100 PvP)") }
                            Text("Recompensa simulada: solo para probar el prototipo.", color = Color.LightGray, fontSize = 11.sp)
                        }
                    }
                }
                item { Text("Tus criaturas", color = Gold, fontSize = 21.sp) }
                items(ownedCreatures, key = { it.id }) { creature ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(creature.name, color = Color.White, fontSize = 17.sp)
                            Text("${creature.element} · ${creature.rarity} · Poder ${creature.basePower}", color = Color.LightGray)
                            if (creature.evolutionId != null) {
                                val target = StarterCatalog.creatures.firstOrNull { it.id == creature.evolutionId }
                                val itemCount = creature.evolutionItem?.let { progress.inventory[it] ?: 0 } ?: 0
                                Text(
                                    "Requisitos: nivel ${creature.evolutionLevel}, ${creature.evolutionPvpPoints} puntos PvP y ${creature.evolutionItem}",
                                    color = Violet
                                )
                                Text("Material disponible: $itemCount", color = Color.LightGray)
                                if (target != null) {
                                    Button(
                                        onClick = {
                                            val updated = InventoryRules.evolve(progress, creature, target)
                                            if (updated != null) {
                                                progress = updated
                                                ownedIds = ownedIds - creature.id + target.id
                                            }
                                        },
                                        enabled = target != null && progress.canEvolve(creature, target)
                                    ) { Text("Evolucionar a ${target.name}") }
                                }
                            } else {
                                Text("Forma evolucionada", color = Gold)
                            }
                        }
                    }
                }
                item { Text("Islas", color = Gold, fontSize = 21.sp) }
                items(StarterCatalog.islands, key = { it.id }) { island ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(island.name, color = Color.White, fontSize = 17.sp)
                            Text("Nivel recomendado: ${island.recommendedLevel}", color = Violet)
                            Text(island.description, color = Color.LightGray)
                        }
                    }
                }
                item {
                    Text(
                        "PvP online y guardado en la nube siguen pendientes. El inventario y las evoluciones de esta versión son locales y de prueba.",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
