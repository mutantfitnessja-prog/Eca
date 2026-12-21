package com.hecate.pet

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** Decorative arena energy preview. It does not resolve or simulate a PvP turn. */
@Composable
internal fun ArenaCombatAura() {
    val transition = rememberInfiniteTransition(label = "arena-combat-aura")
    val pulse by transition.animateFloat(
        initialValue = .72f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1250, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "arena-aura-pulse"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f, targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(8500, easing = LinearEasing), RepeatMode.Restart),
        label = "arena-aura-rotation"
    )
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF211431), Color(0xFF100B19), Color(0xFF171020))), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text("NÚCLEO DE COMBATE", color = Color(0xFFD8B66D), fontSize = 9.sp, letterSpacing = 2.sp)
        Box(Modifier.fillMaxWidth().height(104.dp)) {
            Canvas(Modifier.fillMaxWidth().height(104.dp)) {
                val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                val base = size.minDimension * .27f
                drawCircle(Color(0xFF9B70F5).copy(alpha = .10f * pulse), base * 2.5f, center)
                drawCircle(Color(0xFFBFA6FF).copy(alpha = .12f * pulse), base * 1.8f, center)
                drawCircle(Color(0xFFD8B66D).copy(alpha = .75f), base * pulse, center, style = Stroke(1.5.dp.toPx()))
                drawCircle(Color(0xFF9B70F5).copy(alpha = .9f), base * .72f, center, style = Stroke(2.dp.toPx()))
                drawCircle(Color(0xFFBFA6FF).copy(alpha = .85f), base * .24f, center)
                for (i in 0 until 8) {
                    val angle = rotation + i * (6.28318f / 8f)
                    val inner = base * 1.15f
                    val outer = base * (1.45f + if (i % 2 == 0) .24f else 0f)
                    val start = androidx.compose.ui.geometry.Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner)
                    val end = androidx.compose.ui.geometry.Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer)
                    drawLine(Color(0xFFFFE8B0).copy(alpha = .35f + .45f * pulse.coerceIn(0f, 1f)), start, end,
                        strokeWidth = if (i % 2 == 0) 2.dp.toPx() else 1.dp.toPx())
                    drawCircle(Color(0xFFBFA6FF).copy(alpha = .72f), 2.dp.toPx(), end)
                }
                for (i in 0 until 3) {
                    val angle = rotation * -1.3f + i * 2.094f
                    val x = center.x + cos(angle) * base * 2.05f
                    val y = center.y + sin(angle) * base * 1.55f
                    drawLine(Color(0xFF9B70F5).copy(alpha = .72f * pulse.coerceIn(0f, 1f)),
                        androidx.compose.ui.geometry.Offset(x - 5.dp.toPx(), y - 3.dp.toPx()),
                        androidx.compose.ui.geometry.Offset(x + 5.dp.toPx(), y + 3.dp.toPx()), 2.dp.toPx())
                }
            }
        }
        Text("Resonancia visual · los turnos PvP siguen validados por el servidor", color = Color(0xFFB6AFC4), fontSize = 9.sp)
    }
}
