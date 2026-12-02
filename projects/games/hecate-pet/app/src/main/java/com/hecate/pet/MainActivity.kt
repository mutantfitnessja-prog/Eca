package com.hecate.pet

import android.os.Bundle
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hecate.pet.domain.BattleAction
import com.hecate.pet.domain.BattleEngine
import com.hecate.pet.domain.BattleSide
import com.hecate.pet.domain.BattleState
import com.hecate.pet.domain.Creature
import com.hecate.pet.domain.CreatureRecruitmentRules
import com.hecate.pet.domain.SkillCatalog
import com.hecate.pet.domain.InventoryRules
import com.hecate.pet.domain.IslandExpeditionRules
import com.hecate.pet.domain.IslandGuardianRules
import com.hecate.pet.domain.PlayerProgress
import com.hecate.pet.domain.Progression
import com.hecate.pet.domain.RivalAi
import com.hecate.pet.domain.StarterCatalog
import com.hecate.pet.domain.TacticalCardCatalog
import com.hecate.pet.domain.TacticalCardEngine
import com.hecate.pet.domain.TacticalRivalAi
import com.hecate.pet.domain.TacticalBattleOutcome
import com.hecate.pet.domain.TacticalWinner
import com.hecate.pet.domain.TacticalPracticeRewards
import com.hecate.pet.domain.TacticalDeckRules
import com.hecate.pet.domain.TacticalDeckAnalysis
import com.hecate.pet.domain.TacticalDeckPresets
import com.hecate.pet.domain.TacticalDeckBalanceSimulator
import com.hecate.pet.domain.TacticalCardFamily
import com.hecate.pet.domain.TacticalEffect
import com.hecate.pet.domain.TacticalFighter
import com.hecate.pet.domain.TacticalRarity
import com.hecate.pet.domain.TacticalTarget
import com.hecate.pet.domain.TacticalBattleEvent
import com.hecate.pet.domain.TacticalTeam
import com.hecate.pet.domain.TacticalCollectionRules
import com.hecate.pet.domain.TacticalCollectionSave
import com.hecate.pet.domain.CreatureMastery
import com.hecate.pet.domain.CreatureEvolutionRecord
import com.hecate.pet.domain.TacticalCollectionCodec
import com.hecate.pet.domain.TacticalCardShopRules
import com.hecate.pet.domain.TacticalRewardClaim
import com.hecate.pet.domain.TacticalMatchRecord
import com.hecate.pet.domain.TeamSelection
import kotlinx.coroutines.delay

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
    PetTab("Islas", "◈"), PetTab("Arena", "⚔"), PetTab("Cartas", "▤"), PetTab("Mazos", "▣"), PetTab("Refugio", "⌘")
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
    val tacticalPreferences = remember {
        context.getSharedPreferences("hecate_tactical_collection", android.content.Context.MODE_PRIVATE)
    }
    var tacticalCollection by remember {
        mutableStateOf(TacticalCollectionCodec.decode(tacticalPreferences.getString("collection_v2", null)))
    }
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
    LaunchedEffect(tacticalCollection) {
        tacticalPreferences.edit()
            .putString("collection_v2", TacticalCollectionCodec.encode(tacticalCollection))
            .apply()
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
                    { tab = "Bestiario" }, { tab = "Arena" }, { tab = "Islas" })
                "Bestiario" -> BestiaryPage(
                    Modifier.padding(padding), StarterCatalog.creatures, ownedIds, progress, recruitmentMessage,
                    tacticalCollection.creatureMastery, tacticalCollection.evolutionHistory,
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
                        val result = InventoryRules.evolveOwned(progress, ownedIds, creature, target)
                        if (result != null) {
                            progress = result.progress
                            ownedIds = result.ownedCreatureIds
                            tacticalCollection = TacticalCollectionRules.recordEvolution(
                                tacticalCollection, creature.id, target.id, creature.evolutionItem
                            ) ?: tacticalCollection
                            recruitmentMessage = "${target.name} ha despertado."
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
                "Arena" -> BattleArenaPage(
                    Modifier.padding(padding), ownedIds, progress, tacticalCollection,
                    onPracticeReward = { claim ->
                        progress = claim.progress
                        tacticalCollection = claim.save
                    },
                    onRecordMastery = { creatureId ->
                        TacticalCollectionRules.recordCreatureBattleUse(tacticalCollection, creatureId)?.let { tacticalCollection = it }
                    }
                )
                "Cartas" -> TacticalCardsPage(
                    Modifier.padding(padding), tacticalCollection.ownedCardIds, tacticalCollection.matchHistory,
                    onUnlockCard = { cardId ->
                        val purchase = TacticalCardShopRules.purchase(tacticalCollection, progress, cardId)
                        if (purchase != null) {
                            tacticalCollection = purchase.collection
                            progress = purchase.progress
                            true
                        } else false
                    }
                )
                "Mazos" -> TacticalDeckBuilderPage(
                    Modifier.padding(padding), tacticalCollection.ownedCardIds, tacticalCollection.activeDeckIds,
                    onSaveDeck = { deck ->
                        val updated = TacticalCollectionRules.setActiveDeck(tacticalCollection, deck)
                        if (updated != null) tacticalCollection = updated
                        updated != null
                    }
                )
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
                        if (GameSaveStore.claimDailyMission(context)) {
                            val withExperience = Progression.addExperience(progress, 35)
                            progress = withExperience.copy(
                                inventory = withExperience.inventory +
                                    ("semilla-ancestral" to ((withExperience.inventory["semilla-ancestral"] ?: 0) + 1))
                            )
                            dailyMissionClaimed = true
                        }
                    }
                ) {
                    if (GameSaveStore.claimDailyTraining(context)) {
                        progress = Progression.addExperience(progress, 50)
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
private fun LivingIslandScene(onTap: () -> Unit) {
    val context = LocalContext.current
    var manualOffset by remember { mutableStateOf(0f) }
    var lunarCrystalCollected by remember { mutableStateOf(false) }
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
                            manualOffset = (manualOffset + dragAmount.x).coerceIn(-size.width * .22f, size.width * .22f)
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
                                GameSaveStore.save(
                                    context,
                                    currentSave.progress.copy(inventory = updatedInventory),
                                    currentSave.ownedCreatureIds
                                )
                                lunarCrystalTotal = updatedInventory["lunar-crystal"] ?: lunarCrystalTotal
                                lunarCrystalCollected = true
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
                val cy = h * .54f + drift.dp.toPx()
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
                    if (lunarCrystalCollected) "✦ CRISTAL +1 · TOTAL $lunarCrystalTotal" else "✧ CRISTAL LUNAR · $lunarCrystalTotal",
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
                Text("✦  ARRASTRA PARA MOVER · TOCA EL CRISTAL  ✦", Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = Gold, fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HomePage(modifier: Modifier, progress: PlayerProgress, count: Int,
                     openBestiary: () -> Unit, openArena: () -> Unit, openIslands: () -> Unit) {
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
        item { LivingIslandScene(openBestiary) }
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
        item { SectionLabel("TU MUNDO", "Explora y fortalece tu vínculo") }
        item { FeatureCard("✧", "Bestiario", "Tus criaturas, rarezas y evoluciones", openBestiary) }
        item { FeatureCard("◈", "Archipiélago", "Seis territorios por descubrir", openIslands) }
        item { FeatureCard("⚔", "Arena", "Duelo local 3 contra 3 · PvP online en desarrollo", openArena) }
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
    val variant = creature.id.hashCode().let { kotlin.math.abs(it % 4) }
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
                else -> {
                    moveTo(w*.22f,h*.67f); quadraticTo(w*.22f,h*.40f,w*.48f,h*.40f)
                    quadraticTo(w*.76f,h*.37f,w*.82f,h*.68f); lineTo(w*.70f,h*.86f)
                    lineTo(w*.35f,h*.86f); close()
                }
            }
        }
        drawPath(body, main)
        if (variant == 2 || variant == 3) {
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
        if (variant == 1) {
            val tail = Path().apply {
                moveTo(w*.25f,h*.68f); quadraticTo(w*.02f,h*.76f,w*.15f,h*.92f)
                quadraticTo(w*.18f,h*.79f,w*.34f,h*.79f); close()
            }
            drawPath(tail, main)
        }
        drawOval(main.copy(alpha=.96f), topLeft=Offset(w*.34f,h*.19f), size=Size(w*.39f,h*.39f))
        if (variant == 0 || creature.element == com.hecate.pet.domain.Element.SHADOW) {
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
    creatureMastery: Map<String, CreatureMastery>,
    evolutionHistory: List<CreatureEvolutionRecord>,
    onRecruit: (Creature) -> Unit,
    onEvolve: (Creature, Creature) -> Unit
) {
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
            if (recruitmentMessage != null) Text(recruitmentMessage, color = Violet, fontSize = 11.sp)
        }
        items(creatures, key = { it.id }) { creature ->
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
                    val mastery = creatureMastery[creature.id] ?: CreatureMastery()
                    val masteryLevel = TacticalCollectionRules.masteryLevel(mastery)
                    Text("✦ CRIATURA VINCULADA", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
                    Text("MAESTRÍA $masteryLevel / 100 · ${mastery.experience} XP · ${mastery.battlesUsed} duelos", color = Violet, fontSize = 9.sp)
                    Text("DISTINTIVO · ${TacticalCollectionRules.masteryTitle(mastery)}", color = Gold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    evolutionHistory.lastOrNull { it.baseCreatureId == creature.id || it.evolvedCreatureId == creature.id }?.let {
                        Text("✧ DESPERTAR REGISTRADO · ${it.baseCreatureId} → ${it.evolvedCreatureId}", color = Gold, fontSize = 8.sp)
                    }
                    LinearProgressIndicator(
                        progress = { if (masteryLevel >= 100) 1f else (mastery.experience % 100) / 100f },
                        modifier = Modifier.fillMaxWidth(), color = Violet, trackColor = Edge
                    )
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
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(rival.name, color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    LinearProgressIndicator(progress = { rival.hp.toFloat() / rival.maxHp.toFloat() }, modifier = Modifier.fillMaxWidth().height(7.dp), color = Color(0xFFE69BBA), trackColor = Edge)
                    Text(rival.hp.toString() + "/" + rival.maxHp + " HP", color = Muted, fontSize = 9.sp)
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
    val switchIndex = team.fighters.indices.firstOrNull { it != team.activeIndex && !team.fighters[it].isKnockedOut }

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
                    if (switchIndex != null) OutlinedButton(onClick = { perform(BattleAction.SWITCH, switchIndex) }, modifier = Modifier.fillMaxWidth()) { Text("Cambiar criatura", color = Gold) }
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
private fun TacticalDuelPanel(
    progress: PlayerProgress,
    collection: TacticalCollectionSave,
    onPracticeReward: (TacticalRewardClaim) -> Unit
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val prefs = remember { context.getSharedPreferences("hecate_tactical_deck", android.content.Context.MODE_PRIVATE) }
    val savedDeck = remember { prefs.getString("deck_ids", "").orEmpty().split(",").filter { it.isNotBlank() } }
    val catalog = TacticalCardCatalog.byId
    val playableDeck = remember(savedDeck) {
        val valid = runCatching { TacticalCardEngine.validateDeck(savedDeck, catalog.keys, catalog) }.isSuccess
        if (valid) savedDeck else TacticalCardCatalog.cards.filter { it.rarity != TacticalRarity.LEGENDARY }.take(20).map { it.id }
    }
    val rivalDeck = remember { TacticalDeckPresets.all.values.toList().random() }
    val rivalDeckName = remember(rivalDeck) {
        TacticalDeckPresets.all.entries.firstOrNull { it.value == rivalDeck }?.key ?: "Local"
    }
    val initial = remember(playableDeck) {
        TacticalCardEngine.createBattle(
            allies = List(3) { TacticalFighter(maxHealth = 30) },
            enemies = List(3) { TacticalFighter(maxHealth = 30) },
            orderedDeck = playableDeck.shuffled()
        )
    }
    var state by remember(playableDeck) { mutableStateOf(initial) }
    var battleId by remember(playableDeck) { mutableStateOf(java.util.UUID.randomUUID().toString()) }
    val rivalInitial = remember(rivalDeck) {
        TacticalCardEngine.createBattle(
            allies = List(3) { TacticalFighter(maxHealth = 30) },
            enemies = List(3) { TacticalFighter(maxHealth = 30) },
            orderedDeck = rivalDeck.shuffled()
        )
    }
    var rivalState by remember(rivalDeck) { mutableStateOf(rivalInitial) }
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var rewardClaimed by remember { mutableStateOf(false) }
    var showFullCardRules by remember { mutableStateOf(false) }
    LaunchedEffect(selectedCardId) { showFullCardRules = false }
    var message by remember { mutableStateOf("Elige una carta de tu mano y después selecciona un objetivo.") }
    var battleLog by remember { mutableStateOf(listOf("El duelo comienza. La primera mano está preparada.")) }
    var combatEvents by remember { mutableStateOf(emptyList<TacticalBattleEvent>()) }
    var lastCombatEvent by remember { mutableStateOf<TacticalBattleEvent?>(null) }
    LaunchedEffect(lastCombatEvent) {
        if (lastCombatEvent != null) {
            delay(220)
            lastCombatEvent = null
        }
    }
    val selectedCard = selectedCardId?.let { catalog[it] }
    val selectionPulse = rememberInfiniteTransition(label = "selected-card-pulse")
    val selectionScale by selectionPulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "selected-card-scale"
    )

    PanelCard {
        val outcome = TacticalBattleOutcome.winner(state)
        val reward = TacticalPracticeRewards.forResult(outcome)
        Text("ARENA TÁCTICA · CARTAS 3V3", color = Gold, fontSize = 10.sp, letterSpacing = 1.7.sp)
        Text("Rival local · mazo $rivalDeckName · sin conexión PvP online.", color = Muted, fontSize = 9.sp)
        if (outcome != TacticalWinner.NONE) {
            Text(
                when (outcome) {
                    TacticalWinner.PLAYER -> "VICTORIA · recompensa ${if (rewardClaimed) "recibida" else "disponible"}: ${reward.experience} XP · ${reward.coins} monedas"
                    TacticalWinner.RIVAL -> "DERROTA · recompensa ${if (rewardClaimed) "recibida" else "disponible"}: ${reward.experience} XP · ${reward.coins} monedas"
                    TacticalWinner.DRAW -> "EMPATE · recompensa ${if (rewardClaimed) "recibida" else "disponible"}: ${reward.experience} XP · ${reward.coins} monedas"
                    TacticalWinner.NONE -> ""
                },
                color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
            Text("El entrenamiento concede XP y monedas blandas; los puntos PvP competitivos siguen en cero.", color = Muted, fontSize = 9.sp)
            if (!rewardClaimed) {
                Button(
                    onClick = {
                        if (!rewardClaimed) {
                            val claim = TacticalCollectionRules.claimPracticeReward(
                                collection, progress, battleId, outcome, state.turn
                            )
                            if (claim != null) {
                                onPracticeReward(claim)
                                rewardClaimed = true
                                message = "Recompensa añadida al refugio: +${reward.experience} XP y +${reward.coins} monedas. Registro guardado."
                            } else {
                                rewardClaimed = true
                                message = "Esta partida ya fue reclamada o no cumple los requisitos de recompensa."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                ) { Text("Reclamar recompensa de entrenamiento") }
            } else {
                Text("Recompensa guardada en tu mochila.", color = Gold, fontSize = 10.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ENERGÍA ${state.energy}/${TacticalCardEngine.MAX_ENERGY}", color = Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("TURNO ${state.turn}/${TacticalBattleOutcome.MAX_TURNS}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Text("MANO ${state.hand.size}/${TacticalCardEngine.MAX_HAND} · MAZO ${state.drawPile.size} · DESCARTE ${state.discardPile.size}", color = Muted, fontSize = 9.sp)
        Text("RIVAL · energía ${rivalState.energy}/${TacticalCardEngine.MAX_ENERGY} · mano ${rivalState.hand.size} · mazo ${rivalState.drawPile.size} · descarte ${rivalState.discardPile.size}", color = Muted, fontSize = 9.sp)
        Text("TUS CRIATURAS", color = Gold, fontSize = 9.sp)
        state.allies.forEachIndexed { index, fighter ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Aliado ${index + 1} · ${fighter.health}/${fighter.maxHealth} HP · escudo ${fighter.shield}/${TacticalCardEngine.MAX_SHIELD}", color = if (fighter.isDefeated) Muted else Ink, fontSize = 10.sp)
                LinearProgressIndicator(
                    progress = { fighter.health.toFloat() / fighter.maxHealth.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = Gold,
                    trackColor = Edge
                )
                LinearProgressIndicator(
                    progress = { fighter.shield.toFloat() / TacticalCardEngine.MAX_SHIELD.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = Violet,
                    trackColor = Edge
                )
            }
        }
        Text("RIVALES · TOCA PARA ELEGIR OBJETIVO", color = Gold, fontSize = 9.sp)
        state.enemies.forEachIndexed { index, fighter ->
            val targetPulse by animateFloatAsState(
                targetValue = if (lastCombatEvent?.team == TacticalTeam.ENEMIES && lastCombatEvent?.targetIndex == index) 1.045f else 1f,
                animationSpec = tween(160),
                label = "enemy-impact-$index"
            )
            OutlinedButton(
                onClick = {
                    val card = selectedCard
                    if (card != null && card.target == TacticalTarget.ENEMY) {
                        runCatching { TacticalCardEngine.play(state, card.id, index, catalog) }
                            .onSuccess { result ->
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                state = result.state
                                selectedCardId = null
                                message = "${card.effect.displayName()}: ${result.appliedPower} aplicados${if (result.defeatedTarget) " · objetivo derrotado" else ""}."
                                val event = result.event
                                combatEvents = combatEvents + event
                                lastCombatEvent = event
                                val kindLabel = when (event.kind) {
                                    com.hecate.pet.domain.TacticalEventKind.DAMAGE -> "Daño"
                                    com.hecate.pet.domain.TacticalEventKind.PIERCING_DAMAGE -> "Daño perforante"
                                    com.hecate.pet.domain.TacticalEventKind.SHIELD_GAINED -> "Escudo"
                                    com.hecate.pet.domain.TacticalEventKind.HEALTH_RESTORED -> "Curación"
                                }
                                battleLog = (battleLog + "$kindLabel · ${card.name} · Rival ${event.targetIndex + 1} · HP ${event.healthBefore}→${event.healthAfter} · escudo ${event.shieldBefore}→${event.shieldAfter} · ${event.appliedPower} aplicado${if (event.defeatedTarget) " · derrotado" else ""}.").takeLast(8)
                            }.onFailure { message = it.message ?: "No se pudo jugar la carta." }
                    } else message = "Selecciona primero una carta de ataque."
                },
                enabled = outcome == TacticalWinner.NONE && selectedCard != null && selectedCard.target == TacticalTarget.ENEMY && TacticalCardEngine.canTarget(state, selectedCard, index),
                modifier = Modifier.fillMaxWidth().graphicsLayer {
                    scaleX = targetPulse
                    scaleY = targetPulse
                }
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Rival ${index + 1} · ${fighter.health}/${fighter.maxHealth} HP · escudo ${fighter.shield}/${TacticalCardEngine.MAX_SHIELD}", color = if (fighter.isDefeated) Muted else Ink, fontSize = 10.sp)
                    LinearProgressIndicator(
                        progress = { fighter.health.toFloat() / fighter.maxHealth.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = Color(0xFFE06A9B),
                        trackColor = Edge
                    )
                    LinearProgressIndicator(
                        progress = { fighter.shield.toFloat() / TacticalCardEngine.MAX_SHIELD.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = Violet,
                        trackColor = Edge
                    )
                }
            }
        }
        Text("TU MANO · TOCA UNA CARTA PARA PREPARARLA", color = Gold, fontSize = 9.sp)
        state.hand.forEach { id ->
            val card = catalog[id] ?: return@forEach
            OutlinedButton(
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedCardId = if (selectedCardId == id) null else id
                },
                modifier = Modifier.fillMaxWidth().graphicsLayer {
                    val scale = if (selectedCardId == id) selectionScale else 1f
                    scaleX = scale
                    scaleY = scale
                },
                enabled = outcome == TacticalWinner.NONE &&
                    card.energyCost <= state.energy &&
                    (0..2).any { TacticalCardEngine.canTarget(state, card, it) },
                border = BorderStroke(1.dp, if (selectedCardId == id) Gold else rarityColor(card.rarity.displayName()).copy(alpha = .65f))
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text((if (selectedCardId == id) "◆ " else "") + card.name + " · ${card.energyCost} energía", color = if (selectedCardId == id) Gold else Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${card.family.displayName()} · ${card.rarity.displayName()} · ${card.affinity.uppercase()} · ${card.effect.displayName()} ${card.power}", color = Muted, fontSize = 8.sp)
                }
            }
        }
        selectedCard?.let { card ->
            PanelCard {
                Text("CARTA PREPARADA", color = Gold, fontSize = 9.sp, letterSpacing = 1.2.sp)
                Text(card.name, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("${card.rarity.displayName()} · ${card.family.displayName()} · Afinidad ${card.affinity}", color = Muted, fontSize = 9.sp)
                Text("Coste ${card.energyCost} energía · ${card.effect.displayName()} ${card.power} · " + (if (card.target == TacticalTarget.ALLY) "objetivo aliado" else "objetivo rival"), color = Violet, fontSize = 10.sp)
                OutlinedButton(
                    onClick = { showFullCardRules = !showFullCardRules },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (showFullCardRules) "Ocultar reglas" else "Ver reglas completas", fontSize = 9.sp) }
                if (showFullCardRules) {
                    val fullRule = when (card.effect) {
                        TacticalEffect.DAMAGE -> "Inflige hasta ${card.power} de daño. El escudo del objetivo absorbe el daño antes que la salud."
                        TacticalEffect.PIERCING_DAMAGE -> "Inflige hasta ${card.power} de daño directamente a la salud e ignora el escudo."
                        TacticalEffect.SHIELD -> "Añade hasta ${card.power} de escudo al aliado, sin superar el límite de ${TacticalCardEngine.MAX_SHIELD}."
                        TacticalEffect.HEAL -> "Restaura hasta ${card.power} puntos de salud al aliado, sin superar su salud máxima."
                    }
                    Text(fullRule, color = Ink, fontSize = 10.sp)
                    Text("La carta se descarta después de jugarse. El coste se resta de la energía actual.", color = Muted, fontSize = 9.sp)
                }
                Text(
                    if (card.energyCost > state.energy) "Energía insuficiente: necesitas ${card.energyCost - state.energy} más."
                    else if ((0..2).none { TacticalCardEngine.canTarget(state, card, it) }) "No hay objetivos válidos para esta carta."
                    else "Elige un objetivo válido para resolver el efecto.",
                    color = Muted, fontSize = 9.sp
                )
                OutlinedButton(
                    onClick = { selectedCardId = null },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Cancelar selección", fontSize = 9.sp) }
            }
        }
        if (selectedCard?.target == TacticalTarget.ALLY) {
            Text("Selecciona una criatura aliada para aplicar el efecto:", color = Muted, fontSize = 9.sp)
            state.allies.forEachIndexed { index, fighter ->
                val targetPulse by animateFloatAsState(
                    targetValue = if (lastCombatEvent?.team == TacticalTeam.ALLIES && lastCombatEvent?.targetIndex == index) 1.045f else 1f,
                    animationSpec = tween(160),
                    label = "ally-impact-$index"
                )
                OutlinedButton(
                    onClick = {
                        runCatching { TacticalCardEngine.play(state, selectedCard.id, index, catalog) }
                            .onSuccess { result ->
                                state = result.state
                                selectedCardId = null
                                message = "${selectedCard.effect.displayName()}: ${result.appliedPower} aplicados${if (result.defeatedTarget) " · aliado derrotado" else ""}."
                                val event = result.event
                                combatEvents = combatEvents + event
                                lastCombatEvent = event
                                val kindLabel = when (event.kind) {
                                    com.hecate.pet.domain.TacticalEventKind.DAMAGE -> "Daño"
                                    com.hecate.pet.domain.TacticalEventKind.PIERCING_DAMAGE -> "Daño perforante"
                                    com.hecate.pet.domain.TacticalEventKind.SHIELD_GAINED -> "Escudo"
                                    com.hecate.pet.domain.TacticalEventKind.HEALTH_RESTORED -> "Curación"
                                }
                                battleLog = (battleLog + "$kindLabel · ${selectedCard.name} · Aliado ${event.targetIndex + 1} · HP ${event.healthBefore}→${event.healthAfter} · escudo ${event.shieldBefore}→${event.shieldAfter} · ${event.appliedPower} aplicado${if (event.defeatedTarget) " · derrotado" else ""}.").takeLast(8)
                            }.onFailure { message = it.message ?: "No se pudo jugar la carta." }
                    },
                    enabled = outcome == TacticalWinner.NONE && TacticalCardEngine.canTarget(state, selectedCard, index),
                    modifier = Modifier.fillMaxWidth().graphicsLayer {
                        scaleX = targetPulse
                        scaleY = targetPulse
                    }
                ) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Aliado ${index + 1} · ${fighter.health}/${fighter.maxHealth} HP · escudo ${fighter.shield}", fontSize = 10.sp)
                        LinearProgressIndicator(
                            progress = { fighter.health.toFloat() / fighter.maxHealth.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(5.dp),
                            color = Gold,
                            trackColor = Edge
                        )
                        LinearProgressIndicator(
                            progress = { fighter.shield.toFloat() / TacticalCardEngine.MAX_SHIELD.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = Violet,
                            trackColor = Edge
                        )
                    }
                }
            }
        }
        Text(message, color = Gold, fontSize = 10.sp)
        if (outcome != TacticalWinner.NONE) {
            val totalDamage = combatEvents.filter { it.effect == TacticalEffect.DAMAGE || it.effect == TacticalEffect.PIERCING_DAMAGE }.sumOf { it.appliedPower }
            val totalHealing = combatEvents.filter { it.effect == TacticalEffect.HEAL }.sumOf { it.appliedPower }
            val totalShield = combatEvents.filter { it.effect == TacticalEffect.SHIELD }.sumOf { it.appliedPower }
            PanelCard {
                Text("RESUMEN DE TU EQUIPO", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
                Text("Daño aplicado: $totalDamage · Salud restaurada: $totalHealing · Escudo generado: $totalShield", color = Ink, fontSize = 10.sp)
                Text("${combatEvents.size} cartas resueltas en este duelo.", color = Muted, fontSize = 9.sp)
            }
        }
        lastCombatEvent?.let { event ->
            val absorbed = (event.shieldBefore - event.shieldAfter).coerceAtLeast(0)
            if (absorbed > 0) {
                Text("ESCUDO · ha absorbido $absorbed de daño. Protección restante: ${event.shieldAfter}.", color = Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            } else if (event.effect == TacticalEffect.SHIELD) {
                Text("BARRERA LUNAR · +${event.appliedPower} de escudo.", color = Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            if (event.effect == TacticalEffect.HEAL) {
                Text("+${event.appliedPower} HP · la criatura recupera salud.", color = Color(0xFF75D6A0), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("REGISTRO DEL DUELO", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
            battleLog.forEach { entry -> Text("• $entry", color = Muted, fontSize = 9.sp) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (TacticalBattleOutcome.isFinished(state)) {
                        message = "La partida terminó. Reinicia para jugar otra."
                    } else {
                        // Sincroniza los HP y escudos tras las acciones del jugador antes de simular al rival.
                        rivalState = rivalState.copy(allies = state.enemies, enemies = state.allies)
                        val previousDiscardCount = rivalState.discardPile.size
                        rivalState = TacticalRivalAi.playTurn(rivalState, catalog)
                        val rivalPlayed = rivalState.discardPile.drop(previousDiscardCount).mapNotNull { catalog[it]?.name }
                        battleLog = (battleLog + rivalPlayed.map { "El rival juega $it." }).takeLast(5)
                        state = state.copy(
                            allies = rivalState.enemies,
                            enemies = rivalState.allies
                        )
                        if (!TacticalBattleOutcome.isFinished(state)) {
                            val energyBefore = state.energy
                            val handBefore = state.hand.size
                            val recycledDiscard = state.drawPile.isEmpty() && state.discardPile.isNotEmpty()
                            state = TacticalCardEngine.beginTurn(state)
                            val energyGained = state.energy - energyBefore
                            val cardDrawn = state.hand.size > handBefore
                            val recycleNote = if (recycledDiscard && cardDrawn) " · descarte reciclado" else ""
                            val turnSummary = "Tu turno · +$energyGained energía · ${if (cardDrawn) "1 carta robada" else "sin robo (mano llena o mazo vacío)"}$recycleNote."
                            message = "El rival ha actuado. $turnSummary"
                            battleLog = (battleLog + turnSummary).takeLast(8)
                        } else {
                            message = "El duelo ha terminado."
                        }
                    }
                    selectedCardId = null
                },
                enabled = outcome == TacticalWinner.NONE,
                modifier = Modifier.weight(1f)
            ) { Text("Finalizar turno", fontSize = 10.sp) }
            Button(
                onClick = {
                    state = initial
                    rivalState = rivalInitial
                    battleId = java.util.UUID.randomUUID().toString()
                    selectedCardId = null
                    rewardClaimed = false
                    combatEvents = emptyList()
                    lastCombatEvent = null
                    message = "Duelo táctico reiniciado."
                    battleLog = listOf("Nuevo duelo: la arena vuelve a estar preparada.")
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
            ) { Text("Reiniciar", fontSize = 10.sp) }
        }
        if (playableDeck != savedDeck) {
            Text("Estás usando un mazo de prueba. Completa y valida 20 cartas en la pestaña Mazos para usar tu mazo guardado.", color = Muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun BattleArenaPage(
    modifier: Modifier,
    ownedIds: Set<String>,
    progress: PlayerProgress,
    tacticalCollection: TacticalCollectionSave,
    onPracticeReward: (TacticalRewardClaim) -> Unit,
    onRecordMastery: (String) -> Unit
) {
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
    var masteryRecorded by remember(selectedIds) { mutableStateOf(false) }
    LaunchedEffect(battle.winner) {
        if (battle.winner != null && !masteryRecorded) {
            selectedIds.forEach(onRecordMastery)
            masteryRecorded = true
        }
    }
    val team = battle.team(battle.turn)
    val active = team.active
    val skill = SkillCatalog.byElement.getValue(active.element)
    val switchIndex = team.fighters.indices.firstOrNull { it != team.activeIndex && !team.fighters[it].isKnockedOut }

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
            SectionLabel("ARENA · 3 CONTRA 3", "Combate local contra la IA")
            Text("Esta versión permite entrenar contra la IA local. El PvP online, el matchmaking y las clasificaciones aún necesitan un servidor.", color = Muted, fontSize = 11.sp)
        }
        item { BattleStage(battle) }
        item { TacticalDuelPanel(progress, tacticalCollection, onPracticeReward) }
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
                    if (switchIndex != null) OutlinedButton(onClick = { perform(BattleAction.SWITCH, switchIndex) }, modifier = Modifier.fillMaxWidth()) { Text("Cambiar criatura", color = Gold) }
                }
            }
        } else if (battle.winner != null) {
            item {
                Button(onClick = { battle = BattleEngine.createMatch(playerTeam, rivalTeam); masteryRecorded = false }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)) { Text("Nueva partida de prueba") }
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
    var craftingMessage by remember { mutableStateOf<String?>(null) }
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
            Text("MISIÓN DIARIA · RASTROS DEL VELO", color = Gold, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Text("Investiga las huellas junto al santuario y recupera una semilla ancestral.", color = Muted, fontSize = 11.sp)
            Text("Recompensa: 35 XP + 1 semilla ancestral", color = Violet, fontSize = 10.sp)
            Button(
                onClick = onDailyMission,
                enabled = !dailyMissionClaimed && progress.level < Progression.MAX_LEVEL,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
            ) {
                Text(if (dailyMissionClaimed) "Misión completada hoy" else "Reclamar recompensa de misión")
            }
        }
        PanelCard {
            Text("MOCHILA", color = Gold, fontSize = 11.sp, letterSpacing = 2.sp)
            if (progress.inventory.isEmpty()) Text("Tu mochila está vacía.", color = Muted, fontSize = 12.sp)
            progress.inventory.forEach { (item, amount) ->
                val displayName = if (item == "moon-coins") "Monedas lunares" else item.replace('-', ' ')
                Text(displayName + "  ×  " + amount, color = Ink, fontSize = 12.sp)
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


@Composable
private fun TacticalCardsPage(
    modifier: Modifier,
    ownedCardIds: Set<String>,
    matchHistory: List<TacticalMatchRecord>,
    onUnlockCard: (String) -> Boolean
) {
    var selectedFamily by remember { mutableStateOf<TacticalCardFamily?>(null) }
    val families = listOf(
        TacticalCardFamily.ASSAULT,
        TacticalCardFamily.GUARD,
        TacticalCardFamily.BOND,
        TacticalCardFamily.RITUAL,
        TacticalCardFamily.RELIC
    )
    val visibleCards = TacticalCardCatalog.cards.filter { selectedFamily == null || it.family == selectedFamily }
    var unlockMessage by remember { mutableStateOf<String?>(null) }

    Page(modifier) {
        SectionLabel("ARCHIVO TÁCTICO", "Colección ${ownedCardIds.size} / ${TacticalCardCatalog.cards.size}")
        Text("Desbloquea nuevas cartas con monedas lunares. Las cartas poseídas se pueden usar en la Forja.", color = Muted, fontSize = 10.sp)
        LinearProgressIndicator(
            progress = { ownedCardIds.size.toFloat() / TacticalCardCatalog.cards.size.toFloat() },
            modifier = Modifier.fillMaxWidth(), color = Gold, trackColor = Edge
        )
        unlockMessage?.let { Text(it, color = Gold, fontSize = 10.sp) }
        if (matchHistory.isNotEmpty()) {
            PanelCard {
                Text("HISTORIAL RECIENTE", color = Gold, fontSize = 9.sp, letterSpacing = 1.sp)
                matchHistory.takeLast(5).asReversed().forEach { record ->
                    val resultLabel = when (record.winner) {
                        TacticalWinner.PLAYER -> "Victoria"
                        TacticalWinner.RIVAL -> "Derrota"
                        TacticalWinner.DRAW -> "Empate"
                        TacticalWinner.NONE -> "En curso"
                    }
                    Text("$resultLabel · ${record.turns} turnos · ${record.battleId.take(8)}", color = Ink, fontSize = 9.sp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = selectedFamily == null,
                onClick = { selectedFamily = null },
                label = { Text("Todas · 40", fontSize = 9.sp) }
            )
            families.take(2).forEach { family ->
                FilterChip(
                    selected = selectedFamily == family,
                    onClick = { selectedFamily = if (selectedFamily == family) null else family },
                    label = { Text(family.displayName(), fontSize = 9.sp) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            families.drop(2).forEach { family ->
                FilterChip(
                    selected = selectedFamily == family,
                    onClick = { selectedFamily = if (selectedFamily == family) null else family },
                    label = { Text(family.displayName(), fontSize = 9.sp) }
                )
            }
        }
        visibleCards.forEach { card ->
            val owned = card.id in ownedCardIds
            val price = TacticalCardShopRules.price(card)
            PanelCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(card.name, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(card.family.displayName() + " · " + card.affinity.uppercase(), color = Gold, fontSize = 9.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("✦ " + card.energyCost, color = Violet, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(card.rarity.displayName(), color = Muted, fontSize = 9.sp)
                    }
                }
                Text(card.effect.displayName() + " · potencia " + card.power, color = Muted, fontSize = 10.sp)
                Text(if (card.target == TacticalTarget.ENEMY) "Objetivo: rival" else "Objetivo: aliado", color = Muted, fontSize = 9.sp)
                if (owned) {
                    Text("✦ CARTA POSEÍDA", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                } else {
                    Button(
                        onClick = { unlockMessage = if (onUnlockCard(card.id)) "${card.name} desbloqueada." else "Necesitas $price monedas lunares para desbloquearla." },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                    ) { Text("Desbloquear · $price monedas") }
                }
            }
        }
        Text("La propiedad y los desbloqueos se guardan en este dispositivo. El PvP online sigue pendiente.", color = Muted, fontSize = 9.sp)
    }
}

private fun TacticalCardFamily.displayName(): String = when (this) {
    TacticalCardFamily.ASSAULT -> "Asalto"
    TacticalCardFamily.GUARD -> "Guardia"
    TacticalCardFamily.BOND -> "Vínculo"
    TacticalCardFamily.RITUAL -> "Ritual"
    TacticalCardFamily.RELIC -> "Reliquia"
}

private fun TacticalRarity.displayName(): String = when (this) {
    TacticalRarity.COMMON -> "Común"
    TacticalRarity.RARE -> "Rara"
    TacticalRarity.EPIC -> "Épica"
    TacticalRarity.LEGENDARY -> "Legendaria"
}

private fun TacticalEffect.displayName(): String = when (this) {
    TacticalEffect.DAMAGE -> "Daño"
    TacticalEffect.PIERCING_DAMAGE -> "Daño perforante"
    TacticalEffect.SHIELD -> "Escudo"
    TacticalEffect.HEAL -> "Curación"
}


@Composable
private fun TacticalDeckBuilderPage(
    modifier: Modifier,
    ownedCardIds: Set<String>,
    savedDeckIds: List<String>,
    onSaveDeck: (List<String>) -> Boolean
) {
    val context = LocalContext.current
    val deckPreferences = remember {
        context.getSharedPreferences("hecate_tactical_deck", android.content.Context.MODE_PRIVATE)
    }
    var deck by remember {
        mutableStateOf(
            (savedDeckIds.ifEmpty { deckPreferences.getString("deck_ids", "").orEmpty().split(",").filter { it.isNotBlank() } })
                .filter { it in ownedCardIds }
        )
    }
    var feedback by remember { mutableStateOf<String?>(null) }
    var matchupResults by remember { mutableStateOf<List<com.hecate.pet.domain.TacticalDeckBalanceSimulator.Matchup>>(emptyList()) }

    LaunchedEffect(deck) {
        deckPreferences.edit().putString("deck_ids", deck.joinToString(",")).apply()
    }
    val cards = TacticalCardCatalog.byId
    val collection = ownedCardIds

    val unknownDeckCards = deck.count { it !in cards }
    val deckSummary = TacticalDeckAnalysis.summarize(deck.filter { it in cards }, cards)
    Page(modifier) {
        SectionLabel("FORJA DE MAZOS", "Prepara tu estrategia")
        if (unknownDeckCards > 0) Text("Hay $unknownDeckCards cartas antiguas o desconocidas. Retíralas y valida el mazo.", color = Gold, fontSize = 10.sp)
        PanelCard {
            Text("ANÁLISIS DE ESTRATEGIA", color = Gold, fontSize = 10.sp, letterSpacing = 1.5.sp)
            Text("Coste medio: ${"%.1f".format(deckSummary.averageCost)} energía · Legendarias: ${deckSummary.legendary}", color = Ink, fontSize = 11.sp)
            Text("Asalto ${deckSummary.assault} · Guardia ${deckSummary.guard} · Vínculo ${deckSummary.bond}", color = Muted, fontSize = 10.sp)
            Text("Ritual ${deckSummary.ritual} · Reliquias ${deckSummary.relic}", color = Muted, fontSize = 10.sp)
            Button(
                onClick = {
                    matchupResults = runCatching { TacticalDeckBalanceSimulator.simulateAll() }.getOrDefault(emptyList())
                    feedback = if (matchupResults.isNotEmpty()) "Simulación terminada: 12 enfrentamientos, dos órdenes de salida por pareja." else "No se pudo completar la simulación."
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
            ) { Text("Simular balance de los 4 mazos") }
            if (matchupResults.isNotEmpty()) {
                Text("RESULTADOS · 12 PARTIDAS", color = Gold, fontSize = 9.sp)
                matchupResults.forEach { result ->
                    Text(
                        "${result.firstDeck} vs ${result.secondDeck} · ${result.firstWins}-${result.secondWins}-${result.draws} · ${result.totalTurns} turnos",
                        color = Ink, fontSize = 9.sp
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("CARTAS EN EL MAZO", color = Gold, fontSize = 10.sp, letterSpacing = 1.5.sp)
            Text("${deck.size} / ${TacticalCardEngine.DECK_SIZE}", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (deck.size.toFloat() / TacticalCardEngine.DECK_SIZE.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = Gold,
            trackColor = Edge
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    deck = emptyList()
                    feedback = "Mazo vaciado."
                },
                enabled = deck.isNotEmpty(),
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
            ) { Text("Vaciar") }
            Button(
                onClick = {
                    val error = TacticalDeckRules.validationMessage(deck, collection, cards)
                    feedback = when {
                        error != null -> error
                        onSaveDeck(deck) -> "¡Mazo válido y guardado en tu colección!"
                        else -> "No se pudo guardar el mazo."
                    }
                },
                enabled = deck.size == TacticalCardEngine.DECK_SIZE,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
            ) { Text("Validar mazo") }
        }
        feedback?.let { Text(it, color = Gold, fontSize = 10.sp) }
        Text("Solo puedes añadir cartas poseídas. Máximo 2 copias por carta y 1 por legendaria.", color = Muted, fontSize = 9.sp)
        Text("MAZOS PREPARADOS", color = Gold, fontSize = 9.sp, letterSpacing = 1.2.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Asalto", "Control").forEach { preset ->
                OutlinedButton(
                    onClick = {
                        deck = TacticalDeckPresets.get(preset).orEmpty().filter { it in ownedCardIds }
                        feedback = "Mazo $preset cargado. Puedes modificarlo antes de validar."
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                ) { Text(preset, fontSize = 10.sp) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Defensa", "Luna").forEach { preset ->
                OutlinedButton(
                    onClick = {
                        deck = TacticalDeckPresets.get(preset).orEmpty().filter { it in ownedCardIds }
                        feedback = "Mazo $preset cargado. Puedes modificarlo antes de validar."
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                ) { Text(preset, fontSize = 10.sp) }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(TacticalCardCatalog.cards.filter { it.id in ownedCardIds }, key = { it.id }) { card ->
                val copies = TacticalDeckRules.count(deck, card.id)
                PanelCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(card.name, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(card.family.displayName() + " · " + card.rarity.displayName() + " · " + card.affinity, color = Gold, fontSize = 9.sp)
                            Text(card.effect.displayName() + " " + card.power + " · coste " + card.energyCost, color = Muted, fontSize = 9.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("×$copies", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        deck = TacticalDeckRules.remove(deck, card.id) ?: deck
                                        feedback = null
                                    },
                                    enabled = copies > 0,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                ) { Text("−") }
                                Button(
                                    onClick = {
                                        deck = TacticalDeckRules.add(deck, card) ?: deck
                                        feedback = null
                                    },
                                    enabled = TacticalDeckRules.canAdd(deck, card),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = VioletDeep)
                                ) { Text("+") }
                            }
                        }
                    }
                }
            }
        }
    }
}
