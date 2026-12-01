package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FaceTiltPreferencesRepository
import com.example.engine.FaceRotationCoordinator
import com.example.engine.SystemRotationController
import com.example.model.FaceTelemetry
import com.example.model.FaceTiltSettings
import com.example.model.ScanCadence
import com.example.model.ScreenOrientationTarget
import com.example.service.FaceRotationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatus(
    val hasCameraPermission: Boolean = false,
    val canWriteSettings: Boolean = false,
    val hasNotificationPermission: Boolean = true
)

data class FaceTiltUiState(
    val settings: FaceTiltSettings = FaceTiltSettings(),
    val telemetry: FaceTelemetry = FaceTelemetry(),
    val permissions: PermissionStatus = PermissionStatus()
)

class FaceTiltViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferencesRepository = FaceTiltPreferencesRepository(appContext)
    private val permissionStatusFlow = MutableStateFlow(readPermissions())

    val uiState: StateFlow<FaceTiltUiState> = combine(
        preferencesRepository.settingsFlow,
        FaceRotationCoordinator.telemetry,
        permissionStatusFlow
    ) { settings, telemetry, permissions ->
        FaceRotationCoordinator.updateSettings(settings)
        FaceTiltUiState(
            settings = settings,
            telemetry = telemetry,
            permissions = permissions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FaceTiltUiState(permissions = readPermissions())
    )

    fun refreshPermissions() {
        val updated = readPermissions()
        permissionStatusFlow.value = updated
        if (updated.hasCameraPermission) {
            FaceRotationCoordinator.refreshBinding(appContext)
        }
    }

    private fun readPermissions(): PermissionStatus {
        val hasCamera = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val canWrite = SystemRotationController.canWriteSettings(appContext)

        return PermissionStatus(
            hasCameraPermission = hasCamera,
            canWriteSettings = canWrite,
            hasNotificationPermission = hasNotifications
        )
    }

    fun startSystemService() {
        val intent = FaceRotationService.startIntent(appContext)
        ContextCompat.startForegroundService(appContext, intent)
    }

    fun stopSystemService() {
        appContext.stopService(FaceRotationService.stopIntent(appContext))
    }

    fun toggleSystemService() {
        if (uiState.value.telemetry.isServiceRunning) {
            stopSystemService()
        } else {
            startSystemService()
        }
    }

    fun updateThreshold(degrees: Float) {
        viewModelScope.launch { preferencesRepository.updateThreshold(degrees) }
    }

    fun updateHoldDelay(delayMs: Long) {
        viewModelScope.launch { preferencesRepository.updateHoldDelay(delayMs) }
    }

    fun updateCadence(cadence: ScanCadence) {
        viewModelScope.launch { preferencesRepository.updateCadence(cadence) }
    }

    fun toggleAllowedRotation(target: ScreenOrientationTarget) {
        viewModelScope.launch { preferencesRepository.toggleAllowedRotation(target) }
    }

    fun setAllowUpsideDown(allow: Boolean) {
        viewModelScope.launch { preferencesRepository.setAllowUpsideDown(allow) }
    }

    fun setRestoreAutoRotateOnStop(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setRestoreAutoRotateOnStop(enabled) }
    }

    fun setInvertTiltAxis(inverted: Boolean) {
        viewModelScope.launch { preferencesRepository.setInvertTiltAxis(inverted) }
    }

    fun setShowCameraPreview(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowCameraPreview(show)
            FaceRotationCoordinator.refreshBinding(appContext)
        }
    }

    fun setInAppLiveRotation(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setInAppLiveRotation(enabled)
            FaceRotationCoordinator.refreshBinding(appContext)
        }
    }

    fun resetDefaults() {
        viewModelScope.launch { preferencesRepository.resetDefaults() }
    }
}
