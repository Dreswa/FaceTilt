package com.example.model

import android.content.pm.ActivityInfo
import android.view.Surface
import androidx.annotation.StringRes
import com.example.R

enum class ScreenOrientationTarget(
    val surfaceRotation: Int,
    val degrees: Int,
    val activityOrientation: Int,
    val shortLabel: String,
    @StringRes val labelRes: Int
) {
    PORTRAIT_0(
        surfaceRotation = Surface.ROTATION_0,
        degrees = 0,
        activityOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
        shortLabel = "0°",
        labelRes = R.string.orientation_0
    ),
    LANDSCAPE_90(
        surfaceRotation = Surface.ROTATION_90,
        degrees = 90,
        activityOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
        shortLabel = "90°",
        labelRes = R.string.orientation_90
    ),
    REVERSE_PORTRAIT_180(
        surfaceRotation = Surface.ROTATION_180,
        degrees = 180,
        activityOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT,
        shortLabel = "180°",
        labelRes = R.string.orientation_180
    ),
    REVERSE_LANDSCAPE_270(
        surfaceRotation = Surface.ROTATION_270,
        degrees = 270,
        activityOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE,
        shortLabel = "270°",
        labelRes = R.string.orientation_270
    );

    companion object {
        fun fromSurfaceRotation(rotation: Int): ScreenOrientationTarget {
            return entries.firstOrNull { it.surfaceRotation == rotation } ?: PORTRAIT_0
        }
    }
}

enum class ScanCadence(
    val intervalMs: Long,
    @StringRes val labelRes: Int
) {
    ECO(650L, R.string.tuning_power_eco),
    BALANCED(250L, R.string.tuning_power_balanced),
    FLUID(100L, R.string.tuning_power_fluid)
}

data class FaceTiltSettings(
    val thresholdDegrees: Float = 35f,
    val holdDelayMs: Long = 750L,
    val cadence: ScanCadence = ScanCadence.BALANCED,
    val allowedRotations: Set<ScreenOrientationTarget> = setOf(
        ScreenOrientationTarget.PORTRAIT_0,
        ScreenOrientationTarget.LANDSCAPE_90,
        ScreenOrientationTarget.REVERSE_LANDSCAPE_270
    ),
    val restoreAutoRotateOnStop: Boolean = true,
    val invertTiltAxis: Boolean = false,
    val showCameraPreview: Boolean = true,
    val inAppLiveRotation: Boolean = true
) {
    val allowUpsideDown: Boolean
        get() = ScreenOrientationTarget.REVERSE_PORTRAIT_180 in allowedRotations
}

data class NormalizedPoint(
    val x: Float,
    val y: Float
)

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class NormalizedFaceOverlay(
    val boundingBox: NormalizedRect,
    val leftEye: NormalizedPoint?,
    val rightEye: NormalizedPoint?,
    val noseBase: NormalizedPoint?
)

data class FaceTelemetry(
    val isCameraActive: Boolean = false,
    val isServiceRunning: Boolean = false,
    val isServicePaused: Boolean = false,
    val faceDetected: Boolean = false,
    val relativeTiltDegrees: Float = 0f,
    val absoluteFaceDegrees: Float = 0f,
    val currentScreenRotation: ScreenOrientationTarget = ScreenOrientationTarget.PORTRAIT_0,
    val targetRotation: ScreenOrientationTarget = ScreenOrientationTarget.PORTRAIT_0,
    val pendingRotation: ScreenOrientationTarget? = null,
    val pendingProgress: Float = 0f,
    val overlay: NormalizedFaceOverlay? = null,
    val cameraError: String? = null,
    val lastRotationChangedMs: Long = 0L
)
