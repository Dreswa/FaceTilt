package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.FaceTelemetry
import com.example.model.NormalizedFaceOverlay
import com.example.model.ScreenOrientationTarget
import com.example.ui.theme.LocalFaceTiltColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws mirrored face corner brackets and eye-line horizon indicator directly over the
 * front-camera PreviewView.
 */
@Composable
fun FaceCameraOverlay(
    telemetry: FaceTelemetry,
    modifier: Modifier = Modifier
) {
    val semantic = LocalFaceTiltColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val activeColor = when {
        !telemetry.faceDetected -> MaterialTheme.colorScheme.outline
        telemetry.pendingRotation != null -> semantic.pending
        else -> semantic.locked
    }

    val animatedProgress by animateFloatAsState(
        targetValue = telemetry.pendingProgress,
        animationSpec = spring(stiffness = 500f),
        label = "pendingProgress"
    )

    val overlay = telemetry.overlay

    Canvas(modifier = modifier.fillMaxSize()) {
        if (overlay != null && telemetry.faceDetected) {
            drawFaceHud(
                overlay = overlay,
                analysisAspect = 3f / 4f,
                accentColor = activeColor,
                pendingColor = semantic.pending,
                pendingProgress = animatedProgress
            )
        } else {
            // Subtle center reticle when looking for a face
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) * 0.24f
            drawCircle(
                color = primaryColor.copy(alpha = 0.28f),
                radius = radius,
                center = center,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                )
            )
        }
    }
}

private fun DrawScope.drawFaceHud(
    overlay: NormalizedFaceOverlay,
    analysisAspect: Float,
    accentColor: Color,
    pendingColor: Color,
    pendingProgress: Float
) {
    val canvasAspect = size.width / size.height.coerceAtLeast(1f)
    val effectiveAspect = if (size.width > size.height) 4f / 3f else analysisAspect

    val drawnWidth: Float
    val drawnHeight: Float
    val offsetX: Float
    val offsetY: Float

    if (canvasAspect > effectiveAspect) {
        drawnWidth = size.width
        drawnHeight = size.width / effectiveAspect
        offsetX = 0f
        offsetY = (size.height - drawnHeight) / 2f
    } else {
        drawnHeight = size.height
        drawnWidth = size.height * effectiveAspect
        offsetX = (size.width - drawnWidth) / 2f
        offsetY = 0f
    }

    fun mapX(nx: Float): Float = offsetX + nx * drawnWidth
    fun mapY(ny: Float): Float = offsetY + ny * drawnHeight

    val left = mapX(overlay.boundingBox.left)
    val top = mapY(overlay.boundingBox.top)
    val right = mapX(overlay.boundingBox.right)
    val bottom = mapY(overlay.boundingBox.bottom)

    val boxW = (right - left).coerceAtLeast(24f)
    val boxH = (bottom - top).coerceAtLeast(24f)
    val cornerLen = min(boxW, boxH) * 0.22f
    val strokeW = 3.dp.toPx()

    // Draw crisp corner brackets
    val corners = listOf(
        // Top-left
        Offset(left, top + cornerLen) to Offset(left, top),
        Offset(left, top) to Offset(left + cornerLen, top),
        // Top-right
        Offset(right - cornerLen, top) to Offset(right, top),
        Offset(right, top) to Offset(right, top + cornerLen),
        // Bottom-left
        Offset(left, bottom - cornerLen) to Offset(left, bottom),
        Offset(left, bottom) to Offset(left + cornerLen, bottom),
        // Bottom-right
        Offset(right - cornerLen, bottom) to Offset(right, bottom),
        Offset(right, bottom) to Offset(right, bottom - cornerLen)
    )
    corners.forEach { (start, end) ->
        drawLine(
            color = accentColor,
            start = start,
            end = end,
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }

    // Eye-to-eye horizon line
    val lEye = overlay.leftEye
    val rEye = overlay.rightEye
    if (lEye != null && rEye != null) {
        val p1 = Offset(mapX(rEye.x), mapY(rEye.y))
        val p2 = Offset(mapX(lEye.x), mapY(lEye.y))
        drawLine(
            color = accentColor.copy(alpha = 0.88f),
            start = p1,
            end = p2,
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = accentColor, radius = 4.5.dp.toPx(), center = p1)
        drawCircle(color = accentColor, radius = 4.5.dp.toPx(), center = p2)
    }

    // Hold-delay progress arc centered around nose or face center
    if (pendingProgress > 0.02f) {
        val cx = overlay.noseBase?.let { mapX(it.x) } ?: ((left + right) / 2f)
        val cy = overlay.noseBase?.let { mapY(it.y) } ?: ((top + bottom) / 2f)
        val arcRadius = min(boxW, boxH) * 0.28f
        drawArc(
            color = pendingColor.copy(alpha = 0.25f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(cx - arcRadius, cy - arcRadius),
            size = Size(arcRadius * 2, arcRadius * 2),
            style = Stroke(width = 4.dp.toPx())
        )
        drawArc(
            color = pendingColor,
            startAngle = -90f,
            sweepAngle = 360f * pendingProgress,
            useCenter = false,
            topLeft = Offset(cx - arcRadius, cy - arcRadius),
            size = Size(arcRadius * 2, arcRadius * 2),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Precision Horizon Compass Dial displayed when camera viewfinder is hidden or on calibration views.
 */
@Composable
fun HorizonCompassDial(
    telemetry: FaceTelemetry,
    thresholdDegrees: Float,
    allowedRotations: Set<ScreenOrientationTarget>,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalFaceTiltColors.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.outline

    val animatedTilt by animateFloatAsState(
        targetValue = if (telemetry.faceDetected) telemetry.relativeTiltDegrees else 0f,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.78f),
        label = "tiltDial"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = telemetry.pendingProgress,
        animationSpec = spring(stiffness = 450f),
        label = "dialPendingProgress"
    )

    val activeAccent = when {
        !telemetry.faceDetected -> outline
        telemetry.pendingRotation != null -> semantic.pending
        else -> semantic.locked
    }

    Box(
        modifier = modifier
            .padding(8.dp)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (min(size.width, size.height) / 2f) * 0.86f

            // Ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = if (telemetry.faceDetected) 0.16f else 0.05f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.15f
                ),
                radius = radius * 1.15f,
                center = center
            )

            // Outer bezel ring
            drawCircle(
                color = outline.copy(alpha = 0.45f),
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Threshold deadzone arc around top (0 deg relative to screen)
            drawArc(
                color = primary.copy(alpha = 0.28f),
                startAngle = -90f - thresholdDegrees,
                sweepAngle = thresholdDegrees * 2f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Tick marks every 15 degrees
            for (deg in 0 until 360 step 15) {
                val rad = (deg - 90) * PI / 180.0
                val isCardinal = deg % 90 == 0
                val tickInner = radius * (if (isCardinal) 0.84f else 0.91f)
                val tickOuter = radius * 0.98f
                val targetForDeg = ScreenOrientationTarget.entries.firstOrNull { it.degrees == deg }
                val tickColor = when {
                    isCardinal && targetForDeg != null && targetForDeg in allowedRotations ->
                        if (targetForDeg == telemetry.targetRotation) activeAccent else onSurface.copy(alpha = 0.7f)
                    isCardinal -> outline.copy(alpha = 0.35f)
                    else -> outline.copy(alpha = 0.35f)
                }
                drawLine(
                    color = tickColor,
                    start = Offset(
                        center.x + (tickInner * cos(rad)).toFloat(),
                        center.y + (tickInner * sin(rad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (tickOuter * cos(rad)).toFloat(),
                        center.y + (tickOuter * sin(rad)).toFloat()
                    ),
                    strokeWidth = if (isCardinal) 3.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Hold-delay progress ring
            if (animatedProgress > 0.01f) {
                drawArc(
                    color = semantic.pending,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.74f, center.y - radius * 0.74f),
                    size = Size(radius * 1.48f, radius * 1.48f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Inner rotating phone / horizon bar matching detected face tilt
            val tiltRad = animatedTilt * PI / 180.0
            val barHalf = radius * 0.56f
            val dx = (barHalf * cos(tiltRad)).toFloat()
            val dy = (barHalf * sin(tiltRad)).toFloat()

            // Horizon eye-line
            drawLine(
                color = activeAccent,
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Perpendicular forehead pointer
            val upRad = (animatedTilt - 90f) * PI / 180.0
            val pointerLen = radius * 0.42f
            val tip = Offset(
                center.x + (pointerLen * cos(upRad)).toFloat(),
                center.y + (pointerLen * sin(upRad)).toFloat()
            )
            drawLine(
                color = primary,
                start = center,
                end = tip,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = activeAccent,
                radius = 7.dp.toPx(),
                center = center
            )
            drawCircle(
                color = primary,
                radius = 5.dp.toPx(),
                center = tip
            )

            // Subtle device frame silhouette in center
            val frameW = radius * 0.36f
            val frameH = radius * 0.58f
            drawRoundRect(
                color = onSurface.copy(alpha = 0.16f),
                topLeft = Offset(center.x - frameW / 2f, center.y - frameH / 2f),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(8.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}
