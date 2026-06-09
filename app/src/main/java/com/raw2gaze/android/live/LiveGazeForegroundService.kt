package com.raw2gaze.android.live

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.raw2gaze.android.calibration.CalibrationModelStore
import com.raw2gaze.android.camera.LiveGazeCameraController
import com.raw2gaze.android.debug.LiveInferenceDebugState
import com.raw2gaze.android.debug.LiveModelOutputFrame
import com.raw2gaze.android.debug.LiveModelOutputState
import com.raw2gaze.android.geometry.CanonicalGazeGeometry
import com.raw2gaze.android.overlay.GazeDisplayFilter
import com.raw2gaze.android.overlay.GazeOverlayState
import com.raw2gaze.android.overlay.OverlayGazePoint
import com.raw2gaze.android.overlay.GazeTuningConfigStore
import com.raw2gaze.android.overlay.OverlayGazeSource
import com.raw2gaze.android.profile.DeviceProfileStore
import kotlin.math.max

class LiveGazeForegroundService : Service(), LifecycleOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val displayFilter = GazeDisplayFilter()
    private val tuningStore by lazy { GazeTuningConfigStore(this) }
    private val advanceHandler = Handler(Looper.getMainLooper())
    private var controller: LiveGazeCameraController? = null
    private var activeProfile: com.raw2gaze.android.profile.DeviceProfile? = null
    private var liveSmokeReported = false
    private var liveErrorCount = 0
    private var lastModelOutputNs = 0L
    private var smoothedInferenceIntervalNs = 0L
    private var lastOverlayPublishNs = 0L
    private var lastDisplaySurfaceRotation: Int? = null
    private val advanceRunnable = object : Runnable {
        override fun run() {
            val profile = activeProfile
            if (controller != null && profile != null) {
                val nowNs = System.nanoTime()
                val tuning = tuningStore.load()
                if (tuning.filterEnabled && shouldAdvanceDisplay(nowNs)) {
                    val runtimeGeometry = CanonicalGazeGeometry.runtime(profile, currentSurfaceRotation())
                    val overlayPoint = displayFilter.advanceWithoutMeasurement(
                        screenWidthPx = runtimeGeometry.displayScreen.widthPx,
                        screenHeightPx = runtimeGeometry.displayScreen.heightPx,
                        config = tuning,
                    )
                    if (overlayPoint != null) {
                        publishOverlayIfDue(overlayPoint, nowNs)
                    }
                }
                advanceHandler.postDelayed(this, currentDisplayIntervalMs())
            }
        }
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override fun onCreate() {
        super.onCreate()
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        startForeground(NOTIFICATION_ID, buildNotification())
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            else -> startLive()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        controller?.close()
        controller = null
        activeProfile = null
        advanceHandler.removeCallbacks(advanceRunnable)
        displayFilter.reset()
        GazeOverlayState.update(null)
        LiveInferenceDebugState.update(null)
        LiveModelOutputState.update(null)
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startLive() {
        if (controller != null) return
        val profile = DeviceProfileStore(this).load()
        if (profile == null) {
            Log.i(TAG, "live_error=profile_missing")
            if (!liveSmokeReported) {
                liveSmokeReported = true
                Log.i(TAG, "live_smoke=FAIL")
            }
            stopSelf()
            return
        }

        liveSmokeReported = false
        liveErrorCount = 0
        resetRefreshLimiter()
        displayFilter.reset()
        LiveInferenceDebugState.update(null)
        LiveModelOutputState.update(null)
        activeProfile = profile
        controller = LiveGazeCameraController(
            context = this,
            lifecycleOwner = this,
            previewView = null,
            profile = profile,
            calibrationModel = CalibrationModelStore(this).load(),
            surfaceRotationProvider = ::currentSurfaceRotation,
            onResult = { point ->
                val nowNs = System.nanoTime()
                val currentRotation = currentSurfaceRotation()
                resetFilterIfDisplayRotationChanged(currentRotation)
                val runtimeGeometry = CanonicalGazeGeometry.runtime(profile, currentRotation)
                recordModelOutput(nowNs)
                LiveModelOutputState.update(
                    LiveModelOutputFrame(
                        timestampNanos = nowNs,
                        valid = point.rayValid,
                    ),
                )
                val tuning = tuningStore.load()
                val overlayPoint = if (tuning.filterEnabled) {
                    displayFilter.update(
                        rawX = point.calibratedPxX,
                        rawY = point.calibratedPxY,
                        rayValid = point.rayValid,
                        screenWidthPx = runtimeGeometry.displayScreen.widthPx,
                        screenHeightPx = runtimeGeometry.displayScreen.heightPx,
                        config = tuning,
                    )
                } else {
                    rawOverlayPoint(
                        rawX = point.calibratedPxX,
                        rawY = point.calibratedPxY,
                        rayValid = point.rayValid,
                        screenWidthPx = runtimeGeometry.displayScreen.widthPx,
                        screenHeightPx = runtimeGeometry.displayScreen.heightPx,
                    )
                }.copy(
                    rawScreenMmX = point.rawScreenMmX,
                    rawScreenMmY = point.rawScreenMmY,
                    rawUiMmX = point.rawUiMmX,
                    rawUiMmY = point.rawUiMmY,
                )
                publishOverlayIfDue(overlayPoint, nowNs)
                if (!liveSmokeReported) {
                    liveSmokeReported = true
                    Log.i(TAG, "live_smoke=PASS")
                }
                Log.i(
                    TAG,
                    "live_gaze px=(${overlayPoint.xPx}, ${overlayPoint.yPx}) raw_px=(${point.calibratedPxX}, ${point.calibratedPxY}) raw_mm=(${point.rawScreenMmX}, ${point.rawScreenMmY}) pred_pog=(${point.predPogScreen.getOrNull(0)}, ${point.predPogScreen.getOrNull(1)}) valid=${overlayPoint.valid} constrained=${overlayPoint.constrained}",
                )
            },
            onDebugFrame = { frame ->
                LiveInferenceDebugState.update(frame)
            },
            onError = { error ->
                liveErrorCount += 1
                Log.i(TAG, "live_error=${error.message}")
                if (!liveSmokeReported && liveErrorCount >= 3) {
                    liveSmokeReported = true
                    Log.i(TAG, "live_smoke=FAIL")
                }
            },
        )
        controller?.start()
        advanceHandler.removeCallbacks(advanceRunnable)
        advanceHandler.postDelayed(advanceRunnable, currentDisplayIntervalMs())
    }

    private fun resetRefreshLimiter() {
        lastModelOutputNs = 0L
        smoothedInferenceIntervalNs = 0L
        lastOverlayPublishNs = 0L
        lastDisplaySurfaceRotation = null
        advanceHandler.removeCallbacks(advanceRunnable)
    }

    private fun resetFilterIfDisplayRotationChanged(currentRotation: Int) {
        val previousRotation = lastDisplaySurfaceRotation
        if (previousRotation != null && previousRotation != currentRotation) {
            displayFilter.reset()
            GazeOverlayState.update(null)
        }
        lastDisplaySurfaceRotation = currentRotation
    }

    private fun rawOverlayPoint(
        rawX: Float,
        rawY: Float,
        rayValid: Boolean,
        screenWidthPx: Int,
        screenHeightPx: Int,
    ): OverlayGazePoint {
        val maxX = screenWidthPx.coerceAtLeast(1).toFloat()
        val maxY = screenHeightPx.coerceAtLeast(1).toFloat()
        val usable = java.lang.Float.isFinite(rawX) && java.lang.Float.isFinite(rawY)
        if (!usable) return OverlayGazePoint(0f, 0f, valid = false, source = OverlayGazeSource.Measurement)
        val x = rawX.coerceIn(0f, maxX)
        val y = rawY.coerceIn(0f, maxY)
        return OverlayGazePoint(
            xPx = x,
            yPx = y,
            valid = true,
            constrained = x != rawX || y != rawY,
            source = OverlayGazeSource.Measurement,
        )
    }

    private fun recordModelOutput(nowNs: Long) {
        val previousNs = lastModelOutputNs
        lastModelOutputNs = nowNs
        if (previousNs <= 0L) return
        val intervalNs = (nowNs - previousNs).coerceAtLeast(1L)
        smoothedInferenceIntervalNs = if (smoothedInferenceIntervalNs <= 0L) {
            intervalNs
        } else {
            ((smoothedInferenceIntervalNs * 0.8) + (intervalNs * 0.2)).toLong()
        }
    }

    private fun publishOverlayIfDue(point: OverlayGazePoint, nowNs: Long) {
        if (!point.valid) {
            GazeOverlayState.update(point)
            lastOverlayPublishNs = nowNs
            return
        }
        val intervalNs = currentDisplayIntervalNs()
        if (lastOverlayPublishNs <= 0L || nowNs - lastOverlayPublishNs >= intervalNs) {
            GazeOverlayState.update(point)
            lastOverlayPublishNs = nowNs
        }
    }

    private fun shouldAdvanceDisplay(nowNs: Long): Boolean {
        if (lastModelOutputNs <= 0L || smoothedInferenceIntervalNs <= 0L) return false
        return nowNs - lastModelOutputNs <= currentDisplayIntervalNs() * 2L
    }

    private fun currentDisplayIntervalNs(): Long {
        return max(MIN_DISPLAY_INTERVAL_NS, smoothedInferenceIntervalNs.takeIf { it > 0L } ?: MIN_DISPLAY_INTERVAL_NS)
    }

    private fun currentDisplayIntervalMs(): Long {
        return (currentDisplayIntervalNs() / 1_000_000L).coerceAtLeast(1L)
    }

    @Suppress("DEPRECATION")
    private fun currentSurfaceRotation(): Int {
        return runCatching {
            val manager = getSystemService(WINDOW_SERVICE) as WindowManager
            manager.defaultDisplay.rotation
        }.getOrDefault(0)
    }

    private fun buildNotification() =
        NotificationCompat.Builder(this, ensureChannel()).apply {
            setSmallIcon(android.R.drawable.ic_menu_view)
            setContentTitle("眼动跟踪")
            setContentText("实时注视点正在后台运行")
            setOngoing(true)
            priority = NotificationCompat.PRIORITY_LOW
        }.build()

    private fun ensureChannel(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "实时注视点",
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(channel)
        }
        return CHANNEL_ID
    }

    companion object {
        const val ACTION_STOP = "com.raw2gaze.android.live.STOP"
        private const val TAG = "Raw2Gaze"
        private const val CHANNEL_ID = "live_gaze"
        private const val NOTIFICATION_ID = 42
        private const val MIN_DISPLAY_INTERVAL_NS = 1_000_000_000L / 30L
    }
}
