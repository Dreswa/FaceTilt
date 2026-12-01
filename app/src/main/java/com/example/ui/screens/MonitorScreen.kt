package com.example.ui.screens

import android.view.ViewGroup
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.engine.FaceRotationCoordinator
import com.example.model.ScreenOrientationTarget
import com.example.ui.FaceTiltUiState
import com.example.ui.components.FaceCameraOverlay
import com.example.ui.components.HorizonCompassDial
import com.example.ui.theme.LocalFaceTiltColors
import java.util.Locale

@Composable
fun MonitorScreen(
    uiState: FaceTiltUiState,
    isWideLayout: Boolean,
    onRequestCameraPermission: () -> Unit,
    onRequestWriteSettings: () -> Unit,
    onToggleSystemService: () -> Unit,
    onToggleAllowedRotation: (ScreenOrientationTarget) -> Unit,
    onToggleShowCameraPreview: (Boolean) -> Unit,
    onToggleInAppLiveRotation: (Boolean) -> Unit,
    onOpenGuideTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isWideLayout) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.05f)
                    .verticalScroll(rememberScrollState())
            ) {
                LiveStudioCard(
                    uiState = uiState,
                    onRequestCameraPermission = onRequestCameraPermission,
                    onToggleShowCameraPreview = onToggleShowCameraPreview
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MasterControlCard(
                    uiState = uiState,
                    onRequestCameraPermission = onRequestCameraPermission,
                    onRequestWriteSettings = onRequestWriteSettings,
                    onToggleSystemService = onToggleSystemService
                )
                WriteSettingsBanner(
                    visible = uiState.permissions.hasCameraPermission && !uiState.permissions.canWriteSettings,
                    onRequestWriteSettings = onRequestWriteSettings,
                    onOpenGuideTab = onOpenGuideTab
                )
                AllowedOrientationsCard(
                    allowedRotations = uiState.settings.allowedRotations,
                    activeTarget = uiState.telemetry.targetRotation,
                    onToggleAllowedRotation = onToggleAllowedRotation
                )
                QuickModeTogglesCard(
                    uiState = uiState,
                    onToggleInAppLiveRotation = onToggleInAppLiveRotation,
                    onToggleShowCameraPreview = onToggleShowCameraPreview
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MasterControlCard(
                    uiState = uiState,
                    onRequestCameraPermission = onRequestCameraPermission,
                    onRequestWriteSettings = onRequestWriteSettings,
                    onToggleSystemService = onToggleSystemService
                )
                WriteSettingsBanner(
                    visible = uiState.permissions.hasCameraPermission && !uiState.permissions.canWriteSettings,
                    onRequestWriteSettings = onRequestWriteSettings,
                    onOpenGuideTab = onOpenGuideTab
                )
                LiveStudioCard(
                    uiState = uiState,
                    onRequestCameraPermission = onRequestCameraPermission,
                    onToggleShowCameraPreview = onToggleShowCameraPreview
                )
                AllowedOrientationsCard(
                    allowedRotations = uiState.settings.allowedRotations,
                    activeTarget = uiState.telemetry.targetRotation,
                    onToggleAllowedRotation = onToggleAllowedRotation
                )
                QuickModeTogglesCard(
                    uiState = uiState,
                    onToggleInAppLiveRotation = onToggleInAppLiveRotation,
                    onToggleShowCameraPreview = onToggleShowCameraPreview
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun MasterControlCard(
    uiState: FaceTiltUiState,
    onRequestCameraPermission: () -> Unit,
    onRequestWriteSettings: () -> Unit,
    onToggleSystemService: () -> Unit
) {
    val semantic = LocalFaceTiltColors.current
    val telemetry = uiState.telemetry
    val permissions = uiState.permissions

    val statusText = when {
        !permissions.hasCameraPermission -> stringResource(R.string.status_camera_needed)
        telemetry.isServiceRunning && !telemetry.isServicePaused -> stringResource(R.string.status_active_system)
        telemetry.isServiceRunning && telemetry.isServicePaused -> stringResource(R.string.status_paused)
        telemetry.isCameraActive && uiState.settings.inAppLiveRotation -> stringResource(R.string.status_active_in_app)
        else -> stringResource(R.string.status_paused)
    }

    val statusColor = when {
        !permissions.hasCameraPermission -> semantic.warning
        telemetry.isServiceRunning && !telemetry.isServicePaused -> semantic.locked
        telemetry.isCameraActive && uiState.settings.inAppLiveRotation -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("master_control_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleSmall,
                            color = statusColor
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(telemetry.targetRotation.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                val actionLabel = when {
                    !permissions.hasCameraPermission -> stringResource(R.string.action_grant_camera)
                    !permissions.canWriteSettings -> stringResource(R.string.action_grant_write_settings)
                    telemetry.isServiceRunning -> stringResource(R.string.action_stop_service)
                    else -> stringResource(R.string.action_start_service)
                }

                val isRunning = telemetry.isServiceRunning && permissions.hasCameraPermission && permissions.canWriteSettings

                Button(
                    onClick = {
                        when {
                            !permissions.hasCameraPermission -> onRequestCameraPermission()
                            !permissions.canWriteSettings -> onRequestWriteSettings()
                            else -> onToggleSystemService()
                        }
                    },
                    colors = if (isRunning) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("toggle_service_button")
                ) {
                    Icon(
                        imageVector = when {
                            !permissions.hasCameraPermission -> Icons.Rounded.CameraFront
                            !permissions.canWriteSettings -> Icons.Outlined.SettingsSuggest
                            isRunning -> Icons.Rounded.Stop
                            else -> Icons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun WriteSettingsBanner(
    visible: Boolean,
    onRequestWriteSettings: () -> Unit,
    onOpenGuideTab: () -> Unit
) {
    AnimatedVisibility(visible = visible) {
        OutlinedCard(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("write_settings_banner")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.banner_write_settings_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.banner_write_settings_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onRequestWriteSettings,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("grant_write_settings_banner_btn")
                    ) {
                        Text(text = stringResource(R.string.action_open_settings))
                    }
                    FilledTonalButton(
                        onClick = onOpenGuideTab,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_guide_from_banner_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.nav_guide))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStudioCard(
    uiState: FaceTiltUiState,
    onRequestCameraPermission: () -> Unit,
    onToggleShowCameraPreview: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val telemetry = uiState.telemetry
    val semantic = LocalFaceTiltColors.current
    val hasCamera = uiState.permissions.hasCameraPermission
    val showCamera = uiState.settings.showCameraPreview

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    DisposableEffect(lifecycleOwner, hasCamera, showCamera, telemetry.isServiceRunning) {
        if (hasCamera) {
            val surfaceProvider = if (showCamera) previewViewRef?.surfaceProvider else null
            FaceRotationCoordinator.attachActivity(context, lifecycleOwner, surfaceProvider)
        }
        onDispose {
            FaceRotationCoordinator.detachActivity(context, lifecycleOwner)
        }
    }

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_studio_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 4.4f)
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            if (!hasCamera) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraFront,
                                contentDescription = stringResource(R.string.cd_camera_preview),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.perm_camera_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.perm_camera_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onRequestCameraPermission,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("grant_camera_button")
                    ) {
                        Text(text = stringResource(R.string.action_grant_camera))
                    }
                }
            } else {
                if (showCamera) {
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                previewViewRef = this
                                FaceRotationCoordinator.updatePreviewSurface(ctx, surfaceProvider)
                            }
                        },
                        update = { view ->
                            previewViewRef = view
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    FaceCameraOverlay(telemetry = telemetry)
                } else {
                    HorizonCompassDial(
                        telemetry = telemetry,
                        thresholdDegrees = uiState.settings.thresholdDegrees,
                        allowedRotations = uiState.settings.allowedRotations,
                        contentDescriptionText = stringResource(R.string.cd_horizon_dial),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    )
                }

                // Top status + feed toggle bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val badgeColor = when {
                        !telemetry.faceDetected -> MaterialTheme.colorScheme.onSurfaceVariant
                        telemetry.pendingRotation != null -> semantic.pending
                        else -> semantic.locked
                    }
                    val badgeText = when {
                        !telemetry.faceDetected -> stringResource(R.string.label_no_face)
                        telemetry.pendingRotation != null -> stringResource(R.string.label_holding_transition)
                        else -> stringResource(R.string.label_face_locked)
                    }

                    Surface(
                        color = semantic.bezelOverlay,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(
                            width = 1.dp,
                            color = badgeColor.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(50)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor)
                            )
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = { onToggleShowCameraPreview(!showCamera) },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = semantic.bezelOverlay,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_viewfinder_mode_btn")
                    ) {
                        Icon(
                            imageVector = if (showCamera) Icons.Outlined.Explore else Icons.Outlined.Videocam,
                            contentDescription = stringResource(R.string.label_camera_preview)
                        )
                    }
                }

                // Bottom live telemetry strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (telemetry.pendingProgress > 0.01f) {
                        LinearProgressIndicator(
                            progress = { telemetry.pendingProgress },
                            color = semantic.pending,
                            trackColor = semantic.bezelOverlay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }

                    Surface(
                        color = semantic.bezelOverlay,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.label_eye_tilt).uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f)
                                )
                                val tiltFormatted = if (telemetry.faceDetected) {
                                    String.format(Locale.US, "%+.1f°", telemetry.relativeTiltDegrees)
                                } else {
                                    "--.-°"
                                }
                                Text(
                                    text = tiltFormatted,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = androidx.compose.ui.graphics.Color.White
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.label_screen_target).uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = telemetry.pendingRotation?.let {
                                        "→ ${it.shortLabel}"
                                    } ?: telemetry.targetRotation.shortLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (telemetry.pendingRotation != null) {
                                        semantic.pending
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllowedOrientationsCard(
    allowedRotations: Set<ScreenOrientationTarget>,
    activeTarget: ScreenOrientationTarget,
    onToggleAllowedRotation: (ScreenOrientationTarget) -> Unit
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.label_allowed_orientations),
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScreenOrientationTarget.entries.forEach { target ->
                    val selected = target in allowedRotations
                    val isCurrent = target == activeTarget
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleAllowedRotation(target) },
                        label = {
                            Text(
                                text = target.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = when {
                                    selected && isCurrent -> Icons.Rounded.Check
                                    target == ScreenOrientationTarget.PORTRAIT_0 ||
                                        target == ScreenOrientationTarget.REVERSE_PORTRAIT_180 ->
                                        Icons.Rounded.StayCurrentPortrait
                                    else -> Icons.Rounded.StayCurrentLandscape
                                },
                                contentDescription = stringResource(target.labelRes),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        border = if (isCurrent) {
                            FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                                selectedBorderWidth = 1.5.dp
                            )
                        } else {
                            FilterChipDefaults.filterChipBorder(enabled = true, selected = selected)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_orientation_${target.degrees}")
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickModeTogglesCard(
    uiState: FaceTiltUiState,
    onToggleInAppLiveRotation: (Boolean) -> Unit,
    onToggleShowCameraPreview: (Boolean) -> Unit
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingToggleRow(
                title = stringResource(R.string.label_in_app_preview),
                description = stringResource(R.string.desc_in_app_preview),
                icon = Icons.Rounded.ScreenRotation,
                checked = uiState.settings.inAppLiveRotation,
                onCheckedChange = onToggleInAppLiveRotation,
                testTag = "switch_in_app_rotation"
            )
            SettingToggleRow(
                title = stringResource(R.string.label_camera_preview),
                description = stringResource(R.string.desc_camera_preview),
                icon = if (uiState.settings.showCameraPreview) {
                    Icons.Outlined.Videocam
                } else {
                    Icons.Outlined.VideocamOff
                },
                checked = uiState.settings.showCameraPreview,
                onCheckedChange = onToggleShowCameraPreview,
                testTag = "switch_show_camera"
            )
        }
    }
}

@Composable
fun SettingToggleRow(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}
