package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.example.MainActivity
import com.example.R
import com.example.data.FaceTiltPreferencesRepository
import com.example.engine.FaceRotationCoordinator
import com.example.engine.SystemRotationController
import com.example.model.ScreenOrientationTarget
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class FaceRotationService : LifecycleService() {

    companion object {
        const val CHANNEL_ID = "face_rotation_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.action.START_FACE_ROTATION"
        const val ACTION_PAUSE = "com.example.action.PAUSE_FACE_ROTATION"
        const val ACTION_RESUME = "com.example.action.RESUME_FACE_ROTATION"
        const val ACTION_STOP = "com.example.action.STOP_FACE_ROTATION"

        fun startIntent(context: Context): Intent =
            Intent(context, FaceRotationService::class.java).apply { action = ACTION_START }

        fun stopIntent(context: Context): Intent =
            Intent(context, FaceRotationService::class.java).apply { action = ACTION_STOP }
    }

    private lateinit var preferencesRepository: FaceTiltPreferencesRepository
    private var lastAppliedTarget: ScreenOrientationTarget? = null
    private var isPaused: Boolean = false

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = FaceTiltPreferencesRepository(applicationContext)
        createNotificationChannel()

        val initialNotification = buildNotification(
            target = SystemRotationController.getCurrentDisplayRotation(this),
            paused = false
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                } else {
                    0
                }
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        FaceRotationCoordinator.onServiceStarted(applicationContext, this)

        lifecycleScope.launch {
            preferencesRepository.settingsFlow.collect { settings ->
                FaceRotationCoordinator.updateSettings(settings)
            }
        }

        lifecycleScope.launch {
            FaceRotationCoordinator.telemetry
                .map { Triple(it.targetRotation, it.isServicePaused, it.faceDetected) }
                .distinctUntilChanged()
                .collect { (target, paused, _) ->
                    isPaused = paused
                    if (!paused && target != lastAppliedTarget) {
                        lastAppliedTarget = target
                        SystemRotationController.applySystemRotation(applicationContext, target)
                    }
                    updateNotification(target, paused)
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_PAUSE -> {
                isPaused = true
                FaceRotationCoordinator.onServicePausedChanged(applicationContext, true)
                updateNotification(
                    lastAppliedTarget ?: SystemRotationController.getCurrentDisplayRotation(this),
                    true
                )
            }
            ACTION_RESUME -> {
                isPaused = false
                FaceRotationCoordinator.onServicePausedChanged(applicationContext, false)
                updateNotification(
                    lastAppliedTarget ?: SystemRotationController.getCurrentDisplayRotation(this),
                    false
                )
            }
            ACTION_STOP -> {
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        val restore = kotlinx.coroutines.runBlocking {
            runCatching { preferencesRepository.settingsFlow.first().restoreAutoRotateOnStop }
                .getOrDefault(true)
        }
        if (restore) {
            SystemRotationController.restoreSystemAutoRotate(applicationContext)
        }
        FaceRotationCoordinator.onServiceStopped(applicationContext)
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(target: ScreenOrientationTarget, paused: Boolean) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(target, paused))
    }

    private fun buildNotification(target: ScreenOrientationTarget, paused: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleActionIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FaceRotationService::class.java).apply {
                action = if (paused) ACTION_RESUME else ACTION_PAUSE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPendingIntent = PendingIntent.getService(
            this,
            2,
            stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = if (paused) {
            getString(R.string.status_paused)
        } else {
            "${getString(R.string.notif_title_active)} • ${getString(target.labelRes)}"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_rotate)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .addAction(
                0,
                getString(if (paused) R.string.notif_action_resume else R.string.notif_action_pause),
                toggleActionIntent
            )
            .addAction(
                0,
                getString(R.string.notif_action_stop),
                stopPendingIntent
            )
            .build()
    }
}
