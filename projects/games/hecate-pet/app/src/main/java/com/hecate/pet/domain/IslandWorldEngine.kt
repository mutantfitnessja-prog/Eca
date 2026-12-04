package com.hecate.pet.domain

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Deterministic rules for the real-time island loop.
 * Coordinates are normalized to a 0..100 playfield; callers render the returned state.
 */
data class WorldPoint(val x: Float, val y: Float)

data class WorldActor(
    val position: WorldPoint,
    val health: Int = 100,
    val maxHealth: Int = 100
)

data class WorldCrystal(
    val id: String,
    val position: WorldPoint,
    val collected: Boolean = false
)

data class WorldEnemy(
    val id: String,
    val position: WorldPoint,
    val health: Int = 45,
    val alive: Boolean = true
)

data class WorldState(
    val player: WorldActor = WorldActor(WorldPoint(50f, 68f)),
    val crystals: List<WorldCrystal> = listOf(
        WorldCrystal("crystal-east", WorldPoint(77f, 72f)),
        WorldCrystal("crystal-west", WorldPoint(22f, 70f)),
        WorldCrystal("crystal-north", WorldPoint(51f, 40f))
    ),
    val enemies: List<WorldEnemy> = listOf(WorldEnemy("veil-stalker", WorldPoint(70f, 48f))),
    val collectedCrystals: Int = 0,
    val defeatedEnemies: Int = 0,
    val experienceAwarded: Int = 0,
    val message: String = "Explora la isla y recoge los cristales."
)

data class WorldInput(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val attack: Boolean = false
)

object IslandWorldEngine {
    private const val PLAYER_SPEED = 1.8f
    private const val ENEMY_SPEED = 0.45f
    private const val PLAYER_RADIUS = 3.5f
    private const val PICKUP_RADIUS = 5f
    private const val ATTACK_RADIUS = 12f

    // Rocks and trees are solid obstacles in normalized world coordinates.
    private val obstacles = listOf(
        WorldPoint(35f, 58f), WorldPoint(62f, 62f), WorldPoint(47f, 47f)
    )

    fun step(state: WorldState, input: WorldInput): WorldState {
        val dx = input.moveX.coerceIn(-1f, 1f)
        val dy = input.moveY.coerceIn(-1f, 1f)
        val magnitude = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val candidate = WorldPoint(
            (state.player.position.x + dx / magnitude * PLAYER_SPEED).coerceIn(8f, 92f),
            (state.player.position.y + dy / magnitude * PLAYER_SPEED).coerceIn(30f, 88f)
        )
        val moved = if (obstacles.any { distance(candidate, it) < PLAYER_RADIUS + 4f }) {
            state.player.position
        } else candidate

        val remainingCrystals = state.crystals.map { crystal ->
            if (!crystal.collected && distance(moved, crystal.position) <= PICKUP_RADIUS) {
                crystal.copy(collected = true)
            } else crystal
        }
        val newlyCollected = remainingCrystals.count { it.collected } - state.crystals.count { it.collected }

        var enemies = state.enemies.map { enemy ->
            if (!enemy.alive) enemy else {
                val towardX = moved.x - enemy.position.x
                val towardY = moved.y - enemy.position.y
                val distance = sqrt(towardX * towardX + towardY * towardY)
                if (distance in 0.1f..24f) enemy.copy(
                    position = WorldPoint(
                        enemy.position.x + towardX / distance * ENEMY_SPEED,
                        enemy.position.y + towardY / distance * ENEMY_SPEED
                    )
                ) else enemy
            }
        }

        var playerHealth = state.player.health
        enemies.filter { it.alive && distance(it.position, moved) < 5f }.forEach {
            playerHealth = (playerHealth - 1).coerceAtLeast(0)
        }

        var defeated = 0
        if (input.attack) {
            enemies = enemies.map { enemy ->
                if (enemy.alive && distance(enemy.position, moved) <= ATTACK_RADIUS) {
                    val nextHealth = (enemy.health - 25).coerceAtLeast(0)
                    if (nextHealth == 0) defeated++
                    enemy.copy(health = nextHealth, alive = nextHealth > 0)
                } else enemy
            }
        }

        val totalCollected = state.collectedCrystals + newlyCollected
        val totalDefeated = state.defeatedEnemies + defeated
        val message = when {
            playerHealth == 0 -> "KHAOR ha caído. Vuelve al refugio para recuperarte."
            defeated > 0 -> "Enemigo derrotado: +40 XP."
            newlyCollected > 0 -> "Cristal lunar recogido: +10 XP."
            input.attack -> "Ataque ejecutado."
            moved != state.player.position -> "Explorando la isla..."
            else -> state.message
        }
        return state.copy(
            player = state.player.copy(position = moved, health = playerHealth),
            crystals = remainingCrystals,
            enemies = enemies,
            collectedCrystals = totalCollected,
            defeatedEnemies = totalDefeated,
            experienceAwarded = state.experienceAwarded + newlyCollected * 10 + defeated * 40,
            message = message
        )
    }

    private fun distance(a: WorldPoint, b: WorldPoint): Float {
        val x = a.x - b.x
        val y = a.y - b.y
        return sqrt(x * x + y * y)
    }
}
