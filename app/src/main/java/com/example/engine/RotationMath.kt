package com.example.engine

import com.example.model.ScreenOrientationTarget
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceLandmark
import kotlin.math.abs
import kotlin.math.atan2

object RotationMath {

    /**
     * Computes the relative clockwise tilt angle (in degrees, -180..+180) of the user's face
     * relative to the current upright image orientation.
     *
     * Uses eye-line vector when both eye landmarks are available, falling back to ML Kit's
     * headEulerAngleZ.
     */
    fun computeRelativeFaceAngleDegrees(face: Face, invertAxis: Boolean): Float {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position

        val rawAngle = if (leftEye != null && rightEye != null) {
            val dx = (leftEye.x - rightEye.x).toDouble()
            val dy = (leftEye.y - rightEye.y).toDouble()
            Math.toDegrees(atan2(dy, dx)).toFloat()
        } else {
            -face.headEulerAngleZ
        }

        return if (invertAxis) -rawAngle else rawAngle
    }

    /**
     * Normalizes any angle in degrees into [0, 360).
     */
    fun normalizeDegrees(degrees: Float): Float {
        val mod = degrees % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    /**
     * Returns signed shortest angular distance from `fromDeg` to `toDeg` in (-180, 180].
     */
    fun signedAngularDistance(fromDeg: Float, toDeg: Float): Float {
        var diff = (toDeg - fromDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff <= -180f) diff += 360f
        return diff
    }

    /**
     * Resolves the desired [ScreenOrientationTarget] given the absolute face angle in natural
     * device coordinates [0, 360), applying hysteresis around [currentRotation].
     */
    fun resolveTargetRotation(
        absoluteFaceDeg: Float,
        currentRotation: ScreenOrientationTarget,
        thresholdDegrees: Float,
        allowedTargets: Set<ScreenOrientationTarget>
    ): ScreenOrientationTarget {
        val validTargets = allowedTargets.ifEmpty { setOf(ScreenOrientationTarget.PORTRAIT_0) }

        // If current rotation is allowed and face is still inside the hysteresis deadzone, keep it
        if (currentRotation in validTargets) {
            val distFromCurrent = abs(signedAngularDistance(currentRotation.degrees.toFloat(), absoluteFaceDeg))
            if (distFromCurrent <= thresholdDegrees) {
                return currentRotation
            }
        }

        // Otherwise pick the allowed target closest to the absolute face angle
        return validTargets.minByOrNull { target ->
            abs(signedAngularDistance(target.degrees.toFloat(), absoluteFaceDeg))
        } ?: currentRotation
    }
}

/**
 * Stateful debouncer / hold-timer ensuring the user's head stays in a new orientation
 * continuously for [holdDelayMs] before committing a screen rotation.
 */
class RotationStabilizer {
    private var pendingTarget: ScreenOrientationTarget? = null
    private var pendingSinceMs: Long = 0L

    data class StepResult(
        val committedRotation: ScreenOrientationTarget,
        val pendingRotation: ScreenOrientationTarget?,
        val pendingProgress: Float,
        val changed: Boolean
    )

    fun reset() {
        pendingTarget = null
        pendingSinceMs = 0L
    }

    fun update(
        desiredTarget: ScreenOrientationTarget,
        activeRotation: ScreenOrientationTarget,
        holdDelayMs: Long,
        nowMs: Long
    ): StepResult {
        if (desiredTarget == activeRotation) {
            pendingTarget = null
            pendingSinceMs = 0L
            return StepResult(
                committedRotation = activeRotation,
                pendingRotation = null,
                pendingProgress = 0f,
                changed = false
            )
        }

        if (pendingTarget != desiredTarget) {
            pendingTarget = desiredTarget
            pendingSinceMs = nowMs
        }

        val elapsed = (nowMs - pendingSinceMs).coerceAtLeast(0L)
        val safeDelay = holdDelayMs.coerceAtLeast(1L)
        val progress = (elapsed.toFloat() / safeDelay.toFloat()).coerceIn(0f, 1f)

        return if (elapsed >= holdDelayMs) {
            pendingTarget = null
            pendingSinceMs = 0L
            StepResult(
                committedRotation = desiredTarget,
                pendingRotation = null,
                pendingProgress = 0f,
                changed = true
            )
        } else {
            StepResult(
                committedRotation = activeRotation,
                pendingRotation = desiredTarget,
                pendingProgress = progress,
                changed = false
            )
        }
    }
}
