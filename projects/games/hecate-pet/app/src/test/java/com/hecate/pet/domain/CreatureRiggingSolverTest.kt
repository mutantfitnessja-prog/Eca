package com.hecate.pet.domain

import com.hecate.pet.domain.rigging.BendSide
import com.hecate.pet.domain.rigging.Fabrik
import com.hecate.pet.domain.rigging.Point2
import com.hecate.pet.domain.rigging.TwoBoneIk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class CreatureRiggingSolverTest {
    @Test
    fun fabrikReachesReachableTargetWithoutChangingSegmentLengths() {
        val input = listOf(Point2(0f, 0f), Point2(2f, 0f), Point2(4f, 0f))
        val solved = Fabrik.solve(input, Point2(2f, 2f))

        assertEquals(input.first(), solved.first())
        assertTrue((solved.last() - Point2(2f, 2f)).getDistance() <= 0.1f)
        assertEquals(2f, (solved[1] - solved[0]).getDistance(), 0.01f)
        assertEquals(2f, (solved[2] - solved[1]).getDistance(), 0.01f)
    }

    @Test
    fun fabrikDoesNotStretchAnUnreachableChain() {
        val input = listOf(Point2(0f, 0f), Point2(1f, 0f), Point2(2f, 0f))
        val solved = Fabrik.solve(input, Point2(10f, 0f))

        assertEquals(input.first(), solved.first())
        assertEquals(1f, (solved[1] - solved[0]).getDistance(), 0.001f)
        assertEquals(1f, (solved[2] - solved[1]).getDistance(), 0.001f)
        assertEquals(2f, (solved.last() - solved.first()).getDistance(), 0.001f)
    }

    @Test
    fun fabrikRejectsZeroLengthSegments() {
        assertThrows(IllegalArgumentException::class.java) {
            Fabrik.solve(listOf(Point2.Zero, Point2.Zero), Point2(1f, 1f))
        }
    }

    @Test
    fun twoBoneIkKeepsBendSideAndSegmentLengths() {
        val input = listOf(Point2(0f, 0f), Point2(1f, 0f), Point2(2f, 0f))
        val solved = TwoBoneIk.solve(input, Point2(1.2f, 0.5f), BendSide.POSITIVE)

        assertEquals(input.first(), solved.first())
        assertEquals(1f, (solved[1] - solved[0]).getDistance(), 0.001f)
        assertEquals(1f, (solved[2] - solved[1]).getDistance(), 0.001f)
        assertEquals(BendSide.POSITIVE.sign, TwoBoneIk.bendSide(solved))
    }

    @Test
    fun twoBoneIkClampsTargetsBeyondReach() {
        val input = listOf(Point2(0f, 0f), Point2(1f, 0f), Point2(2f, 0f))
        val solved = TwoBoneIk.solve(input, Point2(20f, 0f), BendSide.NEGATIVE)

        assertEquals(1f, (solved[1] - solved[0]).getDistance(), 0.001f)
        assertEquals(1f, (solved[2] - solved[1]).getDistance(), 0.001f)
        assertTrue((solved.last() - solved.first()).getDistance() <= 2f)
    }

    @Test
    fun twoBoneIkRejectsWrongChainShape() {
        assertThrows(IllegalArgumentException::class.java) {
            TwoBoneIk.solve(listOf(Point2.Zero, Point2(1f, 0f)), Point2(1f, 1f), BendSide.POSITIVE)
        }
    }
}
