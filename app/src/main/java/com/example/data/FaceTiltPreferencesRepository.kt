package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.FaceTiltSettings
import com.example.model.ScanCadence
import com.example.model.ScreenOrientationTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.faceTiltDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "face_tilt_settings"
)

class FaceTiltPreferencesRepository(private val context: Context) {

    private object Keys {
        val THRESHOLD_DEGREES = floatPreferencesKey("threshold_degrees")
        val HOLD_DELAY_MS = longPreferencesKey("hold_delay_ms")
        val CADENCE = stringPreferencesKey("scan_cadence")
        val ALLOWED_ROTATIONS = stringSetPreferencesKey("allowed_rotations")
        val RESTORE_AUTO_ROTATE = booleanPreferencesKey("restore_auto_rotate")
        val INVERT_TILT_AXIS = booleanPreferencesKey("invert_tilt_axis")
        val SHOW_CAMERA_PREVIEW = booleanPreferencesKey("show_camera_preview")
        val IN_APP_LIVE_ROTATION = booleanPreferencesKey("in_app_live_rotation")
    }

    val settingsFlow: Flow<FaceTiltSettings> = context.faceTiltDataStore.data.map { prefs ->
        val defaultSettings = FaceTiltSettings()
        val cadence = prefs[Keys.CADENCE]?.let { name ->
            ScanCadence.entries.firstOrNull { it.name == name }
        } ?: defaultSettings.cadence

        val allowed = prefs[Keys.ALLOWED_ROTATIONS]?.mapNotNull { name ->
            ScreenOrientationTarget.entries.firstOrNull { it.name == name }
        }?.toSet()?.takeIf { it.isNotEmpty() } ?: defaultSettings.allowedRotations

        FaceTiltSettings(
            thresholdDegrees = prefs[Keys.THRESHOLD_DEGREES] ?: defaultSettings.thresholdDegrees,
            holdDelayMs = prefs[Keys.HOLD_DELAY_MS] ?: defaultSettings.holdDelayMs,
            cadence = cadence,
            allowedRotations = allowed,
            restoreAutoRotateOnStop = prefs[Keys.RESTORE_AUTO_ROTATE]
                ?: defaultSettings.restoreAutoRotateOnStop,
            invertTiltAxis = prefs[Keys.INVERT_TILT_AXIS] ?: defaultSettings.invertTiltAxis,
            showCameraPreview = prefs[Keys.SHOW_CAMERA_PREVIEW] ?: defaultSettings.showCameraPreview,
            inAppLiveRotation = prefs[Keys.IN_APP_LIVE_ROTATION] ?: defaultSettings.inAppLiveRotation
        )
    }

    suspend fun updateThreshold(degrees: Float) {
        context.faceTiltDataStore.edit { it[Keys.THRESHOLD_DEGREES] = degrees.coerceIn(20f, 55f) }
    }

    suspend fun updateHoldDelay(delayMs: Long) {
        context.faceTiltDataStore.edit { it[Keys.HOLD_DELAY_MS] = delayMs.coerceIn(200L, 2000L) }
    }

    suspend fun updateCadence(cadence: ScanCadence) {
        context.faceTiltDataStore.edit { it[Keys.CADENCE] = cadence.name }
    }

    suspend fun toggleAllowedRotation(target: ScreenOrientationTarget) {
        context.faceTiltDataStore.edit { prefs ->
            val current = prefs[Keys.ALLOWED_ROTATIONS]?.mapNotNull { name ->
                ScreenOrientationTarget.entries.firstOrNull { it.name == name }
            }?.toMutableSet() ?: FaceTiltSettings().allowedRotations.toMutableSet()

            if (target in current) {
                if (current.size > 1) current.remove(target)
            } else {
                current.add(target)
            }
            prefs[Keys.ALLOWED_ROTATIONS] = current.map { it.name }.toSet()
        }
    }

    suspend fun setAllowUpsideDown(allow: Boolean) {
        context.faceTiltDataStore.edit { prefs ->
            val current = prefs[Keys.ALLOWED_ROTATIONS]?.mapNotNull { name ->
                ScreenOrientationTarget.entries.firstOrNull { it.name == name }
            }?.toMutableSet() ?: FaceTiltSettings().allowedRotations.toMutableSet()

            if (allow) {
                current.add(ScreenOrientationTarget.REVERSE_PORTRAIT_180)
            } else if (current.size > 1) {
                current.remove(ScreenOrientationTarget.REVERSE_PORTRAIT_180)
            }
            prefs[Keys.ALLOWED_ROTATIONS] = current.map { it.name }.toSet()
        }
    }

    suspend fun setRestoreAutoRotateOnStop(enabled: Boolean) {
        context.faceTiltDataStore.edit { it[Keys.RESTORE_AUTO_ROTATE] = enabled }
    }

    suspend fun setInvertTiltAxis(inverted: Boolean) {
        context.faceTiltDataStore.edit { it[Keys.INVERT_TILT_AXIS] = inverted }
    }

    suspend fun setShowCameraPreview(show: Boolean) {
        context.faceTiltDataStore.edit { it[Keys.SHOW_CAMERA_PREVIEW] = show }
    }

    suspend fun setInAppLiveRotation(enabled: Boolean) {
        context.faceTiltDataStore.edit { it[Keys.IN_APP_LIVE_ROTATION] = enabled }
    }

    suspend fun resetDefaults() {
        val defaults = FaceTiltSettings()
        context.faceTiltDataStore.edit { prefs ->
            prefs[Keys.THRESHOLD_DEGREES] = defaults.thresholdDegrees
            prefs[Keys.HOLD_DELAY_MS] = defaults.holdDelayMs
            prefs[Keys.CADENCE] = defaults.cadence.name
            prefs[Keys.ALLOWED_ROTATIONS] = defaults.allowedRotations.map { it.name }.toSet()
            prefs[Keys.RESTORE_AUTO_ROTATE] = defaults.restoreAutoRotateOnStop
            prefs[Keys.INVERT_TILT_AXIS] = defaults.invertTiltAxis
            prefs[Keys.SHOW_CAMERA_PREVIEW] = defaults.showCameraPreview
            prefs[Keys.IN_APP_LIVE_ROTATION] = defaults.inAppLiveRotation
        }
    }
}
