package com.hecate.pet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class IslandWorldEngineTest {
    @Test fun movementIsBoundedToIsland() {
        val initial = WorldState(player = WorldActor(WorldPoint(91f, 50f)))
        val next = IslandWorldEngine.step(initial, WorldInput(moveX = 1f))
        assertEquals(92f, next.player.position.x, 0.001f)
    }

    @Test fun collectingCrystalAwardsExperienceOnce() {
        val initial = WorldState(
            player = WorldActor(WorldPoint(72f, 72f)),
            crystals = listOf(WorldCrystal("near", WorldPoint(77f, 72f)))
        )
        val first = IslandWorldEngine.step(initial, WorldInput())
        val second = IslandWorldEngine.step(first, WorldInput())
        assertEquals(1, first.collectedCrystals)
        assertEquals(10, first.experienceAwarded)
        assertEquals(10, second.experienceAwarded)
    }

    @Test fun attackDefeatsNearbyEnemyAndAwardsExperience() {
        val initial = WorldState(
            player = WorldActor(WorldPoint(50f, 68f)),
            crystals = emptyList(),
            enemies = listOf(WorldEnemy("near", WorldPoint(55f, 68f), health = 20))
        )
        val next = IslandWorldEngine.step(initial, WorldInput(attack = true))
        assertFalse(next.enemies.single().alive)
        assertEquals(1, next.defeatedEnemies)
        assertEquals(40, next.experienceAwarded)
    }

    @Test fun distantEnemyDoesNotTakeDamage() {
        val initial = WorldState(
            player = WorldActor(WorldPoint(10f, 35f)),
            crystals = emptyList(),
            enemies = listOf(WorldEnemy("far", WorldPoint(80f, 80f)))
        )
        val next = IslandWorldEngine.step(initial, WorldInput(attack = true))
        assertEquals(45, next.enemies.single().health)
    }
}
