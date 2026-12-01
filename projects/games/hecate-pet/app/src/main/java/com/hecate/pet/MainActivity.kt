package com.hecate.pet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Night
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("HÉCATE PET", color = Gold, fontSize = 30.sp)
                Text("Elige tu destino entre las islas", color = Color.White)
                Text("Nivel $level / 100", color = Violet, fontSize = 20.sp)
                Text("Tu vínculo comienza aquí.", color = Color.LightGray)
                Button(
                    onClick = { if (level < 100) level++ }
                ) { Text("Probar progreso") }
                Text(
                    "PvP: próximamente · Evoluciones: objetos + puntos PvP",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
            }
        }
    }
}
