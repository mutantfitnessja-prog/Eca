package com.hecate.pet

import android.os.Bundle
import org.json.JSONObject
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hecate.pet.domain.BattleAction
import com.hecate.pet.domain.BattleEngine
import com.hecate.pet.domain.BattleSide
import com.hecate.pet.domain.BattleState
import com.hecate.pet.domain.Creature
import com.hecate.pet.domain.CreatureRecruitmentRules
import com.hecate.pet.domain.EvolutionRules
import com.hecate.pet.domain.CompetitiveSystems
import com.hecate.pet.domain.SkillCatalog
import com.hecate.pet.domain.InventoryRules
import com.hecate.pet.domain.IslandExpeditionRules
import com.hecate.pet.domain.IslandGuardianRules
import com.hecate.pet.domain.PlayerProgress
import com.hecate.pet.domain.Progression
import com.hecate.pet.domain.RivalAi
import com.hecate.pet.domain.StarterCatalog
import com.hecate.pet.domain.TeamSelection
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Void = Color(0xFF090710)
private val Night = Color(0xFF120D1C)
private val Panel = Color(0xFF1D1629)
private val Violet = Color(0xFF9B70F5)
private val VioletDeep = Color(0xFF58358F)
private val Gold = Color(0xFFD8B66D)
private val Ink = Color(0xFFF4EFFB)
private val Muted = Color(0xFFB6AFC4)
private val Edge = Color(0xFF49375F)

private data class PetTab(val label: String, val symbol: String)
private val petTabs = listOf(
    PetTab("Inicio", "⌂"), PetTab("Bestiario", "✧"),
    PetTab("Islas", "◈"), PetTab("Arena", "⚔"), PetTab("Cartas", "▤"), PetTab("Misiones", "✦"), PetTab("Pase", "☾"), PetTab("Refugio", "⌘")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HecatePetApp() }
    }
}

@Composable
fun HecatePetApp() {
    var tab by remember { mutableStateOf("Inicio") }
    val context = LocalContext.current
    val loadedSave = remember { GameSaveStore.load(context) }
    var progress by remember { mutableStateOf(loadedSave.progress) }
    var ownedIds by remember { mutableStateOf(loadedSave.ownedCreatureIds) }
    var dailyTrainingClaimed by remember { mutableStateOf(GameSaveStore.hasClaimedDailyTraining(context)) }
    var dailyMissionClaimed by remember { mutableStateOf(GameSaveStore.hasClaimedDailyMission(context)) }
    var expeditionClaimed by remember {
        mutableStateOf(StarterCatalog.islands.associate { it.id to GameSaveStore.hasClaimedDailyExpedition(context, it.id) })
    }
    var expeditionMessage by remember { mutableStateOf<String?>(null) }
    var recruitmentMessage by remember { mutableStateOf<String?>(null) }
    var selectedGuardianId by remember { mutableStateOf<String?>(null) }
    var defeatedGuardians by remember { mutableStateOf(IslandGuardianRules.guardians.associate { it.id to GameSaveStore.hasDefeatedGuardian(context, it.id) }) }
    LaunchedEffect(progress, ownedIds) {
        GameSaveStore.save(context, progress, ownedIds)
    }
    val owned = StarterCatalog.creatures.filter { it.id in ownedIds }

    MaterialTheme {
        Scaffold(
            containerColor = Void,
            bottomBar = {
                NavigationBar(containerColor = Night) {
                    petTabs.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item.label,
                            onClick = { tab = item.label },
                            icon = { Text(item.symbol, color = if (tab == item.label) Gold else Muted, fontSize = 21.sp) },
                            label = { Text(item.label, fontSize = 9.sp, color = if (tab == item.label) Gold else Muted) }
                        )
                    }
                }
            }
        ) { padding ->
            when (tab) {
                "Inicio" -> HomePage(Modifier.padding(padding), progress, owned.size,
                    { tab = "Bestiario" }, { tab = "Arena" }, { tab = "Islas" }, { tab = "Cartas" },
                    dailyTrainingClaimed, dailyMissionClaimed, { tab = "Refugio" },
                    { updated -> progress = updated })
                "Bestiario" -> BestiaryPage(
                    Modifier.padding(padding), StarterCatalog.creatures, ownedIds, progress, recruitmentMessage,
                    onRecruit = { creature ->
                        val result = CreatureRecruitmentRules.recruit(
                            progress, ownedIds, creature,
                            CreatureRecruitmentRules.requiredLevelFor(creature)
                        )
                        if (result != null) {
                            progress = result.progress
                            ownedIds = result.ownedCreatureIds
                            recruitmentMessage = "${creature.name} se ha unido a tu refugio."
                        } else {
                            recruitmentMessage = "Aún necesitas más fragmentos o alcanzar el nivel requerido."
                        }
                    },
                    onEvolve = { creature, target ->
                        val result = EvolutionRules.evolve(progress, ownedIds, creature.id)
                            ?.takeIf { it.evolvedCreature.id == target.id }
                        if (result != null) {
                            progress = result.progress
                            ownedIds = result.ownedCreatureIds
                            recruitmentMessage = "${result.evolvedCreature.name} ha despertado."
                        }
                    }
                )
                "Islas" -> IslandsPage(
                    Modifier.padding(padding), progress.level, ownedIds.size, expeditionClaimed, expeditionMessage, defeatedGuardians,
                    onChallengeGuardian = { guardian -> selectedGuardianId = guardian.id; tab = "Guardianes" }
                ) { island ->
                    val result = IslandExpeditionRules.explore(island, progress.level, progress, ownedIds)
                    if (result == null) {
                        expeditionMessage = "No hay fragmentos disponibles en esta ruta o la mochila alcanzó el límite."
                    } else if (GameSaveStore.claimDailyExpedition(context, island.id, result.progress, ownedIds)) {
                        progress = result.progress
                        expeditionClaimed = expeditionClaimed + (island.id to true)
                        val creatureName = StarterCatalog.creatures.first { it.id == result.targetCreatureId }.name
                        val fragmentKey = com.hecate.pet.domain.CreatureRecruitmentRules.fragmentKey(result.targetCreatureId)
                        val totalFragments = result.progress.inventory[fragmentKey] ?: result.fragmentsGranted
                        expeditionMessage = "Expedición completada: +20 XP · +1 fragmento de $creatureName (total: $totalFragments)."
                    } else {
                        expeditionMessage = "Ya has explorado esta isla hoy."
                    }
                }
                "Arena" -> BattleArenaPage(Modifier.padding(padding), ownedIds)
                "Cartas" -> CardLibraryPage(Modifier.padding(padding)) { tab = "Duelo" }
                "Pase" -> BattlePassPage(Modifier.padding(padding))
                "Misiones" -> MissionsPage(Modifier.padding(padding))
                "Duelo" -> CardDuelPage(Modifier.padding(padding)) { tab = "Cartas" }
                "Guardianes" -> {
                    val guardian = IslandGuardianRules.guardians.firstOrNull { it.id == selectedGuardianId }
                    if (guardian != null) GuardianBattlePage(
                        Modifier.padding(padding), guardian, ownedIds, progress,
                        alreadyDefeated = defeatedGuardians[guardian.id] == true,
                        onVictory = { updated -> progress = updated; defeatedGuardians = defeatedGuardians + (guardian.id to true) },
                        onBack = { tab = "Islas" }
                    ) else tab = "Islas"
                }
                else -> ShelterPage(
                    Modifier.padding(padding),
                    progress,
                    dailyTrainingClaimed,
                    dailyMissionClaimed,
                    onCraftLunarAmulet = {
                        val crafted = InventoryRules.craftLunarAmulet(progress)
                        if (crafted != null) progress = crafted
                        crafted != null
                    },
                    onDailyMission = {
                        val withExperience = Progression.addExperience(progress, 35)
                        val rewarded = CompetitiveSystems.grantItem(withExperience, "semilla-ancestral", 1)
                        if (rewarded != null && GameSaveStore.claimDailyMission(context, rewarded, ownedIds)) {
                            progress = rewarded
                            dailyMissionClaimed = true
                        }
                    }
                ) {
                    val rewarded = Progression.addExperience(progress, 50)
                    if (GameSaveStore.claimDailyTraining(context, rewarded, ownedIds)) {
                        progress = rewarded
                        dailyTrainingClaimed = true
                    }
                }
            }
        }
    }
}

@Composable
private fun Page(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp, vertical = 20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(13.dp), content = content)
    }
}

@Composable
private fun LivingIslandScene(onTap: () -> Unit, onCrystalCollected: (PlayerProgress) -> Unit) {
    val context = LocalContext.current
    val horizontalLimit = with(LocalDensity.current) { 110.dp.toPx() }
    val verticalMin = with(LocalDensity.current) { (-55).dp.toPx() }
    val verticalMax = with(LocalDensity.current) { 150.dp.toPx() }
    var manualOffset by remember { mutableStateOf(0f) }
    var manualOffsetY by remember { mutableStateOf(0f) }
    var lunarCrystalCollected by remember { mutableStateOf(GameSaveStore.hasClaimedDailyCrystal(context)) }
    var lunarCrystalTotal by remember {
        mutableIntStateOf(GameSaveStore.load(context).progress.inventory["lunar-crystal"] ?: 0)
    }
    val motion = rememberInfiniteTransition(label = "island-life")
    val drift by motion.animateFloat(
        initialValue = -7f, targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pet-drift"
    )
    val pulse by motion.animateFloat(
        initialValue = 0.72f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "moon-pulse"
    )
    val wander by motion.animateFloat(
        initialValue = -13f, targetValue = 13f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pet-wander"
    )
    val step by motion.animateFloat(
        initialValue = 0f, targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(620, easing = LinearEasing), RepeatMode.Restart),
        label = "pet-steps"
    )
    Card(
        onClick = onTap,
        modifier = Modifier.fillMaxWidth().height(278.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Gold.copy(alpha = .7f)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF100B1C))
    ) {
        Box(Modifier.fillMaxSize()) {
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            manualOffset = (manualOffset + dragAmount.x).coerceIn(-size.width * .30f, size.width * .30f)
                            manualOffsetY = (manualOffsetY + dragAmount.y).coerceIn(-size.height * .08f, size.height * .27f)
                        }
                    }
                    .pointerInput(lunarCrystalCollected) {
                        detectTapGestures { tap ->
                            val crystalX = size.width * .715f
                            val crystalY = size.height * .72f
                            val hitRadius = 38.dp.toPx()
                            val dx = tap.x - crystalX
                            val dy = tap.y - crystalY
                            if (!lunarCrystalCollected && dx * dx + dy * dy <= hitRadius * hitRadius) {
                                val currentSave = GameSaveStore.load(context)
                                val updatedInventory = currentSave.progress.inventory.toMutableMap()
                                updatedInventory["lunar-crystal"] =
                                    ((updatedInventory["lunar-crystal"] ?: 0) + 1).coerceAtMost(9999)
                                val rewardedProgress = currentSave.progress.copy(inventory = updatedInventory)
                                if (GameSaveStore.claimDailyCrystal(context, rewardedProgress, currentSave.ownedCreatureIds)) {
                                    onCrystalCollected(rewardedProgress)
                                    lunarCrystalTotal = updatedInventory["lunar-crystal"] ?: lunarCrystalTotal
                                    lunarCrystalCollected = true
                                } else {
                                    lunarCrystalCollected = true
                                }
                            } else if (tap.y < size.height * .58f) {
                                onTap()
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF21143C), Color(0xFF100D24), Color(0xFF090710))))
                // Luna y halo
                drawCircle(Color(0xFFBFA6FF).copy(alpha = .08f * pulse), radius = 72.dp.toPx(), center = Offset(w * .78f, h * .25f))
                drawCircle(Color(0xFFFFE8B0), radius = 27.dp.toPx(), center = Offset(w * .78f, h * .25f))
                drawCircle(Color(0xFF21143C), radius = 25.dp.toPx(), center = Offset(w * .80f, h * .22f))
                // Estrellas y polvo mágico
                for (i in 0 until 34) {
                    val x = ((i * 73 + 29) % 997) / 997f * w
                    val y = ((i * 47 + 13) % 541) / 541f * h * .72f
                    val radius = if (i % 5 == 0) 2.2f else 1.1f
                    drawCircle(Color(0xFFE9D9FF).copy(alpha = .35f + .45f * pulse), radius, Offset(x, y))
                }
                // Islas suspendidas
                val island = Path().apply {
                    moveTo(w * .08f, h * .72f); lineTo(w * .22f, h * .62f)
                    lineTo(w * .77f, h * .62f); lineTo(w * .94f, h * .72f)
                    lineTo(w * .78f, h * .83f); lineTo(w * .63f, h * .96f)
                    lineTo(w * .34f, h * .91f); lineTo(w * .19f, h * .82f); close()
                }
                drawPath(island, Color(0xFF302044))
                drawLine(Color(0xFF9B70F5).copy(alpha = .8f), Offset(w * .22f, h * .64f), Offset(w * .78f, h * .64f), 3.dp.toPx())
                drawCircle(Color(0xFF8C63D8).copy(alpha = .55f), 5.dp.toPx(), Offset(w * .30f, h * .68f))
                drawCircle(Color(0xFFD8B66D).copy(alpha = .6f), 3.dp.toPx(), Offset(w * .72f, h * .69f))
                // Sendero luminoso en perspectiva sobre la superficie de la isla.
                val trail = Path().apply {
                    moveTo(w * .43f, h * .65f)
                    quadraticTo(w * .38f, h * .73f, w * .46f, h * .82f)
                    quadraticTo(w * .52f, h * .88f, w * .47f, h * .94f)
                }
                drawPath(trail, Color(0xFF9B70F5).copy(alpha = .32f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5.dp.toPx()))
                drawPath(trail, Color(0xFFFFE8B0).copy(alpha = .25f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
                // Árboles oscuros a distintas escalas para reforzar profundidad.
                fun tree(x: Float, y: Float, scale: Float) {
                    val trunk = Path().apply {
                        moveTo(x - 3.dp.toPx() * scale, y)
                        lineTo(x - 2.dp.toPx() * scale, y - 25.dp.toPx() * scale)
                        lineTo(x + 2.dp.toPx() * scale, y - 25.dp.toPx() * scale)
                        lineTo(x + 3.dp.toPx() * scale, y)
                        close()
                    }
                    drawPath(trunk, Color(0xFF17111F))
                    drawCircle(Color(0xFF302343), 13.dp.toPx() * scale, Offset(x, y - 31.dp.toPx() * scale))
                    drawCircle(Color(0xFF49315F).copy(alpha = .8f), 8.dp.toPx() * scale, Offset(x - 5.dp.toPx() * scale, y - 37.dp.toPx() * scale))
                }
                tree(w * .22f, h * .70f, .72f)
                tree(w * .79f, h * .71f, .88f)
                tree(w * .15f, h * .76f, .54f)
                // Rocas y cristales que marcan puntos de interés del escenario.
                drawOval(Color(0xFF17111F), topLeft = Offset(w * .31f, h * .72f), size = androidx.compose.ui.geometry.Size(19.dp.toPx(), 9.dp.toPx()))
                drawOval(Color(0xFF514064), topLeft = Offset(w * .32f, h * .71f), size = androidx.compose.ui.geometry.Size(15.dp.toPx(), 7.dp.toPx()))
                if (!lunarCrystalCollected) {
                    drawCircle(Color(0xFFBFA6FF).copy(alpha = .20f + .18f * pulse), 19.dp.toPx(), Offset(w * .715f, h * .72f))
                    val crystal = Path().apply {
                        moveTo(w * .69f, h * .73f); lineTo(w * .715f, h * .66f)
                        lineTo(w * .74f, h * .73f); lineTo(w * .72f, h * .78f); close()
                    }
                    drawPath(crystal, Color(0xFFBFA6FF).copy(alpha = .85f))
                    drawLine(Color(0xFFFFE8B0).copy(alpha = .7f), Offset(w * .715f, h * .67f), Offset(w * .715f, h * .75f), 1.dp.toPx())
                }
                // Criatura lunar: cuerpo, orejas, hocico y ojos
                val cx = w * .49f + wander.dp.toPx() + manualOffset
                val cy = h * .54f + drift.dp.toPx() + manualOffsetY
                val stride = kotlin.math.sin(step).toFloat() * 4.dp.toPx()
                // Sombra que acompaña el paseo y pequeñas huellas animadas.
                drawOval(Color(0xFF080610).copy(alpha = .42f), topLeft = Offset(cx - 29.dp.toPx(), cy + 34.dp.toPx()), size = androidx.compose.ui.geometry.Size(58.dp.toPx(), 9.dp.toPx()))
                drawOval(Color(0xFFBFA6FF).copy(alpha = .48f * pulse), topLeft = Offset(cx - 17.dp.toPx(), cy + 37.dp.toPx() + stride), size = androidx.compose.ui.geometry.Size(8.dp.toPx(), 3.dp.toPx()))
                drawOval(Color(0xFFFFE8B0).copy(alpha = .48f * pulse), topLeft = Offset(cx + 9.dp.toPx(), cy + 37.dp.toPx() - stride), size = androidx.compose.ui.geometry.Size(8.dp.toPx(), 3.dp.toPx()))
                drawCircle(Color(0xFF9B70F5).copy(alpha = .16f), 65.dp.toPx(), Offset(cx, cy + 7.dp.toPx()))
                val ears = Path().apply {
                    moveTo(cx - 34.dp.toPx(), cy - 15.dp.toPx())
                    lineTo(cx - 43.dp.toPx(), cy - 58.dp.toPx())
                    lineTo(cx - 10.dp.toPx(), cy - 37.dp.toPx())
                    lineTo(cx + 13.dp.toPx(), cy - 37.dp.toPx())
                    lineTo(cx + 43.dp.toPx(), cy - 58.dp.toPx())
                    lineTo(cx + 34.dp.toPx(), cy - 12.dp.toPx())
                    close()
                }
                drawPath(ears, Color(0xFF292039))
                drawCircle(Color(0xFF51406C), 39.dp.toPx(), Offset(cx, cy))
                drawCircle(Color(0xFF21172E), 31.dp.toPx(), Offset(cx, cy + 4.dp.toPx()))
                drawCircle(Color(0xFFD8B66D), 4.dp.toPx(), Offset(cx - 13.dp.toPx(), cy - 2.dp.toPx()))
                drawCircle(Color(0xFFD8B66D), 4.dp.toPx(), Offset(cx + 13.dp.toPx(), cy - 2.dp.toPx()))
                drawCircle(Color(0xFF090710), 2.dp.toPx(), Offset(cx - 13.dp.toPx(), cy - 2.dp.toPx()))
                drawCircle(Color(0xFF090710), 2.dp.toPx(), Offset(cx + 13.dp.toPx(), cy - 2.dp.toPx()))
                drawCircle(Color(0xFFBFA6FF), 3.dp.toPx(), Offset(cx, cy + 13.dp.toPx()))
                // Motas de energía que orbitan suavemente alrededor de la criatura.
                for (i in 0 until 5) {
                    val angle = step + i * 1.2566f
                    val orbitX = cx + kotlin.math.cos(angle) * 53.dp.toPx()
                    val orbitY = cy + kotlin.math.sin(angle) * 35.dp.toPx()
                    drawCircle(Color(0xFFFFE8B0).copy(alpha = .38f + .35f * pulse), (2f + (i % 2)).dp.toPx(), Offset(orbitX, orbitY))
                }
            }
            val joystickRadius = with(LocalDensity.current) { 43.dp.toPx() }
            var joystickPosition by remember { mutableStateOf(Offset.Zero) }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 10.dp)
                    .size(112.dp)
                    .background(Color(0xCC160F25), CircleShape)
                    .border(BorderStroke(1.dp, Violet.copy(alpha = .8f)), CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { joystickPosition = Offset.Zero },
                            onDragCancel = { joystickPosition = Offset.Zero }
                        ) { change, dragAmount ->
                            change.consume()
                            val next = joystickPosition + dragAmount
                            val distance = kotlin.math.sqrt(next.x * next.x + next.y * next.y)
                            joystickPosition = if (distance > joystickRadius) {
                                Offset(next.x / distance * joystickRadius, next.y / distance * joystickRadius)
                            } else next
                            manualOffset = (manualOffset + dragAmount.x * 1.65f)
                                .coerceIn(-horizontalLimit, horizontalLimit)
                            manualOffsetY = (manualOffsetY + dragAmount.y * 1.65f)
                                .coerceIn(verticalMin, verticalMax)
                        }
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(Color(0xFF342448), radius = size.minDimension * .43f, center = center)
                    drawCircle(Gold.copy(alpha = .35f), radius = size.minDimension * .43f, center = center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                    drawCircle(Violet.copy(alpha = .35f), radius = size.minDimension * .27f, center = center)
                    drawCircle(Gold, radius = size.minDimension * .17f, center = center + joystickPosition)
                    drawCircle(Color.White.copy(alpha = .45f), radius = size.minDimension * .07f,
                        center = center + joystickPosition + Offset(-3.dp.toPx(), -3.dp.toPx()))
                }
            }
            Column(
                Modifier.align(Alignment.TopStart).padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("TU ISLA · SANTUARIO LUNAR", color = Gold, fontSize = 9.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                Text("Tu vínculo está despierto", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Surface(
                Modifier.align(Alignment.TopEnd).padding(12.dp),
                color = Color(0xCC160F25), shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, if (lunarCrystalCollected) Gold else Violet.copy(alpha = .65f))
            ) {
                Text(
                    if (lunarCrystalCollected) "✦ RECOGIDO HOY · TOTAL $lunarCrystalTotal" else "✧ CRISTAL DIARIO · TOTAL $lunarCrystalTotal",
                    Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    color = if (lunarCrystalCollected) Gold else Ink,
                    fontSize = 9.sp, fontWeight = FontWeight.Bold
                )
            }
            Surface(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                color = Color(0xCC160F25), shape = RoundedCornerShape(30.dp),
                border = BorderStroke(1.dp, Violet.copy(alpha = .65f))
            ) {
                Text("✦  JOYSTICK O ARRASTRA · TOCA EL CRISTAL  ✦", Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = Gold, fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HomePage(modifier: Modifier, progress: PlayerProgress, count: Int,
                     openBestiary: () -> Unit, openArena: () -> Unit, openIslands: () -> Unit, openCards: () -> Unit,
                     dailyTrainingClaimed: Boolean, dailyMissionClaimed: Boolean,
                     openShelter: () -> Unit, onCrystalCollected: (PlayerProgress) -> Unit) {
    val xpRequired = Progression.experienceRequiredForNextLevel(progress.level)
    val xpFraction = if (xpRequired == null) 1f else
        (progress.experience.toFloat() / xpRequired.coerceAtLeast(1)).coerceIn(0f, 1f)
    LazyColumn(
        modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("HÉCATE", color = Gold, fontSize = 12.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold)
                    Text("PET", color = Ink, fontSize = 31.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Black)
                }
                Surface(shape = CircleShape, color = Panel, border = BorderStroke(1.dp, Gold.copy(alpha = .6f))) {
                    Text("☾", color = Gold, fontSize = 26.sp, modifier = Modifier.padding(12.dp))
                }
            }
            Text("EL ARCHIPIÉLAGO DESPIERTA", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
        }
        item { LivingIslandScene(openBestiary, onCrystalCollected) }
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Gold.copy(alpha = .65f)),
                colors = CardDefaults.cardColors(containerColor = Panel)
            ) {
                Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF422657), Color(0xFF171020)))).padding(20.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("VÍNCULO LUNAR", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Text("Elige tu destino.", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("Las criaturas antiguas aguardan tu llamada.", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("NIVEL " + progress.level + " / 100     ✦     " + count + " CRIATURAS", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { xpFraction },
                            modifier = Modifier.fillMaxWidth().height(7.dp),
                            color = Gold, trackColor = Color(0xFF49375F)
                        )
                        Text(
                            if (xpRequired == null) "NIVEL MÁXIMO · EL VELO TE RECONOCE"
                            else "${progress.experience} / $xpRequired XP PARA EL SIGUIENTE NIVEL",
                            color = Muted, fontSize = 9.sp, letterSpacing = .7.sp
                        )
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("NIVEL", progress.level.toString(), Modifier.weight(1f))
                StatCard("PUNTOS PvP", progress.pvpPoints.toString(), Modifier.weight(1f))
                StatCard("CRIATURAS", count.toString(), Modifier.weight(1f))
            }
        }
        item {
            PanelCard {
                Text("RITUALES DIARIOS", color = Gold, fontSize = 10.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Entrenamiento de vínculo", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("Recompensa · 50 XP", color = Muted, fontSize = 9.sp)
                    }
                    Text(if (dailyTrainingClaimed) "✓ COMPLETADO" else "PENDIENTE",
                        color = if (dailyTrainingClaimed) Gold else Violet, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                Divider(color = Edge)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Rastros del Velo", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("Recompensa · 35 XP + semilla", color = Muted, fontSize = 9.sp)
                    }
                    Text(if (dailyMissionClaimed) "✓ COMPLETADA" else "PENDIENTE",
                        color = if (dailyMissionClaimed) Gold else Violet, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = openShelter) { Text("Abrir refugio y reclamar", color = Gold) }
            }
        }
        item { SectionLabel("TU MUNDO", "Explora y fortalece tu vínculo") }
        item { FeatureCard("✧", "Bestiario", "Tus criaturas, rarezas y evoluciones", openBestiary) }
        item { FeatureCard("◈", "Archipiélago", "Seis territorios por descubrir", openIslands) }
        item { FeatureCard("⚔", "Arena", "Duelo local 3 contra 3 · PvP online en desarrollo", openArena) }
        item { FeatureCard("▤", "Archivo de cartas", "40 cartas tácticas · 4 mazos iniciales", openCards) }
        item {
            PanelCard {
                Text("CRÓNICAS DEL VELO", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                Text("«Solo quien conoce el nombre de la noche puede despertar a sus guardianes.»", color = Ink, fontSize = 14.sp)
                Text("Fragmento del códice lunar", color = Muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun CreaturePortrait(creature: Creature, modifier: Modifier = Modifier) {
    val main = when (creature.element) {
        com.hecate.pet.domain.Element.SHADOW -> Color(0xFF625078)
        com.hecate.pet.domain.Element.MOON -> Color(0xFF9B9BCB)
        com.hecate.pet.domain.Element.FIRE -> Color(0xFFC45D42)
        com.hecate.pet.domain.Element.FROST -> Color(0xFF70B9D0)
        com.hecate.pet.domain.Element.NATURE -> Color(0xFF6E9A65)
        com.hecate.pet.domain.Element.STORM -> Color(0xFF9A83C9)
    }
    val glow = when (creature.element) {
        com.hecate.pet.domain.Element.FIRE -> Color(0xFFFFB45C)
        com.hecate.pet.domain.Element.FROST -> Color(0xFFC9F4FF)
        com.hecate.pet.domain.Element.NATURE -> Color(0xFFB9E88B)
        com.hecate.pet.domain.Element.STORM -> Color(0xFFE7D5FF)
        else -> Gold
    }
    val variant = creature.id.hashCode().let { kotlin.math.abs(it % 8) }
    val motion = rememberInfiniteTransition(label = "creature-motion")
    val bob by motion.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "creature-bob"
    )
    val sway by motion.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "creature-sway"
    )
    Canvas(modifier = modifier.graphicsLayer {
        translationY = bob.dp.toPx()
        rotationZ = sway
    }) {
        val w = size.width
        val h = size.height
        drawRoundRect(Color(0xFF21172E), size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .2f))
        drawCircle(main.copy(alpha = .18f), radius = w * .43f, center = Offset(w * .5f, h * .53f))
        // Siluetas distintas por familia: no todas las criaturas comparten el mismo cuerpo.
        val body = Path().apply {
            when (variant) {
                0 -> {
                    moveTo(w*.20f,h*.69f); quadraticTo(w*.12f,h*.43f,w*.43f,h*.43f)
                    quadraticTo(w*.82f,h*.32f,w*.84f,h*.67f); quadraticTo(w*.70f,h*.91f,w*.39f,h*.84f); close()
                }
                1 -> {
                    moveTo(w*.28f,h*.78f); quadraticTo(w*.17f,h*.51f,w*.42f,h*.39f)
                    lineTo(w*.47f,h*.28f); quadraticTo(w*.76f,h*.39f,w*.75f,h*.72f)
                    quadraticTo(w*.57f,h*.91f,w*.28f,h*.78f); close()
                }
                2 -> {
                    moveTo(w*.14f,h*.69f); quadraticTo(w*.26f,h*.39f,w*.57f,h*.48f)
                    lineTo(w*.82f,h*.62f); lineTo(w*.77f,h*.82f); lineTo(w*.63f,h*.78f)
                    lineTo(w*.59f,h*.91f); lineTo(w*.49f,h*.91f); lineTo(w*.46f,h*.76f)
                    lineTo(w*.27f,h*.84f); close()
                }
                3 -> {
                    moveTo(w*.22f,h*.67f); quadraticTo(w*.22f,h*.40f,w*.48f,h*.40f)
                    quadraticTo(w*.76f,h*.37f,w*.82f,h*.68f); lineTo(w*.70f,h*.86f)
                    lineTo(w*.35f,h*.86f); close()
                }
                4 -> {
                    moveTo(w*.18f,h*.70f); quadraticTo(w*.05f,h*.48f,w*.35f,h*.42f)
                    quadraticTo(w*.46f,h*.23f,w*.62f,h*.42f); quadraticTo(w*.94f,h*.47f,w*.82f,h*.73f)
                    quadraticTo(w*.66f,h*.92f,w*.34f,h*.86f); close()
                }
                5 -> {
                    moveTo(w*.24f,h*.76f); lineTo(w*.16f,h*.53f); lineTo(w*.34f,h*.46f)
                    lineTo(w*.39f,h*.28f); quadraticTo(w*.63f,h*.24f,w*.72f,h*.47f)
                    lineTo(w*.86f,h*.58f); lineTo(w*.72f,h*.83f); lineTo(w*.43f,h*.91f); close()
                }
                6 -> {
                    moveTo(w*.14f,h*.68f); quadraticTo(w*.12f,h*.39f,w*.40f,h*.43f)
                    lineTo(w*.51f,h*.18f); lineTo(w*.62f,h*.43f)
                    quadraticTo(w*.91f,h*.39f,w*.84f,h*.70f)
                    quadraticTo(w*.69f,h*.95f,w*.37f,h*.85f); close()
                }
                else -> {
                    moveTo(w*.20f,h*.64f); quadraticTo(w*.31f,h*.35f,w*.52f,h*.43f)
                    quadraticTo(w*.72f,h*.32f,w*.82f,h*.59f)
                    lineTo(w*.74f,h*.80f); quadraticTo(w*.48f,h*.96f,w*.26f,h*.82f); close()
                }
            }
        }
        drawPath(body, main)
        if (variant == 2 || variant == 3 || variant == 5 || variant == 7) {
            val leftWing = Path().apply {
                moveTo(w*.34f,h*.51f); quadraticTo(w*.02f,h*.25f,w*.10f,h*.65f)
                quadraticTo(w*.22f,h*.61f,w*.34f,h*.72f); close()
            }
            val rightWing = Path().apply {
                moveTo(w*.68f,h*.51f); quadraticTo(w*.98f,h*.22f,w*.91f,h*.65f)
                quadraticTo(w*.79f,h*.61f,w*.68f,h*.72f); close()
            }
            drawPath(leftWing, main.copy(alpha=.82f))
            drawPath(rightWing, main.copy(alpha=.82f))
        }
        if (variant == 1 || variant == 4) {
            val tail = Path().apply {
                moveTo(w*.25f,h*.68f); quadraticTo(w*.02f,h*.76f,w*.15f,h*.92f)
                quadraticTo(w*.18f,h*.79f,w*.34f,h*.79f); close()
            }
            drawPath(tail, main)
        }
        drawOval(main.copy(alpha=.96f), topLeft=Offset(w*.34f,h*.19f), size=Size(w*.39f,h*.39f))
        if (variant == 0 || variant == 6 || creature.element == com.hecate.pet.domain.Element.SHADOW) {
            val horns = Path().apply { moveTo(w*.38f,h*.30f); lineTo(w*.27f,h*.04f); lineTo(w*.48f,h*.22f); close()
                moveTo(w*.66f,h*.29f); lineTo(w*.79f,h*.04f); lineTo(w*.57f,h*.22f); close() }
            drawPath(horns, main)
        } else {
            val ears = Path().apply { moveTo(w*.39f,h*.30f); lineTo(w*.28f,h*.08f); lineTo(w*.47f,h*.22f); close()
                moveTo(w*.66f,h*.30f); lineTo(w*.77f,h*.08f); lineTo(w*.58f,h*.22f); close() }
            drawPath(ears, main)
        }
        if (creature.element == com.hecate.pet.domain.Element.MOON) {
            drawCircle(glow.copy(alpha=.85f), w*.10f, Offset(w*.77f,h*.25f), style=androidx.compose.ui.graphics.drawscope.Stroke(width=w*.035f))
        }
        if (creature.element == com.hecate.pet.domain.Element.FIRE) {
            val flame = Path().apply { moveTo(w*.19f,h*.62f); quadraticTo(w*.02f,h*.43f,w*.20f,h*.34f); quadraticTo(w*.16f,h*.51f,w*.31f,h*.53f); close() }
            drawPath(flame, glow)
        }
        if (creature.element == com.hecate.pet.domain.Element.FROST) {
            drawLine(glow,Offset(w*.12f,h*.34f),Offset(w*.27f,h*.51f),w*.045f)
            drawLine(glow,Offset(w*.12f,h*.34f),Offset(w*.08f,h*.16f),w*.035f)
        }
        if (creature.element == com.hecate.pet.domain.Element.NATURE) {
            drawOval(glow,Offset(w*.08f,h*.55f),Size(w*.20f,h*.09f))
            drawOval(glow,Offset(w*.74f,h*.57f),Size(w*.18f,h*.09f))
        }
        if (creature.element == com.hecate.pet.domain.Element.STORM) {
            val bolt = Path().apply { moveTo(w*.77f,h*.39f); lineTo(w*.66f,h*.57f); lineTo(w*.78f,h*.55f); lineTo(w*.68f,h*.75f) }
            drawPath(bolt,glow,style=androidx.compose.ui.graphics.drawscope.Stroke(width=w*.055f,cap=androidx.compose.ui.graphics.StrokeCap.Round))
        }
        val eyeSize = if (creature.rarity == "Legendaria") w*.048f else w*.035f
        drawCircle(glow, eyeSize*2.0f, Offset(w*.44f,h*.39f))
        drawCircle(glow, eyeSize*2.0f, Offset(w*.62f,h*.39f))
        drawCircle(Color(0xFFFFF3D0), eyeSize, Offset(w*.44f,h*.39f))
        drawCircle(Color(0xFFFFF3D0), eyeSize, Offset(w*.62f,h*.39f))
        if (creature.rarity == "Legendaria") {
            drawCircle(Gold.copy(alpha=.8f), w*.46f, Offset(w*.5f,h*.53f), style=androidx.compose.ui.graphics.drawscope.Stroke(width=w*.018f))
        }
        drawLine(Color(0xFF241629),Offset(w*.47f,h*.53f),Offset(w*.58f,h*.53f),w*.025f)
        drawCircle(Gold,w*.035f,Offset(w*.5f,h*.91f))
    }
}

@Composable
private fun BestiaryPage(
    modifier: Modifier,
    creatures: List<Creature>,
    ownedIds: Set<String>,
    progress: PlayerProgress,
    recruitmentMessage: String?,
    onRecruit: (Creature) -> Unit,
    onEvolve: (Creature, Creature) -> Unit
) {
    var searchText by remember { mutableStateOf("") }
    var ownershipFilter by remember { mutableStateOf("Todas") }
    var rarityFilter by remember { mutableStateOf("Todas") }
    var sortMode by remember { mutableStateOf("name") }
    val visibleCreatures = creatures.filter { creature ->
        val matchesSearch = searchText.isBlank() || creature.name.contains(searchText, true) ||
            creature.element.name.contains(searchText, true) || creature.rarity.contains(searchText, true)
        val isOwned = creature.id in ownedIds
        val matchesOwnership = ownershipFilter == "Todas" ||
            (ownershipFilter == "Vinculadas" && isOwned) || (ownershipFilter == "Por descubrir" && !isOwned)
        val matchesRarity = rarityFilter == "Todas" || creature.rarity == rarityFilter
        matchesSearch && matchesOwnership && matchesRarity
    }.let { list ->
        when (sortMode) {
            "power" -> list.sortedByDescending { it.basePower }
            "rarity" -> list.sortedByDescending {
                when (it.rarity) { "Legendaria" -> 4; "Épica" -> 3; "Rara" -> 2; else -> 1 }
            }
            else -> list.sortedBy { it.name.lowercase() }
        }
    }
    LazyColumn(
        modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionLabel("BESTIARIO", "Colecciona, descubre y evoluciona")
            Text("${ownedIds.size} / ${creatures.size} criaturas vinculadas", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(
                progress = { ownedIds.size.toFloat() / creatures.size.coerceAtLeast(1).toFloat() },
                modifier = Modifier.fillMaxWidth(), color = Gold, trackColor = Edge
            )
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StatCard("VINCULADAS", ownedIds.size.toString(), Modifier.weight(1f))
                StatCard("POR DESCUBRIR", (creatures.size - ownedIds.size).coerceAtLeast(0).toString(), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Común", "Rara", "Épica", "Legendaria").forEach { rarity ->
                    val total = creatures.count { it.rarity == rarity }
                    val owned = creatures.count { it.rarity == rarity && it.id in ownedIds }
                    Column(
                        Modifier.weight(1f).background(Panel, RoundedCornerShape(10.dp)).padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(rarity.uppercase(), color = Muted, fontSize = 8.sp, maxLines = 1)
                        Text("$owned/$total", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { if (total == 0) 0f else owned.toFloat() / total.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = Violet,
                            trackColor = Edge
                        )
                    }
                }
            }
            OutlinedTextField(
                value = searchText, onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Buscar criatura, elemento o rareza") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Ink, unfocusedTextColor = Ink,
                    focusedBorderColor = Gold, unfocusedBorderColor = Edge,
                    focusedLabelColor = Gold, unfocusedLabelColor = Muted, cursorColor = Gold
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Todas", "Vinculadas", "Por descubrir").forEach { filter ->
                    FilterChip(selected = ownershipFilter == filter, onClick = { ownershipFilter = filter }, label = { Text(filter, fontSize = 9.sp) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Todas", "Común", "Rara", "Épica", "Legendaria").forEach { filter ->
                    FilterChip(selected = rarityFilter == filter, onClick = { rarityFilter = filter }, label = { Text(filter, fontSize = 9.sp) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${visibleCreatures.size} RESULTADOS", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                TextButton(onClick = { sortMode = when (sortMode) { "name" -> "power"; "power" -> "rarity"; else -> "name" } }) {
                    Text(when (sortMode) { "power" -> "Orden: poder"; "rarity" -> "Orden: rareza"; else -> "Orden: nombre" }, color = Gold, fontSize = 10.sp)
                }
            }
            if (recruitmentMessage != null) Text(recruitmentMessage, color = Violet, fontSize = 11.sp)
        }
        if (visibleCreatures.isEmpty()) item {
            PanelCard {
                Text("NINGUNA CRIATURA ENCONTRADA", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Prueba otra búsqueda o restablece los filtros del bestiario.", color = Muted, fontSize = 11.sp)
                TextButton(onClick = { searchText = ""; ownershipFilter = "Todas"; rarityFilter = "Todas"; sortMode = "name" }) { Text("Restablecer filtros", color = Gold) }
            }
        }
        items(visibleCreatures, key = { it.id }) { creature ->
            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CreaturePortrait(creature = creature, modifier = Modifier.size(104.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(creature.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${creature.element} · ${creature.rarity}", color = rarityColor(creature.rarity), fontSize = 11.sp)
                        Text("Poder base ${creature.basePower}", color = Muted, fontSize = 11.sp)
                    }
                }
                val owned = creature.id in ownedIds
                if (owned) {
                    Text("✦ CRIATURA VINCULADA", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
                    if (creature.evolutionId != null) {
                        val target = StarterCatalog.creatures.firstOrNull { it.id == creature.evolutionId }
                        val material = creature.evolutionItem?.let { progress.inventory[it] ?: 0 } ?: 0
                        Text("EVOLUCIÓN · NIVEL ${creature.evolutionLevel}", color = Gold, fontSize = 10.sp, letterSpacing = 1.sp)
                        Text("${creature.evolutionPvpPoints} puntos PvP · ${material} materiales", color = Muted, fontSize = 11.sp)
                        if (target != null) {
                            Button(
                                onClick = { onEvolve(creature, target) },
                                enabled = progress.canEvolve(creature, target),
                                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                            ) { Text("Despertar ${target.name}") }
                        }
                    } else {
                        Text("FORMA DESPERTADA", color = Gold, fontSize = 10.sp, letterSpacing = 1.sp)
                    }
                } else {
                    val fragmentKey = CreatureRecruitmentRules.fragmentKey(creature.id)
                    val fragments = progress.inventory[fragmentKey] ?: 0
                    val cost = CreatureRecruitmentRules.fragmentCostFor(creature)
                    val requiredLevel = CreatureRecruitmentRules.requiredLevelFor(creature)
                    Text("POR DESCUBRIR", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                    Text("FRAGMENTOS · ${fragments}/${cost}", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                    LinearProgressIndicator(
                        progress = { (fragments.toFloat() / cost.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = rarityColor(creature.rarity),
                        trackColor = Edge
                    )
                    val levelReady = progress.level >= requiredLevel
                    val fragmentsReady = fragments >= cost
                    Text(
                        if (!levelReady) "DESBLOQUEO EN NIVEL $requiredLevel · TU NIVEL ${progress.level}"
                        else if (!fragmentsReady) "TE FALTAN ${cost - fragments} FRAGMENTOS"
                        else "LISTA PARA VINCULAR",
                        color = if (levelReady && fragmentsReady) Gold else Muted,
                        fontSize = 10.sp
                    )
                    Button(
                        onClick = { onRecruit(creature) },
                        enabled = fragmentsReady && levelReady,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                    ) { Text(if (fragmentsReady && levelReady) "Reclutar criatura" else "Continuar explorando") }
                }
            }
        }
    }
}

private fun rarityColor(rarity: String): Color = when (rarity) {
    "Común" -> Muted
    "Rara" -> Color(0xFF75B9FF)
    "Épica" -> Violet
    "Legendaria" -> Gold
    else -> Ink
}

@Composable
private fun IslandArtwork(islandId: String, modifier: Modifier = Modifier) {
    val palette = when (islandId) {
        "ashes" -> Triple(Color(0xFF3B1825), Color(0xFFFF8A45), Color(0xFF170D1A))
        "frost" -> Triple(Color(0xFF16334A), Color(0xFFBDEBFF), Color(0xFF101A2C))
        "eclipse" -> Triple(Color(0xFF26143D), Color(0xFFD8B66D), Color(0xFF100D21))
        "thunder" -> Triple(Color(0xFF24305B), Color(0xFFE9D9FF), Color(0xFF0D1021))
        "crown" -> Triple(Color(0xFF241A35), Color(0xFF80C58D), Color(0xFF0B1119))
        else -> Triple(Color(0xFF24183B), Color(0xFFB79AFF), Color(0xFF0C1420))
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(brush = Brush.verticalGradient(listOf(palette.first, palette.third)), size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
        for (i in 0 until 18) {
            val x = w * ((i * 37 % 97) / 100f)
            val y = h * ((i * 19 % 63) / 100f)
            drawCircle(Color.White.copy(alpha = .35f + (i % 3) * .12f), radius = (i % 3 + 1).dp.toPx(), center = Offset(x, y))
        }
        drawCircle(palette.second.copy(alpha = .85f), radius = h * .19f, center = Offset(w * .78f, h * .27f))
        val distant = Path().apply { moveTo(0f, h * .73f); quadraticTo(w * .23f, h * .48f, w * .46f, h * .70f); quadraticTo(w * .72f, h * .43f, w, h * .68f); lineTo(w, h); lineTo(0f, h); close() }
        drawPath(distant, palette.second.copy(alpha = .28f))
        val island = Path().apply { moveTo(w * .08f, h * .82f); quadraticTo(w * .28f, h * .52f, w * .50f, h * .70f); quadraticTo(w * .75f, h * .49f, w * .93f, h * .82f); lineTo(w * .84f, h * .96f); quadraticTo(w * .5f, h * 1.04f, w * .16f, h * .96f); close() }
        drawPath(island, Color(0xFF171522))
        drawPath(island, palette.second.copy(alpha = .36f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
        drawRoundRect(Color(0xFF090910), topLeft = Offset(w * .43f, h * .48f), size = Size(w * .12f, h * .27f))
        drawRoundRect(Color(0xFF090910), topLeft = Offset(w * .40f, h * .43f), size = Size(w * .18f, h * .07f))
        drawRoundRect(Color(0xFF090910), topLeft = Offset(w * .61f, h * .59f), size = Size(w * .035f, h * .18f))
        drawCircle(Color(0xFF090910), radius = h * .10f, center = Offset(w * .63f, h * .52f))
        drawCircle(palette.second.copy(alpha = .7f), radius = h * .018f, center = Offset(w * .49f, h * .55f))
    }
}
@Composable
private fun IslandsPage(
    modifier: Modifier,
    playerLevel: Int,
    ownedCreatureCount: Int,
    expeditionClaimed: Map<String, Boolean>,
    expeditionMessage: String?,
    defeatedGuardians: Map<String, Boolean>,
    onChallengeGuardian: (IslandGuardianRules.Guardian) -> Unit,
    onExpedition: (com.hecate.pet.domain.Island) -> Unit
) {
    LazyColumn(
        modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionLabel("ARCHIPIÉLAGO", "Seis dominios. Un destino.")
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StatCard("DESBLOQUEADAS", StarterCatalog.islands.count { playerLevel >= it.unlockLevel }.toString(), Modifier.weight(1f))
                StatCard("EXPEDICIONES", expeditionClaimed.values.count { it }.toString(), Modifier.weight(1f))
                StatCard("GUARDIANES", defeatedGuardians.values.count { it }.toString(), Modifier.weight(1f))
            }
            if (expeditionMessage != null) Text(expeditionMessage, color = Gold, fontSize = 11.sp)
        }
        items(StarterCatalog.islands, key = { it.id }) { island ->
            val unlocked = playerLevel >= island.unlockLevel
            PanelCard {
                IslandArtwork(island.id, Modifier.fillMaxWidth().height(116.dp))
                Text((if (unlocked) "◈  " else "🔒  ") + island.name.uppercase(),
                    color = if (unlocked) Gold else Muted, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(if (unlocked) "DESBLOQUEADA · NIVEL RECOMENDADO " + island.recommendedLevel
                    else "BLOQUEADA · SE DESBLOQUEA EN NIVEL " + island.unlockLevel,
                    color = if (unlocked) Violet else Gold, fontSize = 10.sp)
                Text(island.description, color = Muted, fontSize = 12.sp)
                val unlockProgress = if (island.unlockLevel <= 1) 1f else
                    (playerLevel.toFloat() / island.unlockLevel.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { unlockProgress },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = if (unlocked) Gold else Violet, trackColor = Edge
                )
                Text(
                    if (unlocked) "RANGO DE RUTA · RECOMENDADO NIVEL ${island.recommendedLevel}"
                    else "PROGRESO DE DESBLOQUEO · NIVEL $playerLevel / ${island.unlockLevel}",
                    color = Muted, fontSize = 9.sp
                )
                val guardian = IslandGuardianRules.guardians.firstOrNull { it.islandId == island.id }
                if (unlocked && guardian != null) {
                    Text("GUARDIÁN · " + guardian.name, color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Jefe · Nivel requerido " + guardian.requiredLevel + " · Reliquia única", color = Muted, fontSize = 10.sp)
                    Button(onClick = { onChallengeGuardian(guardian) },
                        enabled = playerLevel >= guardian.requiredLevel && ownedCreatureCount >= 3 && defeatedGuardians[guardian.id] != true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) {
                        Text(if (defeatedGuardians[guardian.id] == true) "Guardián derrotado" else if (ownedCreatureCount < 3) "Necesitas 3 criaturas vinculadas" else "Desafiar guardián")
                    }
                }
                if (unlocked) {
                    Button(
                        onClick = { onExpedition(island) },
                        enabled = expeditionClaimed[island.id] != true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                    ) {
                        Text(if (expeditionClaimed[island.id] == true) "Expedición completada hoy"
                            else "Explorar · +20 XP y 1 fragmento")
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleStage(battle: BattleState) {
    val pulse = rememberInfiniteTransition(label = "arena-pulse")
    val glow by pulse.animateFloat(
        initialValue = 0.18f, targetValue = 0.62f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "arena-glow"
    )
    val player = battle.challenger.active
    val rival = battle.rival.active
    val playerCreature = StarterCatalog.creatures.firstOrNull { it.id == player.creatureId }
    val rivalCreature = StarterCatalog.creatures.firstOrNull { it.id == rival.creatureId }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Violet.copy(alpha = .7f)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF100B1C))
    ) {
        Column(
            Modifier.fillMaxWidth().background(
                Brush.verticalGradient(listOf(Color(0xFF302047), Color(0xFF100B1C)))
            ).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TU GUARDIÁN", color = Gold, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                Text("RONDA " + battle.round, color = Muted, fontSize = 9.sp)
                Text("RIVAL", color = Color(0xFFE69BBA), fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(116.dp).background(Violet.copy(alpha = glow * .24f), CircleShape))
                    Box(Modifier.size(96.dp).background(Violet.copy(alpha = glow * .12f), CircleShape))
                    playerCreature?.let { CreaturePortrait(it, Modifier.size(104.dp)) }
                    if (battle.turn == BattleSide.CHALLENGER && battle.winner == null) {
                        Text("✦", Modifier.align(Alignment.TopEnd).padding(end = 12.dp), color = Gold.copy(alpha = glow + .3f), fontSize = 22.sp)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("⚡", color = Gold.copy(alpha = glow + .25f), fontSize = 19.sp)
                    Text("VS", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("✧", color = Violet.copy(alpha = glow + .25f), fontSize = 17.sp)
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(116.dp).background(Color(0xFFE06A9B).copy(alpha = glow * .22f), CircleShape))
                    Box(Modifier.size(96.dp).background(Color(0xFFE06A9B).copy(alpha = glow * .12f), CircleShape))
                    rivalCreature?.let { CreaturePortrait(it, Modifier.size(104.dp)) }
                    if (battle.turn == BattleSide.RIVAL && battle.winner == null) {
                        Text("✦", Modifier.align(Alignment.TopStart).padding(start = 12.dp), color = Color(0xFFFF9DBB).copy(alpha = glow + .3f), fontSize = 22.sp)
                    }
                }
            }
            Box(
                Modifier.fillMaxWidth().height(5.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Violet.copy(alpha = glow), Gold.copy(alpha = glow), Color.Transparent)), RoundedCornerShape(50))
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(player.name, color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    LinearProgressIndicator(progress = { player.hp.toFloat() / player.maxHp.toFloat() }, modifier = Modifier.fillMaxWidth().height(7.dp), color = Gold, trackColor = Edge)
                    Text(player.hp.toString() + "/" + player.maxHp + " HP", color = Muted, fontSize = 9.sp)
                    if (player.guard > 0 || player.skillUsed) {
                        Text((if (player.guard > 0) "⬡ GUARDIA " else "") + (if (player.skillUsed) "✧ HABILIDAD USADA" else ""),
                            color = Gold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(rival.name, color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    LinearProgressIndicator(progress = { rival.hp.toFloat() / rival.maxHp.toFloat() }, modifier = Modifier.fillMaxWidth().height(7.dp), color = Color(0xFFE69BBA), trackColor = Edge)
                    Text(rival.hp.toString() + "/" + rival.maxHp + " HP", color = Muted, fontSize = 9.sp)
                    if (rival.guard > 0 || rival.skillUsed) {
                        Text((if (rival.guard > 0) "⬡ GUARDIA " else "") + (if (rival.skillUsed) "✧ HABILIDAD USADA" else ""),
                            color = Color(0xFFE69BBA), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(
                if (battle.winner == BattleSide.CHALLENGER) "✦ VICTORIA · TU EQUIPO"
                else if (battle.winner == BattleSide.RIVAL) "EL RIVAL HA VENCIDO"
                else if (battle.turn == BattleSide.CHALLENGER) "TU TURNO · ELIGE UNA ACCIÓN"
                else "TURNO DEL RIVAL · PREPÁRATE",
                Modifier.fillMaxWidth(), color = Gold, fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun GuardianBattlePage(
    modifier: Modifier,
    guardian: IslandGuardianRules.Guardian,
    ownedIds: Set<String>,
    progress: PlayerProgress,
    alreadyDefeated: Boolean,
    onVictory: (PlayerProgress) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ownedCreatures = StarterCatalog.creatures.filter { it.id in ownedIds }
    var selectedIds by remember(guardian.id, ownedIds) {
        mutableStateOf(TeamSelection.initial(ownedCreatures.map { it.id }))
    }
    val selectedRoster = ownedCreatures.filter { it.id in selectedIds }
    var battle by remember(guardian.id, selectedIds) {
        mutableStateOf(BattleEngine.createGuardianMatch(selectedRoster, guardian))
    }
    var rewardMessage by remember(guardian.id) { mutableStateOf<String?>(null) }
    var rewardHandled by remember(guardian.id) { mutableStateOf(alreadyDefeated) }
    val team = battle.team(battle.turn)
    val active = team.active
    val skill = SkillCatalog.byElement.getValue(active.element)
    val switchOptions = team.fighters.indices.filter { it != team.activeIndex && !team.fighters[it].isKnockedOut }

    LaunchedEffect(battle.turn, battle.round, battle.winner) {
        if (battle.turn == BattleSide.RIVAL && battle.winner == null) {
            delay(700)
            battle = BattleEngine.act(battle, BattleSide.RIVAL, RivalAi.chooseAction(battle.rival))
        }
    }
    LaunchedEffect(battle.winner) {
        if (battle.winner == BattleSide.CHALLENGER && !rewardHandled) {
            rewardHandled = true
            val reward = IslandGuardianRules.rewardForVictory(guardian.id, progress.level, progress, true)
            if (reward != null && GameSaveStore.claimGuardianVictory(context, guardian.id, reward.progress)) {
                onVictory(reward.progress)
                rewardMessage = "Victoria: +" + guardian.rewardExperience + " XP y reliquia " + guardian.rewardItem.replace('-', ' ') + "."
            } else rewardMessage = "Victoria conseguida, pero la recompensa ya fue reclamada o no está disponible."
        }
    }
    fun perform(action: BattleAction, target: Int? = null) {
        if (battle.turn == BattleSide.CHALLENGER && battle.winner == null) {
            battle = BattleEngine.act(battle, BattleSide.CHALLENGER, action, target)
        }
    }
    LazyColumn(modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionLabel("GUARDIÁN DE ISLA", guardian.name)
            Text("Combate de jefe · Tu equipo 3 contra 1 · Nivel requerido " + guardian.requiredLevel, color = Muted, fontSize = 11.sp)
            if (alreadyDefeated) Text("Este guardián ya fue derrotado y su reliquia reclamada.", color = Gold, fontSize = 12.sp)
        }
        item {
            PanelCard {
                Text("TU FORMACIÓN · " + selectedIds.size + "/3", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                Text("Selecciona las tres criaturas para este guardián. Cambiar la formación reinicia el combate.", color = Muted, fontSize = 10.sp)
                ownedCreatures.forEach { creature ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = creature.id in selectedIds, onCheckedChange = { checked ->
                            selectedIds = TeamSelection.update(selectedIds, creature.id, checked, ownedCreatures.map { it.id })
                        })
                        Column {
                            Text(creature.name, color = Ink, fontSize = 12.sp)
                            Text(creature.element.name + " · " + creature.rarity, color = Muted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
        item { BattleStage(battle) }
        item {
            PanelCard {
                Text("ACCIONES", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                if (battle.winner == null && battle.turn == BattleSide.CHALLENGER) {
                    Button(onClick = { perform(BattleAction.BASIC_ATTACK) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) { Text("Ataque básico") }
                    Button(onClick = { perform(BattleAction.ELEMENTAL_SKILL) }, enabled = !active.skillUsed, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) { Text(if (active.skillUsed) skill.name + " · USADA" else skill.name) }
                    Text(skill.description, color = Muted, fontSize = 10.sp)
                    OutlinedButton(onClick = { perform(BattleAction.GUARD) }, modifier = Modifier.fillMaxWidth()) { Text("Defender", color = Gold) }
                    if (switchOptions.isNotEmpty()) {
                        Text("CAMBIAR CRIATURA", color = Gold, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                        switchOptions.forEach { index ->
                            val fighter = team.fighters[index]
                            OutlinedButton(
                                onClick = { perform(BattleAction.SWITCH, index) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${fighter.name} · ${fighter.hp}/${fighter.maxHp} HP", color = Gold)
                            }
                        }
                    }
                }
                if (rewardMessage != null) Text(rewardMessage!!, color = Gold, fontSize = 11.sp)
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Volver a las islas") }
            }
        }
        item {
            PanelCard {
                Text("REGISTRO DEL COMBATE", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                battle.log.asReversed().forEach { Text("· " + it, color = Muted, fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun BattleArenaPage(modifier: Modifier, ownedIds: Set<String>) {
    val context = LocalContext.current
    val pvpClient = remember { PvpApiClient(context) }
    val roster = StarterCatalog.creatures
    val ownedCreatures = roster.filter { it.id in ownedIds }
    var selectedIds by remember(ownedIds) { mutableStateOf(TeamSelection.initial(ownedCreatures.map { it.id })) }
    if (ownedCreatures.size < 3) {
        Page(modifier) {
            SectionLabel("ARENA", "Prepara tu primera formación")
            PanelCard {
                Text("Necesitas vincular al menos 3 criaturas para entrar en combate.", color = Ink, fontSize = 14.sp)
                Text("Ahora tienes " + ownedCreatures.size + "/3. Explora las islas, reúne fragmentos y recluta nuevas criaturas.", color = Muted, fontSize = 11.sp)
            }
        }
        return
    }
    val playerTeam = roster.filter { it.id in selectedIds }
    val rivalTeam = roster.filter { it.id !in selectedIds }.take(3)
    var battle by remember(selectedIds) { mutableStateOf(BattleEngine.createMatch(playerTeam, rivalTeam)) }
    val team = battle.team(battle.turn)
    val active = team.active
    val skill = SkillCatalog.byElement.getValue(active.element)
    val switchOptions = team.fighters.indices.filter { it != team.activeIndex && !team.fighters[it].isKnockedOut }

    LaunchedEffect(battle.turn, battle.round, battle.winner) {
        if (battle.turn == BattleSide.RIVAL && battle.winner == null) {
            delay(650)
            battle = BattleEngine.act(battle, BattleSide.RIVAL, RivalAi.chooseAction(battle.rival))
        }
    }
    fun perform(action: BattleAction, target: Int? = null) {
        if (battle.turn == BattleSide.CHALLENGER && battle.winner == null) {
            battle = BattleEngine.act(battle, BattleSide.CHALLENGER, action, target)
        }
    }
    LazyColumn(modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PanelCard {
                Text("FORMACIÓN · " + selectedIds.size + "/3", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                Text("Elige las tres criaturas que llevarás al duelo. Cambiar la formación inicia una nueva partida.", color = Muted, fontSize = 10.sp)
                ownedCreatures.forEach { creature ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = creature.id in selectedIds, onCheckedChange = { checked ->
                            selectedIds = TeamSelection.update(selectedIds, creature.id, checked, ownedCreatures.map { it.id })
                        })
                        Column {
                            Text(creature.name, color = Ink, fontSize = 12.sp)
                            Text(creature.element.name + " · " + creature.rarity, color = Muted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
        item {
            PanelCard {
                PvpOnlinePanel(
                    client = pvpClient,
                    selectedCreatureIds = selectedIds.toList(),
                    accentColor = Gold,
                    textColor = Ink,
                    mutedColor = Muted
                )
            }
        }
        item {
            SectionLabel("ENTRENAMIENTO TÉCNICO", "Combate local de pruebas")
            Text("Este simulador local solo sirve para comprobar las reglas. El modo competitivo oficial es Arena Online contra otra persona real.", color = Muted, fontSize = 11.sp)
        }
        item { BattleStage(battle) }
        item {
            PanelCard {
                Text("TU EQUIPO", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                battle.challenger.fighters.forEachIndexed { index, fighter ->
                    Text((if (battle.challenger.activeIndex == index) "▶ " else "   ") + fighter.name + " · " + fighter.hp + "/" + fighter.maxHp + (if (fighter.isKnockedOut) " · FUERA" else ""), color = if (fighter.isKnockedOut) Muted else Ink, fontSize = 11.sp)
                }
                Text("RIVAL LOCAL", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                battle.rival.fighters.forEachIndexed { index, fighter ->
                    Text((if (battle.rival.activeIndex == index) "▶ " else "   ") + fighter.name + " · " + fighter.hp + "/" + fighter.maxHp + (if (fighter.isKnockedOut) " · FUERA" else ""), color = if (fighter.isKnockedOut) Muted else Ink, fontSize = 11.sp)
                }
            }
        }
        if (battle.winner == null && battle.turn == BattleSide.CHALLENGER) {
            item {
                PanelCard {
                    Text("TUS ACCIONES", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                    Button(onClick = { perform(BattleAction.BASIC_ATTACK) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) { Text("Ataque básico") }
                    Button(onClick = { perform(BattleAction.ELEMENTAL_SKILL) }, enabled = !active.skillUsed, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) { Text(if (active.skillUsed) skill.name + " · USADA" else skill.name) }
                    Text(skill.description, color = Muted, fontSize = 10.sp)
                    OutlinedButton(onClick = { perform(BattleAction.GUARD) }, modifier = Modifier.fillMaxWidth()) { Text("Defender · reducir próximo daño", color = Gold) }
                    if (switchOptions.isNotEmpty()) {
                        Text("CAMBIAR CRIATURA", color = Gold, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                        switchOptions.forEach { index ->
                            val fighter = team.fighters[index]
                            OutlinedButton(
                                onClick = { perform(BattleAction.SWITCH, index) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${fighter.name} · ${fighter.hp}/${fighter.maxHp} HP", color = Gold)
                            }
                        }
                    }
                }
            }
        } else if (battle.winner != null) {
            item {
                Button(onClick = { battle = BattleEngine.createMatch(playerTeam, rivalTeam) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) { Text("Nueva partida de prueba") }
            }
        }
        item {
            PanelCard {
                Text("REGISTRO DEL DUELO", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                battle.log.asReversed().forEach { Text("· " + it, color = Muted, fontSize = 11.sp) }
            }
        }
        item {
            Text("La IA rival decide automáticamente entre habilidad elemental, ataque y defensa. Cada criatura conserva su habilidad de un solo uso. El PvP competitivo y sus recompensas requieren servidor.", color = Muted, fontSize = 9.sp)
        }
    }
}


private const val CardBattleDeckSize = 20

@Composable
private fun CardLibraryPage(modifier: Modifier, onStartPractice: () -> Unit) {
    val context = LocalContext.current
    val families = listOf(
        "Todas" to null,
        "Asalto" to com.hecate.pet.domain.CardFamily.ASSAULT,
        "Guardia" to com.hecate.pet.domain.CardFamily.GUARD,
        "Vínculo" to com.hecate.pet.domain.CardFamily.BOND,
        "Ritual" to com.hecate.pet.domain.CardFamily.RITUAL,
        "Reliquia" to com.hecate.pet.domain.CardFamily.RELIC
    )
    var selectedFamily by remember { mutableStateOf<com.hecate.pet.domain.CardFamily?>(null) }
    var selectedDeck by remember { mutableStateOf(GameSaveStore.loadSelectedDeck(context)) }
    var cardSearch by remember { mutableStateOf("") }
    var cardRarity by remember { mutableStateOf("Todas") }
    var cardSort by remember { mutableStateOf("cost") }
    var previewCard by remember { mutableStateOf<com.hecate.pet.domain.TacticalCard?>(null) }
    val deckNames = mapOf("agresion" to "Filo del Eclipse", "control" to "Dominio del Velo", "defensa" to "Bastión Lunar", "sinergia" to "Pacto Ancestral")
    val deck = com.hecate.pet.domain.CardCatalog.starterDecks[selectedDeck].orEmpty()
    val deckAnalysis = com.hecate.pet.domain.CardCollectionRules.analyzeDeck(deck)
    val cards = com.hecate.pet.domain.CardCatalog.all.filter { card ->
        (selectedFamily == null || card.family == selectedFamily) &&
            (cardRarity == "Todas" || card.rarity.name == cardRarity) &&
            (cardSearch.isBlank() || card.name.contains(cardSearch, true) ||
                card.description.contains(cardSearch, true) || card.effect.name.contains(cardSearch, true))
    }.let { filtered ->
        when (cardSort) {
            "name" -> filtered.sortedBy { it.name.lowercase() }
            "rarity" -> filtered.sortedWith(
                compareByDescending<com.hecate.pet.domain.TacticalCard> { it.rarity.ordinal }.thenBy { it.energyCost }
            )
            else -> filtered.sortedWith(
                compareBy<com.hecate.pet.domain.TacticalCard> { it.energyCost }.thenBy { it.name.lowercase() }
            )
        }
    }
    LazyColumn(
        modifier.fillMaxSize().background(Void).padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionLabel("ARCHIVO ARCANO", "Construye tu estrategia")
            val catalogSummary = com.hecate.pet.domain.CardCollectionRules.summarize(com.hecate.pet.domain.CardCatalog.all)
            val catalogErrors = com.hecate.pet.domain.CardCollectionRules.validateCatalog(com.hecate.pet.domain.CardCatalog.all)
            Text("${catalogSummary.total} cartas · ${catalogSummary.familyCount} disciplinas · ${com.hecate.pet.domain.CardCatalog.starterDecks.size} mazos de inicio", color = Muted, fontSize = 11.sp)
            Text(
                "Comunes ${catalogSummary.rarityCounts[com.hecate.pet.domain.CardRarity.COMMON] ?: 0} · Raras ${catalogSummary.rarityCounts[com.hecate.pet.domain.CardRarity.RARE] ?: 0} · Épicas ${catalogSummary.rarityCounts[com.hecate.pet.domain.CardRarity.EPIC] ?: 0} · Legendarias ${catalogSummary.legendaryCount}",
                color = Gold, fontSize = 9.sp
            )
            Text(
                if (catalogErrors.isEmpty()) "ARCHIVO ÍNTEGRO · ${catalogSummary.total} DEFINICIONES VÁLIDAS"
                else "ERROR EN ARCHIVO · ${catalogErrors.size} PROBLEMAS",
                color = if (catalogErrors.isEmpty()) Color(0xFF8FD7A6) else Color(0xFFFF8B8B),
                fontSize = 9.sp, fontWeight = FontWeight.Bold
            )
        }
        item {
            PanelCard {
                Text("MAZO EN VISTA", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Button(onClick = onStartPractice, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) { Text("Entrenar con este mazo") }
                Text(deckNames[selectedDeck] ?: "Mazo inicial", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    StatCard("CARTAS", deck.size.toString(), Modifier.weight(1f))
                    StatCard("ENERGÍA", "3–6", Modifier.weight(1f))
                    StatCard("LÍMITE", "20", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("agresion", "control", "defensa", "sinergia").forEach { id ->
                        FilterChip(
                            selected = selectedDeck == id,
                            onClick = { selectedDeck = id; GameSaveStore.saveSelectedDeck(context, id) },
                            label = { Text(when(id) { "agresion" -> "Asalto"; "control" -> "Control"; "defensa" -> "Defensa"; else -> "Vínculo" }, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = VioletDeep, selectedLabelColor = Ink)
                        )
                    }
                }
                Text(
                    if (com.hecate.pet.domain.CardBattleEngine.validateCompetitiveDeck(deck).isEmpty()) "✦ COMPOSICIÓN VÁLIDA · VISTA PREVIA"
                    else "MAZO NO VÁLIDO · REVISA SU COMPOSICIÓN",
                    color = if (com.hecate.pet.domain.CardBattleEngine.validateCompetitiveDeck(deck).isEmpty()) Gold else Color(0xFFFF8B8B),
                    fontSize = 9.sp, fontWeight = FontWeight.Bold
                )
                Text("COMPOSICIÓN DEL MAZO", color = Gold, fontSize = 9.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
                com.hecate.pet.domain.CardFamily.values().forEach { family ->
                    val count = deck.count { it.family == family }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(family.name, color = Muted, fontSize = 8.sp, modifier = Modifier.width(72.dp))
                        LinearProgressIndicator(
                            progress = { count.toFloat() / CardBattleDeckSize.toFloat() },
                            modifier = Modifier.weight(1f).height(5.dp),
                            color = Violet, trackColor = Edge
                        )
                        Text(count.toString(), color = Ink, fontSize = 9.sp)
                    }
                }
                Divider(color = Edge.copy(alpha = .8f))
                Text("ANÁLISIS TÁCTICO · ${deckAnalysis.balanceLabel}", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Coste medio ${String.format(java.util.Locale.ROOT, "%.1f", deckAnalysis.averageEnergyCost)} · " +
                        "${deckAnalysis.lowCostCards} baratas · ${deckAnalysis.mediumCostCards} medias · ${deckAnalysis.highCostCards} caras",
                    color = Muted, fontSize = 9.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatCard("DAÑO", deckAnalysis.damageCards.toString(), Modifier.weight(1f))
                    StatCard("DEFENSA", deckAnalysis.defenseCards.toString(), Modifier.weight(1f))
                    StatCard("APOYO", deckAnalysis.supportCards.toString(), Modifier.weight(1f))
                }
            }
        }
        item {
            OutlinedTextField(
                value = cardSearch, onValueChange = { cardSearch = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Buscar carta o efecto") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Ink, unfocusedTextColor = Ink,
                    focusedBorderColor = Gold, unfocusedBorderColor = Edge,
                    focusedLabelColor = Gold, unfocusedLabelColor = Muted, cursorColor = Gold
                )
            )
            Text("DISCIPLINAS", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                families.take(3).forEach { (name, family) ->
                    FilterChip(selected = selectedFamily == family, onClick = { selectedFamily = family }, label = { Text(name, fontSize = 9.sp) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                families.drop(3).forEach { (name, family) ->
                    FilterChip(selected = selectedFamily == family, onClick = { selectedFamily = family }, label = { Text(name, fontSize = 9.sp) })
                }
            }
            Text("RAREZA", color = Gold, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Todas", "COMMON", "RARE", "EPIC", "LEGENDARY").forEach { rarity ->
                    FilterChip(selected = cardRarity == rarity, onClick = { cardRarity = rarity }, label = {
                        Text(when(rarity) { "COMMON" -> "Común"; "RARE" -> "Rara"; "EPIC" -> "Épica"; "LEGENDARY" -> "Legendaria"; else -> "Todas" }, fontSize = 8.sp)
                    })
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${cards.size} CARTAS ENCONTRADAS · ${com.hecate.pet.domain.CardCatalog.all.size} EN EL ARCHIVO", color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
                TextButton(onClick = { cardSort = when (cardSort) { "cost" -> "rarity"; "rarity" -> "name"; else -> "cost" } }) {
                    Text(when (cardSort) { "rarity" -> "Rareza"; "name" -> "Nombre"; else -> "Coste" }, color = Gold, fontSize = 10.sp)
                }
            }
        }
        if (cards.isEmpty()) item {
            PanelCard {
                Text("NINGUNA CARTA ENCONTRADA", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Cambia el texto o la disciplina seleccionada para ver más cartas.", color = Muted, fontSize = 11.sp)
                TextButton(onClick = { cardSearch = ""; selectedFamily = null; cardRarity = "Todas"; cardSort = "cost" }) { Text("Restablecer archivo", color = Gold) }
            }
        }
        items(cards, key = { it.id }) { card ->
            val accent = when (card.family) {
                com.hecate.pet.domain.CardFamily.ASSAULT -> Color(0xFFC66A68)
                com.hecate.pet.domain.CardFamily.GUARD -> Color(0xFF76A6C8)
                com.hecate.pet.domain.CardFamily.BOND -> Color(0xFF75A987)
                com.hecate.pet.domain.CardFamily.RITUAL -> Color(0xFFAC83D6)
                com.hecate.pet.domain.CardFamily.RELIC -> Gold
            }
            val rarityAccent = when (card.rarity) {
                com.hecate.pet.domain.CardRarity.COMMON -> Muted
                com.hecate.pet.domain.CardRarity.RARE -> Color(0xFF75B9FF)
                com.hecate.pet.domain.CardRarity.EPIC -> Violet
                com.hecate.pet.domain.CardRarity.LEGENDARY -> Gold
            }
            Card(
                onClick = { previewCard = card },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(17.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = .65f)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF171221))
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(66.dp).background(Brush.verticalGradient(listOf(accent.copy(alpha = .42f), Color(0xFF100B1C))), RoundedCornerShape(12.dp)).border(1.dp, accent.copy(alpha = .7f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(card.energyCost.toString(), color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Black)
                            Text("ENERGÍA", color = Muted, fontSize = 7.sp, letterSpacing = 1.sp)
                        }
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(card.name, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(card.family.name, color = accent, fontSize = 8.sp, letterSpacing = .8.sp)
                        Text(card.rarity.name, color = rarityAccent, fontSize = 8.sp, letterSpacing = .8.sp, fontWeight = FontWeight.Bold)
                        Text(card.description, color = Muted, fontSize = 10.sp)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            when(card.effect) {
                                com.hecate.pet.domain.CardEffect.DAMAGE -> "⚔"
                                com.hecate.pet.domain.CardEffect.SHIELD -> "⬡"
                                com.hecate.pet.domain.CardEffect.HEAL -> "✚"
                                com.hecate.pet.domain.CardEffect.POISON -> "☠"
                                com.hecate.pet.domain.CardEffect.DRAW -> "▤"
                                com.hecate.pet.domain.CardEffect.ENERGY -> "✧"
                            }, color = accent, fontSize = 20.sp
                        )
                        Text(card.value.toString(), color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    previewCard?.let { card ->
        AlertDialog(
            onDismissRequest = { previewCard = null },
            containerColor = Night,
            titleContentColor = Gold,
            textContentColor = Ink,
            title = { Text(card.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(card.family.name + " · " + card.rarity.name, color = Violet, fontSize = 10.sp)
                    Text(card.description, color = Ink, fontSize = 13.sp)
                    Text("Coste: ${card.energyCost} de energía", color = Gold, fontSize = 11.sp)
                    Text("Efecto: ${card.effect.name} · Valor: ${card.value}", color = Muted, fontSize = 10.sp)
                    Text(
                        when {
                            card.requiresEnemyTarget -> "Objetivo: criatura rival"
                            card.requiresAllyTarget -> "Objetivo: criatura aliada"
                            else -> "Objetivo: efecto propio"
                        }, color = Muted, fontSize = 10.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewCard = null }) { Text("Cerrar", color = Gold) }
            }
        )
    }
}

@Composable
private fun CardDuelPage(modifier: Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    var battle by remember { mutableStateOf<com.hecate.pet.domain.CardBattleState?>(null) }
    var message by remember { mutableStateOf("Elige un mazo para comenzar.") }
    var battleLog by remember { mutableStateOf(listOf<String>()) }
    var deckId by remember { mutableStateOf(GameSaveStore.loadSelectedDeck(context)) }
    var selectedEnemyId by remember { mutableStateOf("practice-e1") }
    var selectedAllyId by remember { mutableStateOf("practice-a1") }
    val allies = listOf(
        com.hecate.pet.domain.CardUnit("practice-a1", "Loba lunar", 100),
        com.hecate.pet.domain.CardUnit("practice-a2", "Cuervo espectral", 90),
        com.hecate.pet.domain.CardUnit("practice-a3", "Guardián de obsidiana", 120)
    )
    val enemies = listOf(
        com.hecate.pet.domain.CardUnit("practice-e1", "Sombra errante", 100),
        com.hecate.pet.domain.CardUnit("practice-e2", "Acechador del velo", 90),
        com.hecate.pet.domain.CardUnit("practice-e3", "Bestia abisal", 120)
    )
    val deckDisplayNames = mapOf(
        "agresion" to "Filo del Eclipse",
        "control" to "Dominio del Velo",
        "defensa" to "Bastión Lunar",
        "sinergia" to "Pacto Ancestral"
    )
    val deckDescriptions = mapOf(
        "agresion" to "Presión ofensiva y daño directo.",
        "control" to "Veneno, control de ritmo y recursos.",
        "defensa" to "Escudos y resistencia prolongada.",
        "sinergia" to "Apoyo, robo y combinaciones."
    )
    Page(modifier) {
        SectionLabel("CAMPO DE PRÁCTICAS", "Duelo de cartas")
        Text("Entrenamiento local. No concede puntos PvP ni simula partidas online.", color = Muted, fontSize = 10.sp)
        if (battle == null) {
            PanelCard {
                Text("SELECCIONA TU MAZO", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                listOf("agresion", "control", "defensa", "sinergia").forEach { id ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = deckId == id, onClick = { deckId = id; GameSaveStore.saveSelectedDeck(context, id) })
                        Column(Modifier.weight(1f)) {
                            Text(deckDisplayNames[id] ?: id.uppercase(), color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(deckDescriptions[id] ?: "Mazo de inicio.", color = Muted, fontSize = 9.sp)
                        }
                        Text("20", color = Gold, fontSize = 10.sp)
                    }
                }
                Button(onClick = {
                    val selectedDeck = com.hecate.pet.domain.CardCatalog.starterDecks[deckId]
                    val started = selectedDeck?.let {
                        com.hecate.pet.domain.CardBattleEngine.startBattle(it, allies, enemies, shuffleSeed = System.nanoTime())
                    }
                    if (started == null) {
                        message = "No se pudo iniciar: revisa el mazo y los equipos."
                    } else {
                        battle = started
                        message = "Práctica iniciada. Tu turno."
                        battleLog = listOf("Comienza el duelo · mazo ${deckId.uppercase()}.")
                    }
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) { Text("Comenzar práctica") }
                if (message.startsWith("No se pudo")) {
                    Text(message, color = Color(0xFFFF9B9B), fontSize = 10.sp)
                }
            }
        } else {
            val state = battle!!
            PanelCard {
                Text("TURNO " + state.turn + " · ENERGÍA " + state.energy + "/" + state.maxEnergy, color = Gold, fontWeight = FontWeight.Bold)
                Text("TUS CRIATURAS", color = Gold, fontSize = 9.sp)
                state.allies.forEach { unit ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(unit.name, color = if (unit.health > 0) Ink else Muted, fontSize = 10.sp)
                            Text(if (unit.health > 0) "${unit.health}/${unit.maxHealth} PS" else "FUERA DE COMBATE", color = if (unit.health > 0) Gold else Muted, fontSize = 9.sp)
                        }
                        LinearProgressIndicator(
                            progress = { unit.health.coerceIn(0, unit.maxHealth.coerceAtLeast(1)).toFloat() / unit.maxHealth.coerceAtLeast(1).toFloat() },
                            modifier = Modifier.fillMaxWidth().height(5.dp),
                            color = Violet,
                            trackColor = Edge
                        )
                        if (unit.shield > 0) Text("Escudo: ${unit.shield}", color = Color(0xFF8FD7FF), fontSize = 9.sp)
                        if (unit.poison > 0) Text("Veneno: ${unit.poison} · pierde PS al cerrar turno", color = Color(0xFFB88AE8), fontSize = 9.sp)
                    }
                }
                Text("RIVALES", color = Gold, fontSize = 9.sp)
                state.enemies.forEach { unit ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(unit.name, color = if (unit.health > 0) Ink else Muted, fontSize = 10.sp)
                            Text(if (unit.health > 0) "${unit.health}/${unit.maxHealth} PS" else "DERROTADO", color = if (unit.health > 0) Gold else Muted, fontSize = 9.sp)
                        }
                        LinearProgressIndicator(
                            progress = { unit.health.coerceIn(0, unit.maxHealth.coerceAtLeast(1)).toFloat() / unit.maxHealth.coerceAtLeast(1).toFloat() },
                            modifier = Modifier.fillMaxWidth().height(5.dp),
                            color = Color(0xFFD66C86),
                            trackColor = Edge
                        )
                        if (unit.shield > 0) Text("Escudo: ${unit.shield}", color = Color(0xFF8FD7FF), fontSize = 9.sp)
                        if (unit.poison > 0) Text("Veneno: ${unit.poison} · pierde PS al cerrar turno", color = Color(0xFFB88AE8), fontSize = 9.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Mazo: ${state.drawPile.size}", color = Muted, fontSize = 9.sp)
                    Text("Descarte: ${state.discardPile.size}", color = Muted, fontSize = 9.sp)
                }
            }
            PanelCard {
                Text("OBJETIVO RIVAL", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                state.enemies.filter { it.health > 0 }.forEach { unit ->
                    OutlinedButton(
                        onClick = { selectedEnemyId = unit.id },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, if (selectedEnemyId == unit.id) Gold else Edge)
                    ) {
                        Text(
                            (if (selectedEnemyId == unit.id) "✓ " else "") + unit.name + " · " + unit.health + " PS",
                            color = if (selectedEnemyId == unit.id) Gold else Muted
                        )
                    }
                }
                Text("OBJETIVO ALIADO", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                state.allies.filter { it.health > 0 }.forEach { unit ->
                    OutlinedButton(
                        onClick = { selectedAllyId = unit.id },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, if (selectedAllyId == unit.id) Gold else Edge)
                    ) {
                        Text(
                            (if (selectedAllyId == unit.id) "✓ " else "") + unit.name + " · " + unit.health + " PS",
                            color = if (selectedAllyId == unit.id) Gold else Muted
                        )
                    }
                }
                Text("TU MANO · ${state.hand.size}/${state.handLimit}", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (state.hand.isEmpty()) Text("No tienes cartas en la mano. Termina el turno para robar.", color = Muted, fontSize = 10.sp)
                state.hand.forEach { card ->
                    val target = if (card.requiresEnemyTarget) {
                        state.enemies.firstOrNull { it.id == selectedEnemyId && it.health > 0 }?.id
                            ?: state.enemies.firstOrNull { it.health > 0 }?.id
                    } else if (card.requiresAllyTarget) {
                        state.allies.firstOrNull { it.id == selectedAllyId && it.health > 0 }?.id
                            ?: state.allies.firstOrNull { it.health > 0 }?.id
                    } else null
                    OutlinedButton(onClick = {
                        val result = com.hecate.pet.domain.CardBattleEngine.playCard(state, card.id, target)
                        battle = result.state
                        message = result.message
                        if (result.accepted) battleLog = (battleLog + result.message).takeLast(12)
                    }, enabled = !state.finished && state.energy >= card.energyCost && (!card.requiresEnemyTarget && !card.requiresAllyTarget || target != null), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(card.name + " · " + card.energyCost + " energía", color = Gold, fontSize = 11.sp)
                            Text(card.description, color = Muted, fontSize = 9.sp)
                            Text(when { card.requiresEnemyTarget -> "Objetivo: rival"; card.requiresAllyTarget -> "Objetivo: aliado"; else -> "Sin objetivo" }, color = Violet, fontSize = 8.sp)
                        }
                    }
                }
                Text(message, color = Ink, fontSize = 10.sp)
                if (battleLog.isNotEmpty()) {
                    Divider(color = Edge.copy(alpha = .8f))
                    Text("REGISTRO DEL DUELO", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    battleLog.asReversed().forEach { entry ->
                        Text("· $entry", color = Muted, fontSize = 9.sp)
                    }
                }
                if (state.finished) {
                    Text("FIN DE LA PRÁCTICA", color = Gold, fontWeight = FontWeight.Bold)
                    Button(onClick = { battle = null }, modifier = Modifier.fillMaxWidth()) { Text("Elegir otro mazo") }
                } else {
                    Button(onClick = {
                        val resolved = com.hecate.pet.domain.CardBattleEngine.endPracticeTurn(state)
                        val damage = state.allies.sumOf { it.health } - resolved.allies.sumOf { it.health }
                        battle = resolved
                        message = if (resolved.finished) "Los rivales han derrotado a tu equipo."
                            else "Los rivales han actuado. Comienza tu siguiente turno."
                        val turnSummary = if (damage > 0) "Turno ${state.turn}: los rivales infligen $damage PS."
                            else "Turno ${state.turn}: los rivales no causan daño."
                        battleLog = (battleLog + turnSummary + message).takeLast(12)
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) { Text("Terminar turno · resolver ataque rival") }
                }
            }
        }
        TextButton(onClick = onBack) { Text("Volver al Archivo Arcano", color = Gold) }
    }
}

@Composable
private fun MissionsPage(modifier: Modifier) {
    val context = LocalContext.current
    val api = remember(context) { PvpApiClient(context) }
    val scope = rememberCoroutineScope()
    var daily by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var weekly by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var message by remember { mutableStateOf("Inicia sesión y configura el servidor PvP para sincronizar.") }
    var busy by remember { mutableStateOf(false) }

    suspend fun refresh() {
        val payload = api.missions()
        fun read(period: String): List<JSONObject> {
            val array = payload.optJSONObject(period)?.optJSONArray("missions") ?: return emptyList()
            return buildList { for (index in 0 until array.length()) array.optJSONObject(index)?.let { add(it) } }
        }
        daily = read("daily")
        weekly = read("weekly")
        message = "Misiones sincronizadas con resultados PvP."
    }

    LaunchedEffect(api) {
        if (api.isAuthenticated() && api.configuredBaseUrl().isNotBlank()) {
            runCatching { refresh() }.onFailure { message = it.message ?: "No se pudieron cargar las misiones." }
        }
    }

    Page(modifier) {
        SectionLabel("MISIONES", "Desafíos del Eclipse")
        Text(message, color = Violet, fontSize = 10.sp)
        Button(
            onClick = {
                busy = true
                scope.launch {
                    runCatching { refresh() }.onFailure { message = it.message ?: "Error al actualizar." }
                    busy = false
                }
            },
            enabled = !busy && api.isAuthenticated() && api.configuredBaseUrl().isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
        ) { Text("Actualizar misiones") }

        @Composable
        fun MissionGroup(title: String, period: String, missions: List<JSONObject>) {
            SectionLabel(title, if (period == "daily") "Reinicio cada día · UTC" else "Reinicio semanal · UTC")
            if (missions.isEmpty()) {
                PanelCard { Text("Conecta tu cuenta para ver los desafíos.", color = Muted, fontSize = 11.sp) }
            }
            missions.forEach { mission ->
                val id = mission.optString("id")
                val progress = mission.optInt("progress")
                val target = mission.optInt("target")
                val coins = mission.optInt("coins")
                val completed = mission.optBoolean("completed")
                val claimed = mission.optBoolean("claimed")
                PanelCard {
                    Text(mission.optString("title"), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("$progress / $target · +$coins monedas lunares", color = Muted, fontSize = 11.sp)
                    LinearProgressIndicator(
                        progress = { if (target <= 0) 0f else (progress.toFloat() / target).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(), color = Gold, trackColor = Edge
                    )
                    Button(
                        onClick = {
                            busy = true
                            scope.launch {
                                runCatching {
                                    api.claimMission(period, id)
                                    refresh()
                                    message = "Recompensa añadida al inventario de cuenta."
                                }.onFailure { message = it.message ?: "No se pudo reclamar." }
                                busy = false
                            }
                        },
                        enabled = !busy && completed && !claimed && api.isAuthenticated() && api.configuredBaseUrl().isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                    ) {
                        Text(if (claimed) "Reclamada" else if (completed) "Reclamar recompensa" else "En progreso")
                    }
                }
            }
        }
        MissionGroup("DESAFÍOS DIARIOS", "daily", daily)
        MissionGroup("DESAFÍOS SEMANALES", "weekly", weekly)
        PanelCard {
            Text("JUEGO LIMPIO", color = Gold, fontSize = 11.sp)
            Text("El progreso solo cuenta partidas PvP reales liquidadas por el servidor. No se pueden enviar victorias ni monedas desde el móvil.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun BattlePassPage(modifier: Modifier) {
    val context = LocalContext.current
    val api = remember(context) { PvpApiClient(context) }
    val scope = rememberCoroutineScope()
    val seasonId = "eclipse-1"
    var seasonXp by remember { mutableIntStateOf(0) }
    var tier by remember { mutableIntStateOf(0) }
    var claimed by remember { mutableStateOf<Set<String>>(emptySet()) }
    var message by remember { mutableStateOf("Conecta tu cuenta para consultar el pase.") }
    var busy by remember { mutableStateOf(false) }

    fun requiredXp(level: Int): Int {
        val n = level - 1
        return 1_000 * level + 25 * n * (n + 1)
    }

    suspend fun refresh() {
        val status = api.battlePassStatus(seasonId)
        seasonXp = status.optInt("seasonXp")
        tier = status.optInt("tier")
        val claims = status.optJSONArray("claimedRewardIds")
        claimed = buildSet {
            if (claims != null) for (i in 0 until claims.length()) add(claims.optString(i))
        }
        message = "Temporada Eclipse · progreso sincronizado"
    }

    LaunchedEffect(api) {
        if (api.isAuthenticated() && api.configuredBaseUrl().isNotBlank()) {
            runCatching { refresh() }.onFailure {
                message = it.message ?: "No se pudo cargar el pase."
            }
        }
    }

    val nextTier = (1..100).firstOrNull { it <= tier && "season_free_tier_$it" !in claimed }
    Page(modifier) {
        SectionLabel("PASE DE TEMPORADA", "La senda del Eclipse")
        PanelCard {
            Text("TEMPORADA ECLIPSE", color = Gold, fontSize = 11.sp, letterSpacing = 2.sp)
            Text("Nivel $tier / 100", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("$seasonXp XP de temporada", color = Muted, fontSize = 11.sp)
            LinearProgressIndicator(
                progress = { if (tier >= 100) 1f else (seasonXp.toFloat() / requiredXp(tier + 1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(), color = Gold, trackColor = Edge
            )
            Text(if (tier >= 100) "Temporada completada" else "Siguiente nivel: ${requiredXp(tier + 1)} XP",
                color = Muted, fontSize = 10.sp)
            Text(message, color = Violet, fontSize = 10.sp)
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching { refresh() }.onFailure { message = it.message ?: "Error al actualizar." }
                        busy = false
                    }
                },
                enabled = !busy && api.isAuthenticated() && api.configuredBaseUrl().isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
            ) { Text("Actualizar progreso") }
        }
        PanelCard {
            Text("RECOMPENSA GRATUITA", color = Gold, fontSize = 11.sp, letterSpacing = 1.5.sp)
            if (nextTier == null) {
                Text("No hay recompensas gratuitas pendientes para tu nivel.", color = Muted, fontSize = 11.sp)
            } else {
                Text("Nivel $nextTier · ${35 + nextTier * 2} monedas lunares", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(if (nextTier % 10 == 0) "Recompensa especial: +5 polvo lunar" else "Recompensa gratuita de temporada",
                    color = Muted, fontSize = 11.sp)
                Button(
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                api.claimFreeBattlePassReward(seasonId, nextTier)
                                refresh()
                                message = "Recompensa del nivel $nextTier añadida a tu inventario."
                            }.onFailure { message = it.message ?: "No se pudo reclamar la recompensa." }
                            busy = false
                        }
                    },
                    enabled = !busy && api.isAuthenticated() && api.configuredBaseUrl().isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                ) { Text("Reclamar nivel $nextTier") }
            }
        }
        PanelCard {
            Text("PROGRESO COMPETITIVO", color = Gold, fontSize = 11.sp)
            Text("La experiencia se obtiene jugando PvP real. Las recompensas del pase no conceden puntos PvP.", color = Muted, fontSize = 11.sp)
            Text("Carril prémium: bloqueado hasta verificar pagos.", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ShelterPage(
    modifier: Modifier,
    progress: PlayerProgress,
    dailyTrainingClaimed: Boolean,
    dailyMissionClaimed: Boolean,
    onCraftLunarAmulet: () -> Boolean,
    onDailyMission: () -> Unit,
    onDailyTraining: () -> Unit
 ) {
    val context = LocalContext.current
    val pvpApi = remember(context) { PvpApiClient(context) }
    var serverInventory by remember { mutableStateOf<List<Pair<String, Int>>?>(null) }
    var serverInventoryMessage by remember { mutableStateOf("Inicia sesión y configura el servidor para sincronizar.") }
    var craftingMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pvpApi) {
        if (pvpApi.isAuthenticated() && pvpApi.configuredBaseUrl().isNotBlank()) {
            try {
                val payload = pvpApi.storeInventory()
                val items = payload.optJSONArray("items")
                serverInventory = buildList {
                    if (items != null) {
                        for (index in 0 until items.length()) {
                            val item = items.optJSONObject(index) ?: continue
                            val id = item.optString("itemId")
                            val quantity = item.optInt("quantity")
                            if (id.isNotBlank() && quantity > 0) add(id to quantity)
                        }
                    }
                }
                serverInventoryMessage = "Inventario de cuenta sincronizado."
            } catch (error: Exception) {
                serverInventoryMessage = error.message ?: "No se pudo sincronizar el inventario."
            }
        }
    }
    Page(modifier) {
        SectionLabel("REFUGIO", "Tu santuario entre mundos")
        PanelCard {
            Text("PROGRESO DEL GUARDIÁN", color = Gold, fontSize = 11.sp, letterSpacing = 2.sp)
            Text("Nivel " + progress.level + " / " + Progression.MAX_LEVEL, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Experiencia: " + progress.experience, color = Muted, fontSize = 11.sp)
            Text("Puntos PvP: " + progress.pvpPoints, color = Violet, fontSize = 12.sp)
            val required = Progression.experienceRequiredForNextLevel(progress.level)
            if (required != null) {
                LinearProgressIndicator(
                    progress = { progress.experience.toFloat() / required.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = Gold,
                    trackColor = Edge
                )
                Text("Siguiente nivel: " + progress.experience + " / " + required + " XP", color = Muted, fontSize = 10.sp)
            } else {
                Text("Nivel máximo alcanzado", color = Gold, fontSize = 10.sp)
            }
        }
        PanelCard {
            Text("ENTRENAMIENTO DIARIO", color = Gold, fontSize = 11.sp, letterSpacing = 2.sp)
            Text("Completa tu sesión de vínculo para ganar 50 XP. Se puede reclamar una vez al día.", color = Muted, fontSize = 11.sp)
            Button(
                onClick = onDailyTraining,
                enabled = !dailyTrainingClaimed && progress.level < Progression.MAX_LEVEL,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
            ) {
                Text(if (dailyTrainingClaimed) "Sesión completada hoy" else "Completar entrenamiento · +50 XP")
            }
        }
        PanelCard {
            val seedCount = progress.inventory["semilla-ancestral"] ?: 0
            val canStoreSeed = seedCount < com.hecate.pet.domain.SaveRules.MAX_ITEM_STACK
            Text("MISIÓN DIARIA · RASTROS DEL VELO", color = Gold, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Text("Investiga las huellas junto al santuario y recupera una semilla ancestral.", color = Muted, fontSize = 11.sp)
            Text("Recompensa: 35 XP + 1 semilla ancestral", color = Violet, fontSize = 10.sp)
            Button(
                onClick = onDailyMission,
                enabled = !dailyMissionClaimed && progress.level < Progression.MAX_LEVEL && canStoreSeed,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
            ) {
                Text(when {
                    dailyMissionClaimed -> "Misión completada hoy"
                    progress.level >= Progression.MAX_LEVEL -> "Nivel máximo alcanzado"
                    !canStoreSeed -> "Mochila llena · libera espacio"
                    else -> "Reclamar recompensa de misión"
                })
            }
        }
        PanelCard {
            Text("INVENTARIO DE CUENTA", color = Gold, fontSize = 11.sp, letterSpacing = 1.8.sp)
            Text(serverInventoryMessage, color = Muted, fontSize = 10.sp)
            when {
                serverInventory == null -> Text("Los objetos de cuenta aparecerán aquí al conectar el servidor.", color = Muted, fontSize = 10.sp)
                serverInventory!!.isEmpty() -> Text("No hay objetos de cuenta concedidos todavía.", color = Muted, fontSize = 10.sp)
                else -> serverInventory!!.forEach { (itemId, quantity) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("✧", color = Gold, fontSize = 15.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(itemId.replace('-', ' ').replaceFirstChar { it.uppercase() }, color = Ink, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("× $quantity", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        PanelCard {
            Text("MOCHILA", color = Gold, fontSize = 11.sp, letterSpacing = 2.sp)
            Text("${progress.inventory.count { it.value > 0 }} tipos de objeto · ${progress.inventory.values.sumOf { it.toLong() }} unidades",
                color = Muted, fontSize = 9.sp)
            if (progress.inventory.isEmpty()) Text("Tu mochila está vacía.", color = Muted, fontSize = 12.sp)
            val itemNames = mapOf(
                "lunar-crystal" to "Cristal lunar",
                "semilla-ancestral" to "Semilla ancestral",
                "lunar-amulet" to "Amuleto lunar"
            )
            if (progress.inventory.values.none { it > 0 }) {
                Text("Aún no tienes materiales. Explora las islas y completa tus misiones.", color = Muted, fontSize = 11.sp)
            } else {
                progress.inventory.filterValues { it > 0 }.toSortedMap().forEach { (item, amount) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("✧", color = Gold, fontSize = 16.sp)
                        Spacer(Modifier.width(9.dp))
                        Text(itemNames[item] ?: item.replace('-', ' ').replaceFirstChar { it.uppercase() }, color = Ink, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("× $amount", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text("Los materiales se obtienen mediante actividades y desafíos del juego.", color = Muted, fontSize = 9.sp)
            Text("FORJA LUNAR", color = Gold, fontSize = 10.sp, letterSpacing = 1.5.sp)
            Text("Amuleto lunar · requiere 3 cristales", color = Ink, fontSize = 11.sp)
            Button(
                onClick = {
                    craftingMessage = if (onCraftLunarAmulet()) "Amuleto lunar fabricado y guardado." else "Necesitas 3 cristales lunares."
                },
                enabled = (progress.inventory["lunar-crystal"] ?: 0) >= 3,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
            ) { Text("Fabricar amuleto") }
            craftingMessage?.let { Text(it, color = Gold, fontSize = 10.sp) }
        }
        FeatureCard("♧", "Incubadora", "Espacio de preparación para futuros vínculos") {}
        FeatureCard("✧", "Altar de evolución", "Despierta formas con objetos y puntos PvP") {}
    }
}

@Composable
private fun SectionLabel(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = Gold, fontSize = 10.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(14.dp), color = Panel, border = BorderStroke(1.dp, Edge)) {
        Column(Modifier.padding(vertical = 11.dp, horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(label, color = Gold, fontSize = 8.sp)
        }
    }
}

@Composable
private fun FeatureCard(symbol: String, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Edge),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(symbol, color = Gold, fontSize = 24.sp)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, fontSize = 10.sp)
            }
            Text("›", color = Gold, fontSize = 24.sp)
        }
    }
}

@Composable
private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(17.dp))
            .border(BorderStroke(1.dp, Edge), RoundedCornerShape(17.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        content = content
    )
}
