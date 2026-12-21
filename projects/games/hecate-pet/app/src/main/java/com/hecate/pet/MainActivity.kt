package com.hecate.pet

import android.os.Bundle
import org.json.JSONObject
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hecate.pet.domain.Creature
import com.hecate.pet.domain.CreatureRecruitmentRules
import com.hecate.pet.domain.EvolutionRules
import com.hecate.pet.domain.CompetitiveSystems
import com.hecate.pet.domain.InventoryRules
import com.hecate.pet.domain.IslandExpeditionRules
import com.hecate.pet.domain.PlayerProgress
import com.hecate.pet.domain.PetCareAction
import com.hecate.pet.domain.PetCareEngine
import com.hecate.pet.domain.PetCareState
import com.hecate.pet.domain.Progression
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
    PetTab("Inicio", "⌂"), PetTab("Bestiario", "✧"), PetTab("Tienda", "◇"),
    PetTab("Islas", "◈"), PetTab("Arena", "⚔"), PetTab("Cartas", "▤"), PetTab("Misiones", "✦"), PetTab("Pase", "☾"), PetTab("Refugio", "⌘"), PetTab("Perfil", "♙"), PetTab("Historial", "▣")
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
    var petCare by remember { mutableStateOf(PetCareStore.load(context)) }
    var petCareMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(petCare) { PetCareStore.save(context, petCare) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            petCare = PetCareEngine.update(petCare, System.currentTimeMillis())
        }
    }
    var dailyTrainingClaimed by remember { mutableStateOf(GameSaveStore.hasClaimedDailyTraining(context)) }
    var dailyMissionClaimed by remember { mutableStateOf(GameSaveStore.hasClaimedDailyMission(context)) }
    var expeditionClaimed by remember {
        mutableStateOf(StarterCatalog.islands.associate { it.id to GameSaveStore.hasClaimedDailyExpedition(context, it.id) })
    }
    var expeditionMessage by remember { mutableStateOf<String?>(null) }
    var recruitmentMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(progress, ownedIds) {
        GameSaveStore.save(context, progress, ownedIds)
    }
    val owned = StarterCatalog.creatures.filter { it.id in ownedIds }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet,
            onPrimary = Ink,
            secondary = Gold,
            onSecondary = Void,
            background = Void,
            onBackground = Ink,
            surface = Panel,
            onSurface = Ink,
            surfaceVariant = Night,
            onSurfaceVariant = Muted,
            error = Color(0xFFFF7188)
        )
    ) {
        Scaffold(
            containerColor = Void,
            bottomBar = {
                NavigationBar(
                    containerColor = Night,
                    contentColor = Gold,
                    tonalElevation = 12.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    petTabs.forEach { item ->
                        val selected = tab == item.label
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            label = "navigation-icon-scale"
                        )
                        NavigationBarItem(
                            modifier = Modifier.width(78.dp),
                            selected = selected,
                            onClick = { tab = item.label },
                            icon = {
                                Box(
                                    Modifier
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                        .background(
                                            if (selected) VioletDeep.copy(alpha = .42f) else Color.Transparent,
                                            RoundedCornerShape(13.dp)
                                        )
                                        .padding(horizontal = 13.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(item.symbol, color = if (selected) Gold else Muted, fontSize = 20.sp)
                                }
                            },
                            label = {
                                Text(
                                    item.label,
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Gold else Muted,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Gold,
                                selectedTextColor = Gold,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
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
                    Modifier.padding(padding), progress.level, expeditionClaimed, expeditionMessage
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
                "Tienda" -> StorePage(Modifier.padding(padding), progress)
                "Arena" -> BattleArenaPage(Modifier.padding(padding), ownedIds)
                "Cartas" -> CardLibraryPage(Modifier.padding(padding))
                "Perfil" -> CompetitiveProfilePage(Modifier.padding(padding))
                "Historial" -> MatchHistoryPage(Modifier.padding(padding))
                "Pase" -> BattlePassPage(Modifier.padding(padding))
                "Misiones" -> MissionsPage(Modifier.padding(padding))
                else -> ShelterPage(
                    Modifier.padding(padding),
                    progress,
                    petCare,
                    careMessage = petCareMessage,
                    onCareAction = { action ->
                        val result = PetCareEngine.apply(petCare, action, System.currentTimeMillis())
                        petCare = result.state
                        petCareMessage = result.message
                    },
                    dailyTrainingClaimed = dailyTrainingClaimed,
                    dailyMissionClaimed = dailyMissionClaimed,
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
        modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF171020), Void, Color(0xFF08060D))))
            .padding(horizontal = 18.dp, vertical = 20.dp)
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
        modifier = Modifier.fillMaxWidth().height(300.dp),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, Gold.copy(alpha = .78f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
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
                // Horizonte de fantasía: cordillera, niebla y ruinas para dar profundidad al mundo.
                val farRidge = Path().apply {
                    moveTo(0f,h*.62f); lineTo(w*.10f,h*.48f); lineTo(w*.18f,h*.55f)
                    lineTo(w*.31f,h*.39f); lineTo(w*.43f,h*.56f); lineTo(w*.57f,h*.43f)
                    lineTo(w*.70f,h*.56f); lineTo(w*.84f,h*.42f); lineTo(w,h*.57f)
                    lineTo(w,h*.72f); lineTo(0f,h*.72f); close()
                }
                drawPath(farRidge, Color(0xFF17162F))
                val nearRidge = Path().apply {
                    moveTo(0f,h*.65f); lineTo(w*.13f,h*.56f); lineTo(w*.25f,h*.64f)
                    lineTo(w*.39f,h*.52f); lineTo(w*.52f,h*.66f); lineTo(w*.69f,h*.54f)
                    lineTo(w*.83f,h*.65f); lineTo(w,h*.57f); lineTo(w,h*.78f); lineTo(0f,h*.78f); close()
                }
                drawPath(nearRidge, Color(0xFF211A39))
                // Niebla en bandas suaves y luces distantes de otras islas.
                for (i in 0..4) {
                    val y = h * (.55f + i * .035f)
                    drawOval(Color(0xFF9D82C7).copy(alpha=.045f + pulse*.025f),
                        Offset(w * ((i * 17 % 23) / 100f), y), Size(w * .72f, h * .055f))
                }
                for (i in 0..5) {
                    val x = w * (.12f + i * .15f)
                    val y = h * (.57f + (i % 2) * .045f)
                    drawCircle(Color(0xFFFFD98A).copy(alpha=.55f), 1.8.dp.toPx(), Offset(x,y))
                    drawCircle(Color(0xFFBFA6FF).copy(alpha=.20f), 6.dp.toPx(), Offset(x,y))
                }
                // Ruinas del antiguo observatorio en el horizonte.
                val ruin = Color(0xFF100D1C)
                drawRoundRect(ruin, Offset(w*.22f,h*.43f), Size(w*.11f,h*.20f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                drawRect(ruin, Offset(w*.245f,h*.35f), Size(w*.018f,h*.12f))
                drawRect(ruin, Offset(w*.285f,h*.38f), Size(w*.018f,h*.09f))
                drawPath(Path().apply {
                    moveTo(w*.205f,h*.44f); lineTo(w*.275f,h*.31f); lineTo(w*.345f,h*.44f); close()
                }, Color(0xFF181126))
                drawRoundRect(Color(0xFFFFD58B).copy(alpha=.58f), Offset(w*.255f,h*.49f), Size(w*.018f,h*.045f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                drawRoundRect(Color(0xFFFFD58B).copy(alpha=.42f), Offset(w*.292f,h*.49f), Size(w*.018f,h*.045f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                // Dos islotes lejanos suspendidos en el cielo.
                for (i in 0..1) {
                    val ix = w * if (i == 0) .08f else .78f
                    val iy = h * if (i == 0) .42f else .48f
                    drawOval(Color(0xFF34254A), Offset(ix,iy), Size(w*.14f,h*.035f))
                    drawPath(Path().apply {
                        moveTo(ix+w*.025f,iy+h*.025f); lineTo(ix+w*.055f,iy+h*.11f)
                        lineTo(ix+w*.09f,iy+h*.025f); close()
                    }, Color(0xFF21172F))
                    drawCircle(Color(0xFFBFA6FF).copy(alpha=.7f), 2.dp.toPx(), Offset(ix+w*.07f,iy-h*.015f))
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
                // Cola lunar articulada: balanceo continuo detrás del cuerpo.
                val tailSwing = kotlin.math.sin(step * .72f).toFloat() * 10.dp.toPx()
                val tail = Path().apply {
                    moveTo(cx + 25.dp.toPx(), cy + 14.dp.toPx())
                    cubicTo(
                        cx + 48.dp.toPx(), cy + 22.dp.toPx() + tailSwing,
                        cx + 61.dp.toPx(), cy - 9.dp.toPx() + tailSwing,
                        cx + 49.dp.toPx(), cy - 25.dp.toPx() + tailSwing
                    )
                }
                drawPath(
                    tail,
                    Color(0xFF21172E),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 13.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                )
                drawPath(
                    tail,
                    Color(0xFF9B70F5).copy(alpha = .8f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 3.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                )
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
                // Reflejo vivo en los ojos y pequeño hocico con sombra.
                drawCircle(Color.White.copy(alpha = .72f), 1.2.dp.toPx(), Offset(cx - 14.dp.toPx(), cy - 3.5.dp.toPx()))
                drawCircle(Color.White.copy(alpha = .72f), 1.2.dp.toPx(), Offset(cx + 12.dp.toPx(), cy - 3.5.dp.toPx()))
                drawOval(
                    Color(0xFF080610),
                    topLeft = Offset(cx - 4.dp.toPx(), cy + 9.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(8.dp.toPx(), 5.dp.toPx())
                )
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
private fun LunarSigil(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "lunar-sigil")
    val rotation by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "sigil-rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = .45f, targetValue = .9f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "sigil-pulse"
    )
    Box(modifier.background(Color(0xFF171020), CircleShape).border(1.dp, Gold.copy(alpha = .6f), CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(5.dp).graphicsLayer { rotationZ = rotation }) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * .43f
            drawCircle(Gold.copy(alpha = .20f + pulse * .18f), radius, c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
            drawCircle(Violet.copy(alpha = .55f), radius * .78f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(.8.dp.toPx()))
            for (i in 0 until 12) {
                val angle = i * (Math.PI / 6.0)
                val inner = radius * if (i % 3 == 0) .72f else .84f
                val outer = radius * .98f
                val start = Offset(c.x + kotlin.math.cos(angle).toFloat() * inner, c.y + kotlin.math.sin(angle).toFloat() * inner)
                val end = Offset(c.x + kotlin.math.cos(angle).toFloat() * outer, c.y + kotlin.math.sin(angle).toFloat() * outer)
                drawLine(Gold.copy(alpha = if (i % 3 == 0) .9f else .42f), start, end, if (i % 3 == 0) 1.8.dp.toPx() else 1.dp.toPx())
            }
            drawCircle(Color(0xFFFFE7AD), radius * .34f, c)
            drawCircle(Color(0xFF171020), radius * .32f, Offset(c.x + radius * .15f, c.y - radius * .12f))
            drawCircle(Gold.copy(alpha = pulse), 2.dp.toPx(), Offset(c.x - radius * .62f, c.y - radius * .35f))
            drawCircle(Color(0xFFE7D8FF).copy(alpha = pulse), 1.5.dp.toPx(), Offset(c.x + radius * .63f, c.y + radius * .38f))
        }
    }
}

@Composable
private fun HomeResourceChip(symbol: String, value: String, label: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Violet.copy(alpha = .30f))) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(symbol, color = Gold, fontSize = 16.sp)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(value, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text(label, color = Muted, fontSize = 7.sp, letterSpacing = .4.sp, maxLines = 1)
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
        modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171020), Void, Color(0xFF08060D)))).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("HÉCATE", color = Gold, fontSize = 12.sp, letterSpacing = 4.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("PET", color = Ink, fontSize = 34.sp, letterSpacing = 3.5.sp, fontWeight = FontWeight.Black)
                }
                LunarSigil(Modifier.size(66.dp))
            }
            Text("EL ARCHIPIÉLAGO DESPIERTA", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                HomeResourceChip("✧", (progress.inventory["lunar-crystal"] ?: 0).toString(), "CRISTALES", Modifier.weight(1f))
                HomeResourceChip("◇", (progress.inventory["coins"] ?: 0).toString(), "MONEDAS", Modifier.weight(1f))
                HomeResourceChip("⚔", progress.pvpPoints.toString(), "PUNTOS PvP", Modifier.weight(1f))
            }
        }
        item {
            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color(0xFF24382C),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF8FD9A8).copy(alpha = .55f))
                    ) {
                        Text(
                            "BETA JUGABLE · 0.3",
                            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = Color(0xFF9FE5B5),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text("NIVEL MÁX. 100", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Explora las islas, reúne criaturas y prepara tu escuadrón.",
                    color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                )
                Text(
                    "La Arena competitiva conecta con personas reales cuando el servidor online está configurado.",
                    color = Muted, fontSize = 10.sp
                )
            }
        }
        item { LivingIslandScene(openBestiary, onCrystalCollected) }
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, Gold.copy(alpha = .72f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 9.dp),
                colors = CardDefaults.cardColors(containerColor = Panel)
            ) {
                Box(
                    Modifier.fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xFF56316E), Color(0xFF251832), Color(0xFF100B19))))
                        .padding(21.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("VÍNCULO LUNAR", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Text("Elige tu destino.", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.5).sp)
                        Text("Las criaturas antiguas aguardan tu llamada.", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("NIVEL " + progress.level + " / 100     ✦     " + count + " CRIATURAS", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { xpFraction },
                            modifier = Modifier.fillMaxWidth().height(9.dp),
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
                    Surface(
                        color = if (dailyTrainingClaimed) Color(0xFF20352A) else Color(0xFF2A2038),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            if (dailyTrainingClaimed) "✓ COMPLETADO" else "PENDIENTE",
                            Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            color = if (dailyTrainingClaimed) Color(0xFF9AD9A7) else Violet,
                            fontSize = 8.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
                Divider(color = Edge)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Rastros del Velo", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("Recompensa · 35 XP + semilla", color = Muted, fontSize = 9.sp)
                    }
                    Surface(
                        color = if (dailyMissionClaimed) Color(0xFF20352A) else Color(0xFF2A2038),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            if (dailyMissionClaimed) "✓ COMPLETADA" else "PENDIENTE",
                            Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            color = if (dailyMissionClaimed) Color(0xFF9AD9A7) else Violet,
                            fontSize = 8.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
                TextButton(onClick = openShelter) { Text("Abrir refugio y reclamar", color = Gold) }
            }
        }
        item { SectionLabel("TU MUNDO", "Explora y fortalece tu vínculo") }
        item { FeatureCard("✧", "Bestiario", "Tus criaturas, rarezas y evoluciones", openBestiary) }
        item { FeatureCard("◈", "Archipiélago", "Seis territorios por descubrir", openIslands) }
        item { FeatureCard("⚔", "Arena", "PvP online 3 contra 3 · jugadores reales", openArena) }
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
internal fun CreaturePortrait(creature: Creature, modifier: Modifier = Modifier) {
    val main = when (creature.element) {
        com.hecate.pet.domain.Element.SHADOW -> Color(0xFF78618F)
        com.hecate.pet.domain.Element.MOON -> Color(0xFFB6B7E8)
        com.hecate.pet.domain.Element.FIRE -> Color(0xFFE36B45)
        com.hecate.pet.domain.Element.FROST -> Color(0xFF72CDE0)
        com.hecate.pet.domain.Element.NATURE -> Color(0xFF75A66D)
        com.hecate.pet.domain.Element.STORM -> Color(0xFFA18AE8)
    }
    val light = when (creature.element) {
        com.hecate.pet.domain.Element.FIRE -> Color(0xFFFFC078)
        com.hecate.pet.domain.Element.FROST -> Color(0xFFD8FAFF)
        com.hecate.pet.domain.Element.NATURE -> Color(0xFFD1F59A)
        com.hecate.pet.domain.Element.STORM -> Color(0xFFE7DCFF)
        else -> Color(0xFFFFE6A6)
    }
    val id = creature.id.lowercase()
    val flying = listOf("raven", "owl", "hawk", "eagle", "phoenix", "moth", "griffin", "crane", "heron", "butterfly").any(id::contains)
    val reptile = listOf("dragon", "drake", "serpent", "salamander", "gecko", "leviathan", "wyrm").any(id::contains)
    val armored = listOf("turtle", "beetle", "scorpion", "crab", "mantis", "colossus", "titan", "boar", "bear").any(id::contains)
    val aquatic = listOf("koi", "whale", "ray", "jellyfish", "siren", "seal").any(id::contains)
    val legendary = creature.rarity == "Legendaria"
    val motion = rememberInfiniteTransition(label = "creature-art-motion")
    val aura by motion.animateFloat(.28f, .62f, infiniteRepeatable(tween(1450), RepeatMode.Reverse), label = "art-aura")
    val bob by motion.animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "art-bob")
    Canvas(
        modifier.semantics { contentDescription = "Ilustración animada de ${creature.name}, ${creature.element}, rareza ${creature.rarity}" }
            .graphicsLayer { translationY = bob.dp.toPx() }
    ) {
        val w = size.width
        val h = size.height
        val c = Offset(w * .5f, h * .52f)
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF33234B), Color(0xFF171020), Color(0xFF090711))),
            size = size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .19f)
        )
        drawCircle(brush = Brush.radialGradient(listOf(main.copy(alpha = .46f), main.copy(alpha = .10f), Color.Transparent), c, w * .57f), w * .57f, c)
        drawCircle(light.copy(alpha = aura * .20f), w * (.39f + aura * .08f), c)
        drawCircle(Color(0xFFBCA1F4).copy(alpha = .22f), w * .39f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(w * .008f))
        drawCircle(light.copy(alpha = .17f), w * .31f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(w * .006f))
        for (i in 0 until 8) {
            val a = i * (Math.PI / 4.0)
            val inner = w * .36f
            val outer = w * if (i % 2 == 0) .42f else .39f
            drawLine(light.copy(alpha = .42f), Offset(c.x + kotlin.math.cos(a).toFloat() * inner, c.y + kotlin.math.sin(a).toFloat() * inner), Offset(c.x + kotlin.math.cos(a).toFloat() * outer, c.y + kotlin.math.sin(a).toFloat() * outer), w * .012f)
        }
        if (flying) {
            val leftWing = Path().apply {
                moveTo(w*.43f,h*.48f); quadraticTo(w*.08f,h*.12f,w*.08f,h*.48f)
                quadraticTo(w*.18f,h*.62f,w*.43f,h*.65f); close()
            }
            val rightWing = Path().apply {
                moveTo(w*.57f,h*.48f); quadraticTo(w*.92f,h*.12f,w*.92f,h*.48f)
                quadraticTo(w*.82f,h*.62f,w*.57f,h*.65f); close()
            }
            drawPath(leftWing, main.copy(alpha = .90f))
            drawPath(rightWing, main.copy(alpha = .90f))
            for (i in 0..3) {
                val yy = h * (.34f + i * .065f)
                drawLine(light.copy(alpha = .32f), Offset(w*.17f, yy), Offset(w*.40f, yy + h*.10f), w*.012f)
                drawLine(light.copy(alpha = .32f), Offset(w*.83f, yy), Offset(w*.60f, yy + h*.10f), w*.012f)
            }
            drawOval(main, Offset(w*.39f,h*.36f), Size(w*.22f,h*.43f))
            drawCircle(main, w*.145f, Offset(w*.5f,h*.34f))
            val beak = Path().apply { moveTo(w*.47f,h*.39f); lineTo(w*.53f,h*.39f); lineTo(w*.5f,h*.49f); close() }
            drawPath(beak, light)
            for (i in -1..1) drawLine(light, Offset(w*(.46f+i*.04f),h*.70f), Offset(w*(.44f+i*.04f),h*.79f), w*.018f)
        } else if (reptile || aquatic) {
            val tail = Path().apply {
                moveTo(w*.40f,h*.63f); quadraticTo(w*.12f,h*.78f,w*.20f,h*.91f)
                quadraticTo(w*.42f,h*.84f,w*.48f,h*.70f); close()
            }
            drawPath(tail, main)
            drawOval(main.copy(alpha = .95f), Offset(w*.27f,h*.48f), Size(w*.50f,h*.31f))
            if (reptile) {
                val wing = Path().apply {
                    moveTo(w*.43f,h*.55f); lineTo(w*.27f,h*.24f); lineTo(w*.49f,h*.38f)
                    lineTo(w*.59f,h*.19f); lineTo(w*.64f,h*.53f); close()
                }
                drawPath(wing, main.copy(alpha = .82f))
                for (i in 0..3) drawLine(light.copy(alpha=.5f), Offset(w*(.35f+i*.08f),h*.48f), Offset(w*(.38f+i*.07f),h*.59f), w*.014f)
            } else {
                drawOval(light.copy(alpha=.55f), Offset(w*.31f,h*.54f), Size(w*.40f,h*.15f))
                drawLine(light, Offset(w*.69f,h*.61f), Offset(w*.86f,h*.48f), w*.035f)
            }
            drawCircle(main, w*.16f, Offset(w*.65f,h*.43f))
            val horn = Path().apply { moveTo(w*.59f,h*.32f); lineTo(w*.55f,h*.15f); lineTo(w*.68f,h*.32f); close() }
            drawPath(horn, light)
        } else {
            val tail = Path().apply {
                moveTo(w*.31f,h*.62f); quadraticTo(w*.08f,h*.53f,w*.13f,h*.34f)
                quadraticTo(w*.28f,h*.42f,w*.37f,h*.54f); close()
            }
            drawPath(tail, main)
            drawOval(main.copy(alpha=.96f), Offset(w*.25f,h*.48f), Size(w*.50f,h*.30f))
            drawLine(main, Offset(w*.37f,h*.68f), Offset(w*.33f,h*.87f), w*.075f)
            drawLine(main, Offset(w*.61f,h*.68f), Offset(w*.66f,h*.87f), w*.075f)
            drawLine(main, Offset(w*.45f,h*.68f), Offset(w*.45f,h*.86f), w*.07f)
            drawLine(main, Offset(w*.70f,h*.66f), Offset(w*.74f,h*.84f), w*.07f)
            drawCircle(main, w*.18f, Offset(w*.59f,h*.40f))
            val muzzle = Path().apply {
                moveTo(w*.66f,h*.40f); quadraticTo(w*.83f,h*.40f,w*.79f,h*.52f)
                quadraticTo(w*.69f,h*.57f,w*.61f,h*.50f); close()
            }
            drawPath(muzzle, main.copy(red = (main.red + .12f).coerceAtMost(1f)))
            val earLeft = Path().apply { moveTo(w*.48f,h*.32f); lineTo(w*.43f,h*.10f); lineTo(w*.57f,h*.27f); close() }
            val earRight = Path().apply { moveTo(w*.63f,h*.29f); lineTo(w*.75f,h*.08f); lineTo(w*.72f,h*.36f); close() }
            drawPath(earLeft, main)
            drawPath(earRight, main)
            drawPath(earLeft, light.copy(alpha=.48f))
            drawPath(earRight, light.copy(alpha=.48f))
            if (armored) {
                drawOval(Color(0xFF30283A), Offset(w*.28f,h*.42f), Size(w*.49f,h*.37f), style = androidx.compose.ui.graphics.drawscope.Stroke(w*.035f))
                for (i in 0..4) drawLine(light.copy(alpha=.58f), Offset(w*(.34f+i*.075f),h*.48f), Offset(w*(.38f+i*.07f),h*.68f), w*.018f)
            }
        }
        if (creature.element == com.hecate.pet.domain.Element.SHADOW || legendary || reptile) {
            val crown = Path().apply {
                moveTo(w*.37f,h*.31f); lineTo(w*.31f,h*.10f); lineTo(w*.46f,h*.25f)
                lineTo(w*.52f,h*.07f); lineTo(w*.58f,h*.25f); lineTo(w*.72f,h*.10f)
                lineTo(w*.65f,h*.34f); close()
            }
            drawPath(crown, if (legendary) Color(0xFFE8C879) else main.copy(alpha=.95f))
            drawPath(crown, light.copy(alpha=.65f), style=androidx.compose.ui.graphics.drawscope.Stroke(w*.012f))
        }
        val eyeY = if (flying) h*.37f else h*.405f
        val eyeR = w * if (legendary) .043f else .035f
        drawCircle(Color(0xFF160F20), eyeR*2.15f, Offset(w*.445f,eyeY))
        drawCircle(Color(0xFF160F20), eyeR*2.15f, Offset(w*.565f,eyeY))
        drawCircle(light, eyeR*1.35f, Offset(w*.445f,eyeY))
        drawCircle(light, eyeR*1.35f, Offset(w*.565f,eyeY))
        drawCircle(Color.White, eyeR*.52f, Offset(w*.43f,eyeY-.012f*h))
        drawCircle(Color.White, eyeR*.52f, Offset(w*.55f,eyeY-.012f*h))
        drawLine(Color(0xFF24182C), Offset(w*.40f,eyeY-w*.065f), Offset(w*.48f,eyeY-w*.075f), w*.018f)
        drawLine(Color(0xFF24182C), Offset(w*.53f,eyeY-w*.075f), Offset(w*.61f,eyeY-w*.065f), w*.018f)
        drawCircle(Color(0xFF24182C), w*.018f, Offset(w*.51f,h*.51f))
        drawPath(Path().apply { moveTo(w*.47f,h*.55f); quadraticTo(w*.51f,h*.59f,w*.55f,h*.55f) }, Color(0xFF24182C), style=androidx.compose.ui.graphics.drawscope.Stroke(w*.012f))
        when (creature.element) {
            com.hecate.pet.domain.Element.FIRE -> {
                val flame = Path().apply { moveTo(w*.22f,h*.60f); quadraticTo(w*.08f,h*.38f,w*.27f,h*.35f); quadraticTo(w*.23f,h*.49f,w*.35f,h*.52f); close() }
                drawPath(flame, light)
            }
            com.hecate.pet.domain.Element.FROST -> {
                drawLine(light, Offset(w*.18f,h*.30f), Offset(w*.30f,h*.48f), w*.025f)
                drawLine(light, Offset(w*.18f,h*.30f), Offset(w*.10f,h*.17f), w*.018f)
                drawLine(light, Offset(w*.18f,h*.30f), Offset(w*.32f,h*.25f), w*.018f)
            }
            com.hecate.pet.domain.Element.NATURE -> {
                drawOval(light, Offset(w*.12f,h*.55f), Size(w*.18f,h*.075f))
                drawOval(light, Offset(w*.72f,h*.57f), Size(w*.17f,h*.075f))
            }
            com.hecate.pet.domain.Element.STORM -> {
                val bolt = Path().apply { moveTo(w*.78f,h*.31f); lineTo(w*.66f,h*.51f); lineTo(w*.77f,h*.49f); lineTo(w*.65f,h*.70f) }
                drawPath(bolt, light, style=androidx.compose.ui.graphics.drawscope.Stroke(w*.035f, cap=androidx.compose.ui.graphics.StrokeCap.Round))
            }
            else -> drawCircle(light.copy(alpha=.8f), w*.045f, Offset(w*.78f,h*.25f), style=androidx.compose.ui.graphics.drawscope.Stroke(w*.018f))
        }
        for (i in 0 until 9) {
            val angle = i * (Math.PI * 2.0 / 9.0) + aura
            val radius = w * (.35f + (i % 3) * .025f)
            val p = Offset(c.x + kotlin.math.cos(angle).toFloat()*radius, c.y + kotlin.math.sin(angle).toFloat()*radius)
            drawCircle(light.copy(alpha=.35f + aura*.55f), w * if (i%3==0) .018f else .010f, p)
        }
        val rarityAccent = when (creature.rarity) {
            "Legendaria" -> Color(0xFFFFD978)
            "Épica" -> Color(0xFFC59AFF)
            "Rara" -> Color(0xFF83D8E8)
            else -> Color(0xFFD8C9E8)
        }
        val frameAlpha = if (legendary) .88f else .48f
        drawRoundRect(
            rarityAccent.copy(alpha = frameAlpha),
            size = size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .19f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(w * if (legendary) .025f else .014f)
        )
        // Sellos de rareza en las cuatro esquinas del retrato.
        val cornerMarks = listOf(
            Offset(w * .13f, h * .14f), Offset(w * .87f, h * .14f),
            Offset(w * .13f, h * .86f), Offset(w * .87f, h * .86f)
        )
        cornerMarks.forEachIndexed { index, point ->
            val radius = w * if (legendary) .035f else .022f
            val diamond = Path().apply {
                moveTo(point.x, point.y - radius)
                lineTo(point.x + radius * .62f, point.y)
                lineTo(point.x, point.y + radius)
                lineTo(point.x - radius * .62f, point.y)
                close()
            }
            drawPath(diamond, rarityAccent.copy(alpha = frameAlpha * (.72f + aura * .25f)))
            if (legendary || creature.rarity == "Épica") {
                val direction = if (index % 2 == 0) 1f else -1f
                drawLine(
                    rarityAccent.copy(alpha = .52f),
                    Offset(point.x + direction * radius * 1.5f, point.y),
                    Offset(point.x + direction * radius * 2.8f, point.y),
                    w * .009f
                )
            }
        }
        if (legendary) {
            drawCircle(Color(0xFFFFE9AE).copy(alpha = .72f + aura * .25f), w * .035f, Offset(w * .5f, h * .14f))
            drawCircle(Color(0xFFFFF3CE).copy(alpha = aura), w * .075f, Offset(w * .5f, h * .14f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * .008f))
        }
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
        modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171020), Void, Color(0xFF08060D)))).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionLabel("BESTIARIO", "Colecciona, descubre y evoluciona")
            Text("${ownedIds.size} / ${creatures.size} criaturas vinculadas", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(
                progress = { ownedIds.size.toFloat() / creatures.size.coerceAtLeast(1).toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp), color = Gold, trackColor = Edge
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
                shape = RoundedCornerShape(14.dp),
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
        if (visibleCreatures.isEmpty()) {
            item {
                PanelCard {
                    Text("NO HAY COINCIDENCIAS", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Prueba otro nombre, elemento o filtro de rareza.", color = Muted, fontSize = 10.sp)
                }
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
                            val levelReady = progress.level >= (creature.evolutionLevel ?: 1)
                            val pointsReady = progress.pvpPoints >= creature.evolutionPvpPoints
                            val itemReady = material > 0
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CreaturePortrait(target, Modifier.size(66.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("SIGUIENTE FORMA", color = Gold, fontSize = 8.sp, letterSpacing = 1.sp)
                                    Text(target.name, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Poder ${target.basePower} · ${target.element}", color = Muted, fontSize = 9.sp)
                                }
                            }
                            Text(
                                "${if (levelReady) "✓" else "○"} Nivel ${creature.evolutionLevel}  ·  ${if (pointsReady) "✓" else "○"} ${creature.evolutionPvpPoints} puntos PvP  ·  ${if (itemReady) "✓" else "○"} 1 ${creature.evolutionItem}",
                                color = if (levelReady && pointsReady && itemReady) Color(0xFF9AD9A7) else Muted,
                                fontSize = 9.sp
                            )
                            Button(
                                onClick = { onEvolve(creature, target) },
                                enabled = progress.canEvolve(creature, target),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                            ) { Text("✦ Despertar ${target.name}") }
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
                        modifier = Modifier.fillMaxWidth().height(7.dp),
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
    val sceneMotion = rememberInfiniteTransition(label = "island-artwork-motion")
    val moonPulse by sceneMotion.animateFloat(
        initialValue = .72f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "island-moon-pulse"
    )
    val mistDrift by sceneMotion.animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(5200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "island-mist-drift"
    )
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
        drawCircle(palette.second.copy(alpha = .12f), radius = h * .29f * moonPulse, center = Offset(w * .78f, h * .27f))
        drawCircle(palette.second.copy(alpha = .85f), radius = h * .19f, center = Offset(w * .78f, h * .27f))
        val distant = Path().apply { moveTo(0f, h * .73f + mistDrift); quadraticTo(w * .23f, h * .48f + mistDrift, w * .46f, h * .70f + mistDrift); quadraticTo(w * .72f, h * .43f + mistDrift, w, h * .68f + mistDrift); lineTo(w, h); lineTo(0f, h); close() }
        drawPath(distant, palette.second.copy(alpha = .28f))
        val island = Path().apply { moveTo(w * .08f, h * .82f); quadraticTo(w * .28f, h * .52f, w * .50f, h * .70f); quadraticTo(w * .75f, h * .49f, w * .93f, h * .82f); lineTo(w * .84f, h * .96f); quadraticTo(w * .5f, h * 1.04f, w * .16f, h * .96f); close() }
        drawPath(island, Color(0xFF171522))
        drawPath(island, palette.second.copy(alpha = .36f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
        drawRoundRect(Color(0xFF090910), topLeft = Offset(w * .43f, h * .48f), size = Size(w * .12f, h * .27f))
        drawRoundRect(Color(0xFF090910), topLeft = Offset(w * .40f, h * .43f), size = Size(w * .18f, h * .07f))
        drawRoundRect(Color(0xFF090910), topLeft = Offset(w * .61f, h * .59f), size = Size(w * .035f, h * .18f))
        drawCircle(Color(0xFF090910), radius = h * .10f, center = Offset(w * .63f, h * .52f))
        drawCircle(palette.second.copy(alpha = .7f), radius = h * .018f, center = Offset(w * .49f, h * .55f))
        // Halo orbital, faroles suspendidos y ventanas encendidas para dar vida a cada isla.
        drawOval(
            palette.second.copy(alpha = .18f + moonPulse * .08f),
            topLeft = Offset(w * .61f, h * .08f + mistDrift * .12f),
            size = Size(w * .34f, h * .38f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
        )
        for (i in 0 until 3) {
            val lanternX = w * (.18f + i * .29f) + mistDrift * (if (i % 2 == 0) .45f else -.35f)
            val lanternY = h * (.34f + (i % 2) * .12f)
            val glow = palette.second.copy(alpha = .10f + moonPulse * .08f)
            drawCircle(glow, h * .055f, Offset(lanternX, lanternY))
            drawCircle(palette.second.copy(alpha = .82f), h * .012f, Offset(lanternX, lanternY))
            drawLine(
                palette.second.copy(alpha = .32f),
                Offset(lanternX, lanternY + h * .018f),
                Offset(lanternX, lanternY + h * .055f),
                1.dp.toPx()
            )
        }
        // Ventanas cálidas y reflejos en las torres.
        drawRoundRect(
            palette.second.copy(alpha = .9f),
            topLeft = Offset(w * .465f, h * .55f),
            size = Size(w * .025f, h * .045f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
        )
        drawRoundRect(
            palette.second.copy(alpha = .65f),
            topLeft = Offset(w * .505f, h * .55f),
            size = Size(w * .018f, h * .035f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
        )
        drawCircle(
            Color.White.copy(alpha = .28f * moonPulse),
            radius = 1.5.dp.toPx(),
            center = Offset(w * .80f, h * .27f)
        )
        // Clima ambiental por bioma: partículas originales, sin reutilizar sprites ajenos.
        when (islandId) {
            "ashes" -> {
                for (i in 0 until 22) {
                    val drift = (moonPulse * 18f + i * 13f) % (h * .72f)
                    val x = w * ((i * 29 % 93) / 100f) + mistDrift * .22f
                    drawCircle(Color(0xFFFFA05B).copy(alpha = .30f + moonPulse * .22f), (i % 3 + 1).dp.toPx(), Offset(x, h * .22f + drift))
                }
            }
            "frost" -> {
                for (i in 0 until 24) {
                    val drift = (moonPulse * 22f + i * 17f) % (h * .76f)
                    val x = w * ((i * 31 % 95) / 100f) + mistDrift * (if (i % 2 == 0) .12f else -.12f)
                    drawCircle(Color(0xFFD9F6FF).copy(alpha = .42f), (i % 2 + 1).dp.toPx(), Offset(x, h * .12f + drift))
                }
            }
            "thunder" -> {
                val flash = (moonPulse - .72f).coerceIn(0f, .36f) * .22f
                if (flash > .035f) drawRect(Color(0xFFB7C7FF).copy(alpha = flash), size = size)
                val bolt = Path().apply { moveTo(w * .84f, h * .08f); lineTo(w * .77f, h * .27f); lineTo(w * .83f, h * .25f); lineTo(w * .73f, h * .48f) }
                drawPath(bolt, Color(0xFFE9E2FF).copy(alpha = .18f + flash), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
            "crown" -> {
                for (i in 0 until 10) {
                    val x = w * ((i * 23 % 91) / 100f) + mistDrift * .18f
                    val y = h * (.28f + (i % 4) * .13f)
                    drawOval(Color(0xFFB5E5A0).copy(alpha = .38f), Offset(x, y), Size(3.dp.toPx(), 7.dp.toPx()))
                }
            }
            "eclipse" -> {
                for (i in 0 until 12) {
                    val x = w * ((i * 17 % 91) / 100f)
                    val y = h * (.12f + (i * 11 % 38) / 100f)
                    drawCircle(Color(0xFFFFD98A).copy(alpha = .35f + (moonPulse - .72f) * .65f), (i % 2 + 1).dp.toPx(), Offset(x, y))
                }
            }
        }
    }
}
@Composable
private fun IslandsPage(
    modifier: Modifier,
    playerLevel: Int,
    expeditionClaimed: Map<String, Boolean>,
    expeditionMessage: String?,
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
            }
            if (expeditionMessage != null) Text(expeditionMessage, color = Gold, fontSize = 11.sp)
        }
        items(StarterCatalog.islands, key = { it.id }) { island ->
            val unlocked = playerLevel >= island.unlockLevel
            PanelCard {
                IslandArtwork(island.id, Modifier.fillMaxWidth().height(142.dp))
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
                    modifier = Modifier.fillMaxWidth().height(7.dp),
                    color = if (unlocked) Gold else Violet, trackColor = Edge
                )
                Text(
                    if (unlocked) "RANGO DE RUTA · RECOMENDADO NIVEL ${island.recommendedLevel}"
                    else "PROGRESO DE DESBLOQUEO · NIVEL $playerLevel / ${island.unlockLevel}",
                    color = Muted, fontSize = 9.sp
                )
                if (unlocked) {
                    Text("RUTA DE EXPLORACIÓN · SIN COMBATE", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
private fun BattleArenaPage(modifier: Modifier, ownedIds: Set<String>) {
    val context = LocalContext.current
    val pvpClient = remember(context) { PvpApiClient(context) }
    val roster = StarterCatalog.creatures
    val ownedCreatures = roster.filter { it.id in ownedIds }
    var selectedIds by remember(ownedIds) {
        mutableStateOf(TeamSelection.initial(ownedCreatures.map { it.id }))
    }

    if (ownedCreatures.size < 3) {
        Page(modifier) {
            SectionLabel("ARENA ONLINE", "Prepara tu formación")
            PanelCard {
                Text("Necesitas vincular tres criaturas para entrar en la Arena PvP.", color = Ink, fontSize = 14.sp)
                Text("Ahora tienes ${ownedCreatures.size}/3. Explora las islas y reúne fragmentos para completar tu equipo.", color = Muted, fontSize = 11.sp)
            }
        }
        return
    }

    LazyColumn(
        modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionLabel("ARENA", "Duelo exclusivo entre jugadores reales")
            Text(
                "No hay rivales controlados por IA ni combates PvE. Las acciones, turnos y recompensas competitivas se validan en el servidor.",
                color = Muted,
                fontSize = 11.sp
            )
        }
        item {
            PanelCard {
                Text("TU FORMACIÓN · ${selectedIds.size}/3", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                Text("Elige visualmente a tus tres combatientes.", color = Muted, fontSize = 10.sp)
                Row(
                    Modifier.fillMaxWidth().height(116.dp)
                        .background(Color(0xFF100B19), RoundedCornerShape(16.dp))
                        .border(1.dp, Gold.copy(alpha = .25f), RoundedCornerShape(16.dp))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (0 until 3).forEach { slot ->
                        val fighter = ownedCreatures.firstOrNull { it.id == selectedIds.toList().getOrNull(slot) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (fighter != null) {
                                CreaturePortrait(fighter, Modifier.size(76.dp))
                                Text(fighter.name, color = Gold, fontSize = 8.sp, maxLines = 1)
                            } else {
                                Box(
                                    Modifier.size(76.dp).border(1.dp, Edge.copy(alpha = .8f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("＋", color = Muted, fontSize = 25.sp)
                                }
                                Text("VACÍO", color = Muted, fontSize = 8.sp)
                            }
                        }
                    }
                }
                ownedCreatures.forEach { creature ->
                    val chosen = creature.id in selectedIds
                    Row(
                        Modifier.fillMaxWidth()
                            .background(if (chosen) Violet.copy(alpha = .12f) else Color.Transparent, RoundedCornerShape(14.dp))
                            .border(1.dp, if (chosen) Gold.copy(alpha = .55f) else Edge.copy(alpha = .35f), RoundedCornerShape(14.dp))
                            .padding(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = chosen,
                            onCheckedChange = { checked ->
                                selectedIds = TeamSelection.update(
                                    selectedIds, creature.id, checked, ownedCreatures.map { it.id }
                                )
                            }
                        )
                        CreaturePortrait(creature, Modifier.size(64.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(creature.name, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(creature.element.name + " · " + creature.rarity, color = Muted, fontSize = 9.sp)
                        }
                        if (chosen) Text("✓", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        item {
            ArenaCombatAura()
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
    }
}

private const val CardBattleDeckSize = 20


@Composable
private fun CardArtwork(
    card: com.hecate.pet.domain.TacticalCard,
    modifier: Modifier = Modifier
) {
    val accent = when (card.family) {
        com.hecate.pet.domain.CardFamily.ASSAULT -> Color(0xFFD47770)
        com.hecate.pet.domain.CardFamily.GUARD -> Color(0xFF83B9D5)
        com.hecate.pet.domain.CardFamily.BOND -> Color(0xFF82C49A)
        com.hecate.pet.domain.CardFamily.RITUAL -> Color(0xFFB18AE2)
        com.hecate.pet.domain.CardFamily.RELIC -> Color(0xFFE0BD70)
    }
    val rarity = when (card.rarity) {
        com.hecate.pet.domain.CardRarity.COMMON -> Color(0xFF9A91A5)
        com.hecate.pet.domain.CardRarity.RARE -> Color(0xFF75B9FF)
        com.hecate.pet.domain.CardRarity.EPIC -> Color(0xFFB58AEF)
        com.hecate.pet.domain.CardRarity.LEGENDARY -> Color(0xFFFFD77C)
    }
    val seed = kotlin.math.abs(card.id.hashCode())
    val offset = ((seed % 11) - 5) / 100f
    val cardMotion = rememberInfiniteTransition(label = "card-artwork")
    val shimmer by cardMotion.animateFloat(
        initialValue = -0.35f, targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(if (card.rarity == com.hecate.pet.domain.CardRarity.LEGENDARY) 2200 else 3600, easing = LinearEasing), RepeatMode.Restart),
        label = "card-shimmer"
    )
    val aura by cardMotion.animateFloat(
        initialValue = .45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "card-aura"
    )
    Box(modifier.border(1.dp, rarity.copy(alpha = .9f), RoundedCornerShape(13.dp))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * (.5f + offset), h * .47f)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFF392448), Color(0xFF100B19), Color(0xFF21182C))),
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .13f)
            )
            drawCircle(accent.copy(alpha = .20f), w * .48f, center)
            drawCircle(rarity.copy(alpha = .12f), w * .34f, center)
            val ring = androidx.compose.ui.graphics.drawscope.Stroke(w * .018f)
            drawCircle(accent.copy(alpha = .85f), w * .34f, center, style = ring)
            drawCircle(rarity.copy(alpha = .7f), w * .24f, center, style = ring)
            when (card.family) {
                com.hecate.pet.domain.CardFamily.ASSAULT -> {
                    val blade = Path().apply {
                        moveTo(w*.48f,h*.15f); lineTo(w*.60f,h*.49f); lineTo(w*.52f,h*.70f)
                        lineTo(w*.41f,h*.50f); close()
                    }
                    drawPath(blade, accent)
                    drawLine(rarity, Offset(w*.25f,h*.72f), Offset(w*.76f,h*.25f), w*.045f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(Color(0xFFFFE9C4), Offset(w*.30f,h*.67f), Offset(w*.70f,h*.30f), w*.012f)
                }
                com.hecate.pet.domain.CardFamily.GUARD -> {
                    val shield = Path().apply {
                        moveTo(w*.5f,h*.18f); lineTo(w*.77f,h*.31f); lineTo(w*.72f,h*.61f)
                        lineTo(w*.5f,h*.82f); lineTo(w*.28f,h*.61f); lineTo(w*.23f,h*.31f); close()
                    }
                    drawPath(shield, accent.copy(alpha = .9f))
                    drawLine(rarity, Offset(w*.5f,h*.29f), Offset(w*.5f,h*.70f), w*.025f)
                    drawLine(rarity, Offset(w*.35f,h*.45f), Offset(w*.65f,h*.45f), w*.025f)
                }
                com.hecate.pet.domain.CardFamily.BOND -> {
                    drawCircle(accent, w*.15f, Offset(w*.39f,h*.43f))
                    drawCircle(rarity, w*.15f, Offset(w*.61f,h*.43f))
                    drawLine(Color(0xFFFFE9C4), Offset(w*.39f,h*.43f), Offset(w*.61f,h*.43f), w*.055f)
                    drawCircle(accent.copy(alpha=.8f), w*.08f, Offset(w*.5f,h*.64f))
                }
                com.hecate.pet.domain.CardFamily.RITUAL -> {
                    val rune = Path().apply {
                        moveTo(w*.5f,h*.20f); lineTo(w*.72f,h*.62f); lineTo(w*.28f,h*.62f); close()
                        moveTo(w*.5f,h*.31f); lineTo(w*.5f,h*.72f)
                    }
                    drawPath(rune, accent, style = ring)
                    drawCircle(rarity, w*.07f, Offset(w*.5f,h*.47f))
                    drawCircle(accent.copy(alpha=.8f), w*.045f, Offset(w*.5f,h*.47f))
                }
                com.hecate.pet.domain.CardFamily.RELIC -> {
                    val gem = Path().apply {
                        moveTo(w*.5f,h*.19f); lineTo(w*.72f,h*.39f); lineTo(w*.61f,h*.72f)
                        lineTo(w*.39f,h*.72f); lineTo(w*.28f,h*.39f); close()
                    }
                    drawPath(gem, accent)
                    drawLine(Color(0xFFFFEBC4), Offset(w*.5f,h*.20f), Offset(w*.5f,h*.71f), w*.018f)
                    drawLine(rarity, Offset(w*.29f,h*.39f), Offset(w*.71f,h*.39f), w*.018f)
                }
            }
            // Destellos animados y reflejo móvil de la carta.
            for (i in 0 until 5) {
                val sx = w * (((i * 29 + seed % 71) % 87 + 6) / 100f)
                val sy = h * (((i * 43 + seed % 53) % 70 + 12) / 100f)
                val radius = w * if (i % 2 == 0) .025f else .015f
                drawCircle(rarity.copy(alpha = aura * .75f), radius, Offset(sx, sy))
                drawLine(Color.White.copy(alpha = aura * .35f), Offset(sx-radius*1.7f, sy), Offset(sx+radius*1.7f, sy), w*.009f)
                drawLine(Color.White.copy(alpha = aura * .35f), Offset(sx, sy-radius*1.7f), Offset(sx, sy+radius*1.7f), w*.009f)
            }
            val shineX = w * shimmer
            drawLine(
                Color.White.copy(alpha = if (card.rarity == com.hecate.pet.domain.CardRarity.LEGENDARY) .28f else .12f),
                Offset(shineX - h*.18f, h*.12f),
                Offset(shineX + h*.18f, h*.88f),
                w * .075f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            // Filete ornamental y brillo de rareza
            drawRoundRect(rarity.copy(alpha=.35f + aura*.35f), size=size,
                cornerRadius=androidx.compose.ui.geometry.CornerRadius(w*.13f),
                style=androidx.compose.ui.graphics.drawscope.Stroke(w*.012f))
        }
        Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
            color = Color(0xDD100B19), shape = CircleShape,
            border = BorderStroke(1.dp, Gold.copy(alpha=.7f))
        ) {
            Text(card.energyCost.toString(), Modifier.padding(horizontal=6.dp, vertical=2.dp),
                color=Gold, fontWeight=FontWeight.Black, fontSize=11.sp)
        }
        Text(
            when (card.family) {
                com.hecate.pet.domain.CardFamily.ASSAULT -> "⚔"
                com.hecate.pet.domain.CardFamily.GUARD -> "⬡"
                com.hecate.pet.domain.CardFamily.BOND -> "∞"
                com.hecate.pet.domain.CardFamily.RITUAL -> "ᚱ"
                com.hecate.pet.domain.CardFamily.RELIC -> "✧"
            },
            modifier=Modifier.align(Alignment.BottomCenter).padding(bottom=5.dp),
            color=Color(0xFFFFE9C4), fontSize=20.sp
        )
    }
}

@Composable
private fun CardLibraryPage(modifier: Modifier) {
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
    var practiceState by remember { mutableStateOf<com.hecate.pet.domain.CardBattleState?>(null) }
    var practiceMessage by remember { mutableStateOf("Prepara tu mano y derrota al guardián.") }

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
        modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171020), Void, Color(0xFF08060D)))).padding(horizontal = 16.dp),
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
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletDeep,
                                selectedLabelColor = Gold,
                                selectedLeadingIconColor = Gold,
                                labelColor = Muted
                            )
                        )
                    }
                }
                Text(
                    if (com.hecate.pet.domain.CardBattleEngine.validateCompetitiveDeck(deck).isEmpty()) "✦ COMPOSICIÓN VÁLIDA · VISTA PREVIA"
                    else "MAZO NO VÁLIDO · REVISA SU COMPOSICIÓN",
                    color = if (com.hecate.pet.domain.CardBattleEngine.validateCompetitiveDeck(deck).isEmpty()) Gold else Color(0xFFFF8B8B),
                    fontSize = 9.sp, fontWeight = FontWeight.Bold
                )

                OutlinedButton(
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    colors = ButtonDefaults.outlinedButtonColors(disabledContentColor = Muted)
                ) {
                    Text("⚔  DUELOS DE CARTAS PvP ONLINE · PRÓXIMAMENTE", fontWeight = FontWeight.Bold)
                }
                Text(
                    "El archivo permite coleccionar, filtrar y preparar mazos. Los combates se habilitarán cuando el servidor PvP admita cartas entre dos jugadores reales; aquí no se simulan rivales controlados por IA.",
                    color = Muted,
                    fontSize = 10.sp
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
                shape = RoundedCornerShape(14.dp),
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
        if (cards.isEmpty()) {
            item {
                PanelCard {
                    Text("NO SE ENCONTRARON CARTAS", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Cambia la búsqueda o selecciona otra disciplina.", color = Muted, fontSize = 10.sp)
                }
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
                shape = RoundedCornerShape(19.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = .72f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 7.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF171221))
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    CardArtwork(card = card, modifier = Modifier.size(width = 88.dp, height = 112.dp))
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

    practiceState?.let { battle ->
        AlertDialog(
            onDismissRequest = { practiceState = null },
            containerColor = Night,
            shape = RoundedCornerShape(24.dp),
            titleContentColor = Gold,
            textContentColor = Ink,
            title = { Text("ARENA DE CARTAS · PRÁCTICA", fontWeight = FontWeight.Black) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("TURNO ${battle.turn}  ·  ENERGÍA ${battle.energy}/${battle.maxEnergy}", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("TU GUARDIÁN · ${battle.allies.firstOrNull()?.let { "${it.health}/${it.maxHealth} PS  ·  Escudo ${it.shield}" } ?: "Derrotado"}", color = Color(0xFF91D8AD), fontSize = 10.sp)
                    Text("CENTINELA · ${battle.enemies.firstOrNull()?.let { "${it.health}/${it.maxHealth} PS  ·  Escudo ${it.shield}  ·  Veneno ${it.poison}" } ?: "Derrotado"}", color = Color(0xFFFFA0A0), fontSize = 10.sp)
                    LinearProgressIndicator(
                        progress = { battle.enemies.firstOrNull()?.let { it.health.toFloat() / it.maxHealth.coerceAtLeast(1) } ?: 0f },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = Color(0xFFE47783), trackColor = Edge
                    )
                    Text(practiceMessage, color = Muted, fontSize = 10.sp)
                    Divider(color = Edge)
                    Text("TU MANO · TOCA UNA CARTA PARA JUGARLA", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Column(
                        modifier = Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        battle.hand.forEach { card ->
                            Card(
                                onClick = {
                                    val target = when {
                                        card.requiresEnemyTarget -> battle.enemies.firstOrNull { it.health > 0 }?.id
                                        card.requiresAllyTarget -> battle.allies.firstOrNull { it.health > 0 }?.id
                                        else -> null
                                    }
                                    val result = com.hecate.pet.domain.CardBattleEngine.playCard(battle, card.id, target)
                                    practiceState = result.state
                                    practiceMessage = result.message
                                },
                                enabled = !battle.finished && battle.energy >= card.energyCost,
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF21182E)),
                                border = BorderStroke(1.dp, Violet.copy(alpha = .65f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    CardArtwork(card, Modifier.size(width = 43.dp, height = 57.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(card.name, color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(card.description, color = Muted, fontSize = 9.sp)
                                    }
                                    Text("${card.energyCost} ✧", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        OutlinedButton(
                            onClick = {
                                practiceState = com.hecate.pet.domain.CardBattleEngine.endPracticeTurn(battle)
                                practiceMessage = if (practiceState?.finished == true) "El guardián ha caído. Reinicia el duelo para volver a jugar." else "El Centinela responde. Tu turno comienza de nuevo."
                            },
                            enabled = !battle.finished,
                            modifier = Modifier.weight(1f)
                        ) { Text("Terminar turno", fontSize = 10.sp) }
                        Button(
                            onClick = {
                                practiceState = com.hecate.pet.domain.CardBattleEngine.startBattle(
                                    deck,
                                    listOf(com.hecate.pet.domain.CardUnit("pet-ally", "Guardián lunar", 90)),
                                    listOf(com.hecate.pet.domain.CardUnit("practice-foe", "Centinela del Velo", 110)),
                                    shuffleSeed = System.nanoTime()
                                )
                                practiceMessage = "Nuevo duelo iniciado."
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                        ) { Text("Reiniciar", fontSize = 10.sp) }
                    }
                    if (battle.finished) {
                        Text(
                            if (battle.enemies.none { it.health > 0 }) "VICTORIA · HAS VENCIDO AL CENTINELA" else "DERROTA · EL GUARDIÁN HA CAÍDO",
                            color = Gold, fontWeight = FontWeight.Black, fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { practiceState = null }) { Text("Cerrar duelo", color = Gold) }
            }
        )
    }

    previewCard?.let { card ->
        AlertDialog(
            onDismissRequest = { previewCard = null },
            containerColor = Night,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 12.dp,
            titleContentColor = Gold,
            textContentColor = Ink,
            title = { Text(card.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = Color(0xFF2A2038), shape = RoundedCornerShape(8.dp)) {
                        Text(card.family.name + " · " + card.rarity.name, Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = Violet, fontSize = 10.sp)
                    }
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(mission.optString("title"), modifier = Modifier.weight(1f), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Surface(
                            color = if (claimed) Color(0xFF20352A) else if (completed) Color(0xFF382A19) else Color(0xFF2A2038),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                if (claimed) "RECLAMADA" else if (completed) "COMPLETA" else "ACTIVA",
                                Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                color = if (claimed) Color(0xFF9AD9A7) else Gold,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text("$progress / $target · +$coins monedas lunares", color = Muted, fontSize = 11.sp)
                    LinearProgressIndicator(
                        progress = { if (target <= 0) 0f else (progress.toFloat() / target).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp), color = Gold, trackColor = Edge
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
                modifier = Modifier.fillMaxWidth().height(9.dp), color = Gold, trackColor = Edge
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
                modifier = Modifier.fillMaxWidth().height(48.dp),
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
                    modifier = Modifier.fillMaxWidth().height(48.dp),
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
    careState: PetCareState,
    careMessage: String?,
    onCareAction: (PetCareAction) -> Unit,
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
    var showEvolutionCatalog by remember { mutableStateOf(false) }
    val evolutionMaterials = remember {
        StarterCatalog.creatures.filter { it.evolutionItem != null }
    }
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
            val bondedCreature = StarterCatalog.creatures.firstOrNull { it.id == careState.creatureId }
                ?: StarterCatalog.creatures.first()
            val bondedCreatureName = bondedCreature.name
            val moodLabel = when (PetCareEngine.mood(careState)) {
                com.hecate.pet.domain.PetMood.JOYFUL -> "RADiante".uppercase()
                com.hecate.pet.domain.PetMood.CONTENT -> "TRANQUILO"
                com.hecate.pet.domain.PetMood.HUNGRY -> "HAMBRIENTO"
                com.hecate.pet.domain.PetMood.DIRTY -> "NECESITA CUIDADOS"
                com.hecate.pet.domain.PetMood.EXHAUSTED -> "CANSADO"
                com.hecate.pet.domain.PetMood.LONELY -> "NECESITA CARIÑO"
            }
            Text("CUIDADOS DEL COMPAÑERO", color = Gold, fontSize = 11.sp, letterSpacing = 2.sp)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CreaturePortrait(bondedCreature, Modifier.size(116.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(bondedCreatureName, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("${bondedCreature.element} · ${bondedCreature.rarity}", color = rarityColor(bondedCreature.rarity), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text("Estado: $moodLabel", color = Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Vínculo ${careState.bond}/100", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (careMessage != null) {
                Text(
                    careMessage,
                    color = Color(0xFFB9E6C1),
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth()
                        .background(Color(0xFF20352A), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
            CareNeedBar("Hambre", careState.hunger, Gold)
            CareNeedBar("Higiene", careState.cleanliness, Color(0xFF8FD9C4))
            CareNeedBar("Descanso", careState.rest, Color(0xFF9B9BEA))
            CareNeedBar("Felicidad", careState.happiness, Color(0xFFE59ACB))
            CareNeedBar("Energía", careState.energy, Color(0xFF8FC6F2))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                CareActionButton("Alimentar", Modifier.weight(1f)) { onCareAction(PetCareAction.FEED) }
                CareActionButton("Limpiar", Modifier.weight(1f)) { onCareAction(PetCareAction.CLEAN) }
                CareActionButton("Descansar", Modifier.weight(1f)) { onCareAction(PetCareAction.REST) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                CareActionButton("Jugar", Modifier.weight(1f)) { onCareAction(PetCareAction.PLAY) }
                CareActionButton("Acariciar", Modifier.weight(1f)) { onCareAction(PetCareAction.PET) }
            }
            Text("Las necesidades bajan con el tiempo, incluso cuando no estás conectado.", color = Muted, fontSize = 9.sp)
        }
        PanelCard {
            Text("PROGRESO DEL VÍNCULO", color = Gold, fontSize = 11.sp, letterSpacing = 2.sp)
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
        PanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("ARCHIVO DE MATERIALES", color = Gold, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    Text("${evolutionMaterials.size} materiales · ${evolutionMaterials.size} rutas de evolución", color = Muted, fontSize = 10.sp)
                }
                Text("✧", color = Gold, fontSize = 23.sp)
            }
            Text("Consulta el objeto requerido, la forma final, el nivel y los puntos PvP de cada evolución.", color = Muted, fontSize = 10.sp)
            OutlinedButton(
                onClick = { showEvolutionCatalog = !showEvolutionCatalog },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showEvolutionCatalog) "Ocultar materiales" else "Ver los 75 materiales")
            }
            if (showEvolutionCatalog) {
                evolutionMaterials.forEach { base ->
                    val evolved = StarterCatalog.creatures.firstOrNull { it.id == base.evolutionId }
                    Column(
                        Modifier.fillMaxWidth()
                            .background(Color(0xFF171020), RoundedCornerShape(11.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(base.name + "  →  " + (evolved?.name ?: "Forma no disponible"), color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("Objeto: " + (base.evolutionItem ?: "—").replace('-', ' '), color = Gold, fontSize = 9.sp)
                        Text("Nivel " + (base.evolutionLevel ?: 1) + " · " + base.evolutionPvpPoints + " puntos PvP", color = Muted, fontSize = 9.sp)
                    }
                }
            }
        }
        FeatureCard("♧", "Incubadora", "Espacio de preparación para futuros vínculos") {}
        FeatureCard("✧", "Altar de evolución", "Despierta formas con objetos y puntos PvP") {}
    }
}


@Composable
private fun CareNeedBar(label: String, value: Int, tint: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(label, color = Muted, fontSize = 10.sp, modifier = Modifier.width(72.dp))
        LinearProgressIndicator(
            progress = { value / 100f },
            modifier = Modifier.weight(1f).height(7.dp),
            color = tint,
            trackColor = Edge
        )
        Text("$value%", color = Ink, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
    }
}

@Composable
private fun CareActionButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp),
        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 7.dp),
        border = BorderStroke(1.dp, Violet.copy(alpha = .55f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold)
    ) {
        Text(label, fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun SectionLabel(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(22.dp).height(2.dp).background(Gold, RoundedCornerShape(2.dp)))
            Text(title, color = Gold, fontSize = 9.sp, letterSpacing = 2.2.sp, fontWeight = FontWeight.Bold)
        }
        Text(subtitle, color = Ink, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.35).sp)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    Surface(
        modifier,
        shape = RoundedCornerShape(15.dp),
        color = Panel,
        border = BorderStroke(1.dp, Violet.copy(alpha = .30f)),
        shadowElevation = 5.dp
    ) {
        Column(
            Modifier.background(Brush.verticalGradient(listOf(Color(0xFF2A203B), Panel)))
                .padding(vertical = 12.dp, horizontal = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = Gold, fontSize = 8.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FeatureCard(symbol: String, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Violet.copy(alpha = .28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp)
                    .background(Brush.radialGradient(listOf(VioletDeep.copy(alpha = .8f), Color(0xFF171020))), RoundedCornerShape(14.dp))
                    .border(1.dp, Gold.copy(alpha = .3f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) { Text(symbol, color = Gold, fontSize = 23.sp) }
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
        Modifier.fillMaxWidth()
            .animateContentSize(animationSpec = tween(240, easing = FastOutSlowInEasing))
            .background(Brush.verticalGradient(listOf(Color(0xFF292039), Panel)), RoundedCornerShape(18.dp))
            .border(BorderStroke(1.dp, Violet.copy(alpha = .24f)), RoundedCornerShape(18.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        content = content
    )
}

@Composable
private fun StorePage(modifier: Modifier, progress: PlayerProgress) {
    val products = listOf(
        listOf("pass-premium", "Pase Eclipse Premium", "Acceso al recorrido prémium de la temporada.", "9,99 €"),
        listOf("skin-eclipse", "Aspecto Guardián Umbrío", "Apariencia cosmética; sin ventaja competitiva.", "6,49 €"),
        listOf("crystal-pack", "Saco de cristales lunares", "Paquete de moneda cosmética.", "3,49 €"),
        listOf("emote-moon", "Emote Danza Lunar", "Animación social para tu perfil.", "2,49 €"),
        listOf("banner-lunar-wolf", "Estandarte Lobo Lunar", "Insignia cosmética para tu perfil.", "1,99 €"),
        listOf("frame-obsidian", "Marco Ónice", "Marco oscuro para tu retrato.", "2,99 €"),
        listOf("trail-moonlight", "Estela Luz de Luna", "Rastro visual para tus entradas.", "2,99 €"),
        listOf("emote-guardian", "Emote Guardián del Eclipse", "Gesto cosmético de victoria.", "1,99 €")
    )
    LazyColumn(
        modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionLabel("MERCADO DEL ECLIPSE", "Objetos, temporada y personalización")
            Surface(
                color = Color(0xFF2D2119),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("◇", color = Gold, fontSize = 18.sp)
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text("CATÁLOGO OFICIAL", color = Gold, fontSize = 9.sp, letterSpacing = 1.2.sp)
                        Text("Compras reales desactivadas · precios informativos", color = Muted, fontSize = 9.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("NIVEL", progress.level.toString(), Modifier.weight(1f))
                StatCard("PUNTOS PvP", progress.pvpPoints.toString(), Modifier.weight(1f))
                StatCard("OBJETOS", progress.inventory.values.sum().toString(), Modifier.weight(1f))
            }
            PanelCard {
                Text("PAGOS CON TARJETA", color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("La tienda muestra el catálogo y sus precios. El cobro está bloqueado hasta integrar y verificar el proveedor de pagos; no se realizará ningún cargo desde esta pantalla.", color = Muted, fontSize = 11.sp)
                Surface(color = Color(0xFF332719), shape = RoundedCornerShape(9.dp)) {
                    Text("COMPRAS REALES DESACTIVADAS", Modifier.padding(9.dp), color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        items(products, key = { it[0] }) { product ->
            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(64.dp).background(
                            Brush.radialGradient(listOf(Violet.copy(alpha = .72f), Color(0xFF21162F), Panel)),
                            RoundedCornerShape(16.dp)
                        ).border(1.dp, Gold.copy(alpha = .32f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when (product[0]) {
                                "pass-premium" -> "☾"
                                "crystal-pack" -> "✧"
                                "banner-lunar-wolf" -> "⚑"
                                "frame-obsidian" -> "▣"
                                "trail-moonlight" -> "〰"
                                "emote-guardian" -> "✦"
                                else -> "◇"
                            },
                            color = Gold, fontSize = 27.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(product[1], color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(product[2], color = Muted, fontSize = 10.sp)
                        Surface(color = Color(0xFF332719), shape = RoundedCornerShape(8.dp)) {
                            Text(product[3], Modifier.padding(horizontal = 9.dp, vertical = 4.dp), color = Gold, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Muted, disabledContentColor = Muted)
                ) { Text("Próximamente · pagos no habilitados") }
            }
        }
        item {
            Text("Los artículos de pago no alteran el equilibrio del PvP. El catálogo definitivo y la entrega se validarán desde el servidor.", color = Muted, fontSize = 10.sp)
        }
    }
}



@Composable
private fun CompetitiveProfilePage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val client = remember(context) { PvpApiClient(context) }
    var profile by remember { mutableStateOf<JSONObject?>(null) }
    var leaderboard by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(client) {
        loading = true
        message = null
        if (client.configuredBaseUrl().isBlank()) {
            message = "Configura el servidor HTTPS desde Arena para consultar tu clasificación."
            loading = false
        } else {
            runCatching { client.leaderboard(10) }
                .onSuccess { leaderboard = it }
                .onFailure { message = it.message ?: "No se pudo cargar la clasificación." }
            if (client.isAuthenticated()) {
                runCatching { client.competitiveProfile() }
                    .onSuccess { profile = it }
                    .onFailure { message = it.message ?: "No se pudo cargar tu perfil." }
            }
            loading = false
        }
    }

    Column(
        modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("SALÓN DE LOS CAMPEONES", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("Perfil competitivo", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Black)
            Text("Tu progreso oficial en la Arena PvP.", color = Muted, fontSize = 13.sp)
        }

        if (loading) {
            PanelCard { Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = Violet)
                Spacer(Modifier.width(12.dp))
                Text("Sincronizando datos de la Arena…", color = Muted)
            } }
        }

        profile?.let { p ->
            PanelCard {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(58.dp).background(Brush.linearGradient(listOf(VioletDeep, Gold)), CircleShape), contentAlignment = Alignment.Center) {
                            Text("♙", color = Ink, fontSize = 28.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.optString("username", "Guardián"), color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("RANGO GLOBAL  #${p.optInt("rank", 0)}", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(p.optInt("rating", 0).toString(), color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Black)
                            Text("RATING", color = Muted, fontSize = 9.sp)
                        }
                    }
                    val rating = p.optInt("rating", 0).coerceIn(0, 10000)
                    val wins = p.optInt("wins", 0).coerceAtLeast(0)
                    val matches = p.optInt("matchesPlayed", 0).coerceAtLeast(0)
                    val tier = when (rating) {
                        in 0..1199 -> "BRONCE"
                        in 1200..1499 -> "PLATA"
                        in 1500..1799 -> "ORO"
                        in 1800..2099 -> "PLATINO"
                        in 2100..2399 -> "DIAMANTE"
                        else -> "MÍTICO"
                    }
                    val tierFloor = when (rating) {
                        in 0..1199 -> 0
                        in 1200..1499 -> 1200
                        in 1500..1799 -> 1500
                        in 1800..2099 -> 1800
                        in 2100..2399 -> 2100
                        else -> 2400
                    }
                    val tierCeiling = when (rating) {
                        in 0..1199 -> 1200
                        in 1200..1499 -> 1500
                        in 1500..1799 -> 1800
                        in 1800..2099 -> 2100
                        in 2100..2399 -> 2400
                        else -> 3000
                    }
                    val tierProgress = ((rating - tierFloor).toFloat() / (tierCeiling - tierFloor).toFloat()).coerceIn(0f, 1f)
                    val animatedProgress by animateFloatAsState(tierProgress, animationSpec = tween(650), label = "rank-progress")
                    HorizontalDivider(color = Edge)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("RANGO DE TEMPORADA", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(tier, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text(if (tier == "MÍTICO") "Has alcanzado la cima de la Arena" else "${tierCeiling - rating} puntos para el siguiente rango", color = Muted, fontSize = 10.sp)
                        }
                        Box(Modifier.size(62.dp).background(Brush.radialGradient(listOf(Gold.copy(alpha = .30f), VioletDeep, Panel)), CircleShape).border(1.dp, Gold.copy(alpha = .65f), CircleShape), contentAlignment = Alignment.Center) {
                            Text(when (tier) { "BRONCE" -> "♜"; "PLATA" -> "✧"; "ORO" -> "★"; "PLATINO" -> "♢"; "DIAMANTE" -> "◆"; else -> "☾" }, color = Gold, fontSize = 28.sp)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = Gold,
                        trackColor = Edge,
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    HorizontalDivider(color = Edge)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ProfileMetric("VICTORIAS", wins.toString())
                        ProfileMetric("DERROTAS", p.optInt("losses", 0).toString())
                        ProfileMetric("PARTIDAS", matches.toString())
                        ProfileMetric("PUNTOS PvP", p.optInt("pvpPoints", 0).toString())
                    }
                    Text("INSIGNIAS DESBLOQUEADAS", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val badges = listOf(
                            Triple("Primera sangre", "⚔", wins >= 1),
                            Triple("Veterano", "🛡", matches >= 25),
                            Triple("Leyenda", "♛", wins >= 100),
                            Triple("Diamante", "◆", rating >= 2100),
                            Triple("Mítico", "☾", rating >= 2400)
                        )
                        badges.filter { it.third }.forEach { badge ->
                            Surface(color = VioletDeep.copy(alpha = .30f), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Gold.copy(alpha = .35f))) {
                                Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(badge.second, color = Gold, fontSize = 18.sp)
                                    Text(badge.first, color = Ink, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        if (wins == 0 && matches < 25 && rating < 2100) Text("Gana combates para conseguir tus primeras insignias.", color = Muted, fontSize = 10.sp)
                    }
                }
            }
        } ?: run {
            PanelCard {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Inicia sesión en Arena", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Tu perfil, rating y estadísticas aparecerán aquí cuando conectes tu cuenta PvP.", color = Muted, fontSize = 12.sp)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("CLASIFICACIÓN GLOBAL", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text("TOP 10", color = Muted, fontSize = 10.sp)
        }
        val entries = leaderboard?.optJSONArray("entries")
        if (entries == null || entries.length() == 0) {
            PanelCard { Text("Todavía no hay jugadores clasificados en el servidor.", color = Muted, modifier = Modifier.padding(16.dp), fontSize = 12.sp) }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(entries.length()) { index ->
                    val entry = entries.optJSONObject(index) ?: JSONObject()
                    val rank = entry.optInt("rank", index + 1)
                    PanelCard {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("#$rank", color = if (rank <= 3) Gold else Muted, fontSize = 16.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(42.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.optString("username", "Jugador"), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("${entry.optInt("wins", 0)} victorias · ${entry.optInt("matchesPlayed", 0)} partidas", color = Muted, fontSize = 10.sp)
                            }
                            Text(entry.optInt("rating", 0).toString(), color = Gold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
        message?.let { Text(it, color = Color(0xFFFFC078), fontSize = 11.sp) }
        Text("Los puestos y el rating proceden del servidor; la app no modifica resultados competitivos.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun ProfileMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Medium)
    }
}


@Composable
private fun MatchHistoryPage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val client = remember(context) { PvpApiClient(context) }
    var outcome by remember { mutableStateOf("ALL") }
    var history by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(client, outcome) {
        history = null
        message = null
        if (!client.isAuthenticated()) {
            message = "Inicia sesión en Arena para consultar tus combates oficiales."
        } else if (client.configuredBaseUrl().isBlank()) {
            message = "Configura primero el servidor PvP."
        } else {
            loading = true
            runCatching { client.matchHistory(limit = 50, outcome = outcome) }
                .onSuccess { history = it }
                .onFailure { message = it.message ?: "No se pudo cargar el historial." }
            loading = false
        }
    }

    Column(
        modifier.fillMaxSize().background(Void).padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("ARCHIVO DE LA ARENA", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("Historial de combates", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text("Resultados liquidados y recompensas competitivas.", color = Muted, fontSize = 12.sp)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("ALL" to "Todos", "WIN" to "Victorias", "LOSS" to "Derrotas").forEach { (key, label) ->
                val selected = outcome == key
                TextButton(
                    onClick = { outcome = key },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if (selected) VioletDeep.copy(alpha = .55f) else Panel,
                        contentColor = if (selected) Gold else Muted
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                }
            }
        }

        if (loading) {
            PanelCard {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = Violet, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Consultando resultados…", color = Muted, fontSize = 12.sp)
                }
            }
        }

        val matches = history?.optJSONArray("matches")
        if (!loading && matches != null && matches.length() == 0) {
            PanelCard {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⚔", color = Gold, fontSize = 34.sp)
                    Text("Aún no hay combates registrados", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Cuando termines partidas PvP online, aparecerán aquí sus resultados oficiales.", color = Muted, fontSize = 11.sp)
                }
            }
        } else if (matches != null) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(matches.length()) { index ->
                    val match = matches.optJSONObject(index) ?: JSONObject()
                    val won = match.optString("result") == "WIN"
                    val delta = match.optInt("ratingDelta", 0)
                    val points = match.optInt("pvpPoints", 0)
                    val date = match.optString("settledAt", "").replace("T", " ").take(16)
                    PanelCard {
                        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(46.dp).background(
                                    if (won) Color(0xFF183A30) else Color(0xFF3A202C),
                                    CircleShape
                                ).border(1.dp, if (won) Color(0xFF62C69A) else Color(0xFFE17B91), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (won) "✦" else "✕", color = if (won) Color(0xFF80E0B4) else Color(0xFFFF9AAA), fontSize = 21.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(if (won) "VICTORIA" else "DERROTA", color = if (won) Color(0xFF80E0B4) else Color(0xFFFF9AAA), fontWeight = FontWeight.Black, fontSize = 13.sp)
                                Text(if (date.isBlank()) "Fecha no disponible" else date, color = Muted, fontSize = 9.sp)
                                Text("ID · " + match.optString("matchId", "—").take(12), color = Muted, fontSize = 8.sp)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text((if (delta >= 0) "+" else "") + delta + " rating", color = if (delta >= 0) Color(0xFF80E0B4) else Color(0xFFFF9AAA), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text((if (points >= 0) "+" else "") + points + " puntos PvP", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        message?.let {
            PanelCard {
                Text(it, color = Color(0xFFFFC078), fontSize = 11.sp, modifier = Modifier.padding(12.dp))
            }
        }
        Text("Solo se muestran partidas liquidadas por el servidor. No se generan resultados ficticios.", color = Muted, fontSize = 9.sp)
    }
}
