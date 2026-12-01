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
import com.hecate.pet.domain.Progression
import com.hecate.pet.domain.StarterCatalog

private val Night = Color(0xFF100B18)
private val Violet = Color(0xFF8B5CF6)
private val Gold = Color(0xFFD6B36A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HecatePetApp() }
    }
}

@Composable
fun HecatePetApp() {
    var level by remember { mutableIntStateOf(1) }
    var experience by remember { mutableIntStateOf(0) }
    val nextLevel = Progression.experienceRequiredForNextLevel(level)

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Night) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("HÉCATE PET", color = Gold, fontSize = 30.sp)
                    Text("El archipiélago despierta", color = Color.White, fontSize = 18.sp)
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF21172E))) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tu vínculo", color = Gold, fontSize = 20.sp)
                            Text("Nivel $level / ${Progression.MAX_LEVEL}", color = Color.White)
                            Text(if (nextLevel == null) "Nivel máximo alcanzado" else "Experiencia: $experience / $nextLevel", color = Color.LightGray)
                            Button(onClick = {
                                val updated = Progression.addExperience(
                                    com.hecate.pet.domain.PlayerProgress(level = level, experience = experience),
                                    100
                                )
                                level = updated.level
                                experience = updated.experience
                            }) { Text("Obtener 100 de experiencia (prueba)") }
                        }
                    }
                }
                item { Text("Criaturas iniciales", color = Gold, fontSize = 21.sp) }
                items(StarterCatalog.creatures.filter { it.evolutionId != null }) { creature ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF21172E)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(creature.name, color = Color.White, fontSize = 17.sp)
                            Text("${creature.element} · ${creature.rarity} · Poder ${creature.basePower}", color = Color.LightGray)
                            Text("Evoluciona a ${creature.evolutionId} · nivel ${creature.evolutionLevel} · ${creature.evolutionPvpPoints} puntos PvP + ${creature.evolutionItem}", color = Violet)
                        }
                    }
                }
                item { Text("Islas descubiertas", color = Gold, fontSize = 21.sp) }
                items(StarterCatalog.islands) { island ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF21172E))) {
                        Column(Modifier.padding(14.dp)) {
                            Text(island.name, color = Color.White, fontSize = 17.sp)
                            Text("Nivel recomendado: ${island.recommendedLevel}", color = Violet)
                            Text(island.description, color = Color.LightGray)
                        }
                    }
                }
                item {
                    Text("Combate PvP: sistema online aún en desarrollo. Esta versión muestra datos locales de prototipo.", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        }
    }
}
