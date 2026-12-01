package com.example

import com.example.engine.RotationMath
import com.example.engine.RotationStabilizer
import com.example.model.ScreenOrientationTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RotationMathTest {

    @Test
    fun normalizeDegrees_wrapsNegativeAndLargeAngles() {
        assertEquals(270f, RotationMath.normalizeDegrees(-90f), 0.01f)
        assertEquals(0f, RotationMath.normalizeDegrees(360f), 0.01f)
        assertEquals(45f, RotationMath.normalizeDegrees(405f), 0.01f)
    }

    @Test
    fun resolveTargetRotation_respectsHysteresisDeadzone() {
        val allowed = setOf(
            ScreenOrientationTarget.PORTRAIT_0,
            ScreenOrientationTarget.LANDSCAPE_90,
            ScreenOrientationTarget.REVERSE_LANDSCAPE_270
        )

        // Within +/- 35 deg of 0 stays PORTRAIT_0
        assertEquals(
            ScreenOrientationTarget.PORTRAIT_0,
            RotationMath.resolveTargetRotation(34f, ScreenOrientationTarget.PORTRAIT_0, 35f, allowed)
        )
        assertEquals(
            ScreenOrientationTarget.PORTRAIT_0,
            RotationMath.resolveTargetRotation(326f, ScreenOrientationTarget.PORTRAIT_0, 35f, allowed)
        )

        // Beyond 35 deg toward 90 switches to LANDSCAPE_90
        assertEquals(
            ScreenOrientationTarget.LANDSCAPE_90,
            RotationMath.resolveTargetRotation(55f, ScreenOrientationTarget.PORTRAIT_0, 35f, allowed)
        )
    }

    @Test
    fun resolveTargetRotation_skipsDisallowedUpsideDown() {
        val allowedWithout180 = setOf(
            ScreenOrientationTarget.PORTRAIT_0,
            ScreenOrientationTarget.LANDSCAPE_90,
            ScreenOrientationTarget.REVERSE_LANDSCAPE_270
        )

        val resolved = RotationMath.resolveTargetRotation(
            absoluteFaceDeg = 175f,
            currentRotation = ScreenOrientationTarget.PORTRAIT_0,
            thresholdDegrees = 35f,
            allowedTargets = allowedWithout180
        )
        assertEquals(ScreenOrientationTarget.LANDSCAPE_90, resolved)
    }

    @Test
    fun rotationStabilizer_requiresHoldDelayBeforeCommitting() {
        val stabilizer = RotationStabilizer()

        val t0 = stabilizer.update(
            desiredTarget = ScreenOrientationTarget.LANDSCAPE_90,
            activeRotation = ScreenOrientationTarget.PORTRAIT_0,
            holdDelayMs = 800L,
            nowMs = 1000L
        )
        assertFalse(t0.changed)
        assertEquals(ScreenOrientationTarget.PORTRAIT_0, t0.committedRotation)
        assertEquals(ScreenOrientationTarget.LANDSCAPE_90, t0.pendingRotation)
        assertEquals(0f, t0.pendingProgress, 0.01f)

        val tHalf = stabilizer.update(
            desiredTarget = ScreenOrientationTarget.LANDSCAPE_90,
            activeRotation = ScreenOrientationTarget.PORTRAIT_0,
            holdDelayMs = 800L,
            nowMs = 1400L
        )
        assertFalse(tHalf.changed)
        assertEquals(0.5f, tHalf.pendingProgress, 0.01f)

        val tDone = stabilizer.update(
            desiredTarget = ScreenOrientationTarget.LANDSCAPE_90,
            activeRotation = ScreenOrientationTarget.PORTRAIT_0,
            holdDelayMs = 800L,
            nowMs = 1850L
        )
        assertTrue(tDone.changed)
        assertEquals(ScreenOrientationTarget.LANDSCAPE_90, tDone.committedRotation)
        assertNull(tDone.pendingRotation)
    }
}
