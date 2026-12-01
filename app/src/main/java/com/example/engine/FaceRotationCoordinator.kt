package com.example.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.model.FaceTelemetry
import com.example.model.FaceTiltSettings
import com.example.model.NormalizedFaceOverlay
import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.ScreenOrientationTarget
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

object FaceRotationCoordinator {

    private const val TAG = "FaceRotationCoord"

    private val _telemetry = MutableStateFlow(FaceTelemetry())
    val telemetry: StateFlow<FaceTelemetry> = _telemetry.asStateFlow()

    @Volatile
    private var currentSettings: FaceTiltSettings = FaceTiltSettings()

    @Volatile
    private var serviceLifecycleOwner: LifecycleOwner? = null

    @Volatile
    private var activityLifecycleOwner: LifecycleOwner? = null

    @Volatile
    private var previewSurfaceProvider: Preview.SurfaceProvider? = null

    @Volatile
    private var currentDisplayRotation: ScreenOrientationTarget = ScreenOrientationTarget.PORTRAIT_0

    private var cameraProvider: ProcessCameraProvider? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var previewUseCase: Preview? = null

    private val analyzerExecutor = Executors.newSingleThreadExecutor()
    private val stabilizer = RotationStabilizer()
    private val isProcessingFrame = AtomicBoolean(false)

    @Volatile
    private var lastAnalyzedFrameMs: Long = 0L

    private val faceDetector: FaceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setMinFaceSize(0.18f)
            .build()
        FaceDetection.getClient(options)
    }

    fun updateSettings(settings: FaceTiltSettings) {
        currentSettings = settings
    }

    fun refreshBinding(context: Context) {
        rebindCamera(context)
    }

    fun onDisplayRotationChanged(context: Context, rotation: ScreenOrientationTarget) {
        currentDisplayRotation = rotation
        imageAnalysis?.targetRotation = rotation.surfaceRotation
        previewUseCase?.targetRotation = rotation.surfaceRotation
        _telemetry.update { it.copy(currentScreenRotation = rotation) }
    }

    fun onServiceStarted(context: Context, owner: LifecycleOwner) {
        serviceLifecycleOwner = owner
        currentDisplayRotation = SystemRotationController.getCurrentDisplayRotation(context)
        _telemetry.update {
            it.copy(
                isServiceRunning = true,
                isServicePaused = false,
                currentScreenRotation = currentDisplayRotation,
                targetRotation = currentDisplayRotation
            )
        }
        stabilizer.reset()
        rebindCamera(context)
    }

    fun onServicePausedChanged(context: Context, paused: Boolean) {
        _telemetry.update {
            it.copy(
                isServicePaused = paused,
                pendingRotation = null,
                pendingProgress = 0f,
                faceDetected = if (paused) false else it.faceDetected,
                overlay = if (paused) null else it.overlay
            )
        }
        if (paused) {
            stabilizer.reset()
        }
        rebindCamera(context)
    }

    fun onServiceStopped(context: Context) {
        serviceLifecycleOwner = null
        stabilizer.reset()
        _telemetry.update {
            it.copy(
                isServiceRunning = false,
                isServicePaused = false,
                pendingRotation = null,
                pendingProgress = 0f
            )
        }
        rebindCamera(context)
    }

    fun attachActivity(
        context: Context,
        owner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider?
    ) {
        activityLifecycleOwner = owner
        previewSurfaceProvider = surfaceProvider
        currentDisplayRotation = SystemRotationController.getCurrentDisplayRotation(context)
        rebindCamera(context)
    }

    fun updatePreviewSurface(context: Context, surfaceProvider: Preview.SurfaceProvider?) {
        previewSurfaceProvider = surfaceProvider
        rebindCamera(context)
    }

    fun detachActivity(context: Context, owner: LifecycleOwner) {
        if (activityLifecycleOwner === owner) {
            activityLifecycleOwner = null
            previewSurfaceProvider = null
            rebindCamera(context)
        }
    }

    private fun rebindCamera(context: Context) {
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCameraPermission) {
            cameraProvider?.unbindAll()
            _telemetry.update {
                it.copy(
                    isCameraActive = false,
                    faceDetected = false,
                    overlay = null,
                    cameraError = null
                )
            }
            return
        }

        val state = _telemetry.value
        val activeOwner = when {
            serviceLifecycleOwner != null && !state.isServicePaused -> serviceLifecycleOwner
            activityLifecycleOwner != null &&
                (currentSettings.showCameraPreview || currentSettings.inAppLiveRotation) -> activityLifecycleOwner
            else -> null
        }

        if (activeOwner == null) {
            ContextCompat.getMainExecutor(context).execute {
                cameraProvider?.unbindAll()
                _telemetry.update {
                    it.copy(
                        isCameraActive = false,
                        faceDetected = false,
                        overlay = null,
                        pendingRotation = null,
                        pendingProgress = 0f
                    )
                }
            }
            return
        }

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider

                val cameraSelector = when {
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                        CameraSelector.DEFAULT_BACK_CAMERA
                    else -> {
                        _telemetry.update {
                            it.copy(isCameraActive = false, cameraError = "No camera available on device")
                        }
                        return@addListener
                    }
                }

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(640, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val rotation = currentDisplayRotation.surfaceRotation

                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setTargetRotation(rotation)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysisUseCase ->
                        analysisUseCase.setAnalyzer(analyzerExecutor) { imageProxy ->
                            analyzeFrame(imageProxy)
                        }
                    }

                imageAnalysis = analysis

                val surface = previewSurfaceProvider
                val preview = if (surface != null && currentSettings.showCameraPreview) {
                    Preview.Builder()
                        .setTargetRotation(rotation)
                        .build()
                        .also { it.surfaceProvider = surface }
                } else {
                    null
                }
                previewUseCase = preview

                provider.unbindAll()
                if (preview != null) {
                    provider.bindToLifecycle(activeOwner, cameraSelector, preview, analysis)
                } else {
                    provider.bindToLifecycle(activeOwner, cameraSelector, analysis)
                }

                _telemetry.update {
                    it.copy(isCameraActive = true, cameraError = null)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to bind CameraX use cases", t)
                _telemetry.update {
                    it.copy(
                        isCameraActive = false,
                        cameraError = t.localizedMessage ?: "Camera initialization error"
                    )
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun analyzeFrame(imageProxy: ImageProxy) {
        val now = System.currentTimeMillis()
        val settings = currentSettings
        val minInterval = settings.cadence.intervalMs

        if (now - lastAnalyzedFrameMs < minInterval || !isProcessingFrame.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            isProcessingFrame.set(false)
            imageProxy.close()
            return
        }

        lastAnalyzedFrameMs = now
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val uprightWidth = if (rotationDegrees == 90 || rotationDegrees == 270) {
            imageProxy.height
        } else {
            imageProxy.width
        }.coerceAtLeast(1)
        val uprightHeight = if (rotationDegrees == 90 || rotationDegrees == 270) {
            imageProxy.width
        } else {
            imageProxy.height
        }.coerceAtLeast(1)

        val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)

        faceDetector.process(inputImage)
            .addOnSuccessListener { faces ->
                val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                handleDetectedFace(
                    face = primaryFace,
                    uprightWidth = uprightWidth,
                    uprightHeight = uprightHeight,
                    settings = settings,
                    nowMs = System.currentTimeMillis()
                )
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "ML Kit face detection failed", e)
            }
            .addOnCompleteListener {
                isProcessingFrame.set(false)
                imageProxy.close()
            }
    }

    private fun handleDetectedFace(
        face: Face?,
        uprightWidth: Int,
        uprightHeight: Int,
        settings: FaceTiltSettings,
        nowMs: Long
    ) {
        val activeScreen = currentDisplayRotation

        if (face == null) {
            stabilizer.reset()
            _telemetry.update {
                it.copy(
                    faceDetected = false,
                    overlay = null,
                    pendingRotation = null,
                    pendingProgress = 0f,
                    currentScreenRotation = activeScreen
                )
            }
            return
        }

        val relativeTilt = RotationMath.computeRelativeFaceAngleDegrees(
            face = face,
            invertAxis = settings.invertTiltAxis
        )
        val absoluteFaceAngle = RotationMath.normalizeDegrees(
            activeScreen.degrees.toFloat() + relativeTilt
        )

        val desiredTarget = RotationMath.resolveTargetRotation(
            absoluteFaceDeg = absoluteFaceAngle,
            currentRotation = _telemetry.value.targetRotation,
            thresholdDegrees = settings.thresholdDegrees,
            allowedTargets = settings.allowedRotations
        )

        val step = stabilizer.update(
            desiredTarget = desiredTarget,
            activeRotation = _telemetry.value.targetRotation,
            holdDelayMs = settings.holdDelayMs,
            nowMs = nowMs
        )

        val overlay = buildNormalizedOverlay(face, uprightWidth, uprightHeight)

        _telemetry.update { prev ->
            prev.copy(
                faceDetected = true,
                relativeTiltDegrees = relativeTilt,
                absoluteFaceDegrees = absoluteFaceAngle,
                currentScreenRotation = activeScreen,
                targetRotation = step.committedRotation,
                pendingRotation = step.pendingRotation,
                pendingProgress = step.pendingProgress,
                overlay = overlay,
                lastRotationChangedMs = if (step.changed) nowMs else prev.lastRotationChangedMs
            )
        }
    }

    private fun buildNormalizedOverlay(
        face: Face,
        uprightWidth: Int,
        uprightHeight: Int
    ): NormalizedFaceOverlay {
        val w = uprightWidth.toFloat()
        val h = uprightHeight.toFloat()
        val box = face.boundingBox

        // Front camera viewfinder is mirrored horizontally (x -> 1 - x)
        val normBox = NormalizedRect(
            left = (1f - (box.right / w)).coerceIn(0f, 1f),
            top = (box.top / h).coerceIn(0f, 1f),
            right = (1f - (box.left / w)).coerceIn(0f, 1f),
            bottom = (box.bottom / h).coerceIn(0f, 1f)
        )

        fun normalizeLandmark(type: Int): NormalizedPoint? {
            val pos = face.getLandmark(type)?.position ?: return null
            return NormalizedPoint(
                x = (1f - (pos.x / w)).coerceIn(0f, 1f),
                y = (pos.y / h).coerceIn(0f, 1f)
            )
        }

        return NormalizedFaceOverlay(
            boundingBox = normBox,
            leftEye = normalizeLandmark(FaceLandmark.LEFT_EYE),
            rightEye = normalizeLandmark(FaceLandmark.RIGHT_EYE),
            noseBase = normalizeLandmark(FaceLandmark.NOSE_BASE)
        )
    }
}
