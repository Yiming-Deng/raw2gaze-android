package com.raw2gaze.android

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.raw2gaze.android.assets.MobileBundle
import com.raw2gaze.android.calibration.CalibrationModelStore
import com.raw2gaze.android.calibration.CalibrationSession
import com.raw2gaze.android.camera.CameraIntrinsicsReader
import com.raw2gaze.android.camera.CameraPreviewController
import com.raw2gaze.android.camera.LiveGazeCameraController
import com.raw2gaze.android.debug.LiveInferenceDebugFrame
import com.raw2gaze.android.debug.LiveInferenceDebugState
import com.raw2gaze.android.debug.LiveModelOutputFrame
import com.raw2gaze.android.debug.LiveModelOutputState
import com.raw2gaze.android.geometry.CanonicalGazeGeometry
import com.raw2gaze.android.geometry.RotationDeg
import com.raw2gaze.android.geometry.Vec3
import com.raw2gaze.android.live.LiveGazeForegroundService
import com.raw2gaze.android.model.FullEfeOnnxRunner
import com.raw2gaze.android.model.GazePoint
import com.raw2gaze.android.model.GazePointEstimator
import com.raw2gaze.android.overlay.GazeDisplayFilter
import com.raw2gaze.android.overlay.GazeOverlayService
import com.raw2gaze.android.overlay.GazeOverlayState
import com.raw2gaze.android.overlay.GazeTuningConfig
import com.raw2gaze.android.overlay.GazeTuningConfigStore
import com.raw2gaze.android.overlay.OverlayGazeSource
import com.raw2gaze.android.overlay.OverlayGazePoint
import com.raw2gaze.android.performance.LivePipelineBenchmark
import com.raw2gaze.android.performance.AndroidProfileProbe
import com.raw2gaze.android.performance.PerformanceBenchmark
import com.raw2gaze.android.profile.CameraIntrinsics
import com.raw2gaze.android.profile.DeviceProfile
import com.raw2gaze.android.profile.DeviceProfileStore
import com.raw2gaze.android.profile.ScreenSpec
import com.raw2gaze.android.smoke.FullEfeSmokeTester
import com.raw2gaze.android.smoke.ReplayGazeTester
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {
    private lateinit var profileStore: DeviceProfileStore
    private lateinit var calibrationStore: CalibrationModelStore
    private lateinit var gazeTuningStore: GazeTuningConfigStore
    private var liveController: LiveGazeCameraController? = null
    private var cameraPreviewController: CameraPreviewController? = null
    private var liveSmokeReported: Boolean = false
    private var liveErrorCount: Int = 0
    private var liveSessionId: Long = 0L
    private val gazeDisplayFilter = GazeDisplayFilter()
    private var previewView: PreviewView? = null
    private var calibrationSession by mutableStateOf<CalibrationSession?>(null)
    private var calibrationStep by mutableStateOf(0)
    @Volatile private var lastRawPogMm: Pair<Float, Float>? = null

    private var screenWidthMm by mutableStateOf("")
    private var screenHeightMm by mutableStateOf("")
    private var screenWidthPx by mutableStateOf("")
    private var screenHeightPx by mutableStateOf("")
    private var fx by mutableStateOf("")
    private var fy by mutableStateOf("")
    private var cx by mutableStateOf("")
    private var cy by mutableStateOf("")
    private var imageWidth by mutableStateOf("")
    private var imageHeight by mutableStateOf("")
    private var topCenterX by mutableStateOf("0")
    private var topCenterY by mutableStateOf("0")
    private var topCenterZ by mutableStateOf("600")
    private var pitch by mutableStateOf("0")
    private var yaw by mutableStateOf("0")
    private var roll by mutableStateOf("0")
    private var profileStatus by mutableStateOf("未设置相机外参")
    private var intrinsicsStatus by mutableStateOf("已载入估算内参")
    private var screenStatus by mutableStateOf("已读取像素，需要确认物理尺寸")
    private var calibrationStatus by mutableStateOf("未校准")
    private var liveStatus by mutableStateOf("已停止")
    private var replayStatus by mutableStateOf("未运行")
    private var currentScreenState by mutableStateOf(AppScreen.Home)
    private val screenBackStack = mutableListOf<AppScreen>()
    private var currentScreen: AppScreen
        get() = currentScreenState
        set(value) {
            navigateToScreen(value)
        }
    private var runPreviewMode by mutableStateOf(false)
    private var homeDarkTheme by mutableStateOf(false)
    private var globalOverlayEnabled by mutableStateOf(false)
    private var globalOverlayStatus by mutableStateOf("未开启")
    private var latestGazePoint by mutableStateOf<OverlayGazePoint?>(null)
    private var latestDebugFrame by mutableStateOf<LiveInferenceDebugFrame?>(null)
    private var latestModelOutputFrame by mutableStateOf<LiveModelOutputFrame?>(null)
    private var gazeFps by mutableStateOf("0.0")
    private var gazeFpsWindowStartNs = 0L
    private var gazeFpsFrameCount = 0
    private var modelFps by mutableStateOf("0.0")
    private var modelFpsWindowStartNs = 0L
    private var modelFpsFrameCount = 0
    private var debugImageFps by mutableStateOf("0.0")
    private var debugImageFpsWindowStartNs = 0L
    private var debugImageFpsFrameCount = 0
    private var gazeFilterEnabled by mutableStateOf(true)
    private var gazeMinAlpha by mutableStateOf("")
    private var gazeMaxAlpha by mutableStateOf("")
    private var gazeMaxStepPx by mutableStateOf("")
    private var gazeFixationRadiusPx by mutableStateOf("")
    private var gazeFixationSpeedPx by mutableStateOf("")
    private var gazeFixationAlphaScale by mutableStateOf("")
    private var gazeStableRadiusPx by mutableStateOf("")
    private var gazeStableEnterSpeedPx by mutableStateOf("")
    private var gazeStableReleaseSpeedPx by mutableStateOf("")
    private var gazeStableLockAlpha by mutableStateOf("")
    private var gazeStableJitterFloorPx by mutableStateOf("")
    private var gazeBubbleRatio by mutableStateOf("")
    private var gazeBubbleMinPx by mutableStateOf("")
    private var gazeBubbleMaxPx by mutableStateOf("")
    private val overlayStateListener: (OverlayGazePoint?) -> Unit = { point ->
        runOnUiThread {
            captureRawCalibrationPoint(point)
            if (isCalibrationCollecting()) {
                latestGazePoint = null
                updateGazeFps(null)
                return@runOnUiThread
            }
            latestGazePoint = point
            updateGazeFps(point)
            if (point?.valid == true) {
                liveStatus = "运行"
            }
        }
    }
    private val debugFrameListener: (LiveInferenceDebugFrame?) -> Unit = { frame ->
        runOnUiThread {
            latestDebugFrame = frame
            updateDebugImageFps(frame)
        }
    }
    private val modelOutputListener: (LiveModelOutputFrame?) -> Unit = { frame ->
        runOnUiThread {
            latestModelOutputFrame = frame
            updateModelFps(frame)
        }
    }
    private var careLog by mutableStateOf("")
    private var careUrgent by mutableStateOf(false)
    private var careLastAction by mutableStateOf("")
    private var careAcknowledged by mutableStateOf(false)
    private var careCategory by mutableStateOf("医疗护理")
    private var careFeedback by mutableStateOf("请选择需求")
    private var careFeedbackPositive by mutableStateOf<Boolean?>(null)
    private var typedText by mutableStateOf("")
    private var keyboardMessage by mutableStateOf("空白输入")
    private var keyboardMode by mutableStateOf(KeyboardInputMode.Letter)
    private var keyboardReturnScreen by mutableStateOf(AppScreen.Home)
    private var operationFeedback by mutableStateOf("暂无操作")
    private var operationFeedbackPositive by mutableStateOf<Boolean?>(null)
    private val logLines = mutableStateListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        profileStore = DeviceProfileStore(this)
        calibrationStore = CalibrationModelStore(this)
        gazeTuningStore = GazeTuningConfigStore(this)
        fillDefaults()
        loadProfileIntoState()
        loadUiPreferences()
        loadGazeTuningIntoState()
        calibrationStatus = if (calibrationStore.load() == null) "未校准" else "校准已保存"
        append("眼动跟踪界面已启动")
        GazeOverlayState.addListener(overlayStateListener)
        LiveInferenceDebugState.addListener(debugFrameListener)
        LiveModelOutputState.addListener(modelOutputListener)
        setContent { Raw2GazeApp() }
        handleLaunchIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() != PackageManager.PERMISSION_GRANTED) {
            if (requestCode == REQUEST_CAMERA_LIVE && !liveSmokeReported) {
                liveSmokeReported = true
                append("live_smoke=FAIL")
            }
            if (requestCode == REQUEST_CAMERA_CALIBRATION) {
                calibrationStatus = "相机权限已拒绝"
            }
            liveStatus = if (requestCode == REQUEST_CAMERA_LIVE || requestCode == REQUEST_CAMERA_PREVIEW) "权限已拒绝" else liveStatus
            append("相机权限已拒绝")
            setOperationFeedback("相机权限已拒绝", false)
            return
        }
        when (requestCode) {
            REQUEST_CAMERA_INTRINSICS -> readCamera2Intrinsics()
            REQUEST_CAMERA_LIVE -> startLiveCameraGaze()
            REQUEST_CAMERA_CALIBRATION -> startFivePointCalibration()
            REQUEST_CAMERA_PREVIEW -> startDeveloperCameraPreview()
        }
    }

    override fun onDestroy() {
        stopDeveloperCameraPreview(showFeedback = false)
        GazeOverlayState.removeListener(overlayStateListener)
        LiveInferenceDebugState.removeListener(debugFrameListener)
        LiveModelOutputState.removeListener(modelOutputListener)
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        syncGlobalOverlayPermission()
    }

    private fun isCalibrationCollecting(): Boolean =
        currentScreen == AppScreen.Calibration && calibrationSession?.isComplete() != true

    private fun captureRawCalibrationPoint(point: OverlayGazePoint?) {
        if (point?.valid != true) return
        val session = calibrationSession
        val raw = when {
            point.rawUiMmX != null && point.rawUiMmY != null -> point.rawUiMmX to point.rawUiMmY
            point.rawScreenMmX != null && point.rawScreenMmY != null -> point.rawScreenMmX to point.rawScreenMmY
            else -> null
        } ?: return
        if (isCalibrationCollecting() && session != null) {
            session.addRawPoint(
                frameIndexAtTarget = session.currentRawCount(),
                rawPogX = raw.first,
                rawPogY = raw.second,
            )
        }
        lastRawPogMm = raw
    }

    private fun updateGazeFps(point: OverlayGazePoint?) {
        if (point?.valid != true) {
            gazeFps = "0.0"
            gazeFpsWindowStartNs = 0L
            gazeFpsFrameCount = 0
            return
        }
        val now = System.nanoTime()
        if (gazeFpsWindowStartNs == 0L) {
            gazeFpsWindowStartNs = now
            gazeFpsFrameCount = 0
        }
        gazeFpsFrameCount += 1
        val elapsedNs = now - gazeFpsWindowStartNs
        if (elapsedNs >= 1_000_000_000L) {
            val fps = gazeFpsFrameCount * 1_000_000_000.0 / elapsedNs
            gazeFps = String.format(java.util.Locale.US, "%.1f", fps)
            gazeFpsWindowStartNs = now
            gazeFpsFrameCount = 0
        }
    }

    private fun updateModelFps(frame: LiveModelOutputFrame?) {
        if (frame == null) {
            modelFps = "0.0"
            modelFpsWindowStartNs = 0L
            modelFpsFrameCount = 0
            return
        }
        val now = System.nanoTime()
        if (modelFpsWindowStartNs == 0L) {
            modelFpsWindowStartNs = now
            modelFpsFrameCount = 0
        }
        modelFpsFrameCount += 1
        val elapsedNs = now - modelFpsWindowStartNs
        if (elapsedNs >= 1_000_000_000L) {
            val fps = modelFpsFrameCount * 1_000_000_000.0 / elapsedNs
            modelFps = String.format(java.util.Locale.US, "%.1f", fps)
            modelFpsWindowStartNs = now
            modelFpsFrameCount = 0
        }
    }

    private fun updateDebugImageFps(frame: LiveInferenceDebugFrame?) {
        if (frame == null) {
            debugImageFps = "0.0"
            debugImageFpsWindowStartNs = 0L
            debugImageFpsFrameCount = 0
            return
        }
        val now = System.nanoTime()
        if (debugImageFpsWindowStartNs == 0L) {
            debugImageFpsWindowStartNs = now
            debugImageFpsFrameCount = 0
        }
        debugImageFpsFrameCount += 1
        val elapsedNs = now - debugImageFpsWindowStartNs
        if (elapsedNs >= 1_000_000_000L) {
            val fps = debugImageFpsFrameCount * 1_000_000_000.0 / elapsedNs
            debugImageFps = String.format(java.util.Locale.US, "%.1f", fps)
            debugImageFpsWindowStartNs = now
            debugImageFpsFrameCount = 0
        }
    }

    private fun loadUiPreferences() {
        val prefs = getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
        homeDarkTheme = prefs.getBoolean(PREF_DARK_THEME, false)
        val savedKeyboardMode = prefs.getString(PREF_KEYBOARD_MODE, null)
        keyboardMode = KeyboardInputMode.fromPreference(savedKeyboardMode)
    }

    private fun loadGazeTuningIntoState(config: GazeTuningConfig = gazeTuningStore.load()) {
        val tuning = config.normalized()
        gazeFilterEnabled = tuning.filterEnabled
        gazeMinAlpha = tuning.minAlpha.toString()
        gazeMaxAlpha = tuning.maxAlpha.toString()
        gazeMaxStepPx = tuning.maxDisplayStepPx.toString()
        gazeFixationRadiusPx = tuning.fixationRadiusPx.toString()
        gazeFixationSpeedPx = tuning.fixationSpeedPx.toString()
        gazeFixationAlphaScale = tuning.fixationAlphaScale.toString()
        gazeStableRadiusPx = tuning.stableRadiusPx.toString()
        gazeStableEnterSpeedPx = tuning.stableEnterSpeedPx.toString()
        gazeStableReleaseSpeedPx = tuning.stableReleaseSpeedPx.toString()
        gazeStableLockAlpha = tuning.stableLockAlpha.toString()
        gazeStableJitterFloorPx = tuning.stableJitterFloorPx.toString()
        gazeBubbleRatio = tuning.trackingBaseRadiusPx.toString()
        gazeBubbleMinPx = tuning.trackingDamping.toString()
        gazeBubbleMaxPx = tuning.trackingSpringConstant.toString()
    }

    private fun saveGazeTuningFromFields() {
        runCatching {
            val tuning = buildGazeTuningConfigFromFields()
            gazeTuningStore.save(tuning)
            loadGazeTuningIntoState(tuning)
            gazeDisplayFilter.reset()
            setOperationFeedback("注视参数已保存", true)
            append("gaze_tuning_saved max_alpha=${tuning.maxAlpha} max_velocity=${tuning.trackingMaxVelocityPx}")
        }.onFailure {
            setOperationFeedback("注视参数保存失败：${it.message}", false)
            append("gaze_tuning_save_failed=${it.message}")
        }
    }

    private fun applyGazeTuningPreset(config: GazeTuningConfig, label: String) {
        val tuning = config.normalized()
        gazeTuningStore.save(tuning)
        loadGazeTuningIntoState(tuning)
        gazeDisplayFilter.reset()
        setOperationFeedback("已应用注视参数：$label", true)
        append("gaze_tuning_preset=$label max_alpha=${tuning.maxAlpha} max_velocity=${tuning.trackingMaxVelocityPx}")
    }

    private fun updateGazeFilterEnabled(enabled: Boolean) {
        val tuning = gazeTuningStore.load().copy(filterEnabled = enabled).normalized()
        gazeTuningStore.save(tuning)
        loadGazeTuningIntoState(tuning)
        gazeDisplayFilter.reset()
        GazeOverlayState.update(null)
        setOperationFeedback(if (enabled) "滤波已开启" else "滤波已关闭", true)
        append("gaze_filter_enabled=$enabled")
    }

    private fun buildGazeTuningConfigFromFields(): GazeTuningConfig {
        val current = gazeTuningStore.load()
        return current.copy(
            filterEnabled = gazeFilterEnabled,
            minAlpha = parseNonNegativeFloat(gazeMinAlpha, "最小平滑"),
            maxAlpha = parseNonNegativeFloat(gazeMaxAlpha, "最大平滑"),
            maxDisplayStepPx = parsePositiveFloat(gazeMaxStepPx, "最大速度"),
            fixationRadiusPx = parseNonNegativeFloat(gazeFixationRadiusPx, "凝视半径"),
            fixationSpeedPx = parseNonNegativeFloat(gazeFixationSpeedPx, "凝视速度"),
            fixationAlphaScale = parseNonNegativeFloat(gazeFixationAlphaScale, "凝视强度"),
            stableRadiusPx = parseNonNegativeFloat(gazeStableRadiusPx, "稳定半径"),
            stableEnterSpeedPx = parseNonNegativeFloat(gazeStableEnterSpeedPx, "进入速度"),
            stableReleaseSpeedPx = parseNonNegativeFloat(gazeStableReleaseSpeedPx, "释放速度"),
            stableLockAlpha = parseNonNegativeFloat(gazeStableLockAlpha, "锁定强度"),
            stableJitterFloorPx = parseNonNegativeFloat(gazeStableJitterFloorPx, "抖动阈值"),
            trackingBaseRadiusPx = parsePositiveFloat(gazeBubbleRatio, "光点半径"),
            trackingDamping = parseNonNegativeFloat(gazeBubbleMinPx, "运动阻尼"),
            trackingSpringConstant = parseNonNegativeFloat(gazeBubbleMaxPx, "弹簧强度"),
        ).normalized()
    }

    private fun updateTheme(dark: Boolean) {
        homeDarkTheme = dark
        getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(PREF_DARK_THEME, dark)
            .apply()
    }

    private fun updateKeyboardMode(mode: KeyboardInputMode) {
        keyboardMode = mode
        getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_KEYBOARD_MODE, mode.preferenceValue)
            .apply()
    }

    private fun setOperationFeedback(message: String, positive: Boolean? = true) {
        runOnUiThread {
            operationFeedback = message
            operationFeedbackPositive = positive
        }
    }

    private fun handleLaunchIntent(intent: Intent) {
        intent.getStringExtra("screen")?.let { target ->
            navigateToLaunchScreen(target)
        }
        if (intent.getBooleanExtra("run_smoke", false)) runSmokeTest()
        if (intent.getBooleanExtra("run_preview", false)) openRunScreen(preview = true)
        if (intent.getBooleanExtra("run_live", false)) startLiveCameraGaze()
        if (intent.getBooleanExtra("run_replay", false)) runReplaySoftValidation()
        if (intent.getBooleanExtra("run_benchmark", false)) runPerformanceBenchmark()
        if (intent.getBooleanExtra("run_live_benchmark", false)) runLivePipelineBenchmark()
        if (intent.getBooleanExtra("run_android_profile", false)) runAndroidProfileProbe()
    }

    private fun navigateToLaunchScreen(target: String) {
        runPreviewMode = false
        val screen = when (target.trim().lowercase()) {
            "home", "main" -> AppScreen.Home
            "screen", "screen_info", "screen-info" -> AppScreen.ScreenInfo
            "intrinsics", "camera", "camera_intrinsics" -> AppScreen.Intrinsics
            "extrinsics", "profile", "camera_extrinsics" -> AppScreen.Extrinsics
            "calibration", "calibrate" -> AppScreen.Calibration
            "run", "workspace" -> AppScreen.Run
            "keyboard", "input" -> AppScreen.Keyboard
            "care", "nursing" -> AppScreen.Care
            "developer", "dev" -> AppScreen.Developer
            else -> AppScreen.Home
        }
        navigateToScreen(screen, clearStack = true)
        if (currentScreen == AppScreen.Keyboard) {
            keyboardReturnScreen = AppScreen.Home
        }
        append("launch_screen=${target.trim()}")
    }

    private fun navigateToScreen(screen: AppScreen, replace: Boolean = false, clearStack: Boolean = false) {
        if (clearStack) {
            screenBackStack.clear()
        }
        val current = currentScreenState
        if (screen == current) return
        if (!replace && !clearStack) {
            screenBackStack.removeAll { it == screen }
            screenBackStack += current
        }
        currentScreenState = screen
    }

    private fun replaceCurrentScreen(screen: AppScreen) {
        navigateToScreen(screen, replace = true)
    }

    private fun returnToPreviousScreen(fallback: AppScreen = AppScreen.Home) {
        val previous = if (screenBackStack.isNotEmpty()) {
            screenBackStack.removeAt(screenBackStack.lastIndex)
        } else {
            fallback
        }
        currentScreenState = previous
    }

    @Composable
    private fun Raw2GazeApp() {
        LaunchedEffect(currentScreen, calibrationSession, homeDarkTheme) {
            applySystemBars(currentScreen)
        }
        BackHandler(enabled = currentScreen != AppScreen.Home) {
            handleSystemBack()
        }
        val dark = homeDarkTheme
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(
                primary = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
                secondary = ComposeColor(0xFF00A6A6),
                tertiary = ComposeColor(0xFFE05A47),
                background = if (dark) ComposeColor(0xFF071017) else ComposeColor(0xFFF3F7FA),
                surface = if (dark) ComposeColor(0xFF101A22) else ComposeColor(0xFFFFFFFF),
            )
        ) {
            Surface(Modifier.fillMaxSize(), color = if (dark) ComposeColor(0xFF071017) else ComposeColor(0xFFF3F7FA)) {
                when (currentScreen) {
                    AppScreen.Home -> HomeScreen()
                    AppScreen.ScreenInfo -> ScreenInfoScreen()
                    AppScreen.Intrinsics -> IntrinsicsScreen()
                    AppScreen.Extrinsics -> ExtrinsicsScreen()
                    AppScreen.Calibration -> CalibrationScreen()
                    AppScreen.Run -> HomeScreen()
                    AppScreen.Keyboard -> KeyboardScreen()
                    AppScreen.Care -> CareScreen()
                    AppScreen.Developer -> DeveloperScreen()
                }
            }
        }
    }

    private fun applySystemBars(screen: AppScreen) {
        val activeCalibration = screen == AppScreen.Calibration && calibrationSession != null && calibrationSession?.isComplete() != true
        if (activeCalibration) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.insetsController?.let { controller ->
                    controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
        }
        val darkChrome = homeDarkTheme
        window.statusBarColor = if (darkChrome) Color.rgb(16, 26, 34) else Color.rgb(243, 248, 247)
        window.navigationBarColor = if (darkChrome) Color.rgb(16, 26, 34) else Color.rgb(239, 245, 247)
        val lightStatusFlag = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        window.decorView.systemUiVisibility = if (darkChrome) {
            window.decorView.systemUiVisibility and lightStatusFlag.inv()
        } else {
            window.decorView.systemUiVisibility or lightStatusFlag
        }
    }

    private fun isHorizontalLayout(configuration: android.content.res.Configuration): Boolean {
        val width = configuration.screenWidthDp
        val height = configuration.screenHeightDp
        return width > height && width >= 480 && height >= 320
    }

    @Composable
    private fun HomeScreen() {
        ResponsiveShell(title = "眼动跟踪", scrollable = false, showNav = false) {
            val configuration = LocalConfiguration.current
            val wide = isHorizontalLayout(configuration)
            val shortHorizontal = wide && configuration.screenHeightDp < 520
            val dark = homeDarkTheme
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (dark) {
                                listOf(
                                    ComposeColor(0xFF071017),
                                    ComposeColor(0xFF0F222B),
                                    ComposeColor(0xFF142C31),
                                )
                            } else {
                                listOf(
                                    ComposeColor(0xFFF7FBFA),
                                    ComposeColor(0xFFF2F8F9),
                                    ComposeColor(0xFFEAF2F5),
                                )
                            }
                        )
                    )
                    .padding(if (wide && !shortHorizontal) 22.dp else 16.dp)
            ) {
                AmbientGrid(dark)
                if (isStartReady()) {
                    AndroidView(
                        factory = { context ->
                            PreviewView(context).also {
                                previewView = it
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .size(1.dp)
                            .alpha(0f)
                    )
                }
                if (wide) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(if (shortHorizontal) 12.dp else 18.dp)) {
                        Column(Modifier.weight(if (shortHorizontal) 0.74f else 0.68f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(if (shortHorizontal) 8.dp else 14.dp)) {
                            HeaderBand(compact = shortHorizontal, dark = dark)
                            AppShortcuts(dark, compact = shortHorizontal)
                            Box(Modifier.weight(1f))
                        }
                        Column(Modifier.weight(if (shortHorizontal) 1.26f else 1.32f).fillMaxHeight()) {
                            StartPanel(Modifier.fillMaxWidth().fillMaxHeight(), dark, expanded = true, dense = true)
                        }
                    }
                } else {
                    val fixedStartPanel = configuration.screenHeightDp >= 700
                    val startPanelHeight = if (configuration.screenHeightDp < 760) 414.dp else 430.dp
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HeaderBand(compact = true, dark = dark)
                        if (fixedStartPanel) {
                            StartPanel(Modifier.fillMaxWidth().height(startPanelHeight), dark, expanded = true)
                            Spacer(Modifier.weight(1f))
                        } else {
                            StartPanel(Modifier.weight(1f).fillMaxWidth(), dark, expanded = true)
                        }
                        AppShortcuts(dark)
                    }
                }
            }
        }
    }

    @Composable
    private fun HomeFocusField(modifier: Modifier = Modifier, dark: Boolean = false) {
        Canvas(modifier) {
            val center = Offset(size.width * 0.52f, size.height * 0.50f)
            val line = (if (dark) ComposeColor(0xFFBCEBE4) else ComposeColor(0xFF1D5C8A)).copy(alpha = if (dark) 0.10f else 0.06f)
            val accent = (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF00A6A6)).copy(alpha = if (dark) 0.24f else 0.16f)
            drawLine(line, Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 1.4f)
            drawLine(line, Offset(center.x, 0f), Offset(center.x, size.height), strokeWidth = 1.4f)
            drawCircle(line, radius = size.minDimension * 0.22f, center = center, style = Stroke(width = 2f))
            drawCircle(line.copy(alpha = 0.04f), radius = size.minDimension * 0.34f, center = center, style = Stroke(width = 2f))
            drawLine(accent, Offset(size.width * 0.22f, size.height * 0.72f), Offset(center.x, center.y), strokeWidth = 3f)
            drawLine(accent.copy(alpha = 0.10f), Offset(center.x, center.y), Offset(size.width * 0.78f, size.height * 0.30f), strokeWidth = 3f)
            drawCircle((if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF00A878)).copy(alpha = 0.20f), radius = 18f, center = center)
            drawCircle((if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF00A878)).copy(alpha = 0.58f), radius = 6f, center = center)
        }
    }

    @Composable
    private fun HeaderBand(compact: Boolean, dark: Boolean = false) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = if (compact) 8.dp else 10.dp)
        ) {
            Text(
                "眼动跟踪",
                style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = if (dark) ComposeColor.White else ComposeColor(0xFF111820),
            )
            ThemeModeSlider(
                dark = dark,
                compact = compact,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }

    @Composable
    private fun ThemeModeSlider(dark: Boolean, compact: Boolean, modifier: Modifier = Modifier) {
        val width = if (compact) 128.dp else 142.dp
        val height = if (compact) 38.dp else 42.dp
        val shape = RoundedCornerShape(999.dp)
        Box(
            modifier = modifier
                .width(width)
                .height(height)
                .background(if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor.White.copy(alpha = 0.76f), shape)
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.14f) else ComposeColor(0xFFE1E8EE), shape)
                .padding(3.dp),
        ) {
            BoxWithConstraints(Modifier.matchParentSize()) {
                val thumbWidth = maxWidth / 2
                val thumbOffset by animateDpAsState(
                    targetValue = if (dark) thumbWidth else 0.dp,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                    label = "themeSliderThumb",
                )
                Box(
                    Modifier
                        .offset(x = thumbOffset)
                        .width(thumbWidth)
                        .fillMaxHeight()
                        .background(if (dark) ComposeColor(0xFF173E3C) else ComposeColor.White, RoundedCornerShape(999.dp))
                        .border(
                            1.dp,
                            if (dark) ComposeColor(0xFF75F0D1).copy(alpha = 0.26f) else ComposeColor(0xFFE2EAEE),
                            RoundedCornerShape(999.dp),
                        )
                )
            }
            Row(Modifier.matchParentSize(), verticalAlignment = Alignment.CenterVertically) {
                ThemeSliderOption(
                    label = "浅色",
                    selected = !dark,
                    icon = Icons.Rounded.LightMode,
                    dark = dark,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { updateTheme(false) },
                )
                ThemeSliderOption(
                    label = "深色",
                    selected = dark,
                    icon = Icons.Rounded.DarkMode,
                    dark = dark,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { updateTheme(true) },
                )
            }
        }
    }

    @Composable
    private fun ThemeSliderOption(
        label: String,
        selected: Boolean,
        icon: ImageVector,
        dark: Boolean,
        modifier: Modifier = Modifier,
    ) {
        val selectedText = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A)
        val idleText = if (dark) ComposeColor.White.copy(alpha = 0.58f) else ComposeColor(0xFF6F7F88)
        Row(
            modifier,
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) selectedText else idleText,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                label,
                color = if (selected) selectedText else idleText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun AmbientGrid(dark: Boolean = false) {
        Canvas(Modifier.fillMaxSize()) {
            val lineColor = (if (dark) ComposeColor(0xFFBCEBE4) else ComposeColor(0xFF2B6F8F)).copy(alpha = if (dark) 0.035f else 0.026f)
            val step = 42.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
            drawLine((if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF00A6A6)).copy(alpha = 0.06f), Offset(size.width * 0.64f, 0f), Offset(size.width, size.height * 0.22f), strokeWidth = 12f)
            drawLine((if (dark) ComposeColor(0xFFE05A47) else ComposeColor(0xFF1D5C8A)).copy(alpha = 0.045f), Offset(0f, size.height * 0.82f), Offset(size.width * 0.34f, size.height), strokeWidth = 12f)
        }
    }

    @Composable
    private fun StatusPill(label: String, value: String, active: Boolean, modifier: Modifier = Modifier, dark: Boolean = false) {
        Row(
            modifier = modifier
                .background(
                    when {
                        dark && active -> ComposeColor(0xFF143A3A).copy(alpha = 0.88f)
                        dark -> ComposeColor.White.copy(alpha = 0.08f)
                        active -> ComposeColor(0xFFE5F7F2)
                        else -> ComposeColor(0xFFF1F4F7)
                    },
                    RoundedCornerShape(999.dp)
                )
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.14f) else if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFD8DEE4), RoundedCornerShape(999.dp))
                .padding(horizontal = 9.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text("$label $value", color = if (dark) ComposeColor.White.copy(alpha = 0.78f) else ComposeColor(0xFF31424C), style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }

    @Composable
    private fun SetupCards(compact: Boolean, dark: Boolean = false) {
        val profile = profileStore.load()
        val screenReady = profile != null || screenStatus.contains("")
        val intrinsicsReady = profile != null || intrinsicsStatus.contains("")
        val extrinsicsReady = profile != null || profileStatus.contains("")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text("设备准备", color = if (dark) ComposeColor.White.copy(alpha = 0.72f) else ComposeColor(0xFF6A7780), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PrepNode("屏幕", if (screenReady) "已确认" else "去确认", screenReady, dark, Modifier.weight(1f)) { currentScreen = AppScreen.ScreenInfo }
                PrepNode("内参", if (intrinsicsReady) "已读取" else "去读取", intrinsicsReady, dark, Modifier.weight(1f)) { currentScreen = AppScreen.Intrinsics }
                PrepNode("外参", if (extrinsicsReady) "已设置" else "去设置", extrinsicsReady, dark, Modifier.weight(1f)) { currentScreen = AppScreen.Extrinsics }
            }
        }
    }

    @Composable
    private fun PrepNode(title: String, status: String, ready: Boolean, dark: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
        val container = when {
            dark && ready -> ComposeColor(0xFF143A3A).copy(alpha = 0.84f)
            dark -> ComposeColor.White.copy(alpha = 0.08f)
            ready -> ComposeColor(0xFFE8F7F2).copy(alpha = 0.88f)
            else -> ComposeColor.White.copy(alpha = 0.76f)
        }
        val border = when {
            dark && ready -> ComposeColor(0xFF46D7B8).copy(alpha = 0.64f)
            dark -> ComposeColor.White.copy(alpha = 0.14f)
            ready -> ComposeColor(0xFF8AD8C4)
            else -> ComposeColor(0xFFE2E8EE)
        }
        Column(
            modifier = modifier
                .heightIn(min = 72.dp)
                .background(container, RoundedCornerShape(8.dp))
                .border(1.dp, border, RoundedCornerShape(8.dp))
                .clickable { onClick() }
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(Modifier.size(8.dp)) {
                    drawCircle(if (ready) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
                }
                Text(title, color = if (dark) ComposeColor.White else ComposeColor(0xFF18232B), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2)
            }
            Text(status, color = if (dark && ready) ComposeColor(0xFF75F0D1) else if (dark) ComposeColor.White.copy(alpha = 0.62f) else if (ready) ComposeColor(0xFF087E64) else ComposeColor(0xFF6B7780), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 2)
        }
    }

    @Composable
    private fun HomePreparationGrid(dark: Boolean = false, compactGrid: Boolean = false) {
        val wide = isHorizontalLayout(LocalConfiguration.current)
        val profile = profileStore.load()
        val screenReady = profile != null || screenStatus.contains("")
        val intrinsicsReady = profile != null || intrinsicsStatus.contains("")
        val extrinsicsReady = profile != null || profileStatus.contains("")
        val calibrationReady = calibrationStore.load() != null
        val items = listOf(
            HomePrepItem("1", "屏幕信息", screenReady) { currentScreen = AppScreen.ScreenInfo },
            HomePrepItem("2", "相机内参", intrinsicsReady) { currentScreen = AppScreen.Intrinsics },
            HomePrepItem("3", "相机外参", extrinsicsReady) { currentScreen = AppScreen.Extrinsics },
            HomePrepItem("4", "五点校准", calibrationReady) { currentScreen = AppScreen.Calibration },
        )
        Column(verticalArrangement = Arrangement.spacedBy(if (compactGrid) 6.dp else 8.dp), modifier = Modifier.fillMaxWidth()) {
            if (wide && !compactGrid) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    items.forEach { item ->
                        HomePrepAction(item, dark, Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(if (compactGrid) 6.dp else 8.dp), modifier = Modifier.fillMaxWidth()) {
                    items.chunked(2).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(if (compactGrid) 6.dp else 8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowItems.forEach { item ->
                                HomePrepAction(item, dark, Modifier.weight(1f), compact = compactGrid)
                            }
                        }
                    }
                }
            }
        }
    }

    private data class HomePrepItem(
        val step: String,
        val title: String,
        val ready: Boolean,
        val onClick: () -> Unit,
    )

    private fun homePrepIcon(step: String): ImageVector = when (step) {
        "1" -> Icons.Rounded.PhoneAndroid
        "2", "3" -> Icons.Rounded.PhotoCamera
        else -> Icons.Rounded.CenterFocusStrong
    }

    @Composable
    private fun HomePrepAction(item: HomePrepItem, dark: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
        val container = when {
            dark && item.ready -> ComposeColor(0xFF123D3C).copy(alpha = 0.78f)
            dark -> ComposeColor.White.copy(alpha = 0.06f)
            item.ready -> ComposeColor(0xFFF0FBF6)
            else -> ComposeColor.White.copy(alpha = 0.82f)
        }
        val border = when {
            item.ready -> ComposeColor(0xFF9BDBC8)
            dark -> ComposeColor.White.copy(alpha = 0.12f)
            else -> ComposeColor(0xFFE3EDF0)
        }
        Row(
            modifier
                .heightIn(min = if (compact) 62.dp else 60.dp)
                .background(container, RoundedCornerShape(8.dp))
                .border(1.dp, border, RoundedCornerShape(8.dp))
                .clickable { item.onClick() }
                .padding(horizontal = if (compact) 9.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 8.dp),
        ) {
            Box(
                Modifier
                    .size(if (compact) 30.dp else 28.dp)
                    .background(
                        if (item.ready) ComposeColor(0xFF00A878) else if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFEAF2F5),
                        RoundedCornerShape(999.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = homePrepIcon(item.step),
                    contentDescription = null,
                    tint = if (item.ready) ComposeColor.White else if (dark) ComposeColor.White.copy(alpha = 0.74f) else ComposeColor(0xFF1D5C8A),
                    modifier = Modifier.size(if (compact) 17.dp else 16.dp),
                )
            }
            Text(item.title, color = pageTitleColor(dark), style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 2, modifier = Modifier.weight(1f))
        }
    }

    @Composable
    private fun StartPanel(modifier: Modifier = Modifier, dark: Boolean = false, expanded: Boolean = false, dense: Boolean = false) {
        val configuration = LocalConfiguration.current
        val compactPhone = !isHorizontalLayout(configuration)
        val shortWide = isHorizontalLayout(configuration) && configuration.screenHeightDp < 520
        val ready = isStartReady()
        BoxWithConstraints(
            modifier
                .background(
                    Brush.linearGradient(
                        if (dark) {
                            listOf(
                                ComposeColor(0xFF0F1B23).copy(alpha = 0.96f),
                                ComposeColor(0xFF122A32).copy(alpha = 0.94f),
                                ComposeColor(0xFF143A36).copy(alpha = 0.92f),
                            )
                        } else {
                            listOf(
                                ComposeColor(0xFFFFFFFF).copy(alpha = 0.96f),
                                ComposeColor(0xFFFBFEFD).copy(alpha = 0.94f),
                                ComposeColor(0xFFF0F8F7).copy(alpha = 0.92f),
                            )
                        }
                    ),
                    RoundedCornerShape(12.dp),
                )
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.12f) else ComposeColor(0xFFDDECEE), RoundedCornerShape(12.dp))
        ) {
            val adaptiveCompact = compactPhone && (maxWidth < 390.dp || maxHeight < 760.dp)
            val panelPadding = when {
                adaptiveCompact -> 12.dp
                expanded -> 14.dp
                else -> 14.dp
            }
            val panelSpacing = when {
                adaptiveCompact -> 8.dp
                dense -> 8.dp
                expanded -> 10.dp
                else -> 10.dp
            }
            Canvas(Modifier.matchParentSize()) {
                drawLine((if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A)).copy(alpha = 0.08f), Offset(size.width * 0.58f, 0f), Offset(size.width, size.height * 0.34f), strokeWidth = 1.4f)
                drawLine((if (dark) ComposeColor.White else ComposeColor(0xFF1D5C8A)).copy(alpha = if (dark) 0.05f else 0.05f), Offset(0f, size.height * 0.74f), Offset(size.width, size.height * 0.48f), strokeWidth = 1.2f)
                drawLine(ComposeColor(0xFFE05A47).copy(alpha = if (dark) 0.12f else 0.08f), Offset(size.width * 0.86f, size.height), Offset(size.width, size.height * 0.66f), strokeWidth = 3f)
            }
            Column(
                Modifier
                    .then(if (expanded) Modifier.fillMaxSize() else Modifier)
                    .padding(panelPadding),
                verticalArrangement = Arrangement.spacedBy(panelSpacing),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        imageVector = Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("启动准备", color = if (dark) ComposeColor.White else ComposeColor(0xFF111820), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                }
                if (expanded && dense && shortWide) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            Modifier
                                .weight(0.96f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            HomePreparationGrid(dark = dark, compactGrid = true)
                        }
                        Column(
                            Modifier
                                .weight(1.04f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            StartLaunchButton(
                                ready = ready,
                                dark = dark,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 82.dp)
                                    .weight(1.12f),
                            )
                            HomeRunControls(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(0.88f),
                                dark,
                                compact = true,
                            )
                        }
                    }
                } else if (expanded && dense) {
                    HomePreparationGrid(dark = dark)
                    StartLaunchButton(
                        ready = ready,
                        dark = dark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp),
                    )
                    HomeRunControls(
                        Modifier
                            .fillMaxWidth()
                            .height(136.dp),
                        dark,
                        compact = false,
                    )
                    Box(Modifier.weight(1f))
                } else {
                    HomePreparationGrid(dark = dark)
                    StartLaunchButton(
                        ready = ready,
                        dark = dark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (adaptiveCompact) 88.dp else if (expanded) 108.dp else 112.dp),
                    )
                    if (expanded) {
                        HomeRunControls(
                            Modifier
                                .fillMaxWidth()
                                .height(if (adaptiveCompact) 118.dp else 142.dp),
                            dark,
                            compact = adaptiveCompact,
                        )
                        Box(Modifier.weight(1f))
                    } else {
                        Box(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    @Composable
    private fun StartLaunchButton(
        ready: Boolean,
        dark: Boolean,
        modifier: Modifier = Modifier,
    ) {
        val running = ready && liveStatus == "运行"
        val startIcon = if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow
        val startButtonBrush = when {
            ready -> Brush.linearGradient(listOf(ComposeColor(0xFF1D5C8A), ComposeColor(0xFF00A6A6), ComposeColor(0xFF00A878)))
            dark -> Brush.linearGradient(listOf(ComposeColor(0xFF26343E), ComposeColor(0xFF31404A), ComposeColor(0xFF25323A)))
            else -> Brush.linearGradient(listOf(ComposeColor(0xFFFFFFFF), ComposeColor(0xFFFFFFFF), ComposeColor(0xFFFBFEFD)))
        }
        val startButtonBorder = when {
            ready -> ComposeColor(0xFF9BE7D2).copy(alpha = 0.48f)
            dark -> ComposeColor.White.copy(alpha = 0.12f)
            else -> ComposeColor(0xFFE0ECEF)
        }
        val startTitleColor = when {
            ready || dark -> ComposeColor.White
            else -> ComposeColor(0xFF102833)
        }
        Box(
            modifier = modifier
                .background(startButtonBrush, RoundedCornerShape(10.dp))
                .border(1.dp, startButtonBorder, RoundedCornerShape(10.dp))
                .clickable { handleStartLaunchClick() }
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.matchParentSize()) {
                val c = if (ready) ComposeColor.White else if (dark) ComposeColor(0xFF78909C) else ComposeColor(0xFF00A6A6)
                drawLine(c.copy(alpha = if (ready) 0.20f else if (dark) 0.13f else 0.014f), Offset(0f, size.height * 0.18f), Offset(size.width, size.height * 0.18f), strokeWidth = 1f)
                drawLine(c.copy(alpha = if (ready) 0.16f else if (dark) 0.10f else 0.018f), Offset(size.width * 0.72f, 0f), Offset(size.width, size.height), strokeWidth = 2f)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = startIcon,
                    contentDescription = null,
                    tint = startTitleColor,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    if (running) "停止眼动跟踪" else if (ready) "启动眼动跟踪" else "完成准备后启动",
                    color = startTitleColor,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }

    @Composable
    private fun AssistAction(label: String, modifier: Modifier = Modifier, dark: Boolean = true, onClick: () -> Unit) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.heightIn(min = 56.dp),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, outlineButtonBorderColor(dark)),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor.White.copy(alpha = 0.72f)),
        ) {
            Text(label, color = if (dark) ComposeColor.White else ComposeColor(0xFF1D5C8A), fontWeight = FontWeight.SemiBold)
        }
    }

    @Composable
    private fun HomeRunControls(modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val pointText = latestGazePoint?.let {
            if (it.valid) "${it.xPx.toInt()}, ${it.yPx.toInt()}" else "无效"
        } ?: "未输出"
        val outputValid = latestGazePoint?.valid == true
        val overlayEnabled = globalOverlayEnabled
        Column(
            modifier
                .background(if (dark) ComposeColor.White.copy(alpha = 0.055f) else ComposeColor.White.copy(alpha = 0.70f), RoundedCornerShape(10.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFE0EBEE), RoundedCornerShape(10.dp))
                .padding(if (compact) 6.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 8.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(enabled = liveStatus == "运行") { updateGlobalOverlayEnabled(!globalOverlayEnabled) }
                    .background(if (dark) ComposeColor.White.copy(alpha = 0.055f) else ComposeColor.White.copy(alpha = 0.76f), RoundedCornerShape(8.dp))
                    .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE2ECEF), RoundedCornerShape(8.dp))
                    .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = if (compact) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = if (overlayEnabled) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark),
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("全局注视", color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (!compact) {
                        Text(
                            if (liveStatus == "运行") globalOverlayStatus else "启动后可以开启后台悬浮显示",
                            color = pageBodyColor(dark),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
                Switch(
                    checked = overlayEnabled,
                    onCheckedChange = null,
                    enabled = liveStatus == "运行",
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ComposeColor.White,
                        checkedTrackColor = if (dark) ComposeColor(0xFF00A6A6) else ComposeColor(0xFF146C94),
                        uncheckedThumbColor = if (dark) ComposeColor(0xFF9FB4BE) else ComposeColor(0xFF8EA1AA),
                        uncheckedTrackColor = if (dark) ComposeColor.White.copy(alpha = 0.16f) else ComposeColor(0xFFE8F0F3),
                        uncheckedBorderColor = if (dark) ComposeColor.White.copy(alpha = 0.20f) else ComposeColor(0xFFD7E4EA),
                    )
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(if (dark) ComposeColor.White.copy(alpha = 0.055f) else ComposeColor.White.copy(alpha = 0.76f), RoundedCornerShape(8.dp))
                    .border(1.dp, if (outputValid) ComposeColor(0xFF8AD8C4) else if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE2ECEF), RoundedCornerShape(8.dp))
                    .padding(horizontal = if (compact) 9.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = if (outputValid) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark),
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp),
                )
                Text("注视坐标", color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    pointText,
                    color = if (outputValid) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                )
            }
        }
    }

    @Composable
    private fun HomeTelemetryCard(modifier: Modifier = Modifier, dark: Boolean = false) {
        val validOutput = latestGazePoint?.valid == true
        val modelState = rememberModelResourceState()
        Box(
            modifier
                .background(subtlePanelColor(dark), RoundedCornerShape(10.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFDDEBEE), RoundedCornerShape(10.dp))
                .padding(9.dp)
        ) {
            HomeFocusField(Modifier.matchParentSize(), dark)
            Column(
                Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("实时状态", color = if (dark) ComposeColor.White else ComposeColor(0xFF18232B), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(if (liveStatus == "运行") "正在更新实时落点" else "启动后显示注视点与工作状态", color = if (dark) ComposeColor.White.copy(alpha = 0.58f) else ComposeColor(0xFF6B7780), style = MaterialTheme.typography.labelMedium)
            }
            StatusPill("模型", modelState.shortLabel, modelState.ready, Modifier.align(Alignment.TopEnd), dark)
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    TelemetryStatusTile("输入", if (liveStatus == "运行") "相机完整帧" else "未启动", liveStatus == "运行", dark, Modifier.weight(1f))
                    TelemetryStatusTile("校准", if (calibrationStore.load() == null) "未完成" else "已完成", calibrationStore.load() != null, dark, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    TelemetryStatusTile("输出", if (validOutput) "有效落点" else "未输出", validOutput, dark, Modifier.weight(1f))
                    TelemetryStatusTile("模型", modelState.shortLabel, modelState.ready, dark, Modifier.weight(1f))
                }
            }
        }
    }

    @Composable
    private fun HomeTelemetryCompactCard(modifier: Modifier = Modifier, dark: Boolean = false) {
        val validOutput = latestGazePoint?.valid == true
        val modelState = rememberModelResourceState()
        Column(
            modifier
                .background(subtlePanelColor(dark), RoundedCornerShape(10.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFDDEBEE), RoundedCornerShape(10.dp))
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("实时状态", color = pageTitleColor(dark), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StatusPill("模型", modelState.shortLabel, modelState.ready, dark = dark)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                TelemetryStatusTile("输入", if (liveStatus == "运行") "完整帧输入" else "未启动", liveStatus == "运行", dark, Modifier.weight(1f), compact = true)
                TelemetryStatusTile("校准", if (calibrationStore.load() == null) "未完成" else "已完成", calibrationStore.load() != null, dark, Modifier.weight(1f), compact = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                TelemetryStatusTile("输出", if (validOutput) "有效" else "未输出", validOutput, dark, Modifier.weight(1f), compact = true)
                TelemetryStatusTile("模型", modelState.shortLabel, modelState.ready, dark, Modifier.weight(1f), compact = true)
            }
        }
    }

    @Composable
    private fun TelemetryStatusTile(label: String, value: String, active: Boolean, dark: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
        Row(
            modifier
                .heightIn(min = if (compact) 44.dp else 50.dp)
                .background(
                    if (active) {
                        if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.70f) else ComposeColor(0xFFEAF8F3)
                    } else {
                        if (dark) ComposeColor.White.copy(alpha = 0.07f) else ComposeColor(0xFFF7FAFC).copy(alpha = 0.92f)
                    },
                    RoundedCornerShape(8.dp),
                )
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFDDE8EC), RoundedCornerShape(8.dp))
                .padding(horizontal = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        ) {
            Canvas(Modifier.size(if (compact) 7.dp else 8.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text(label, color = pageTitleColor(dark), style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 2)
            Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark), style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium, maxLines = 2, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }

    @Composable
    private fun StartReadinessPanel(modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val modelState = rememberModelResourceState()
        Box(
            modifier
                .background(subtlePanelColor(dark), RoundedCornerShape(10.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(10.dp))
                .padding(12.dp)
        ) {
            if (compact) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                            Text("启动准备", color = pageTitleColor(dark), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("确认关键状态后启动", color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall)
                        }
                        StatusPill("模型", modelState.shortLabel, modelState.ready, dark = dark)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactReadinessTile("设备", devicePreparationShortLabel(), isDevicePreparationReady(), dark, Modifier.weight(1f))
                        CompactReadinessTile("校准", calibrationStatus, calibrationStore.load() != null, dark, Modifier.weight(1f))
                        CompactReadinessTile("自检", replayStatus, replayStatus == "通过", dark, Modifier.weight(1f)) { runReplaySoftValidation() }
                        CompactReadinessTile("模型", modelState.shortLabel, modelState.ready, dark, Modifier.weight(1f))
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("启动准备", color = pageTitleColor(dark), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("启动前确认设备信息、校准结果和模型状态", color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusLine("设备", devicePreparationShortLabel(), isDevicePreparationReady(), dark)
                        StatusLine("校准", calibrationStatus, calibrationStore.load() != null, dark)
                        StatusLine("自检", replayStatus, replayStatus == "通过", dark)
                        StatusLine("模型", modelState.shortLabel, modelState.ready, dark)
                    }
                }
            }
        }
    }

    @Composable
    private fun CompactReadinessTile(label: String, value: String, active: Boolean, dark: Boolean, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
        Column(
            modifier
                .heightIn(min = 68.dp)
                .background(if (active) {
                    if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.62f) else ComposeColor(0xFFEAF8F3)
                } else {
                    if (dark) ComposeColor.White.copy(alpha = 0.05f) else ComposeColor(0xFFF7FAFC)
                }, RoundedCornerShape(8.dp))
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFDCE6EA), RoundedCornerShape(8.dp))
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 2)
            Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageTitleColor(dark), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 2)
        }
    }

    @Composable
    private fun AppShortcuts(dark: Boolean = false, compact: Boolean = false) {
        val wide = isHorizontalLayout(LocalConfiguration.current)
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Build,
                    contentDescription = null,
                    tint = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("功能", color = pageTitleColor(dark), style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (dark) ComposeColor.White.copy(alpha = 0.07f) else ComposeColor.White.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
                    .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFE2ECEF), RoundedCornerShape(10.dp))
                    .padding(6.dp),
            ) {
                ShortcutTile("注视输入", Modifier.weight(1f), dark, active = false, compactPhone = !wide || compact, dense = compact) { openKeyboardScreen(AppScreen.Home) }
                ShortcutTile("看护助手", Modifier.weight(1f), dark, active = careLog.isNotBlank(), compactPhone = !wide || compact, dense = compact) { currentScreen = AppScreen.Care }
                ShortcutTile("开发者中心", Modifier.weight(1f), dark, active = false, compactPhone = !wide || compact, dense = compact) { currentScreen = AppScreen.Developer }
            }
        }
    }

    @Composable
    private fun ShortcutTile(title: String, modifier: Modifier = Modifier, dark: Boolean = false, active: Boolean = false, compactPhone: Boolean = false, dense: Boolean = false, onClick: () -> Unit) {
        val iconContainer = when {
            active && dark -> ComposeColor(0xFF143A3A).copy(alpha = 0.95f)
            active -> ComposeColor(0xFFE5F7F2)
            dark -> ComposeColor.White.copy(alpha = 0.08f)
            else -> ComposeColor(0xFFEAF2F5)
        }
        Column(
            modifier = modifier
                .heightIn(min = if (dense) 78.dp else if (compactPhone) 88.dp else 94.dp)
                .background(if (dark) ComposeColor(0xFF10232C).copy(alpha = 0.90f) else ComposeColor.White.copy(alpha = 0.86f), RoundedCornerShape(8.dp))
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1EAEE), RoundedCornerShape(8.dp))
                .clickable { onClick() }
                .padding(horizontal = 8.dp, vertical = if (dense) 8.dp else 10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(if (dense) 34.dp else 42.dp)
                    .background(iconContainer, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                MiniIcon(title, dark, active)
            }
            Spacer(Modifier.height(if (dense) 6.dp else 8.dp))
            Text(
                title,
                color = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                textAlign = TextAlign.Center,
                style = if (compactPhone || dense) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            )
        }
    }

    @Composable
    private fun MiniIcon(kind: String, dark: Boolean = false, active: Boolean = false) {
        val icon: ImageVector = when (kind) {
            "键盘", "注视输入" -> Icons.Rounded.Keyboard
            "看护", "看护助手" -> Icons.Rounded.Favorite
            else -> Icons.Rounded.Build
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (dark || active) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
            modifier = Modifier.size(24.dp),
        )
    }

    @Composable
    private fun ScreenInfoScreen() {
        ConfigWorkbenchScreen(
            title = "屏幕信息",
            subtitle = "像素自动读取 · 物理尺寸确认",
            hint = "系统已带入像素分辨率；按设备规格确认屏幕物理宽高",
            status = listOf(
                "宽度" to "${screenWidthPx.ifBlank { "--" }} 像素",
                "高度" to "${screenHeightPx.ifBlank { "--" }} 像素",
                "状态" to screenStatus,
            ),
            fields = listOf(
                FormField("宽度（毫米）", screenWidthMm) { screenWidthMm = it },
                FormField("高度（毫米）", screenHeightMm) { screenHeightMm = it },
                FormField("宽度（像素）", screenWidthPx) { screenWidthPx = it },
                FormField("高度（像素）", screenHeightPx) { screenHeightPx = it },
            ),
            primaryLabel = "保存并继续",
            onPrimary = {
                if (saveProfileFromFields() != null) {
                    currentScreen = AppScreen.Intrinsics
                }
            },
            secondaryLabel = "读取屏幕信息",
            onSecondary = { readScreenInfoFromSystem() },
            utilityLabel = "反转宽高",
            onUtility = { swapScreenDimensions() },
        )
    }

    @Composable
    private fun IntrinsicsScreen() {
        ConfigWorkbenchScreen(
            title = "相机内参",
            subtitle = "系统读取优先 · 支持手动修正",
            hint = "优先读取系统相机参数；读取失败时使用默认值并手动修正",
            status = listOf(
                "焦距" to "水平 ${fx.ifBlank { "--" }} / 垂直 ${fy.ifBlank { "--" }}",
                "主点" to "X ${cx.ifBlank { "--" }} / Y ${cy.ifBlank { "--" }}",
                "状态" to intrinsicsStatus,
            ),
            fields = listOf(
                FormField("水平焦距", fx) { fx = it },
                FormField("垂直焦距", fy) { fy = it },
                FormField("主点 X", cx) { cx = it },
                FormField("主点 Y", cy) { cy = it },
                FormField("图像宽度", imageWidth) { imageWidth = it },
                FormField("图像高度", imageHeight) { imageHeight = it },
            ),
            primaryLabel = "保存并继续",
            onPrimary = {
                if (saveProfileFromFields() != null) {
                    currentScreen = AppScreen.Extrinsics
                }
            },
            secondaryLabel = "读取内参",
            onSecondary = { ensureCameraPermissionThenReadIntrinsics() },
        )
    }

    @Composable
    private fun ExtrinsicsScreen() {
        ConfigWorkbenchScreen(
            title = "相机外参",
            subtitle = "空间位置确认 · 屏幕坐标对齐",
            hint = "录入相机相对屏幕的位置和姿态，用于对齐完整帧输入与屏幕注视点",
            status = listOf(
                "位置" to "X $topCenterX / Y $topCenterY / Z $topCenterZ 毫米",
                "姿态" to "俯仰 $pitch / 偏航 $yaw / 横滚 $roll ",
                "状态" to profileStatus,
            ),
            fields = listOf(
                FormField("位置 X", topCenterX) { topCenterX = it },
                FormField("位置 Y", topCenterY) { topCenterY = it },
                FormField("位置 Z", topCenterZ) { topCenterZ = it },
                FormField("俯仰", pitch) { pitch = it },
                FormField("偏航", yaw) { yaw = it },
                FormField("横滚", roll) { roll = it },
            ),
            primaryLabel = "保存并继续",
            onPrimary = {
                if (saveProfileFromFields() != null) {
                    currentScreen = AppScreen.Calibration
                }
            },
        )
    }

    @Composable
    private fun CalibrationScreen() {
        val dark = homeDarkTheme
        val configuration = LocalConfiguration.current
        val wide = isHorizontalLayout(configuration)
        val session = calibrationSession
        val completed = session?.isComplete() == true
        val activeStep = calibrationStep
        if (session == null) {
            CalibrationPreparationScreen()
            return
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(if (dark) ComposeColor(0xFF0B1116) else ComposeColor(0xFFF2F8F7))
        ) {
            if (completed) {
                CalibrationBackdrop(dark)
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .background(if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor.White.copy(alpha = 0.90f), RoundedCornerShape(12.dp))
                        .border(1.dp, pageBorderColor(dark), RoundedCornerShape(12.dp))
                        .padding(18.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text("校准已保存", color = pageTitleColor(dark), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("五点样本已保存，返回主页后即可开始眼动跟踪", color = pageBodyColor(dark), style = MaterialTheme.typography.bodyMedium)
                        Row(
                            Modifier.width(if (wide) 460.dp else 300.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SecondaryAction("清空校准", Modifier.weight(1f)) {
                                clearCalibrationModel()
                                navigateToScreen(AppScreen.Home, clearStack = true)
                            }
                            SecondaryAction("重新校准", Modifier.weight(1f)) {
                                calibrationSession = null
                                calibrationStep = 0
                                startFivePointCalibration()
                            }
                            PrimaryAction("返回主页", Modifier.weight(1f)) {
                                calibrationSession = null
                                calibrationStep = 0
                                navigateToScreen(AppScreen.Home, clearStack = true)
                            }
                        }
                    }
                }
            } else {
                AndroidView(
                    factory = { context ->
                        PreviewView(context).also {
                            previewView = it
                            if (!isLiveGazeStartingOrRunning()) startLiveCameraGaze(showGlobalOverlay = false)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(1.dp)
                        .alpha(0f)
                )
                CalibrationTargetCanvas(
                    session = session,
                    step = activeStep,
                    dark = dark,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeStep, session.widthPx, session.heightPx) {
                            detectTapGestures { offset ->
                                val currentTarget = session.currentTarget() ?: return@detectTapGestures
                                val targetX = currentTarget.first / session.widthPx * size.width
                                val targetY = currentTarget.second / session.heightPx * size.height
                                val dx = offset.x - targetX
                                val dy = offset.y - targetY
                                val hitRadius = 92.dp.toPx()
                                if (dx * dx + dy * dy <= hitRadius * hitRadius) {
                                    recordCalibrationPointAndAdvance()
                                } else {
                                    calibrationStatus = "请点击目标中心"
                                }
                            }
                        },
                )
            }
        }
    }

    @Composable
    private fun CalibrationPreparationScreen() {
        val dark = homeDarkTheme
        val configuration = LocalConfiguration.current
        val wide = isHorizontalLayout(configuration)
        val shortWide = wide && configuration.screenHeightDp < 700
        val cameraReady = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val saved = calibrationStore.load() != null
        val status = listOf(
            "目标" to "四角与中心",
            "相机" to if (cameraReady) "已授权" else "需要授权",
            "状态" to if (saved) "校准已保存" else "等待采集",
        )
        val hint = "五点校准采集四角与中心样本，完成后保存注视映射结果"
        ResponsiveShell(title = "五点校准", subtitle = "", scrollable = !wide || shortWide, wideScrollable = shortWide) {
            Column(
                Modifier.then(if (wide && !shortWide) Modifier.fillMaxSize() else Modifier.fillMaxWidth()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (wide) {
                    Row(
                        if (shortWide) Modifier.fillMaxWidth() else Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        ConfigStatusPanel(
                            hint,
                            status,
                            Modifier
                                .weight(0.92f)
                                .then(if (shortWide) Modifier else Modifier.fillMaxHeight()),
                            dark,
                            compact = shortWide,
                        )
                        CalibrationWorkbenchPanel(
                            cameraReady = cameraReady,
                            saved = saved,
                            modifier = Modifier
                                .weight(1.08f)
                                .then(if (shortWide) Modifier else Modifier.fillMaxHeight()),
                            dark = dark,
                            compact = shortWide,
                        )
                    }
                } else {
                    ConfigStatusPanel(hint, status, Modifier.fillMaxWidth(), dark)
                    CalibrationWorkbenchPanel(cameraReady, saved, Modifier.fillMaxWidth(), dark)
                    Box(Modifier.height(42.dp))
                }
            }
        }
    }

    @Composable
    private fun CalibrationWorkbenchPanel(cameraReady: Boolean, saved: Boolean = calibrationStore.load() != null, modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val wide = isHorizontalLayout(LocalConfiguration.current)
        Box(
            modifier
                .background(if (dark) ComposeColor.White.copy(alpha = 0.07f) else ComposeColor(0xFFFFFFFF), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(if (compact) 10.dp else if (wide) 14.dp else 12.dp)
        ) {
            Column(
                if (wide && !compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                verticalArrangement = if (wide && !compact) Arrangement.SpaceBetween else Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else if (wide) 12.dp else 10.dp)) {
                    PanelHeader("校准工作台", "", dark)
                    CalibrationFlowStrip(dark, compact = compact, forceVertical = true)
                    CalibrationActionRow(cameraReady, saved, compact)
                }
            }
        }
    }

    @Composable
    private fun CalibrationActionRow(cameraReady: Boolean, saved: Boolean, compact: Boolean = false) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryAction("返回主页", Modifier.weight(1f), height = if (compact) 44.dp else 56.dp) {
                    navigateToScreen(AppScreen.Home, clearStack = true)
                }
                PrimaryAction(if (cameraReady) "开始校准" else "授权并开始", Modifier.weight(1f), height = if (compact) 44.dp else 56.dp) {
                    ensureCameraPermissionThenStartCalibration()
                }
            }
            SecondaryAction("清空校准", Modifier.fillMaxWidth(), enabled = saved, height = if (compact) 42.dp else 48.dp) {
                clearCalibrationModel()
            }
        }
    }

    @Composable
    private fun CalibrationIntroPanel(modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val wide = isHorizontalLayout(LocalConfiguration.current)
        Box(
            modifier
                .background(panelBrush(dark), RoundedCornerShape(12.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(12.dp))
                .padding(if (compact) 12.dp else 18.dp)
        ) {
            CalibrationBackdrop(dark)
            Column(
                if (wide && !compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                verticalArrangement = if (wide && !compact) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
                    Text("五点校准", color = pageTitleColor(dark), style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("采集四角与中心样本，后台自动拟合屏幕注视点", color = pageBodyColor(dark), style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium, maxLines = if (compact) 1 else 2)
                }
                if (wide) {
                    CalibrationMapPreview(Modifier.fillMaxWidth().height(if (compact) 104.dp else 200.dp), dark)
                    if (!compact) {
                        CalibrationFlowStrip(dark)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalibrationStateTile("采样", "点击目标中心", liveStatus == "运行", dark, Modifier.weight(1f))
                            CalibrationStateTile("结果", calibrationStatus, calibrationStore.load() != null, dark, Modifier.weight(1f))
                        }
                    } else {
                        CalibrationFlowStrip(dark, compact = true)
                    }
                } else {
                    CalibrationMapPreview(Modifier.fillMaxWidth().height(170.dp), dark)
                }
            }
        }
    }

    @Composable
    private fun CalibrationFlowStrip(dark: Boolean = false, compact: Boolean = false, forceVertical: Boolean = false) {
        val points = listOf("左上", "右上", "右下", "左下", "中心")
        val wide = isHorizontalLayout(LocalConfiguration.current)
        Column(
            Modifier
                .fillMaxWidth()
                .background(workbenchPanelColor(dark), RoundedCornerShape(10.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(10.dp))
                .padding(if (compact) 7.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        ) {
            if (!compact) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("采集流程", color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("5 ", color = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            if (wide && !forceVertical) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    points.forEachIndexed { index, point ->
                        CalibrationPointChip("${index + 1}", point, dark, Modifier.weight(1f), compact)
                    }
                }
            } else if (forceVertical) {
                points.forEachIndexed { index, point ->
                    CalibrationPointChip("${index + 1}", point, dark, Modifier.fillMaxWidth(), compact)
                }
            } else {
                points.chunked(3).forEach { rowPoints ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowPoints.forEach { point ->
                            val index = points.indexOf(point)
                            CalibrationPointChip("${index + 1}", point, dark, Modifier.weight(1f), compact)
                        }
                        repeat(3 - rowPoints.size) {
                            Box(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun CalibrationPointChip(number: String, label: String, dark: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
        Row(
            modifier
                .height(if (compact) 30.dp else 42.dp)
                .background(if (dark) ComposeColor.White.copy(alpha = 0.05f) else ComposeColor(0xFFF7FAFC), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFDCE6EA), RoundedCornerShape(8.dp))
                .padding(horizontal = if (compact) 5.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                Modifier
                    .size(if (compact) 18.dp else 20.dp)
                    .background(if (dark) ComposeColor(0xFF75F0D1).copy(alpha = 0.16f) else ComposeColor(0xFFE5F7F2), RoundedCornerShape(999.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(number, color = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Text(label, color = pageTitleColor(dark), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }

    @Composable
    private fun CalibrationStateTile(label: String, value: String, active: Boolean, dark: Boolean, modifier: Modifier = Modifier) {
        Row(
            modifier
                .height(48.dp)
                .background(if (active) {
                    if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.62f) else ComposeColor(0xFFEAF8F3)
                } else {
                    workbenchPanelColor(dark)
                }, RoundedCornerShape(8.dp))
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFDCE6EA), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(Modifier.size(8.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text(label, color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark), style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }

    @Composable
    private fun CalibrationRequirementGrid(cameraReady: Boolean, dark: Boolean = false, compact: Boolean = false) {
        val wide = isHorizontalLayout(LocalConfiguration.current)
        val items = listOf(
            Triple("目标", "四角与中心", true),
            Triple("相机", if (cameraReady) "已授权" else "需要授权", cameraReady),
            Triple("姿态", "保持稳定", true),
        )
        if (wide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (label, value, active) ->
                    CalibrationRequirementTile(label, value, active, dark, Modifier.weight(1f), compact)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items.forEach { (label, value, active) ->
                    CalibrationRequirementTile(label, value, active, dark, Modifier.fillMaxWidth(), compact)
                }
            }
        }
    }

    @Composable
    private fun CalibrationRequirementTile(label: String, value: String, active: Boolean, dark: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
        Row(
            modifier
                .height(if (compact) 36.dp else 52.dp)
                .background(if (active) {
                    if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.56f) else ComposeColor(0xFFEAF8F3)
                } else {
                    workbenchPanelColor(dark)
                }, RoundedCornerShape(8.dp))
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFDCE6EA), RoundedCornerShape(8.dp))
                .padding(horizontal = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(Modifier.size(8.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }

    @Composable
    private fun CalibrationStartPanel(modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val cameraReady = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val wide = isHorizontalLayout(LocalConfiguration.current)
        Box(
            modifier
                .background(
                    Brush.linearGradient(
                        if (dark) {
                            listOf(ComposeColor(0xFF101A22), ComposeColor(0xFF15333A), ComposeColor(0xFF12313B))
                        } else {
                            listOf(ComposeColor.White.copy(alpha = 0.98f), ComposeColor(0xFFF0F8F7), ComposeColor(0xFFEAF6FA))
                        }
                    ),
                    RoundedCornerShape(12.dp),
                )
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(12.dp))
                .padding(if (compact) 12.dp else 18.dp)
        ) {
            Column(
                if (wide && !compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                verticalArrangement = if (wide && !compact) Arrangement.SpaceBetween else Arrangement.spacedBy(8.dp),
            ) {
                PanelHeader("校准采集", "", dark)
                CalibrationRequirementGrid(cameraReady, dark, compact)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryAction("返回主页", Modifier.weight(1f), height = if (compact) 44.dp else 56.dp) { navigateToScreen(AppScreen.Home, clearStack = true) }
                    PrimaryAction(if (cameraReady) "开始校准" else "授权并开始", Modifier.weight(1f), height = if (compact) 44.dp else 56.dp) { ensureCameraPermissionThenStartCalibration() }
                }
            }
        }
    }

    @Composable
    private fun CalibrationQualityStrip(dark: Boolean = false) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalibrationQualityTile("视线", "看向目标", dark, Modifier.weight(1f))
            CalibrationQualityTile("头部", "保持稳定", dark, Modifier.weight(1f))
            CalibrationQualityTile("环境", "避免反光", dark, Modifier.weight(1f))
        }
    }

    @Composable
    private fun CalibrationQualityTile(label: String, value: String, dark: Boolean, modifier: Modifier = Modifier) {
        Row(
            modifier
                .height(52.dp)
                .background(if (dark) ComposeColor.White.copy(alpha = 0.05f) else ComposeColor(0xFFF7FAFC), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFDCE6EA), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(Modifier.size(8.dp)) {
                drawCircle(if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF00A878))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                Text(value, color = pageTitleColor(dark), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }

    @Composable
    private fun CalibrationActiveStatus(session: CalibrationSession, dark: Boolean = false, modifier: Modifier = Modifier) {
        val statusTone = when {
            calibrationStatus.contains("失败") || calibrationStatus.contains("请点") -> if (dark) ComposeColor(0xFFFFB29E) else ComposeColor(0xFFB84A62)
            calibrationStatus.contains("已保存") || calibrationStatus.contains("已保") -> if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)
            else -> pageBodyColor(dark)
        }
        val targetName = calibrationTargetName(session.currentIndex())
        Row(
            modifier
                .background(if (dark) ComposeColor(0xFF101A22).copy(alpha = 0.90f) else ComposeColor.White.copy(alpha = 0.92f), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("目标 $targetName", color = pageTitleColor(dark), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("点击目标中心采集", color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                StatusPill("进度", "${session.currentIndex() + 1}/${session.targets.size}", true, dark = dark)
                Text(calibrationStatus, color = statusTone, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }

    private fun calibrationTargetName(index: Int): String =
        listOf("左上", "右上", "右下", "左下", "中心").getOrElse(index) { "目标 ${index + 1}" }

    @Composable
    private fun CalibrationBackdrop(dark: Boolean = true) {
        Canvas(Modifier.fillMaxSize()) {
            val grid = 44.dp.toPx()
            val gridColor = if (dark) ComposeColor.White else ComposeColor(0xFF1D5C8A)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor.copy(alpha = if (dark) 0.05f else 0.045f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += grid
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor.copy(alpha = if (dark) 0.05f else 0.045f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += grid
            }
            drawLine(ComposeColor(0xFF75F0D1).copy(alpha = 0.18f), Offset(0f, size.height * 0.2f), Offset(size.width, size.height * 0.8f), strokeWidth = 2f)
            drawLine(ComposeColor(0xFFE05A47).copy(alpha = 0.18f), Offset(size.width, size.height * 0.12f), Offset(size.width * 0.18f, size.height), strokeWidth = 2f)
        }
    }

    @Composable
    private fun CalibrationTargetCanvas(session: CalibrationSession, step: Int, dark: Boolean = true, modifier: Modifier = Modifier.fillMaxSize()) {
        val target = session.currentTarget() ?: return
        Canvas(modifier) {
            val x = target.first / session.widthPx * size.width
            val y = target.second / session.heightPx * size.height
            val ring = if (dark) ComposeColor.White else ComposeColor(0xFF1D5C8A)
            val accent = ComposeColor(0xFF75F0D1)
            val outer = 56.dp.toPx()
            val middle = 38.dp.toPx()
            val inner = 13.dp.toPx()
            val tickNear = 40.dp.toPx()
            val tickFar = 70.dp.toPx()
            drawCircle(ring.copy(alpha = 0.14f), radius = outer, center = Offset(x, y))
            drawCircle(accent.copy(alpha = 0.22f), radius = middle, center = Offset(x, y))
            drawCircle(ring, radius = 28.dp.toPx(), center = Offset(x, y), style = Stroke(width = 5.dp.toPx()))
            drawCircle(accent, radius = inner, center = Offset(x, y))
            drawLine(ring.copy(alpha = 0.46f), Offset(x - tickFar, y), Offset(x - tickNear, y), strokeWidth = 4.dp.toPx())
            drawLine(ring.copy(alpha = 0.46f), Offset(x + tickNear, y), Offset(x + tickFar, y), strokeWidth = 4.dp.toPx())
            drawLine(ring.copy(alpha = 0.46f), Offset(x, y - tickFar), Offset(x, y - tickNear), strokeWidth = 4.dp.toPx())
            drawLine(ring.copy(alpha = 0.46f), Offset(x, y + tickNear), Offset(x, y + tickFar), strokeWidth = 4.dp.toPx())
            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(if (dark) 180 else 150, 29, 92, 138)
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = 18.dp.toPx()
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                }
                drawText("${step + 1}/${session.targets.size}", x, y + 104f, paint)
            }
        }
    }

    @Composable
    private fun CalibrationMapPreview(modifier: Modifier = Modifier.fillMaxWidth().height(148.dp), dark: Boolean = false) {
        Box(
            modifier
                .background(if (dark) ComposeColor.White.copy(alpha = 0.06f) else ComposeColor(0xFFF7FAFC), RoundedCornerShape(10.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(10.dp))
                .padding(12.dp)
        ) {
            Canvas(Modifier.matchParentSize()) {
                val ring = if (dark) ComposeColor.White else ComposeColor(0xFF1D5C8A)
                drawRoundRect(ring.copy(alpha = if (dark) 0.10f else 0.08f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f), style = Stroke(width = 2f))
                val points = listOf(
                    Offset(size.width * 0.17f, size.height * 0.32f),
                    Offset(size.width * 0.83f, size.height * 0.32f),
                    Offset(size.width * 0.85f, size.height * 0.82f),
                    Offset(size.width * 0.15f, size.height * 0.82f),
                    Offset(size.width * 0.50f, size.height * 0.58f),
                )
                points.forEachIndexed { index, point ->
                    val accent = if (index == 4) ComposeColor(0xFF00A6A6) else ComposeColor(0xFF00A878)
                    drawCircle(accent.copy(alpha = 0.18f), radius = 18f, center = point)
                    drawCircle(accent, radius = 6f, center = point)
                }
            }
            Column(Modifier.align(Alignment.TopStart).padding(2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("采集顺序", color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("左上 · 右上 · 右下 · 左下 · 中心", color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    @Composable
    private fun RunScreen() {
        val dark = homeDarkTheme
        val configuration = LocalConfiguration.current
        val shortWide = isHorizontalLayout(configuration) && configuration.screenHeightDp < 700
        val shortWidePanelHeight = (configuration.screenHeightDp - 156).coerceAtLeast(220).dp
        ResponsiveShell(title = "眼动跟踪", subtitle = "实时输出注视点 · 支持后台悬浮", scrollable = shortWide, wideScrollable = shortWide) {
            Box(if (shortWide) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
                if (!runPreviewMode && isStartReady() && hasCameraPermission()) {
                    AndroidView(
                        factory = { context ->
                            PreviewView(context).also {
                                previewView = it
                                if (!isLiveGazeStartingOrRunning()) startLiveCameraGaze()
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(1.dp)
                            .alpha(0f)
                    )
                }
                val wide = isHorizontalLayout(LocalConfiguration.current)
                if (wide) {
                    Row(if (shortWide) Modifier.fillMaxWidth() else Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        GazePointPreview(
                            modifier = Modifier
                                .weight(1.08f)
                                .then(if (shortWide) Modifier.height(shortWidePanelHeight) else Modifier.fillMaxHeight())
                        )
                        RunControlPanel(
                            Modifier
                                .weight(1.08f)
                                .then(if (shortWide) Modifier.height(shortWidePanelHeight) else Modifier.fillMaxHeight()),
                            dark
                        )
                    }
                } else {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GazePointPreview(modifier = Modifier.weight(0.58f))
                        RunControlPanel(Modifier.fillMaxWidth().weight(1.42f), dark)
                    }
                }
            }
        }
    }

    @Composable
    private fun RunControlPanel(modifier: Modifier = Modifier, dark: Boolean = false) {
        val needsOverlayPermission = globalOverlayStatus.contains("权限")
        val needsCameraPermission = !runPreviewMode && isStartReady() && !hasCameraPermission()
        val configuration = LocalConfiguration.current
        val wideLayout = isHorizontalLayout(configuration)
        val compactWorkbench = wideLayout && configuration.screenHeightDp < 860
        Box(
            modifier
                .background(panelBrush(dark), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(12.dp)
        ) {
            if (needsCameraPermission) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (wideLayout) 10.dp else 8.dp)) {
                    PanelHeader("授权准备", "相机只用于完整帧输入，画面默认隐藏；开发者中心才显示预览", dark)
                    RunCameraPermissionPanel(Modifier.fillMaxWidth().weight(1f), dark)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        PrimaryAction("授权并启动", Modifier.weight(1f)) { startLiveCameraGaze() }
                        SecondaryAction("返回主页", Modifier.weight(1f)) {
                            runPreviewMode = false
                            navigateToScreen(AppScreen.Home, clearStack = true)
                        }
                    }
                }
            } else if (wideLayout) {
                if (compactWorkbench) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PanelHeader("跟踪控制", runControlSubtitle(), dark)
                        RunStatusCompactRow(dark)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OverlayToggleCard(Modifier.weight(1f).heightIn(min = 88.dp), dark, enabled = !runPreviewMode, title = "全局显示")
                            GazeOutputMiniCard(Modifier.weight(1f).heightIn(min = 88.dp), dark)
                        }
                        if (needsOverlayPermission) {
                            OverlayPermissionRow(dark)
                        }
                        RunActionRow()
                    }
                } else {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            PanelHeader("跟踪控制", runControlSubtitle(), dark)
                            RunSessionSummary(dark, stacked = false)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OverlayToggleCard(Modifier.weight(1f).height(104.dp), dark, enabled = !runPreviewMode, title = "全局显示")
                                GazeOutputMiniCard(Modifier.weight(1f).height(104.dp), dark)
                            }
                            if (needsOverlayPermission) {
                                OverlayPermissionRow(dark)
                            } else {
                                StatusLine("悬浮", globalOverlayStatus, globalOverlayEnabled, dark)
                            }
                            RunPipelineDashboard(Modifier.fillMaxWidth().weight(1f), dark)
                        }
                        RunActionRow()
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelHeader("跟踪控制", runControlSubtitle(), dark)
                    RunPipelineCompactStrip(dark)
                    OverlayToggleCard(Modifier.fillMaxWidth().height(84.dp), dark, enabled = !runPreviewMode)
                    if (needsOverlayPermission) {
                        OverlayPermissionRow(dark)
                    }
                    GazeOutputCompactRow(dark)
                    RunOperationCompactPanel(Modifier.fillMaxWidth().weight(1f), dark)
                    RunActionRow()
                }
            }
        }
    }

    @Composable
    private fun RunActionRow(modifier: Modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier) {
            PrimaryAction(runPrimaryActionLabel(), Modifier.weight(1f), danger = runPrimaryActionDanger()) {
                handleRunPrimaryAction()
            }
            SecondaryAction(runSecondaryActionLabel(), Modifier.weight(1f)) {
                handleRunSecondaryAction()
            }
        }
    }

    @Composable
    private fun RunCameraPermissionPanel(modifier: Modifier = Modifier, dark: Boolean = false) {
        Box(
            modifier
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            HomeFocusField(Modifier.matchParentSize(), dark)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("启动前需要相机权限", color = pageTitleColor(dark), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("授权后会启动完整帧输入并输出注视点；相机画面不会出现在主运行界面", color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactPipelineChip("输入", "需要授权", false, dark, Modifier.weight(1f))
                    CompactPipelineChip("画面", "默认隐藏", true, dark, Modifier.weight(1f))
                    CompactPipelineChip("预览", "开发者中心", true, dark, Modifier.weight(1f))
                }
            }
        }
    }

    @Composable
    private fun RunStatusCompactRow(dark: Boolean = false) {
        val modelState = rememberModelResourceState()
        val items = listOf(
            Triple("运行", if (runPreviewMode) "预览" else liveStatus, liveStatus == "运行" || runPreviewMode),
            Triple("校准", if (calibrationStore.load() == null) "未完成" else "已完成", calibrationStore.load() != null),
            Triple("模型", modelState.shortLabel, modelState.ready),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { (label, value, active) ->
                RunMiniStatusChip(label, value, active, dark, Modifier.weight(1f))
            }
        }
    }

    @Composable
    private fun RunMiniStatusChip(label: String, value: String, active: Boolean, dark: Boolean, modifier: Modifier = Modifier) {
        Row(
            modifier
                .heightIn(min = 50.dp)
                .background(
                    if (active) {
                        if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.62f) else ComposeColor(0xFFEAF8F3)
                    } else {
                        workbenchPanelColor(dark)
                    },
                    RoundedCornerShape(8.dp),
                )
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFDCE6EA), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 2)
            Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageTitleColor(dark), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 2, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }

    @Composable
    private fun RunPipelineCompactStrip(dark: Boolean = false) {
        val calibrated = calibrationStore.load() != null
        val outputValid = latestGazePoint?.valid == true || runPreviewMode
        val overlayReady = globalOverlayEnabled && !globalOverlayStatus.contains("权限")
        val inputActive = liveStatus == "运行" || runPreviewMode
        val inputValue = if (runPreviewMode) "预览" else if (liveStatus == "运行") "完整帧输入" else "未启动"
        Column(
            Modifier
                .fillMaxWidth()
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("运行状态", color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("目标 10 个点", color = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactPipelineChip("输入", inputValue, inputActive, dark, Modifier.weight(1f))
                CompactPipelineChip("校准", if (calibrated) "已完成" else "未完成", calibrated, dark, Modifier.weight(1f))
                CompactPipelineChip("输出", if (outputValid) "有效" else "未输出", outputValid, dark, Modifier.weight(1f))
                CompactPipelineChip("悬浮", if (overlayReady) "已开启" else "已关闭", overlayReady, dark, Modifier.weight(1f))
            }
        }
    }

    @Composable
    private fun CompactPipelineChip(label: String, value: String, active: Boolean, dark: Boolean, modifier: Modifier = Modifier) {
        Column(
            modifier
                .heightIn(min = 58.dp)
                .background(
                    if (active) {
                        if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.62f) else ComposeColor(0xFFEAF8F3)
                    } else {
                        if (dark) ComposeColor.White.copy(alpha = 0.05f) else ComposeColor(0xFFF4F8FA)
                    },
                    RoundedCornerShape(8.dp),
                )
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFDCE6EA), RoundedCornerShape(8.dp))
                .padding(horizontal = 7.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 2)
            Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageTitleColor(dark), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 2)
        }
    }

    @Composable
    private fun RunPipelineDashboard(modifier: Modifier = Modifier, dark: Boolean = false) {
        val modelState = rememberModelResourceState()
        val calibrated = calibrationStore.load() != null
        val outputValid = latestGazePoint?.valid == true || runPreviewMode
        val overlayReady = globalOverlayEnabled && !globalOverlayStatus.contains("权限")
        val inputActive = liveStatus == "运行" || runPreviewMode
        val inputValue = if (runPreviewMode) "预览" else if (liveStatus == "运行") "相机完整帧" else "未启动"
        val advice = when {
            !calibrated -> "完成五点校准后进入真实跟踪"
            globalOverlayStatus.contains("权限") -> "授予悬浮窗权限后，注视点可在后台持续显示"
            !outputValid -> "模型输出有效注视点后，这里会同步更新"
            else -> "运行状态正常，可继续观察输出稳定性"
        }
        Column(
            modifier
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("运行状态", color = pageTitleColor(dark), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PipelineTile("输入", inputValue, inputActive, dark, Modifier.weight(1f))
                    PipelineTile("目标", "10 个点", true, dark, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PipelineTile("校准", if (calibrated) "已完成" else "未完成", calibrated, dark, Modifier.weight(1f))
                    PipelineTile("模型", modelState.shortLabel, modelState.ready, dark, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PipelineTile("输出", if (outputValid) "有效" else "未输出", outputValid, dark, Modifier.weight(1f))
                    PipelineTile("悬浮", if (overlayReady) "已开启" else "已关闭", overlayReady, dark, Modifier.weight(1f))
                }
            }
            Text(advice, color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall)
        }
    }

    @Composable
    private fun RunOperationChecklist(modifier: Modifier = Modifier, dark: Boolean = false) {
        val modelState = rememberModelResourceState()
        val calibrated = calibrationStore.load() != null
        val outputValid = latestGazePoint?.valid == true || runPreviewMode
        val overlayReady = globalOverlayEnabled && !globalOverlayStatus.contains("权限")
        val advice = when {
            runPreviewMode -> "当前只预览界面布局；真实跟踪会启动相机和模型"
            !calibrated -> "先完成五点校准，再进入真实跟踪"
            globalOverlayStatus.contains("权限") -> "授权悬浮窗后，应用退到后台仍可显示注视点"
            else -> "启动后观察输出稳定性，必要时重新校准"
        }
        Column(
            modifier
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            PanelHeader("操作确认", advice, dark)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RunChecklistLine("校准", if (calibrated) "已完成" else "未完成", calibrated, dark)
                RunChecklistLine("模型", modelState.shortLabel, modelState.ready, dark)
                RunChecklistLine("输出", if (outputValid) "有效" else "未输出", outputValid, dark)
                RunChecklistLine("悬浮", if (overlayReady) "已开启" else "已关闭", overlayReady, dark)
            }
        }
    }

    @Composable
    private fun RunOperationCompactPanel(modifier: Modifier = Modifier, dark: Boolean = false) {
        val modelState = rememberModelResourceState()
        val calibrated = calibrationStore.load() != null
        val outputValid = latestGazePoint?.valid == true || runPreviewMode
        val overlayReady = globalOverlayEnabled && !globalOverlayStatus.contains("权限")
        val advice = when {
            runPreviewMode -> "真实跟踪会启动相机和模型"
            !calibrated -> "先完成五点校准"
            globalOverlayStatus.contains("权限") -> "授权后可后台显示注视点"
            else -> "观察输出稳定性，必要时重新校准"
        }
        Box(
            modifier
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(10.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PanelHeader("操作确认", advice, dark)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    CompactPipelineChip("校准", if (calibrated) "已完成" else "未完成", calibrated, dark, Modifier.weight(1f))
                    CompactPipelineChip("模型", modelState.shortLabel, modelState.ready, dark, Modifier.weight(1f))
                    CompactPipelineChip("输出", if (outputValid) "有效" else "未输出", outputValid, dark, Modifier.weight(1f))
                    CompactPipelineChip("悬浮", if (overlayReady) "已开启" else "已关闭", overlayReady, dark, Modifier.weight(1f))
                }
            }
        }
    }

    @Composable
    private fun RunChecklistLine(label: String, value: String, active: Boolean, dark: Boolean = false) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelMedium, maxLines = 2)
            Text(
                value,
                color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageTitleColor(dark),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End,
            )
        }
    }

    @Composable
    private fun PipelineTile(label: String, value: String, active: Boolean, dark: Boolean, modifier: Modifier = Modifier) {
        Column(
            modifier
                .heightIn(min = 68.dp)
                .background(
                    if (active) {
                        if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.62f) else ComposeColor(0xFFEAF8F3)
                    } else {
                        if (dark) ComposeColor.White.copy(alpha = 0.06f) else ComposeColor(0xFFF4F8FA)
                    },
                    RoundedCornerShape(8.dp),
                )
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFDCE6EA), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 2)
            Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 2)
        }
    }

    @Composable
    private fun OverlayToggleCard(modifier: Modifier = Modifier, dark: Boolean = false, enabled: Boolean = true, title: String = "全局注视") {
        val compact = title != "全局注视"
        Row(
            modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { updateGlobalOverlayEnabled(!globalOverlayEnabled) }
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = pageTitleColor(dark), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    when {
                        !enabled -> if (compact) "运行时可以开启" else "真实运行时可以开启后台悬浮显示"
                        globalOverlayEnabled -> "后台悬浮显示已开启"
                        else -> if (compact) "后台悬浮显示" else "开启后，退到后台仍显示注视点"
                    },
                    color = pageBodyColor(dark),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = if (compact) 1 else 2,
                )
            }
            Switch(
                checked = globalOverlayEnabled,
                onCheckedChange = null,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ComposeColor.White,
                    checkedTrackColor = if (dark) ComposeColor(0xFF00A6A6) else ComposeColor(0xFF146C94),
                    uncheckedThumbColor = if (dark) ComposeColor(0xFF9FB4BE) else ComposeColor(0xFF8EA1AA),
                    uncheckedTrackColor = if (dark) ComposeColor.White.copy(alpha = 0.16f) else ComposeColor(0xFFE8F0F3),
                    uncheckedBorderColor = if (dark) ComposeColor.White.copy(alpha = 0.20f) else ComposeColor(0xFFD7E4EA),
                )
            )
        }
    }

    @Composable
    private fun RunSessionSummary(dark: Boolean = false, stacked: Boolean = false) {
        val modelState = rememberModelResourceState()
        val items = listOf(
            Triple("运行", if (runPreviewMode) "预览" else liveStatus, liveStatus == "运行" || runPreviewMode),
            Triple("校准", if (calibrationStore.load() == null) "未完成" else "已完成", calibrationStore.load() != null),
            Triple("模型", modelState.shortLabel, modelState.ready),
        )
        if (stacked) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { (label, value, active) ->
                    RunSummaryTile(label, value, active, dark, Modifier.fillMaxWidth(), compact = true)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (label, value, active) ->
                    RunSummaryTile(label, value, active, dark, Modifier.weight(1f))
                }
            }
        }
    }

    @Composable
    private fun RunSummaryTile(label: String, value: String, active: Boolean, dark: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
        val tileModifier = modifier
            .height(if (compact) 44.dp else 64.dp)
            .background(if (active) {
                if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.72f) else ComposeColor(0xFFE7F7F2)
            } else {
                workbenchPanelColor(dark)
            }, RoundedCornerShape(8.dp))
            .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFDCE6EA), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp)
        if (compact) {
            Row(
                tileModifier,
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            return
        }
        Column(
            tileModifier,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }

    @Composable
    private fun GazeOutputCompactRow(dark: Boolean = false) {
        val pointText = latestGazePoint?.let {
            if (it.valid) "${it.xPx.toInt()}, ${it.yPx.toInt()}" else "无效"
        } ?: if (runPreviewMode) "预览模式" else "未输出"
        val valid = latestGazePoint?.valid == true || runPreviewMode
        Row(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Canvas(Modifier.size(8.dp)) {
                drawCircle(if (valid) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text("注视输出", color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(pointText, color = if (valid) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }

    @Composable
    private fun GazeOutputMiniCard(modifier: Modifier = Modifier, dark: Boolean = false) {
        val pointText = latestGazePoint?.let {
            if (it.valid) "${it.xPx.toInt()}, ${it.yPx.toInt()}" else "无效"
        } ?: if (runPreviewMode) "预览模式" else "未输出"
        val valid = latestGazePoint?.valid == true || runPreviewMode
        Column(
            modifier
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("注视输出", color = pageTitleColor(dark), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(7.dp)) {
                        drawCircle(if (valid) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
                    }
                    Text(
                        if (valid) "有效" else "未输出",
                        color = if (valid) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            Text(
                pointText,
                color = if (valid) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun GazeOutputPanel(modifier: Modifier = Modifier, dark: Boolean = false) {
        val pointText = latestGazePoint?.let {
            if (it.valid) "${it.xPx.toInt()}, ${it.yPx.toInt()}" else "无效"
        } ?: if (runPreviewMode) "预览模式" else "未输出"
        val valid = latestGazePoint?.valid == true || runPreviewMode
        Column(
            modifier
                .fillMaxWidth()
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("注视输出", color = pageTitleColor(dark), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(if (runPreviewMode) "使用示例落点预览界面状态" else "显示最新注视点坐标和输出有效性", color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall)
                }
                StatusPill("输出", if (valid) "有效" else "未输出", valid, dark = dark)
            }
            StatusLine("注视", pointText, valid, dark)
        }
    }

    @Composable
    private fun OverlayPermissionRow(dark: Boolean = false) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor(0xFFE05A47).copy(alpha = 0.34f) else ComposeColor(0xFFE7B0A5), RoundedCornerShape(8.dp))
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(Modifier.size(8.dp)) {
                drawCircle(ComposeColor(0xFFE05A47))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("悬浮", color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(globalOverlayStatus, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            TextButton(
                onClick = { requestOverlayPermission() },
                modifier = Modifier.height(40.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.textButtonColors(
                    containerColor = if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFFFF3EF),
                    contentColor = if (dark) ComposeColor(0xFFFFB29E) else ComposeColor(0xFFB84A62),
                ),
            ) {
                Text("授权", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }

    @Composable
    private fun GazePointPreview(modifier: Modifier = Modifier) {
        val dark = homeDarkTheme
        val validOutput = latestGazePoint?.valid == true || runPreviewMode
        Box(
            modifier
                .fillMaxWidth()
                .background(
                    if (dark) {
                        Brush.linearGradient(listOf(ComposeColor(0xFF101A22), ComposeColor(0xFF15333A)))
                    } else {
                        Brush.linearGradient(listOf(ComposeColor(0xFFFFFFFF), ComposeColor(0xFFEAF6FA)))
                    },
                    RoundedCornerShape(12.dp)
                )
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(12.dp))
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val step = 38.dp.toPx()
                var xGrid = 0f
                while (xGrid < size.width) {
                    drawLine((if (dark) ComposeColor(0xFFBCEBE4) else ComposeColor(0xFF1D5C8A)).copy(alpha = if (dark) 0.06f else 0.045f), Offset(xGrid, 0f), Offset(xGrid, size.height), strokeWidth = 1f)
                    xGrid += step
                }
                var yGrid = 0f
                while (yGrid < size.height) {
                    drawLine((if (dark) ComposeColor(0xFFBCEBE4) else ComposeColor(0xFF1D5C8A)).copy(alpha = if (dark) 0.06f else 0.045f), Offset(0f, yGrid), Offset(size.width, yGrid), strokeWidth = 1f)
                    yGrid += step
                }
                val point = latestGazePoint
                if ((point != null && point.valid) || runPreviewMode) {
                    val screen = parseScreenSpecOrNull() ?: defaultScreenSpec()
                    val x = if (point != null && point.valid) point.xPx / screen.widthPx * size.width else size.width * 0.62f
                    val y = if (point != null && point.valid) point.yPx / screen.heightPx * size.height else size.height * 0.48f
                    drawLine((if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF00A6A6)).copy(alpha = 0.20f), Offset(size.width * 0.18f, size.height * 0.76f), Offset(x, y), strokeWidth = 3f)
                    drawLine((if (dark) ComposeColor.White else ComposeColor(0xFF1D5C8A)).copy(alpha = 0.16f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                    drawLine((if (dark) ComposeColor.White else ComposeColor(0xFF1D5C8A)).copy(alpha = 0.16f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                    val edgeColor = ComposeColor(0xFF64C8FF)
                    val focusRadius = (maxOf(size.width, size.height) * 0.16f).coerceIn(96f, 180f)
                    val maxFocusX = (size.width - focusRadius).coerceAtLeast(focusRadius)
                    val maxFocusY = (size.height - focusRadius).coerceAtLeast(focusRadius)
                    val focusCenter = Offset(
                        x.coerceIn(focusRadius, maxFocusX),
                        y.coerceIn(focusRadius, maxFocusY),
                    )
                    val outerRadius = focusRadius * 1.028f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.00f to edgeColor.copy(alpha = 0f),
                                0.87f to edgeColor.copy(alpha = 0f),
                                0.965f to edgeColor.copy(alpha = 0.91f),
                                0.985f to edgeColor.copy(alpha = 0.61f),
                                1.00f to edgeColor.copy(alpha = 0f),
                            ),
                            center = focusCenter,
                            radius = outerRadius * 1.08f,
                        ),
                        radius = outerRadius,
                        center = focusCenter,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.00f to ComposeColor(0xFF64C8FF).copy(alpha = 0f),
                                0.68f to ComposeColor(0xFF64C8FF).copy(alpha = 0f),
                                0.78f to ComposeColor(0xFF64C8FF).copy(alpha = 0.06f),
                                0.86f to ComposeColor(0xFF64C8FF).copy(alpha = 0.20f),
                                0.95f to ComposeColor(0xFF64C8FF).copy(alpha = 0.46f),
                                1.00f to ComposeColor(0xFF64C8FF).copy(alpha = 0.67f),
                            ),
                            center = focusCenter,
                            radius = focusRadius,
                        ),
                        radius = focusRadius,
                        center = focusCenter,
                    )
                }
            }
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("注视画布", fontWeight = FontWeight.Bold, color = pageTitleColor(dark))
                Text(if (runPreviewMode) "预览模式，不启动相机" else "相机画面默认隐藏，仅在开发者中心查看", color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall)
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PreviewChip("输入", if (runPreviewMode) "预览" else if (liveStatus == "运行") "完整帧输入" else "未启动", liveStatus == "运行" || runPreviewMode, dark)
                    PreviewChip("输出", if (validOutput) "有效" else "未输出", validOutput, dark)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PreviewChip("校准", if (calibrationStore.load() == null) "未完成" else "已完成", calibrationStore.load() != null, dark)
                PreviewChip("悬浮", if (globalOverlayEnabled) "已开启" else "已关闭", globalOverlayEnabled, dark)
                }
            }
        }
    }

    @Composable
    private fun PreviewChip(label: String, value: String, active: Boolean, dark: Boolean) {
        Row(
            Modifier
                .height(36.dp)
                .background(
                    if (dark) ComposeColor(0xFF101A22).copy(alpha = 0.78f) else ComposeColor.White.copy(alpha = 0.82f),
                    RoundedCornerShape(999.dp),
                )
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else pageBorderColor(dark), RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageTitleColor(dark), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun DeveloperScreen() {
        val dark = homeDarkTheme
        val configuration = LocalConfiguration.current
        val wide = isHorizontalLayout(configuration)
        val shortWide = wide && configuration.screenHeightDp < 860
        val shortWidePanelHeight = (configuration.screenHeightDp - 156).coerceAtLeast(220).dp
        LaunchedEffect(currentScreen) {
            if (currentScreen == AppScreen.Developer) {
                if (operationFeedback.startsWith("校准失败")) {
                    setOperationFeedback("开发者中心已打开", null)
                }
                if (hasCameraPermission() && liveController == null && liveStatus != "运行" && liveStatus != "启动") {
                    startLiveCameraGaze(showGlobalOverlay = false)
                }
            }
        }
        ResponsiveShell(title = "开发者中心", subtitle = "模型输入图像 · 模型裸输出", scrollable = true, wideScrollable = shortWide) {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (wide) {
                    if (shortWide) {
                        Row(Modifier.fillMaxWidth().height(shortWidePanelHeight), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DeveloperModelInputPanel(Modifier.weight(0.92f).fillMaxHeight(), dark, compact = true)
                            DeveloperRawOutputPanel(Modifier.weight(1.06f).fillMaxHeight(), dark, compact = true)
                            DeveloperToolPanel(Modifier.weight(0.92f).fillMaxHeight(), dark, compact = true)
                        }
                        Row(Modifier.fillMaxWidth().height(360.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GazeTuningPanel(Modifier.weight(1f).fillMaxHeight(), dark, compact = true)
                            DeveloperLogPanel(Modifier.weight(1f).fillMaxHeight(), dark, compact = true)
                        }
                    } else {
                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1.08f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DeveloperModelInputPanel(Modifier.fillMaxWidth().weight(0.58f), dark)
                                DeveloperRawOutputPanel(Modifier.fillMaxWidth().weight(0.42f), dark)
                            }
                            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DeveloperToolPanel(Modifier.fillMaxWidth().weight(0.48f), dark)
                                GazeTuningPanel(Modifier.fillMaxWidth().weight(0.32f), dark, compact = true)
                                DeveloperLogPanel(Modifier.fillMaxWidth().weight(0.20f), dark)
                            }
                        }
                    }
                } else {
                    val phoneLogHeight = (configuration.screenHeightDp * 0.30f).dp.coerceIn(220.dp, 320.dp)
                    DeveloperModelInputPanel(Modifier.fillMaxWidth().height(228.dp), dark, compact = true)
                    DeveloperRawOutputPanel(Modifier.fillMaxWidth(), dark, compact = true)
                    DeveloperToolPanel(Modifier.fillMaxWidth(), dark, compact = true)
                    GazeTuningPanel(Modifier.fillMaxWidth(), dark, compact = true)
                    DeveloperLogPanel(Modifier.fillMaxWidth().height(phoneLogHeight), dark)
                }
            }
        }
    }

    @Composable
    private fun DeveloperModelInputPanel(modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val frame = latestDebugFrame
        val aspectRatio = frame?.let { it.inputWidth.toFloat() / it.inputHeight.toFloat() } ?: (4f / 3f)
        Column(
            modifier
                .background(panelBrush(dark), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(if (compact) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            PanelHeader("模型输入图像", "", dark)
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true)
                    .background(if (dark) ComposeColor(0xFF0D141A) else ComposeColor(0xFFF8FBFC), RoundedCornerShape(8.dp))
                    .border(1.dp, pageBorderColor(dark), RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (frame == null) {
                    Column(
                        Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("启动眼动后显示模型输入图像", color = pageTitleColor(dark), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text("这里显示送入模型前的缩放图像", color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    }
                } else {
                    Image(
                        bitmap = frame.inputBitmap.asImageBitmap(),
                        contentDescription = "模型输入图像",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .aspectRatio(aspectRatio, matchHeightConstraintsFirst = true),
                    )
                }
            }
            val sizeText = frame?.let { "${it.inputWidth} x ${it.inputHeight}" } ?: "等待输入图像"
            FeedbackStrip("输入尺寸", sizeText, frame != null, dark, compact = true)
            if (frame != null) {
                FeedbackStrip("图像旋转", "${frame.imageRotationDegrees} 度", true, dark, compact = true)
                FeedbackStrip("当前屏幕", "${frame.displayWidthPx} x ${frame.displayHeightPx}", true, dark, compact = true)
            }
        }
    }

    @Composable
    private fun DeveloperRawOutputPanel(modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val frame = latestDebugFrame
        val wide = isHorizontalLayout(LocalConfiguration.current)
        val contentModifier = if (wide) {
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
        } else {
            Modifier.fillMaxWidth()
        }
        Column(
            modifier
                .background(elevatedPanelColor(dark), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(if (compact) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            PanelHeader("模型裸输出", "", dark)
            if (frame == null) {
                FeedbackStrip("状态", "启动眼动后显示模型原始输出", null, dark, compact = compact)
            } else {
                Column(contentModifier, verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 8.dp)) {
                    RawTensorOutput("三维原点", "pred_origin_3d", frame.predOrigin3d, dark, compact)
                    RawTensorOutput("注视向量", "pred_gaze_vector", frame.predGazeVector, dark, compact)
                    RawTensorOutput("屏幕注视点", "pred_pog_screen", frame.predPogScreen, dark, compact)
                    RawTensorOutput("射线有效值", "ray_valid", frame.rayValid, dark, compact)
                    RawTensorOutput(
                        "模型毫米",
                        "model_screen_mm",
                        floatArrayOf(frame.modelScreenMmX, frame.modelScreenMmY),
                        dark,
                        compact,
                    )
                    RawTensorOutput(
                        "界面毫米",
                        "ui_mm",
                        floatArrayOf(frame.uiMmX, frame.uiMmY),
                        dark,
                        compact,
                    )
                    RawTensorOutput(
                        "原始像素",
                        "raw_px",
                        floatArrayOf(frame.rawPxX, frame.rawPxY),
                        dark,
                        compact,
                    )
                    RawTensorOutput(
                        "最终像素",
                        "calibrated_px",
                        floatArrayOf(frame.calibratedPxX, frame.calibratedPxY),
                        dark,
                        compact,
                    )
                    FeedbackStrip("屏幕点模式", frame.screenPointMode, true, dark, compact = compact)
                }
            }
        }
    }

    @Composable
    private fun DeveloperToolPanel(modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val wide = isHorizontalLayout(LocalConfiguration.current)
        val dense = compact || LocalConfiguration.current.screenHeightDp < 860
        val compactChipHeight = if (compact) 40.dp else 44.dp
        val contentModifier = if (wide) {
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        } else {
            Modifier.fillMaxWidth()
        }
        Box(
            modifier
                .background(elevatedPanelColor(dark), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(if (compact) 8.dp else if (dense) 9.dp else 10.dp)
        ) {
            Column(contentModifier, verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else if (dense) 8.dp else 10.dp)) {
                PanelHeader("开发者工具", if (compact) "" else "验证模型资源、回放结果与运行性能", dark)
                if (dense) {
                    if (compact) {
                        DeveloperCompactOneLineSummary(dark)
                    } else {
                        CompactDeveloperSummary(dark)
                    }
                } else {
                    ModelBundleSummary(dark)
                    DeveloperStatusGrid(dark)
                }
                val developerFeedback = if (operationFeedback.startsWith("校准失败")) {
                    "开发者中心已打开"
                } else {
                    operationFeedback
                }
                val developerFeedbackPositive = if (operationFeedback.startsWith("校准失败")) null else operationFeedbackPositive
                FeedbackStrip(if (compact) "操作" else "最近操作", developerFeedback, developerFeedbackPositive, dark, compact = compact)
                Text("工具操作", color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DevChip("返回主页", Modifier.weight(1f), height = compactChipHeight) {
                            runPreviewMode = false
                            navigateToScreen(AppScreen.Home, clearStack = true)
                        }
                        DevChip("模型检测", Modifier.weight(1f), height = compactChipHeight) { runSmokeTest() }
                        DevChip("回放检查", Modifier.weight(1f), height = compactChipHeight) { runReplaySoftValidation() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DevChip("性能测试", Modifier.weight(1f), height = compactChipHeight) { runPerformanceBenchmark() }
                        DevChip("实时测试", Modifier.weight(1f), height = compactChipHeight) { runLivePipelineBenchmark() }
                        DevChip("样本估计", Modifier.weight(1f), height = compactChipHeight) { estimateFirstSmokeSample() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DevChip(
                            if (gazeFilterEnabled) "关闭滤波" else "开启滤波",
                            Modifier.weight(1f),
                            height = compactChipHeight,
                        ) {
                            updateGazeFilterEnabled(!gazeFilterEnabled)
                        }
                        DevStatusTile(
                            "滤波状态",
                            if (gazeFilterEnabled) "已开启" else "已关闭",
                            gazeFilterEnabled,
                            dark,
                            Modifier.weight(1f),
                            compact = true,
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun RawTensorOutput(
        title: String,
        tensorName: String,
        values: FloatArray,
        dark: Boolean = false,
        compact: Boolean = false,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(if (dark) ComposeColor.White.copy(alpha = 0.055f) else ComposeColor(0xFFF7FAFC), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.09f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 7.dp else 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 2)
                Text(tensorName, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 1, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
            Text(
                formatDebugFloatArray(values),
                color = if (dark) ComposeColor(0xFFE6EDF3) else ComposeColor(0xFF26323A),
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                maxLines = if (compact) 3 else 4,
            )
        }
    }

    private fun formatDebugFloatArray(values: FloatArray): String {
        if (values.isEmpty()) return "未输出"
        val maxValues = 8
        val body = values.take(maxValues).joinToString(", ") { String.format(Locale.US, "%.4f", it) }
        return if (values.size > maxValues) {
            "[$body, ...]"
        } else {
            "[$body]"
        }
    }

    @Composable
    private fun GazeTuningPanel(modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val wide = isHorizontalLayout(LocalConfiguration.current)
        val contentModifier = if (wide) {
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        } else {
            Modifier.fillMaxWidth()
        }
        val buttonHeight = if (compact) 36.dp else 48.dp
        val fields = listOf(
            FormField("最小平滑", gazeMinAlpha) { gazeMinAlpha = it },
            FormField("最大平滑", gazeMaxAlpha) { gazeMaxAlpha = it },
            FormField("最大速度", gazeMaxStepPx) { gazeMaxStepPx = it },
            FormField("凝视半径", gazeFixationRadiusPx) { gazeFixationRadiusPx = it },
            FormField("凝视速度", gazeFixationSpeedPx) { gazeFixationSpeedPx = it },
            FormField("凝视强度", gazeFixationAlphaScale) { gazeFixationAlphaScale = it },
            FormField("稳定半径", gazeStableRadiusPx) { gazeStableRadiusPx = it },
            FormField("进入速度", gazeStableEnterSpeedPx) { gazeStableEnterSpeedPx = it },
            FormField("释放速度", gazeStableReleaseSpeedPx) { gazeStableReleaseSpeedPx = it },
            FormField("锁定强度", gazeStableLockAlpha) { gazeStableLockAlpha = it },
            FormField("抖动阈值", gazeStableJitterFloorPx) { gazeStableJitterFloorPx = it },
            FormField("光点半径", gazeBubbleRatio) { gazeBubbleRatio = it },
            FormField("运动阻尼", gazeBubbleMinPx) { gazeBubbleMinPx = it },
            FormField("弹簧强度", gazeBubbleMaxPx) { gazeBubbleMaxPx = it },
        )
        Box(
            modifier
                .background(elevatedPanelColor(dark), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(if (compact) 8.dp else 10.dp)
        ) {
            Column(contentModifier, verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)) {
                PanelHeader("注视参数", if (compact) "" else "滤波响应与注视光点大小", dark)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryAction("稳定", Modifier.weight(1f), height = buttonHeight) {
                        applyGazeTuningPreset(GazeTuningConfig.DEFAULT, "稳定")
                    }
                    SecondaryAction("灵敏", Modifier.weight(1f), height = buttonHeight) {
                        applyGazeTuningPreset(GazeTuningConfig.RESPONSIVE, "灵敏")
                    }
                }
                ConfigFieldsGrid(fields, columns = if (wide || compact) 2 else 1, compact = true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryAction("重置", Modifier.weight(1f), height = buttonHeight) {
                        applyGazeTuningPreset(GazeTuningConfig.DEFAULT, "重置")
                    }
                    PrimaryAction("保存", Modifier.weight(1f), height = buttonHeight) {
                        saveGazeTuningFromFields()
                    }
                }
            }
        }
    }

    @Composable
    private fun DeveloperCompactOneLineSummary(dark: Boolean = false) {
        val manifestResult = remember { runCatching { MobileBundle(this@MainActivity).loadManifest() } }
        val manifest = manifestResult.getOrNull()
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DevStatusTile("模型", manifest?.let { runtimeModelDisplayName(it.defaultModel) } ?: "未读取", manifest != null, dark, Modifier.fillMaxWidth(), compact = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DevStatusTile("模型输出", "$modelFps 帧/秒", latestModelOutputFrame != null, dark, Modifier.weight(1f), compact = true)
                DevStatusTile("注视刷新", "$gazeFps 帧/秒", latestGazePoint?.valid == true, dark, Modifier.weight(1f), compact = true)
            }
            DevStatusTile("输入图像", "$debugImageFps 帧/秒", latestDebugFrame != null, dark, Modifier.fillMaxWidth(), compact = true)
        }
    }

    @Composable
    private fun CompactDeveloperSummary(dark: Boolean = false) {
        val manifestResult = remember { runCatching { MobileBundle(this@MainActivity).loadManifest() } }
        val manifest = manifestResult.getOrNull()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DevStatusTile("模型", manifest?.let { runtimeModelDisplayName(it.defaultModel) } ?: "未读取", manifest != null, dark, Modifier.weight(1f))
                DevStatusTile("模型输出", "$modelFps 帧/秒", latestModelOutputFrame != null, dark, Modifier.weight(1f))
                DevStatusTile("日志", "${logLines.size.coerceAtMost(MAX_LOG_LINES)} ", logLines.isNotEmpty(), dark, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DevStatusTile("注视刷新", "$gazeFps 帧/秒", latestGazePoint?.valid == true, dark, Modifier.weight(1f))
                DevStatusTile("输入图像", "$debugImageFps 帧/秒", latestDebugFrame != null, dark, Modifier.weight(1f))
            }
            if (manifest != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModelStatusChip("32 位浮点", manifest.fp32Passed, dark, Modifier.weight(1f))
                    ModelStatusChip("8 位整数", manifest.int8Passed, dark, Modifier.weight(1f))
                    ModelStatusChip("动态 8 位整数", manifest.dynamicInt8Passed, dark, Modifier.weight(1f))
                }
            } else {
                FeedbackStrip("模型", "未读取到移动端模型包", false, dark)
            }
        }
    }

    @Composable
    private fun DeveloperStatusGrid(dark: Boolean = false) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DevStatusTile("相机", if (liveStatus == "运行") "预览" else liveStatus, liveStatus == "运行", dark, Modifier.weight(1f))
                DevStatusTile("自检", replayStatus, replayStatus == "通过", dark, Modifier.weight(1f))
                DevStatusTile("模型输出", "$modelFps 帧/秒", latestModelOutputFrame != null, dark, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DevStatusTile("注视刷新", "$gazeFps 帧/秒", latestGazePoint?.valid == true, dark, Modifier.weight(1f))
                DevStatusTile("输入图像", "$debugImageFps 帧/秒", latestDebugFrame != null, dark, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DevStatusTile("悬浮", globalOverlayStatus, globalOverlayEnabled, dark, Modifier.weight(1f))
                DevStatusTile("日志", "${logLines.size.coerceAtMost(MAX_LOG_LINES)} ", logLines.isNotEmpty(), dark, Modifier.weight(1f))
            }
        }
    }

    @Composable
    private fun DevStatusTile(label: String, value: String, active: Boolean, dark: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
        Row(
            modifier
                .heightIn(min = if (compact) 44.dp else 52.dp)
                .background(
                    if (active) {
                        if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.62f) else ComposeColor(0xFFEAF8F3)
                    } else {
                        if (dark) ComposeColor.White.copy(alpha = 0.06f) else ComposeColor(0xFFF7FAFC)
                    },
                    RoundedCornerShape(8.dp),
                )
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else pageBorderColor(dark), RoundedCornerShape(8.dp))
                .padding(horizontal = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text(label, color = pageTitleColor(dark), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 2)
            Text(value, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 2, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }

    @Composable
    private fun ModelBundleSummary(dark: Boolean = false) {
        val manifestResult = remember { runCatching { MobileBundle(this@MainActivity).loadManifest() } }
        val manifest = manifestResult.getOrNull()
        Column(
            Modifier
                .fillMaxWidth()
                .background(if (dark) ComposeColor.White.copy(alpha = 0.06f) else ComposeColor(0xFFF7FAFC), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(Modifier.size(8.dp)) {
                    drawCircle(if (manifest != null) ComposeColor(0xFF00A878) else ComposeColor(0xFFE05A47))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("模型包状态", color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        manifest?.let { "运行模型：${runtimeModelDisplayName(it.defaultModel)}" } ?: "未读取到移动端模型包",
                        color = pageBodyColor(dark),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                    )
                }
            }
            if (manifest != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModelStatusChip("32 位浮点", manifest.fp32Passed, dark, Modifier.weight(1f))
                    ModelStatusChip("8 位整数", manifest.int8Passed, dark, Modifier.weight(1f))
                    ModelStatusChip("动态 8 位整数", manifest.dynamicInt8Passed, dark, Modifier.weight(1f))
                }
            } else {
                Text(
                    manifestResult.exceptionOrNull()?.message ?: "资源不可用",
                    color = if (dark) ComposeColor(0xFFFFB29E) else ComposeColor(0xFFB84A62),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                )
            }
        }
    }

    @Composable
    private fun ModelStatusChip(label: String, passed: Boolean, dark: Boolean, modifier: Modifier = Modifier) {
        Row(
            modifier
                .heightIn(min = 40.dp)
                .background(
                    if (passed) {
                        if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.72f) else ComposeColor(0xFFE7F7F2)
                    } else {
                        if (dark) ComposeColor.White.copy(alpha = 0.06f) else ComposeColor(0xFFF1F4F6)
                    },
                    RoundedCornerShape(999.dp),
                )
                .border(1.dp, if (passed) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFD8DEE4), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (passed) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text(label, color = if (passed) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 2)
        }
    }

    @Composable
    private fun DeveloperLogPanel(modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("运行日志", fontWeight = FontWeight.Bold, color = pageTitleColor(dark), modifier = Modifier.weight(1f))
                LogPanelAction("复制", dark, compact) { copyDeveloperLogs() }
                LogPanelAction("清空", dark, compact) { clearDeveloperLogs() }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(if (dark) ComposeColor(0xFF111820) else ComposeColor(0xFFF8FBFC), RoundedCornerShape(10.dp))
                    .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    logLines.takeLast(MAX_LOG_LINES).forEach {
                        Text(displayDeveloperLogLine(it), color = if (dark) ComposeColor(0xFFE6EDF3) else ComposeColor(0xFF26323A), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    @Composable
    private fun LogPanelAction(label: String, dark: Boolean, compact: Boolean = false, onClick: () -> Unit) {
        TextButton(
            onClick = onClick,
            modifier = Modifier.height(if (compact) 32.dp else 34.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.textButtonColors(
                containerColor = if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor.White.copy(alpha = 0.70f),
                contentColor = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
            ),
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun KeyboardScreen() {
        val dark = homeDarkTheme
        val configuration = LocalConfiguration.current
        val wide = isHorizontalLayout(configuration)
        val shortWide = wide && configuration.screenHeightDp < 520
        val rows = when (keyboardMode) {
            KeyboardInputMode.Letter -> listOf(
                listOf("A", "B", "C", "D", "E", "F"),
                listOf("G", "H", "I", "J", "K", "L"),
                listOf("M", "N", "O", "P", "Q", "R"),
                listOf("S", "T", "U", "V", "W", "X"),
                listOf("Y", "Z"),
            )
            KeyboardInputMode.Symbol -> listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
            )
        }
        val columns = if (keyboardMode == KeyboardInputMode.Symbol) 3 else 6
        val displayText = typedText.replace(" ", "·")
        val detailText = "${typedText.length} 个字 · ${keyboardMode.shortLabel} · ${keyboardOutputLabel()}"
        ResponsiveShell(title = "注视输入", subtitle = "", scrollable = false) {
            if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(
                        Modifier.weight(0.86f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(if (shortWide) 8.dp else 10.dp),
                    ) {
                        KeyboardInputPreview(displayText, detailText, dark, Modifier.fillMaxWidth().weight(1f), compact = true)
                        KeyboardModeSegment(dark, height = if (shortWide) 44.dp else 52.dp)
                        KeyboardCommandBar(Modifier.height(if (shortWide) 48.dp else 54.dp))
                    }
                    Column(
                        Modifier.weight(1.36f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(if (shortWide) 6.dp else 8.dp),
                    ) {
                        rows.forEach { row ->
                            KeyboardRow(row, columns, Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    KeyboardInputPreview(displayText, detailText, dark, Modifier.fillMaxWidth().height(96.dp), compact = false)
                    KeyboardModeSegment(dark, height = 56.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { row ->
                            KeyboardRow(row, columns, Modifier.weight(1f))
                        }
                    }
                    KeyboardCommandBar(Modifier.height(58.dp))
                }
            }
        }
    }

    @Composable
    private fun KeyboardInputPreview(displayText: String, detailText: String, dark: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
        Box(
            modifier
                .background(panelBrush(dark), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(if (compact) 10.dp else 16.dp)
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Text(
                    displayText.ifBlank { "空白输入" },
                    color = if (typedText.isBlank()) pageBodyColor(dark) else pageTitleColor(dark),
                    style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                    maxLines = if (compact) 2 else 2,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${typedText.length} 个字", color = pageBodyColor(dark), style = MaterialTheme.typography.labelMedium)
                    Text(
                        detailText,
                        color = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }

    @Composable
    private fun KeyboardModeSegment(dark: Boolean = homeDarkTheme, height: Dp = 56.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .background(if (dark) ComposeColor.White.copy(alpha = 0.07f) else ComposeColor.White.copy(alpha = 0.82f), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            KeyboardModeButton("字母", keyboardMode == KeyboardInputMode.Letter, Modifier.weight(1f)) { updateKeyboardMode(KeyboardInputMode.Letter) }
            KeyboardModeButton("数字符号", keyboardMode == KeyboardInputMode.Symbol, Modifier.weight(1f)) { updateKeyboardMode(KeyboardInputMode.Symbol) }
        }
    }

    @Composable
    private fun KeyboardModeButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
        val dark = homeDarkTheme
        TextButton(
            onClick = onClick,
            modifier = modifier.fillMaxHeight(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.textButtonColors(
                containerColor = when {
                    selected && dark -> ComposeColor(0xFF143A3A).copy(alpha = 0.90f)
                    selected -> ComposeColor(0xFFE5F7F2)
                    dark -> ComposeColor.White.copy(alpha = 0.08f)
                    else -> ComposeColor.White.copy(alpha = 0.72f)
                },
                contentColor = if (selected) {
                    if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)
                } else {
                    pageBodyColor(dark)
                },
            ),
        ) {
            Text(label, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
        }
    }

    @Composable
    private fun KeyboardRow(keys: List<String>, columns: Int, modifier: Modifier = Modifier) {
        val missing = (columns - keys.size).coerceAtLeast(0)
        val leadingSpacers = missing / 2
        val trailingSpacers = missing - leadingSpacers
        Row(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(leadingSpacers) {
                Spacer(Modifier.weight(1f).fillMaxHeight())
            }
            keys.forEach { key ->
                if (key.isBlank()) {
                    Spacer(Modifier.weight(1f).fillMaxHeight())
                } else {
                    KeyboardKeyButton(key, Modifier.weight(1f).fillMaxHeight())
                }
            }
            repeat(trailingSpacers) {
                Spacer(Modifier.weight(1f).fillMaxHeight())
            }
        }
    }

    @Composable
    private fun KeyboardCommandBar(modifier: Modifier = Modifier) {
        Row(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("空格", "删除", "清空", "返回").forEach { key ->
                KeyboardKeyButton(key, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }

    @Composable
    private fun KeyboardKeyButton(key: String, modifier: Modifier = Modifier) {
        val tone = when (key) {
            "空格", "删除", "清空" -> DwellButtonTone.Function
            "返回" -> DwellButtonTone.Return
            else -> DwellButtonTone.Primary
        }
        val enabled = when (key) {
            "空格", "删除", "清空" -> typedText.isNotBlank()
            else -> true
        }
        DwellButton(key, modifier, tone = tone, enabled = enabled) {
            when (key) {
                "空格" -> {
                    typedText += " "
                    keyboardMessage = keyboardEditingMessage()
                }
                "删除" -> {
                    typedText = typedText.dropLast(1)
                    keyboardMessage = if (typedText.isBlank()) "空白输入" else keyboardEditingMessage()
                }
                "清空" -> {
                    typedText = ""
                    keyboardMessage = "已清空"
                }
                "返回" -> returnToPreviousScreen(keyboardReturnScreen)
                else -> {
                    appendKeyboardInput(key)
                    keyboardMessage = keyboardEditingMessage()
                }
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun CareScreen() {
        val dark = homeDarkTheme
        val configuration = LocalConfiguration.current
        val wide = isHorizontalLayout(configuration)
        val shortWide = wide && configuration.screenHeightDp < 520
        val categories = careDemandCategories
        val selectedCategory = categories.firstOrNull { it.title == careCategory } ?: categories.first()
        ResponsiveShell(title = "看护助手", subtitle = "", scrollable = false, compactTopBar = true, dense = true) {
            if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(if (shortWide) 10.dp else 12.dp)) {
                    Column(Modifier.weight(0.72f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(if (shortWide) 8.dp else 10.dp)) {
                        CareCurrentDemandCard(dark, Modifier.fillMaxWidth().height(if (shortWide) 76.dp else 84.dp), compact = true)
                        CareActionButton("紧急警报", DwellButtonTone.Emergency, Modifier.fillMaxWidth().weight(1f))
                        CareBottomActionBar(wide, compact = true)
                    }
                    Column(Modifier.weight(1.28f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(if (shortWide) 8.dp else 10.dp)) {
                        CareCategorySelector(categories, Modifier.fillMaxWidth().height(if (shortWide) 48.dp else 54.dp), compact = true)
                        CareDemandGrid(selectedCategory.rows, Modifier.weight(1f), compact = true)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CareCurrentDemandCard(dark, Modifier.fillMaxWidth().height(78.dp), compact = true)
                    CareActionButton("紧急警报", DwellButtonTone.Emergency, Modifier.fillMaxWidth().height(78.dp))
                    CareCategorySelector(categories, Modifier.fillMaxWidth().height(52.dp), compact = true)
                    CareDemandGrid(selectedCategory.rows, Modifier.weight(1f))
                    CareBottomActionBar(wide, compact = true)
                }
            }
        }
    }

    private data class CareDemandCategory(
        val title: String,
        val rows: List<List<String>>,
    )

    private val careDemandCategories = listOf(
        CareDemandCategory(
            "医疗护理",
            listOf(
                listOf("吸痰", "咳嗽机", "理疗", "按摩"),
                listOf("吸氧", "呼吸机", "脱面罩", "拍背"),
                listOf("吃药", "雾化器", "调整", "翻身"),
            ),
        ),
        CareDemandCategory(
            "生活起居",
            listOf(
                listOf("吃饭", "喝水", "洗漱", "洗澡"),
                listOf("大便", "小便", "开灯", "关灯"),
                listOf("冷了", "热了", "开窗", "关窗"),
            ),
        ),
        CareDemandCategory(
            "调整设备",
            listOf(
                listOf("上", "下", "左", "右"),
                listOf("确认", "左旋", "右旋"),
                listOf("远离", "靠近"),
            ),
        ),
        CareDemandCategory(
            "身体感受",
            listOf(
                listOf("疼痛", "头晕", "恶心", "瘙痒"),
                listOf("难受", "抽筋", "脱位", "呼吸困难"),
                listOf("头疼", "腹痛", "腿痛", "胸痛"),
            ),
        ),
    )

    @Composable
    private fun CareCurrentDemandCard(dark: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
        Box(
            modifier
                .background(panelBrush(dark), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(if (compact) 10.dp else 14.dp)
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)) {
                Text("当前需求", color = pageTitleColor(dark), style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    careLog.ifBlank { "请选择需求" },
                    color = if (careLog.isBlank()) pageBodyColor(dark) else if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64),
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = if (careLog.isBlank()) FontWeight.Normal else FontWeight.Bold,
                    maxLines = 2,
                )
            }
        }
    }

    @Composable
    private fun CareBottomActionBar(wide: Boolean, compact: Boolean = false) {
        val hasCareState = careLog.isNotBlank() || careAcknowledged || careLastAction.isNotBlank()
        val actions = when {
            !hasCareState -> listOf(
                Triple("自定义输入", DwellButtonTone.Function, true),
                Triple("返回", DwellButtonTone.Return, true),
            )
            careAcknowledged -> listOf(
                Triple("清除状态", DwellButtonTone.Function, true),
                Triple("自定义输入", DwellButtonTone.Function, true),
                Triple("返回", DwellButtonTone.Return, true),
            )
            else -> listOf(
                Triple("已处理", DwellButtonTone.Function, true),
                Triple("清除状态", DwellButtonTone.Function, true),
                Triple("返回", DwellButtonTone.Return, true),
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(if (compact) 52.dp else if (wide) 58.dp else 64.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            actions.forEach { (label, tone, enabled) ->
                CareActionButton(label, tone, Modifier.weight(1f).fillMaxHeight(), enabled = enabled)
            }
        }
    }

    @Composable
    private fun CareCategorySelector(categories: List<CareDemandCategory>, modifier: Modifier = Modifier, compact: Boolean = false) {
        Row(
            modifier,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        ) {
            categories.forEach { category ->
                val selected = category.title == careCategory
                DwellButton(
                    label = category.title,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    tone = if (selected) DwellButtonTone.MenuSelected else DwellButtonTone.Menu,
                ) {
                    careCategory = category.title
                }
            }
        }
    }

    @Composable
    private fun CareDemandGrid(rows: List<List<String>>, modifier: Modifier = Modifier, compact: Boolean = false) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)) {
            rows.forEach { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)) {
                    row.forEach { action ->
                        CareActionButton(action, DwellButtonTone.Primary, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }

    @Composable
    private fun CareActionButton(action: String, tone: DwellButtonTone, modifier: Modifier = Modifier, enabled: Boolean = true) {
        DwellButton(
            label = action,
            modifier = modifier.heightIn(min = 66.dp),
            tone = tone,
            enabled = enabled,
        ) {
            when (action) {
                "自定义输入" -> {
                    careFeedback = "已打开注视输入"
                    careFeedbackPositive = null
                    keyboardMessage = "空白输入"
                    append("care_action=open_keyboard")
                    openKeyboardScreen(AppScreen.Care)
                }
                "返回" -> returnToPreviousScreen()
                "已处理" -> {
                    if (careLog.isBlank()) {
                        careLog = "暂无需要处理的需求"
                        careUrgent = false
                        careAcknowledged = true
                        careFeedback = "暂无需要处理的需求"
                        careFeedbackPositive = null
                    } else {
                        careAcknowledged = true
                        careUrgent = false
                        careLog = if (careLastAction.isBlank()) "已处理" else "已处理：$careLastAction"
                        careFeedback = careLog
                        careFeedbackPositive = true
                    }
                    append("care_action=handled ${careLastAction.ifBlank { "none" }}")
                }
                "清除状态" -> {
                    careLog = ""
                    careUrgent = false
                    careLastAction = ""
                    careAcknowledged = false
                    careFeedback = "已清除看护状态"
                    careFeedbackPositive = true
                    keyboardMessage = "空白输入"
                    append("care_action=cleared")
                }
                else -> {
                    careLastAction = action
                    careUrgent = isUrgentCareAction(action)
                    careAcknowledged = false
                    careLog = if (careUrgent) "紧急：$action" else "已记录：$action"
                    careFeedback = careLog
                    careFeedbackPositive = !careUrgent
                    append("care_action=$action")
                }
            }
        }
    }

    private fun appBackgroundBrush(dark: Boolean = homeDarkTheme): Brush =
        Brush.verticalGradient(
            if (dark) {
                listOf(ComposeColor(0xFF071017), ComposeColor(0xFF0F222B), ComposeColor(0xFF142C31))
            } else {
                listOf(ComposeColor(0xFFF2F8F7), ComposeColor(0xFFF7FAFC), ComposeColor(0xFFEFF5F7))
            }
        )

    private fun chromeBrush(dark: Boolean = homeDarkTheme): Brush =
        Brush.linearGradient(
            if (dark) {
                listOf(ComposeColor(0xFF101A22), ComposeColor(0xFF132B33))
            } else {
                listOf(ComposeColor(0xFFFFFFFF), ComposeColor(0xFFF5FBFA))
            }
        )

    private fun panelBrush(dark: Boolean = homeDarkTheme): Brush =
        Brush.linearGradient(
            if (dark) {
                listOf(ComposeColor(0xFF101A22), ComposeColor(0xFF15333A))
            } else {
                listOf(ComposeColor(0xFFFFFFFF), ComposeColor(0xFFF8FCFB))
            }
        )

    private fun subtlePanelColor(dark: Boolean = homeDarkTheme): ComposeColor =
        if (dark) ComposeColor.White.copy(alpha = 0.06f) else ComposeColor(0xFFFBFEFF)

    private fun mutedPanelColor(dark: Boolean = homeDarkTheme): ComposeColor =
        if (dark) ComposeColor.White.copy(alpha = 0.05f) else ComposeColor(0xFFF6FAFB)

    private fun workbenchPanelColor(dark: Boolean = homeDarkTheme): ComposeColor =
        if (dark) ComposeColor.White.copy(alpha = 0.06f) else ComposeColor(0xFFF8FCFD)

    private fun elevatedPanelColor(dark: Boolean = homeDarkTheme): ComposeColor =
        if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFFFFFFF)

    private fun pageTitleColor(dark: Boolean = homeDarkTheme): ComposeColor =
        if (dark) ComposeColor.White else ComposeColor(0xFF111820)

    private fun pageBodyColor(dark: Boolean = homeDarkTheme): ComposeColor =
        if (dark) ComposeColor.White.copy(alpha = 0.66f) else ComposeColor(0xFF51616B)

    private fun pageBorderColor(dark: Boolean = homeDarkTheme): ComposeColor =
        if (dark) ComposeColor.White.copy(alpha = 0.14f) else ComposeColor(0xFFD9E8EC)

    private fun outlineButtonBorderColor(dark: Boolean = homeDarkTheme): ComposeColor =
        if (dark) ComposeColor.White.copy(alpha = 0.18f) else ComposeColor(0xFFD8E6EA)

    @Composable
    private fun PanelHeader(title: String, subtitle: String, dark: Boolean = homeDarkTheme) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = pageTitleColor(dark), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall, maxLines = 3)
            }
        }
    }

    @Composable
    private fun StatusLine(
        label: String,
        value: String,
        active: Boolean,
        dark: Boolean = homeDarkTheme,
        modifier: Modifier = Modifier,
        compact: Boolean = false,
    ) {
        val displayValue = if (compact) value.replace(" / ", "/") else value
        Row(
            modifier
                .fillMaxWidth()
                .background(subtlePanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        ) {
            Canvas(Modifier.size(if (compact) 7.dp else 8.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text(
                label,
                color = pageTitleColor(dark),
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                modifier = Modifier.widthIn(min = if (compact) 42.dp else 92.dp),
            )
            Text(
                displayValue,
                color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark),
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
        }
    }

    @Composable
    private fun FeedbackStrip(label: String, value: String, positive: Boolean?, dark: Boolean = homeDarkTheme, compact: Boolean = false) {
        val active = positive != null
        val tone = when (positive) {
            true -> if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)
            false -> if (dark) ComposeColor(0xFFFFB29E) else ComposeColor(0xFFB84A62)
            null -> if (dark) ComposeColor.White.copy(alpha = 0.46f) else ComposeColor(0xFF9AA8B2)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 40.dp else 48.dp)
                .background(
                    when {
                        positive == true && dark -> ComposeColor(0xFF143A3A).copy(alpha = 0.62f)
                        positive == true -> ComposeColor(0xFFEAF8F3)
                        positive == false && dark -> ComposeColor(0xFF3B2022).copy(alpha = 0.74f)
                        positive == false -> ComposeColor(0xFFFFF3EF)
                        dark -> ComposeColor.White.copy(alpha = 0.05f)
                        else -> subtlePanelColor(false)
                    },
                    RoundedCornerShape(8.dp),
                )
                .border(1.dp, if (active) tone.copy(alpha = 0.42f) else pageBorderColor(dark), RoundedCornerShape(8.dp))
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 5.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(Modifier.size(8.dp)) {
                drawCircle(tone)
            }
            Text(label, color = pageTitleColor(dark), style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 2)
            Text(value, color = if (active) tone else pageBodyColor(dark), style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium, maxLines = if (compact) 1 else 2, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }

    @Composable
    private fun CompactStatusStrip(modifier: Modifier = Modifier, dark: Boolean = false) {
        Row(
            modifier
                .fillMaxWidth()
                .background(subtlePanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.12f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompactStatusItem("校准", calibrationStatus, calibrationStore.load() != null, dark, Modifier.weight(1f))
            CompactStatusItem("运行", liveStatus, liveStatus == "运行", dark, Modifier.weight(1f))
            CompactStatusItem("自检", replayStatus, replayStatus == "通过", dark, Modifier.weight(1f)) { runReplaySoftValidation() }
        }
    }

    @Composable
    private fun CompactStatusItem(label: String, value: String, active: Boolean, dark: Boolean = false, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
        Row(
            modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Column {
                Text(label, color = if (dark) ComposeColor.White.copy(alpha = 0.58f) else ComposeColor(0xFF6B7780), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                Text(value, color = if (dark) ComposeColor.White else ComposeColor(0xFF26323A), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }

    @Composable
    private fun ResponsiveShell(
        title: String,
        subtitle: String = screenSubtitle(title),
        scrollable: Boolean = true,
        showNav: Boolean = true,
        wideScrollable: Boolean = false,
        compactTopBar: Boolean = true,
        dense: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        val configuration = LocalConfiguration.current
        val wide = isHorizontalLayout(configuration)
        val shortWide = wide && configuration.screenHeightDp < 700
        val dark = homeDarkTheme
        Column(Modifier.fillMaxSize()) {
            if (showNav) {
                if (compactTopBar) CompactTopBar(title) else TopBar(title, subtitle)
            }
            val base = Modifier
                .fillMaxSize()
                .background(appBackgroundBrush(dark))
                .padding(
                    start = if (dense) 12.dp else if (wide) 18.dp else 16.dp,
                    top = if (dense) 10.dp else if (shortWide) 12.dp else if (wide) 18.dp else 16.dp,
                    end = if (dense) 12.dp else if (wide) 18.dp else 16.dp,
                    bottom = if (dense) 10.dp else if (shortWide) 28.dp else if (wide) 20.dp else if (scrollable) 34.dp else 16.dp,
                )
                .navigationBarsPadding()
            val shouldScroll = scrollable && (!wide || wideScrollable)
            Box(if (shouldScroll) base.verticalScroll(rememberScrollState()) else base) { content() }
        }
    }

    private fun screenSubtitle(title: String): String = when (title) {
        "眼动跟踪" -> "完整帧输入 · 注视点输出"
        "屏幕信息" -> "像素自动读取 · 物理尺寸确认"
        "相机内参" -> "系统读取优先 · 支持手动修正"
        "相机外参" -> "空间位置确认 · 屏幕坐标对齐"
        "五点校准" -> "五点采样 · 自动线性校准"
        "注视输入" -> "大目标输入 · 快速表达"
        "看护助手" -> ""
        "开发者中心" -> "模型输入图像 · 模型裸输出"
        else -> "完整帧输入 · 注视点输出"
    }

    @Composable
    private fun TopBar(title: String, subtitle: String) {
        val configuration = LocalConfiguration.current
        val compact = isHorizontalLayout(configuration)
        val shortWide = compact && configuration.screenHeightDp < 700
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(chromeBrush())
                .border(1.dp, pageBorderColor(), RoundedCornerShape(0.dp))
                .padding(
                    start = 16.dp,
                    top = if (shortWide) 10.dp else if (compact) 20.dp else 28.dp,
                    end = 16.dp,
                    bottom = if (shortWide) 6.dp else if (compact) 8.dp else 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, style = if (shortWide) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = pageTitleColor(), maxLines = 2)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, color = pageBodyColor(), style = if (shortWide) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium, maxLines = 2)
                }
            }
            TopActionCluster()
        }
    }

    @Composable
    private fun CompactTopBar(title: String) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(chromeBrush())
                .border(1.dp, pageBorderColor(), RoundedCornerShape(0.dp))
                .padding(start = 14.dp, top = 8.dp, end = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(
                onClick = { handleSystemBack() },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = pageTitleColor(),
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = pageTitleColor(),
                maxLines = 1,
            )
            TopActionCluster()
        }
    }

    @Composable
    private fun TopActionCluster() {
        val dark = homeDarkTheme
        ThemeModeSlider(dark = dark, compact = true)
    }

    @Composable
    private fun TopActionChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
        val dark = homeDarkTheme
        TextButton(
            onClick = onClick,
            modifier = modifier.fillMaxHeight(),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.textButtonColors(
                containerColor = if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFF2F8F7),
                contentColor = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
            ),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }

    private data class FormField(
        val label: String,
        val value: String,
        val onChange: (String) -> Unit,
    )

    private data class ModelResourceState(
        val shortLabel: String,
        val ready: Boolean,
        val detail: String,
    )

    @Composable
    private fun rememberModelResourceState(): ModelResourceState {
        val modelResult = remember {
            runCatching {
                val bundle = MobileBundle(this@MainActivity)
                bundle.loadManifest()
                val int8Model = bundle.fullEfeModelName("int8").orEmpty()
                val int8Ready = int8Model.isNotBlank() && bundle.isFullEfeModelAvailable("int8")
                int8Model to int8Ready
            }
        }
        val model = modelResult.getOrNull()
        return if (model != null && model.second) {
            ModelResourceState(
                shortLabel = "8 位整数",
                ready = true,
                detail = modelDisplayName(model.first),
            )
        } else {
            ModelResourceState(
                shortLabel = "未读取",
                ready = false,
                detail = modelResult.exceptionOrNull()?.message ?: "8 位整数模型文件不可用",
            )
        }
    }

    @Composable
    private fun ConfigWorkbenchScreen(
        title: String,
        subtitle: String,
        hint: String,
        status: List<Pair<String, String>>,
        fields: List<FormField>,
        primaryLabel: String,
        onPrimary: () -> Unit,
        secondaryLabel: String? = null,
        onSecondary: (() -> Unit)? = null,
        utilityLabel: String? = null,
        onUtility: (() -> Unit)? = null,
    ) {
        val dark = homeDarkTheme
        val configuration = LocalConfiguration.current
        val wide = isHorizontalLayout(configuration)
        val shortWide = wide && configuration.screenHeightDp < 700
        ResponsiveShell(title = title, subtitle = "", scrollable = !wide || shortWide, wideScrollable = shortWide) {
            Column(
                Modifier.then(if (wide && !shortWide) Modifier.fillMaxSize() else Modifier.fillMaxWidth()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (wide) {
                    Row(
                        if (shortWide) Modifier.fillMaxWidth() else Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        ConfigStatusPanel(
                            hint,
                            status,
                            Modifier
                                .weight(0.92f)
                                .then(if (shortWide) Modifier else Modifier.fillMaxHeight()),
                            dark,
                            compact = shortWide,
                        )
                        ConfigFieldsPanel(
                            fields,
                            primaryLabel,
                            onPrimary,
                            secondaryLabel,
                            onSecondary,
                            utilityLabel,
                            onUtility,
                            Modifier
                                .weight(1.08f)
                                .then(if (shortWide) Modifier else Modifier.fillMaxHeight()),
                            dark,
                            columns = if (shortWide && fields.size <= 4) 4 else if (shortWide) 3 else 2,
                            compact = shortWide,
                        )
                    }
                } else {
                    ConfigStatusPanel(hint, status, Modifier.fillMaxWidth(), dark)
                    ConfigFieldsPanel(fields, primaryLabel, onPrimary, secondaryLabel, onSecondary, utilityLabel, onUtility, Modifier.fillMaxWidth(), dark, columns = 2)
                }
                if (!wide) {
                    Box(Modifier.height(42.dp))
                }
            }
        }
    }

    @Composable
    private fun ConfigStatusPanel(hint: String, status: List<Pair<String, String>>, modifier: Modifier = Modifier, dark: Boolean = false, compact: Boolean = false) {
        val wide = isHorizontalLayout(LocalConfiguration.current)
        Box(
            modifier
                .background(panelBrush(dark), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(if (compact) 8.dp else 12.dp)
        ) {
            Column(
                if (wide && !compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
                        PanelHeader("采集状态", "", dark)
                        if (compact) {
                            status.chunked(2).forEach { rowItems ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowItems.forEach { (label, value) ->
                                        StatusLine(
                                            label,
                                            value,
                                            value.contains("") || value.contains("确认") || value.contains("保存"),
                                            dark,
                                            modifier = if (rowItems.size == 1) Modifier.fillMaxWidth() else Modifier.weight(1f),
                                            compact = true,
                                        )
                                    }
                                }
                            }
                        } else {
                            status.forEach { (label, value) ->
                                StatusLine(label, value, value.contains("") || value.contains("确认") || value.contains("保存"), dark)
                            }
                        }
                    }
                    if (!wide || compact) {
                        CompactConfigReadinessStrip(dark)
                        ConfigGuidancePanel(hint, dark, Modifier.fillMaxWidth(), compact = compact)
                    }
                }
                if (wide && !compact) {
                    ConfigGuidancePanel(hint, dark, Modifier.fillMaxWidth())
                    ConfigReadinessCard(dark)
                }
            }
        }
    }

    @Composable
    private fun CompactConfigReadinessStrip(dark: Boolean = false) {
        val steps = deviceSetupSteps()
        Row(
            Modifier
                .fillMaxWidth()
                .background(subtlePanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.forEach { step ->
                SetupStepTile(step, dark, Modifier.weight(1f), compact = true)
            }
        }
    }

    @Composable
    private fun ConfigReadinessCard(dark: Boolean = false) {
        val steps = deviceSetupSteps()
        Column(
            Modifier
                .fillMaxWidth()
                .background(subtlePanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("准备进度", color = pageTitleColor(dark), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            steps.chunked(2).forEach { rowSteps ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowSteps.forEach { step ->
                        SetupStepTile(step, dark, Modifier.weight(1f))
                    }
                    if (rowSteps.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }

    private data class SetupStep(
        val index: Int,
        val label: String,
        val compactLabel: String,
        val status: String,
        val done: Boolean,
        val screen: AppScreen,
    )

    private fun deviceSetupSteps(): List<SetupStep> = listOf(
        SetupStep(
            index = 1,
            label = "屏幕信息",
            compactLabel = "屏幕",
            status = if (screenStatus.contains("") || screenStatus.contains("确认")) "已确认" else "去确认",
            done = screenStatus.contains("") || screenStatus.contains("确认"),
            screen = AppScreen.ScreenInfo,
        ),
        SetupStep(
            index = 2,
            label = "相机内参",
            compactLabel = "内参",
            status = if (intrinsicsStatus.contains("")) "已完成" else "去读取",
            done = intrinsicsStatus.contains(""),
            screen = AppScreen.Intrinsics,
        ),
        SetupStep(
            index = 3,
            label = "相机外参",
            compactLabel = "外参",
            status = if (profileStatus.contains("")) "已完成" else "去设置",
            done = profileStatus.contains(""),
            screen = AppScreen.Extrinsics,
        ),
        SetupStep(
            index = 4,
            label = "五点校准",
            compactLabel = "校准",
            status = if (calibrationStore.load() != null) "已完成" else "未完成",
            done = calibrationStore.load() != null,
            screen = AppScreen.Calibration,
        ),
    )

    @Composable
    private fun SetupStepTile(step: SetupStep, dark: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
        val selected = currentScreen == step.screen
        val background = when {
            selected && dark -> ComposeColor(0xFF143A3A).copy(alpha = 0.70f)
            selected -> ComposeColor(0xFFE5F7F2)
            step.done && dark -> ComposeColor(0xFF102F2F).copy(alpha = 0.58f)
            step.done -> ComposeColor(0xFFF1FBF7)
            dark -> ComposeColor.White.copy(alpha = 0.05f)
            else -> ComposeColor(0xFFF8FBFC)
        }
        val border = when {
            selected -> ComposeColor(0xFF8AD8C4)
            step.done -> ComposeColor(0xFFCDEBE2)
            dark -> ComposeColor.White.copy(alpha = 0.08f)
            else -> ComposeColor(0xFFE1E8EE)
        }
        Row(
            modifier
                .heightIn(min = if (compact) 52.dp else 68.dp)
                .background(background, RoundedCornerShape(8.dp))
                .border(1.dp, border, RoundedCornerShape(8.dp))
                .clickable {
                    runPreviewMode = false
                    currentScreen = step.screen
                }
                .padding(horizontal = if (compact) 5.dp else 9.dp, vertical = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
        ) {
            Box(
                Modifier
                    .size(if (compact) 20.dp else 24.dp)
                    .background(
                        if (step.done || selected) {
                            if (dark) ComposeColor(0xFF75F0D1).copy(alpha = 0.18f) else ComposeColor(0xFFE3F7F1)
                        } else {
                            if (dark) ComposeColor.White.copy(alpha = 0.06f) else ComposeColor(0xFFEFF4F7)
                        },
                        RoundedCornerShape(999.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    step.index.toString(),
                    color = if (step.done || selected) {
                        if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)
                    } else {
                        pageBodyColor(dark)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(if (compact) step.compactLabel else step.label, color = pageTitleColor(dark), style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 2)
                Text(
                    step.status,
                    color = if (step.done || selected) {
                        if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)
                    } else {
                        pageBodyColor(dark)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                )
            }
        }
    }

    @Composable
    private fun ConfigGuidancePanel(hint: String, dark: Boolean = false, modifier: Modifier = Modifier, compact: Boolean = false) {
        val isScreenInfo = hint.contains("像素") || hint.contains("物理")
        val isIntrinsics = hint.contains("内参") || hint.contains("系统相机参数") || hint.contains("Camera2")
        val isCalibration = hint.contains("五点校准") || hint.contains("校准采集")
        val guidance = when {
            isScreenInfo -> listOf(
                "确认屏幕物理宽高",
                "像素信息自动带入",
                "保存后进入相机内参",
            )
            isIntrinsics -> listOf(
                "优先读取系统内参",
                "失败后使用默认值修正",
                "保存后进入相机外参",
            )
            isCalibration -> listOf(
                "看向每个目标中心",
                "点击目标完成采集",
                "五点完成后保存结果",
            )
            else -> listOf(
                "测量相机相对屏幕位置",
                "角度保持与屏幕坐标一致",
                "保存后进入五点校准",
            )
        }
        Column(
            modifier
                .background(mutedPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(if (compact) 7.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        ) {
            Text("操作指引", color = pageTitleColor(dark), style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            guidance.forEachIndexed { index, item ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                    Box(
                        Modifier
                            .size(if (compact) 18.dp else 20.dp)
                            .background(if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFEAF8F3), RoundedCornerShape(999.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${index + 1}", color = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(item, color = pageBodyColor(dark), style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium, maxLines = if (compact) 1 else 2)
                }
            }
        }
    }

    @Composable
    private fun ConfigCapabilityStrip(hint: String, dark: Boolean = false) {
        val isScreenInfo = hint.contains("像素") || hint.contains("物理")
        val isIntrinsics = hint.contains("内参") || hint.contains("系统相机参数") || hint.contains("Camera2")
        val autoText = when {
            isIntrinsics -> "内参自动读取"
            isScreenInfo -> "像素自动读取"
            else -> "人工确认"
        }
        val manualText = when {
            isIntrinsics -> "可手动修正"
            isScreenInfo -> "物理尺寸确认"
            else -> "位置与角度确认"
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CapabilityChip(autoText, active = !hint.contains("无法可靠"), dark = dark, modifier = Modifier.weight(1f))
            CapabilityChip(manualText, active = true, dark = dark, modifier = Modifier.weight(1f))
        }
    }

    @Composable
    private fun CapabilityChip(label: String, active: Boolean, dark: Boolean = false, modifier: Modifier = Modifier) {
        Row(
            modifier
                .heightIn(min = 44.dp)
                .background(
                    if (active) {
                        if (dark) ComposeColor(0xFF143A3A).copy(alpha = 0.60f) else ComposeColor(0xFFEAF7F2)
                    } else {
                        if (dark) ComposeColor.White.copy(alpha = 0.06f) else ComposeColor(0xFFF1F4F6)
                    },
                    RoundedCornerShape(999.dp),
                )
                .border(1.dp, if (active) ComposeColor(0xFF8AD8C4) else ComposeColor(0xFFD8DEE4), RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (active) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text(label, color = if (active) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 2)
        }
    }

    @Composable
    private fun ConfigFieldsPanel(
        fields: List<FormField>,
        primaryLabel: String,
        onPrimary: () -> Unit,
        secondaryLabel: String?,
        onSecondary: (() -> Unit)?,
        utilityLabel: String?,
        onUtility: (() -> Unit)?,
        modifier: Modifier = Modifier,
        dark: Boolean = false,
        columns: Int = 1,
        compact: Boolean = false,
    ) {
        val wide = isHorizontalLayout(LocalConfiguration.current)
        Box(
            modifier
                .background(if (dark) ComposeColor.White.copy(alpha = 0.07f) else ComposeColor(0xFFFFFFFF), RoundedCornerShape(10.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(if (compact) 10.dp else if (wide) 14.dp else 12.dp)
        ) {
            Column(
                if (wide && !compact) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                verticalArrangement = if (wide) Arrangement.spacedBy(if (compact) 6.dp else 12.dp) else Arrangement.spacedBy(10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else if (wide) 12.dp else 10.dp)) {
                    PanelHeader("参数工作台", "", dark)
                    if (wide && !compact) {
                        ConfigFieldsGrid(fields, columns, Modifier.fillMaxWidth(), compact = compact)
                    } else {
                        if (utilityLabel != null && onUtility != null) {
                            UtilityAction(utilityLabel, Modifier.fillMaxWidth(), onUtility)
                        }
                        ConfigFieldsGrid(fields, columns, Modifier.fillMaxWidth(), compact = compact)
                        ConfigActionRow(primaryLabel, onPrimary, secondaryLabel, onSecondary, height = if (compact) 44.dp else 56.dp)
                    }
                }
                if (wide && !compact) {
                    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (utilityLabel != null && onUtility != null) {
                            UtilityAction(utilityLabel, Modifier.fillMaxWidth(), onUtility)
                        }
                        ConfigActionRow(primaryLabel, onPrimary, secondaryLabel, onSecondary, height = if (compact) 44.dp else 56.dp)
                    }
                }
            }
        }
    }

    @Composable
    private fun CompactOperationFeedback(dark: Boolean = false) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(workbenchPanelColor(dark), RoundedCornerShape(8.dp))
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(7.dp)) {
                drawCircle(if (operationFeedbackPositive == true) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
            }
            Text("最近操作", color = pageTitleColor(dark), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(operationFeedback, color = pageBodyColor(dark), style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }

    @Composable
    private fun ConfigFieldsGrid(fields: List<FormField>, columns: Int, modifier: Modifier = Modifier, compact: Boolean = false) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)) {
            if (columns >= 2) {
                fields.chunked(columns).forEach { rowFields ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)) {
                        rowFields.forEach { field ->
                            FormRow(
                                field.label,
                                field.value,
                                field.onChange,
                                Modifier
                                    .weight(1f)
                                    .then(if (compact) Modifier.height(60.dp) else Modifier.heightIn(min = 84.dp)),
                                compact = compact,
                            )
                        }
                        repeat(columns - rowFields.size) {
                            Box(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                fields.forEach { field ->
                    FormRow(field.label, field.value, field.onChange, Modifier.fillMaxWidth().heightIn(min = 84.dp), compact = compact)
                }
            }
        }
    }

    @Composable
    private fun ConfigActionRow(
        primaryLabel: String,
        onPrimary: () -> Unit,
        secondaryLabel: String?,
        onSecondary: (() -> Unit)?,
        height: Dp = 56.dp,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (secondaryLabel != null && onSecondary != null) {
                SecondaryAction(secondaryLabel, Modifier.weight(1f), height = height, onClick = onSecondary)
                PrimaryAction(primaryLabel, Modifier.weight(1f), height = height, onClick = onPrimary)
            } else {
                PrimaryAction(primaryLabel, Modifier.fillMaxWidth(), height = height, onClick = onPrimary)
            }
        }
    }

    @Composable
    private fun ConfigSaveHint(fields: List<FormField>, dark: Boolean = false, modifier: Modifier = Modifier, compact: Boolean = false) {
        val filledCount = fields.count { it.value.isNotBlank() }
        Column(
            modifier
                .background(if (dark) ComposeColor.White.copy(alpha = 0.05f) else ComposeColor(0xFFF7FAFC), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = if (compact) 7.dp else 9.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(8.dp)) {
                    drawCircle(if (filledCount == fields.size) ComposeColor(0xFF00A878) else ComposeColor(0xFF9AA8B2))
                }
                Text("完整性检查", color = pageTitleColor(dark), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("$filledCount / ${fields.size} ", color = if (filledCount == fields.size) (if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)) else pageBodyColor(dark), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
            if (!compact) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fields.take(4).forEach { field ->
                        CompactInputChip(field.label, field.value, dark, Modifier.weight(1f))
                    }
                }
            }
        }
    }

    @Composable
    private fun CompactInputChip(label: String, value: String, dark: Boolean = false, modifier: Modifier = Modifier) {
        Column(
            modifier
                .heightIn(min = 56.dp)
                .background(if (dark) ComposeColor.White.copy(alpha = 0.05f) else ComposeColor.White.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                .border(1.dp, if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFE1E8EE), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = 2)
            Text(value.ifBlank { "--" }, color = pageTitleColor(dark), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 2)
        }
    }

    @Composable
    private fun ConfigNextStepPanel(message: String, dark: Boolean = false, modifier: Modifier = Modifier, compact: Boolean = false) {
        Row(
            modifier
                .heightIn(min = if (compact) 60.dp else 86.dp)
                .background(
                    if (dark) {
                        Brush.linearGradient(listOf(ComposeColor(0xFF10232C), ComposeColor(0xFF143A3A)))
                    } else {
                        Brush.linearGradient(listOf(ComposeColor(0xFFF8FCFD), ComposeColor(0xFFEAF8F3)))
                    },
                    RoundedCornerShape(8.dp),
                )
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(8.dp))
                .padding(horizontal = if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Canvas(Modifier.size(if (compact) 18.dp else 26.dp)) {
                val c = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)
                drawCircle(c.copy(alpha = 0.16f))
                drawCircle(c, radius = 5f, center = center)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("下一步", color = pageTitleColor(dark), style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(message, color = pageBodyColor(dark), style = MaterialTheme.typography.labelSmall, maxLines = if (compact) 2 else 3)
            }
        }
    }

    private fun titleForNextStep(primaryLabel: String): String = when (currentScreen) {
        AppScreen.ScreenInfo -> "保存屏幕信息后继续确认相机内参"
        AppScreen.Intrinsics -> "保存内参后继续确认相机外参"
        AppScreen.Extrinsics -> "保存外参后即可进入五点校准"
        else -> when {
            primaryLabel.contains("屏幕") -> "保存屏幕信息后继续确认相机内参"
            primaryLabel.contains("内参") -> "保存内参后继续确认相机外参"
            primaryLabel.contains("外参") -> "保存外参后即可进入五点校准"
            else -> "保存参数后返回主页确认准备状态"
        }
    }

    @Composable
    private fun PageHero(title: String, subtitle: String, dark: Boolean = homeDarkTheme) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    panelBrush(dark),
                    RoundedCornerShape(10.dp),
                )
                .border(1.dp, pageBorderColor(dark), RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawLine((if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A)).copy(alpha = 0.18f), Offset(size.width * 0.70f, 0f), Offset(size.width, size.height * 0.62f), strokeWidth = 2f)
                drawLine((if (dark) ComposeColor.White else ComposeColor(0xFF00A6A6)).copy(alpha = 0.07f), Offset(0f, size.height), Offset(size.width * 0.38f, 0f), strokeWidth = 1.5f)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = pageTitleColor(dark), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(subtitle, color = pageBodyColor(dark), style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    @Composable
    private fun FormRow(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), compact: Boolean = false) {
        val dark = homeDarkTheme
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = {
                Text(
                    label,
                    color = pageBodyColor(dark),
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                    maxLines = if (compact) 1 else 2,
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = modifier,
            textStyle = if (compact) {
                MaterialTheme.typography.bodyMedium.copy(color = pageTitleColor(dark))
            } else {
                TextStyle(color = pageTitleColor(dark))
            },
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = pageTitleColor(dark),
                unfocusedTextColor = pageTitleColor(dark),
                focusedContainerColor = workbenchPanelColor(dark),
                unfocusedContainerColor = if (dark) ComposeColor.White.copy(alpha = 0.04f) else ComposeColor(0xFFFBFEFF),
                focusedBorderColor = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF8AD8C4),
                unfocusedBorderColor = if (dark) ComposeColor.White.copy(alpha = 0.14f) else ComposeColor(0xFFDDE8EC),
                cursorColor = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF146C94),
            ),
        )
    }

    @Composable
    private fun PrimaryAction(label: String, modifier: Modifier = Modifier.fillMaxWidth(), danger: Boolean = false, enabled: Boolean = true, height: Dp = 56.dp, onClick: () -> Unit) {
        val dark = homeDarkTheme
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .heightIn(min = height)
                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = if (height < 48.dp) 10.dp else 16.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (danger) ComposeColor(0xFFB84A62) else if (dark) ComposeColor(0xFF00A6A6) else ComposeColor(0xFF146C94),
                contentColor = ComposeColor.White,
                disabledContainerColor = if (dark) ComposeColor.White.copy(alpha = 0.07f) else ComposeColor(0xFFEFF4F7),
                disabledContentColor = if (dark) ComposeColor.White.copy(alpha = 0.36f) else ComposeColor(0xFF9AA8B2),
            ),
        ) {
            Text(
                label,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                textAlign = TextAlign.Center,
                style = if (height < 48.dp) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyLarge,
            )
        }
    }

    @Composable
    private fun SecondaryAction(label: String, modifier: Modifier = Modifier.fillMaxWidth(), enabled: Boolean = true, height: Dp = 56.dp, onClick: () -> Unit) {
        val dark = homeDarkTheme
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .heightIn(min = height)
                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (enabled) outlineButtonBorderColor(dark) else outlineButtonBorderColor(dark).copy(alpha = 0.58f)),
            contentPadding = PaddingValues(horizontal = if (height < 48.dp) 10.dp else 16.dp, vertical = 0.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFFFFFFF),
                disabledContainerColor = if (dark) ComposeColor.White.copy(alpha = 0.05f) else ComposeColor(0xFFF4F7FA),
            ),
        ) {
            Text(
                label,
                color = when {
                    !enabled -> if (dark) ComposeColor.White.copy(alpha = 0.36f) else ComposeColor(0xFF9AA8B2)
                    dark -> ComposeColor(0xFF75F0D1)
                    else -> ComposeColor(0xFF1D5C8A)
                },
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                textAlign = TextAlign.Center,
                style = if (height < 48.dp) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyLarge,
            )
        }
    }

    @Composable
    private fun UtilityAction(label: String, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
        val dark = homeDarkTheme
        TextButton(
            onClick = onClick,
            modifier = modifier.heightIn(min = 44.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.textButtonColors(
                containerColor = if (dark) ComposeColor.White.copy(alpha = 0.07f) else ComposeColor(0xFFF2F8F7),
                contentColor = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
            ),
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center)
        }
    }

    @Composable
    private fun DevChip(label: String, modifier: Modifier = Modifier, height: Dp = 44.dp, onClick: () -> Unit) {
        val dark = homeDarkTheme
        OutlinedButton(
            onClick = onClick,
            modifier = modifier
                .heightIn(min = height)
                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, outlineButtonBorderColor(dark)),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (dark) ComposeColor.White.copy(alpha = 0.10f) else ComposeColor(0xFFFFFFFF)),
        ) {
            Text(
                label,
                color = if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF1D5C8A),
                fontWeight = FontWeight.SemiBold,
                style = if (height < 40.dp) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
        }
    }

    private enum class DwellButtonTone {
        Primary,
        Function,
        Return,
        Emergency,
        Menu,
        MenuSelected,
    }

    private enum class KeyboardInputMode(val preferenceValue: String, val displayName: String, val shortLabel: String) {
        Letter("letter", "字母", "字母"),
        Symbol("symbol", "数字符号", "数字符号");

        companion object {
            fun fromPreference(value: String?): KeyboardInputMode =
                entries.firstOrNull { it.preferenceValue == value } ?: Letter
        }
    }

    @Composable
    private fun DwellButton(
        label: String,
        modifier: Modifier = Modifier,
        tone: DwellButtonTone = DwellButtonTone.Primary,
        enabled: Boolean = true,
        onClick: () -> Unit,
    ) {
        var bounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
        var progress by remember { mutableStateOf(0f) }
        var triggered by remember { mutableStateOf(false) }
        val dark = homeDarkTheme
        val buttonBrush = dwellButtonBrush(tone, dark, enabled)
        val borderColor = dwellButtonBorder(tone, dark, enabled)
        val textColor = dwellButtonTextColor(tone, dark, enabled)
        val shape = if (tone == DwellButtonTone.Menu || tone == DwellButtonTone.MenuSelected) {
            RoundedCornerShape(999.dp)
        } else {
            RoundedCornerShape(8.dp)
        }
        val progressColor = if ((tone == DwellButtonTone.Primary || tone == DwellButtonTone.MenuSelected) && !dark) ComposeColor(0xFF146C94) else ComposeColor.White.copy(alpha = 0.82f)
        val point = latestGazePoint
        val inside = point?.let { gaze ->
            enabled && gaze.valid && bounds?.contains(Offset(gaze.xPx, gaze.yPx)) == true
        } == true
        LaunchedEffect(inside) {
            if (!inside) {
                progress = 0f
                triggered = false
                return@LaunchedEffect
            }
            val startMs = System.currentTimeMillis()
            while (isActive && inside) {
                val elapsed = System.currentTimeMillis() - startMs
                progress = (elapsed / DWELL_TIME_MS.toFloat()).coerceIn(0f, 1f)
                if (!triggered && elapsed >= DWELL_TIME_MS) {
                    triggered = true
                    onClick()
                }
                delay(33)
            }
        }
        Box(
            modifier = modifier
                .onGloballyPositioned { bounds = it.boundsInWindow() }
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        buttonBrush,
                        shape,
                    )
                    .border(if (tone == DwellButtonTone.Emergency) 2.dp else 1.dp, borderColor, shape)
                    .clickable(enabled = enabled) { onClick() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    style = when {
                        label.length >= 4 -> MaterialTheme.typography.titleSmall
                        label.length > 1 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleLarge
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
            if (tone == DwellButtonTone.MenuSelected) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                        .fillMaxWidth(0.38f)
                        .height(4.dp)
                        .background(if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64), RoundedCornerShape(999.dp))
                )
            }
            if (progress > 0f) {
                Canvas(Modifier.matchParentSize()) {
                    drawArc(
                        color = progressColor,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        style = Stroke(width = 6f),
                        topLeft = Offset(10f, 10f),
                        size = androidx.compose.ui.geometry.Size(size.width - 20f, size.height - 20f),
                    )
                }
            }
        }
    }

    private fun dwellButtonBrush(tone: DwellButtonTone, dark: Boolean, enabled: Boolean = true): Brush {
        if (!enabled) {
            return Brush.linearGradient(
                if (dark) {
                    listOf(ComposeColor.White.copy(alpha = 0.05f), ComposeColor.White.copy(alpha = 0.03f))
                } else {
                    listOf(ComposeColor(0xFFF5F8FA), ComposeColor(0xFFEFF4F7))
                }
            )
        }
        val colors = when {
            tone == DwellButtonTone.Emergency -> listOf(ComposeColor(0xFFB84A62), ComposeColor(0xFFE05A47))
            dark && tone == DwellButtonTone.MenuSelected -> listOf(ComposeColor(0xFF102B2E), ComposeColor(0xFF123A3B))
            dark && tone == DwellButtonTone.Menu -> listOf(ComposeColor.White.copy(alpha = 0.055f), ComposeColor.White.copy(alpha = 0.035f))
            dark && tone == DwellButtonTone.Primary -> listOf(ComposeColor(0xFF12313B), ComposeColor(0xFF146C72))
            dark && tone == DwellButtonTone.Function -> listOf(ComposeColor(0xFF182C35), ComposeColor(0xFF173E3C))
            dark && tone == DwellButtonTone.Return -> listOf(ComposeColor(0xFF1A232B), ComposeColor(0xFF202B33))
            tone == DwellButtonTone.MenuSelected -> listOf(ComposeColor(0xFFE8F8F4), ComposeColor(0xFFDDF3EE))
            tone == DwellButtonTone.Menu -> listOf(ComposeColor(0xFFF9FCFD), ComposeColor(0xFFF2F7F8))
            tone == DwellButtonTone.Primary -> listOf(ComposeColor(0xFFFFFFFF), ComposeColor(0xFFEAF6F7))
            tone == DwellButtonTone.Function -> listOf(ComposeColor(0xFFE9F8F5), ComposeColor(0xFFDDF2EE))
            else -> listOf(ComposeColor(0xFFF7FAFC), ComposeColor(0xFFEFF4F7))
        }
        return Brush.linearGradient(colors)
    }

    private fun dwellButtonBorder(tone: DwellButtonTone, dark: Boolean, enabled: Boolean = true): ComposeColor =
        when {
            !enabled -> if (dark) ComposeColor.White.copy(alpha = 0.08f) else ComposeColor(0xFFDCE4EA)
            tone == DwellButtonTone.Emergency -> ComposeColor(0xFFFFC2B4).copy(alpha = if (dark) 0.34f else 0.72f)
            tone == DwellButtonTone.MenuSelected -> if (dark) ComposeColor(0xFF75F0D1).copy(alpha = 0.45f) else ComposeColor(0xFF9FDDD1)
            tone == DwellButtonTone.Menu -> if (dark) ComposeColor.White.copy(alpha = 0.14f) else ComposeColor(0xFFDCE8EC)
            dark && tone == DwellButtonTone.Primary -> ComposeColor(0xFF75F0D1).copy(alpha = 0.24f)
            dark -> ComposeColor.White.copy(alpha = 0.14f)
            tone == DwellButtonTone.Primary -> ComposeColor(0xFFDCE8EC)
            tone == DwellButtonTone.Function -> ComposeColor(0xFF9FDDD1)
            else -> ComposeColor(0xFFDCE4EA)
        }

    private fun dwellButtonTextColor(tone: DwellButtonTone, dark: Boolean, enabled: Boolean = true): ComposeColor =
        when {
            !enabled -> if (dark) ComposeColor.White.copy(alpha = 0.36f) else ComposeColor(0xFF9AA8B2)
            tone == DwellButtonTone.Emergency -> ComposeColor.White
            tone == DwellButtonTone.MenuSelected -> if (dark) ComposeColor(0xFF75F0D1) else ComposeColor(0xFF087E64)
            tone == DwellButtonTone.Menu -> if (dark) ComposeColor.White.copy(alpha = 0.84f) else ComposeColor(0xFF51616B)
            dark -> ComposeColor.White
            tone == DwellButtonTone.Primary -> ComposeColor(0xFF123D4B)
            tone == DwellButtonTone.Function -> ComposeColor(0xFF087E64)
            else -> ComposeColor(0xFF51616B)
        }

    private fun fillDefaults() {
        val screen = defaultScreenSpec()
        val intrinsics = fallbackManualIntrinsics()
        screenWidthMm = "%.2f".format(screen.widthMm)
        screenHeightMm = "%.2f".format(screen.heightMm)
        screenWidthPx = screen.widthPx.toString()
        screenHeightPx = screen.heightPx.toString()
        setIntrinsicsState(intrinsics)
    }

    private fun readScreenInfoFromSystem() {
        val screen = defaultScreenSpec()
        screenWidthMm = "%.2f".format(screen.widthMm)
        screenHeightMm = "%.2f".format(screen.heightMm)
        screenWidthPx = screen.widthPx.toString()
        screenHeightPx = screen.heightPx.toString()
        screenStatus = "已读取屏幕信息"
        setOperationFeedback("已读取屏幕信息", true)
        append("screen_info_read width_px=${screen.widthPx} height_px=${screen.heightPx} width_mm=${screen.widthMm} height_mm=${screen.heightMm}")
    }

    private fun swapScreenDimensions() {
        val oldWidthMm = screenWidthMm
        val oldHeightMm = screenHeightMm
        val oldWidthPx = screenWidthPx
        val oldHeightPx = screenHeightPx
        screenWidthMm = oldHeightMm
        screenHeightMm = oldWidthMm
        screenWidthPx = oldHeightPx
        screenHeightPx = oldWidthPx
        screenStatus = "已反转屏幕宽高"
        setOperationFeedback("已反转屏幕宽高", true)
        append("screen_info_swapped")
    }

    private fun loadProfileIntoState() {
        val profile = profileStore.load() ?: return
        screenWidthMm = profile.screen.widthMm.toString()
        screenHeightMm = profile.screen.heightMm.toString()
        screenWidthPx = profile.screen.widthPx.toString()
        screenHeightPx = profile.screen.heightPx.toString()
        setIntrinsicsState(profile.cameraIntrinsics)
        topCenterX = profile.cameraExtrinsics.screenTopCenterMm.x.toString()
        topCenterY = profile.cameraExtrinsics.screenTopCenterMm.y.toString()
        topCenterZ = profile.cameraExtrinsics.screenTopCenterMm.z.toString()
        pitch = profile.cameraExtrinsics.screenRotationDeg.pitch.toString()
        yaw = profile.cameraExtrinsics.screenRotationDeg.yaw.toString()
        roll = profile.cameraExtrinsics.screenRotationDeg.roll.toString()
        profileStatus = "外参已保存"
        intrinsicsStatus = "内参已保存"
        screenStatus = "屏幕信息已确认"
    }

    private fun isStartReady(): Boolean {
        return isDevicePreparationReady() && isInt8ModelAvailable()
    }

    private fun handleStartLaunchClick() {
        if (isStartReady()) {
            if (liveStatus == "运行" || liveStatus == "启动") {
                stopLiveCameraGaze()
            } else {
                startLiveCameraGaze()
            }
            return
        }
        val target = nextStartActionScreen()
        val label = nextStartActionLabel(target)
        setOperationFeedback("继续：$label", null)
        append("start_continue=$label")
        currentScreen = target
    }

    private fun nextStartActionScreen(): AppScreen {
        val missing = devicePreparationMissingItems().firstOrNull()
        return when (missing) {
            "屏幕信息" -> AppScreen.ScreenInfo
            "相机内参" -> AppScreen.Intrinsics
            "相机外参", "保存设备参数" -> AppScreen.Extrinsics
            else -> when {
                !isInt8ModelAvailable() -> AppScreen.Developer
                else -> AppScreen.Home
            }
        }
    }

    private fun nextStartActionLabel(screen: AppScreen = nextStartActionScreen()): String = when (screen) {
        AppScreen.ScreenInfo -> "确认屏幕信息"
        AppScreen.Intrinsics -> "读取相机内参"
        AppScreen.Extrinsics -> "设置相机外参"
        AppScreen.Calibration -> "完成五点校准"
        AppScreen.Developer -> "检查模型资源"
        AppScreen.Run -> "启动眼动跟踪"
        AppScreen.Home -> "返回主页"
        AppScreen.Keyboard -> "注视输入"
        AppScreen.Care -> "看护助手"
    }

    private fun startReadinessSummary(): String {
        val missing = mutableListOf<String>()
        missing += devicePreparationMissingItems()
        if (!isInt8ModelAvailable()) missing += "完整注视模型"
        return if (missing.isEmpty()) "ready" else "missing ${missing.joinToString("、")}"
    }

    private fun isInt8ModelAvailable(): Boolean {
        return runCatching { MobileBundle(this).isFullEfeModelAvailable("int8") }.getOrDefault(false)
    }

    private fun isDevicePreparationReady(): Boolean {
        return profileStore.load() != null
    }

    private fun devicePreparationMissingItems(): List<String> {
        if (isDevicePreparationReady()) return emptyList()
        val missing = mutableListOf<String>()
        if (!screenStatus.contains("")) missing += "屏幕信息"
        if (!intrinsicsStatus.contains("")) missing += "相机内参"
        if (!profileStatus.contains("")) missing += "相机外参"
        if (missing.isEmpty()) missing += "保存设备参数"
        return missing
    }

    private fun devicePreparationShortLabel(): String {
        if (isDevicePreparationReady()) return "就绪"
        return when (devicePreparationMissingItems().firstOrNull()) {
        "屏幕信息" -> "需要屏幕信息"
        "相机内参" -> "需要相机内参"
        "相机外参" -> "需要相机外参"
        "保存设备参数" -> "需要保存"
        else -> "需要准备"
        }
    }

    private fun appendKeyboardInput(key: String) {
        if (key.length == 1 && key.first() in 'A'..'Z') {
            typedText += key.lowercase()
            return
        }
        if (key.length == 1 && (key.first().isDigit() || key in listOf("", "", "", "", "", "", "", ""))) {
            typedText += key
            return
        }
        val needsSeparator = typedText.isNotBlank() &&
            !typedText.endsWith(" ") &&
            !typedText.endsWith("") &&
            !typedText.endsWith("") &&
            !typedText.endsWith("") &&
            !typedText.endsWith("")
        typedText += if (needsSeparator) " $key" else key
    }

    private fun submitKeyboardText() {
        if (typedText.isBlank()) {
            keyboardMessage = "请输入内容"
            return
        }
        val submitted = typedText
        append("keyboard_send=${submitted.take(40)}")
        typedText = ""
        if (keyboardReturnScreen == AppScreen.Care) {
            careLog = "已记录：$submitted"
            careUrgent = false
            careLastAction = submitted.take(12)
            careAcknowledged = false
            careFeedback = careLog
            careFeedbackPositive = true
            keyboardMessage = "已发送到看护助手"
            replaceCurrentScreen(AppScreen.Care)
        } else {
            keyboardMessage = "已发送"
        }
    }

    private fun isUrgentCareAction(action: String): Boolean =
        action == "紧急警报" || action == "紧急呼叫" || action == "呼叫护理"

    private fun openKeyboardScreen(returnScreen: AppScreen) {
        keyboardReturnScreen = returnScreen
        currentScreen = AppScreen.Keyboard
    }

    private fun handleSystemBack() {
        when (currentScreen) {
            AppScreen.Keyboard -> {
                returnToPreviousScreen(keyboardReturnScreen.takeUnless { it == AppScreen.Keyboard } ?: AppScreen.Home)
            }
            AppScreen.Run -> {
                handleRunSecondaryAction()
            }
            AppScreen.Calibration -> {
                calibrationSession = null
                calibrationStep = 0
                calibrationStatus = "校准已取消"
                stopLiveCameraGaze()
                GazeOverlayState.setRenderEnabled(true)
                returnToPreviousScreen()
            }
            else -> {
                runPreviewMode = false
                returnToPreviousScreen()
            }
        }
    }

    private fun keyboardReturnLabel(): String = when (keyboardReturnScreen) {
        AppScreen.Care -> "看护助手"
        AppScreen.Home -> "主页"
        AppScreen.Run -> "眼动跟踪"
        AppScreen.Developer -> "开发者中心"
        AppScreen.Calibration -> "五点校准"
        AppScreen.ScreenInfo -> "屏幕信息"
        AppScreen.Intrinsics -> "相机内参"
        AppScreen.Extrinsics -> "相机外参"
        AppScreen.Keyboard -> "注视输入"
    }

    private fun keyboardOutputLabel(): String = when (keyboardReturnScreen) {
        AppScreen.Care -> "看护记录"
        AppScreen.Home -> "当前输入"
        AppScreen.Run -> "眼动跟踪"
        AppScreen.Developer -> "开发者中心"
        AppScreen.Calibration -> "五点校准"
        AppScreen.ScreenInfo -> "屏幕信息"
        AppScreen.Intrinsics -> "相机内参"
        AppScreen.Extrinsics -> "相机外参"
        AppScreen.Keyboard -> "当前输入"
    }

    private fun keyboardEditingMessage(): String = "发往${keyboardOutputLabel()}"

    private fun openRunScreen(preview: Boolean) {
        if (!preview && !isStartReady()) {
            runPreviewMode = false
            setOperationFeedback(startReadinessSummary(), false)
            append("run_blocked=${startReadinessSummary()}")
            replaceCurrentScreen(AppScreen.Home)
            return
        }
        if (preview) {
            runPreviewMode = false
            setOperationFeedback("主页已显示运行控制", true)
            append("run_preview=HOME")
            replaceCurrentScreen(AppScreen.Home)
            return
        }
        runPreviewMode = false
        startLiveCameraGaze()
        replaceCurrentScreen(AppScreen.Home)
    }

    private fun runControlSubtitle(): String = when {
        runPreviewMode -> "当前为界面预览，不启动相机和模型"
        !isStartReady() -> startReadinessSummary()
        liveStatus == "运行" -> "完整帧输入实时输出注视点，可以根据需要开启后台悬浮显示"
        else -> "准备已完成，可启动实时跟踪或返回主页"
    }

    private fun runPrimaryActionLabel(): String = when {
        runPreviewMode -> "结束预览"
        !isStartReady() -> "继续准备"
        liveStatus == "运行" -> "停止并返回主页"
        else -> "启动跟踪"
    }

    private fun runPrimaryActionDanger(): Boolean =
        runPreviewMode || liveStatus == "运行"

    private fun runSecondaryActionLabel(): String =
        if (!runPreviewMode && liveStatus == "运行" && canKeepRunInBackground()) "后台运行" else "返回主页"

    private fun handleRunPrimaryAction() {
        when {
            runPreviewMode -> {
                runPreviewMode = false
                replaceCurrentScreen(AppScreen.Home)
            }
            !isStartReady() -> {
                val target = nextStartActionScreen()
                val label = nextStartActionLabel(target)
                runPreviewMode = false
                setOperationFeedback("继续：$label", null)
                append("run_continue=$label")
                currentScreen = target
            }
            liveStatus == "运行" -> {
                stopLiveCameraGaze()
                runPreviewMode = false
                replaceCurrentScreen(AppScreen.Home)
            }
            else -> {
                startLiveCameraGaze()
            }
        }
    }

    private fun handleRunSecondaryAction() {
        if (!runPreviewMode && liveStatus == "运行" && canKeepRunInBackground()) {
            setOperationFeedback("已转入后台显示", true)
            append("run_background=overlay")
            moveTaskToBack(true)
            return
        }
        if (!runPreviewMode) {
            stopLiveCameraGaze()
        }
        runPreviewMode = false
        returnToPreviousScreen()
    }

    private fun canKeepRunInBackground(): Boolean =
        globalOverlayEnabled && !globalOverlayStatus.contains("权限") && !globalOverlayStatus.contains("授权")

    private fun ensureCameraPermissionThenReadIntrinsics() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            readCamera2Intrinsics()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_INTRINSICS)
        }
    }

    private fun ensureCameraPermissionThenStartCalibration() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startFivePointCalibration()
        } else {
            calibrationStatus = "需要相机授权"
            setOperationFeedback("需要相机授权", null)
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_CALIBRATION)
        }
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun readCamera2Intrinsics() {
        setOperationFeedback("正在读取系统内参", null)
        Thread {
            val intrinsics = CameraIntrinsicsReader(this).readFirstCameraIntrinsics()
            if (intrinsics == null) {
                intrinsicsStatus = "无法读取系统内参，使用手动"
                setOperationFeedback("系统内参读取失败，可继续手动修正", false)
                append("Camera2 intrinsics unavailable")
            } else {
                runOnUiThread {
                    setIntrinsicsState(intrinsics)
                    intrinsicsStatus = "已读取系统内参"
                    saveProfileFromFields()
                }
                setOperationFeedback("系统内参已读取", true)
                append("Camera2 intrinsics read: ${intrinsics.source}")
            }
        }.start()
    }

    private fun startFivePointCalibration() {
        if (!isInt8ModelAvailable()) {
            calibrationStatus = "需要模型资源"
            setOperationFeedback("请先部署 8 位整数模型", false)
            append("five_point_calibration=BLOCKED_MODEL_MISSING")
            currentScreen = AppScreen.Developer
            return
        }
        val screen = profileStore.load()?.let {
            CanonicalGazeGeometry.runtime(it, currentSurfaceRotation()).displayScreen
        } ?: parseScreenSpecOrNull() ?: run {
            append("无法开始校准：屏幕参数无效")
            setOperationFeedback("无法开始校准：屏幕参数无效", false)
            return
        }
        stopLiveCameraGaze(showFeedback = false)
        calibrationSession = CalibrationSession(
            widthPx = screen.widthPx,
            heightPx = screen.heightPx,
            widthMm = screen.widthMm,
            heightMm = screen.heightMm,
            discardFirstFrames = 0,
            targetSpace = com.raw2gaze.android.calibration.CalibrationModel.TARGET_SPACE_UI_MM,
            targetMode = CalibrationSession.TargetMode.FIVE_POINT,
        )
        calibrationStep = 0
        calibrationStatus = "五点校准"
        lastRawPogMm = null
        updateGlobalOverlayEnabled(false)
        GazeOverlayState.setRenderEnabled(false)
        latestGazePoint = null
        updateGazeFps(null)
        GazeOverlayState.update(null)
        setOperationFeedback("五点校准已开始", null)
        append("five_point_calibration=START")
    }

    private fun clearCalibrationModel() {
        val shouldRestartLive = liveStatus == "运行" || liveStatus == "启动"
        val restoreGlobalOverlay = globalOverlayEnabled
        calibrationStore.clear()
        calibrationSession = null
        calibrationStep = 0
        calibrationStatus = "未校准"
        lastRawPogMm = null
        GazeOverlayState.setRenderEnabled(true)
        GazeOverlayState.update(null)
        if (shouldRestartLive) {
            stopLiveCameraGaze(showFeedback = false)
            startLiveCameraGaze(showGlobalOverlay = restoreGlobalOverlay)
        }
        setOperationFeedback("校准已清空，后续运行使用模型原始输出", true)
        append("calibration_cleared")
    }

    private fun recordCalibrationPointAndAdvance() {
        val session = calibrationSession ?: return
        if (session.currentRawCount() <= 0 && lastRawPogMm != null) {
            val raw = requireNotNull(lastRawPogMm)
            session.addRawPoint(frameIndexAtTarget = 0, rawPogX = raw.first, rawPogY = raw.second)
        }
        if (session.currentRawCount() <= 0) {
            calibrationStatus = "需要实时注视样本"
            setOperationFeedback("需要实时注视样本", null)
            append("five_point_calibration=WAITING_FOR_LIVE_SAMPLE")
            return
        }
        runCatching {
            session.finishCurrentTarget()
            lastRawPogMm = null
            calibrationStep = session.currentIndex()
            if (session.isComplete()) {
                val model = session.fit()
                check(calibrationStore.save(model)) { "校准保存失败" }
                check(calibrationStore.load() != null) { "校准保存失败" }
                calibrationStatus = "校准已保存"
                stopLiveCameraGaze(showFeedback = false)
                GazeOverlayState.setRenderEnabled(true)
                setOperationFeedback("五点校准已保存", true)
                append("five_point_calibration=PASS")
            } else {
                calibrationStatus = "第 ${session.currentIndex() + 1}/${session.targets.size} 点"
                setOperationFeedback("已采集第 ${session.currentIndex()}/${session.targets.size} 个目标", null)
                append("five_point_calibration_point=${session.currentIndex()}")
            }
        }.onFailure {
            calibrationStatus = "校准失败：${it.message}"
            setOperationFeedback("校准失败：${it.message}", false)
            append("five_point_calibration=FAIL ${it.message}")
        }
    }

    private fun isCameraPreviewVisible(): Boolean =
        liveStatus == "预览" || liveStatus == "运行" || liveStatus == "启动"

    private fun isLiveGazeStartingOrRunning(): Boolean =
        liveStatus == "启动" || liveStatus == "运行" || liveController != null

    private fun startDeveloperCameraPreview() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_PREVIEW)
            liveStatus = "需要相机授权"
            setOperationFeedback("需要相机授权", null)
            append("developer_preview_permission=REQUESTED")
            return
        }
        val preview = previewView
        if (preview == null) {
            liveStatus = "预览尚未就绪"
            setOperationFeedback("相机预览尚未就绪", false)
            return
        }
        stopLiveCameraGaze(showFeedback = false)
        stopDeveloperCameraPreview(showFeedback = false)
        cameraPreviewController = CameraPreviewController(
            context = this,
            lifecycleOwner = this,
            previewView = preview,
            onStarted = {
                liveStatus = "预览"
                setOperationFeedback("相机预览已启动", true)
                append("developer_preview=STARTED")
            },
            onError = { error ->
                liveStatus = "预览错误"
                setOperationFeedback("预览失败：${error.message}", false)
                append("developer_preview_error=${error.message}")
            },
        )
        liveStatus = "启动"
        setOperationFeedback("相机预览启动", null)
        append("developer_preview=REQUESTED")
        cameraPreviewController?.start()
    }

    private fun stopDeveloperCameraPreview(showFeedback: Boolean = true) {
        cameraPreviewController?.close()
        cameraPreviewController = null
        if (liveStatus == "预览" || liveStatus == "启动" || liveStatus == "预览错误") {
            liveStatus = "已停止"
        }
        if (showFeedback) {
            setOperationFeedback("预览已停止", true)
        }
    }

    private fun startLiveCameraGaze(showGlobalOverlay: Boolean = true) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_LIVE)
            liveStatus = "需要相机授权"
            setOperationFeedback("需要相机授权", null)
            append("已请求相机权限")
            return
        }
        val preview = previewView
        if (false && preview == null) {
            liveStatus = "预览尚未就绪"
            setOperationFeedback("相机预览尚未就绪", false)
            return
        }
        val profile = profileStore.load() ?: saveProfileFromFields()
        if (profile == null) {
            if (!liveSmokeReported) {
                liveSmokeReported = true
                append("live_smoke=FAIL")
            }
            liveStatus = "参数无效"
            setOperationFeedback("启动失败：设备参数无效", false)
            return
        }
        stopDeveloperCameraPreview(showFeedback = false)
        stopLiveCameraGaze(showFeedback = false)
        liveSessionId += 1
        liveSmokeReported = false
        liveErrorCount = 0
        gazeDisplayFilter.reset()
        GazeOverlayState.setRenderEnabled(showGlobalOverlay)
        liveStatus = "启动"
        setOperationFeedback("相机预览启动", null)
        append("live_start=REQUESTED")
        if (!showGlobalOverlay) {
            startLocalLiveCameraGaze(profile)
            return
        }
        if (!globalOverlayEnabled) updateGlobalOverlayEnabled(true)
        ContextCompat.startForegroundService(this, Intent(this, LiveGazeForegroundService::class.java))
    }

    private fun startLocalLiveCameraGaze(profile: DeviceProfile) {
        liveController = LiveGazeCameraController(
            context = this,
            lifecycleOwner = this,
            previewView = null,
            profile = profile,
            calibrationModel = calibrationStore.load(),
            surfaceRotationProvider = ::currentSurfaceRotation,
            onResult = { point ->
                handleLocalLiveGazePoint(profile, point)
            },
            onDebugFrame = { frame ->
                LiveInferenceDebugState.update(frame)
            },
            onError = { error ->
                liveErrorCount += 1
                append("live_error=${error.message}")
                if (!liveSmokeReported && liveErrorCount >= 3) {
                    liveSmokeReported = true
                    append("live_smoke=FAIL")
                }
                runOnUiThread {
                    liveStatus = "运行错误"
                    setOperationFeedback("实时跟踪错误：${liveErrorMessage(error)}", false)
                }
            },
        )
        liveController?.start()
    }

    private fun liveErrorMessage(error: Throwable): String {
        val message = error.message.orEmpty()
        return when {
            message.contains("camera selector unable", ignoreCase = true) ||
                message.contains("Unable to resolve a camera", ignoreCase = true) -> "未找到可用前置相机"
            message.contains("permission", ignoreCase = true) -> "需要相机授权"
            message.isBlank() -> "未知错误"
            else -> message
        }
    }

    private fun handleLocalLiveGazePoint(profile: DeviceProfile, point: GazePoint) {
        val nowNs = System.nanoTime()
        val runtimeGeometry = CanonicalGazeGeometry.runtime(profile, currentSurfaceRotation())
        LiveModelOutputState.update(
            LiveModelOutputFrame(
                timestampNanos = nowNs,
                valid = point.rayValid,
            ),
        )
        val tuning = gazeTuningStore.load()
        val overlayPoint = if (tuning.filterEnabled) {
            gazeDisplayFilter.update(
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
                screenWidthPx = runtimeGeometry.displayScreen.widthPx,
                screenHeightPx = runtimeGeometry.displayScreen.heightPx,
            )
        }.copy(
            rawScreenMmX = point.rawScreenMmX,
            rawScreenMmY = point.rawScreenMmY,
            rawUiMmX = point.rawUiMmX,
            rawUiMmY = point.rawUiMmY,
        )
        GazeOverlayState.update(overlayPoint)
        if (!liveSmokeReported) {
            liveSmokeReported = true
            append("live_smoke=PASS")
        }
    }

    private fun rawOverlayPoint(
        rawX: Float,
        rawY: Float,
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

    private fun stopLiveCameraGaze(showFeedback: Boolean = true) {
        liveSessionId += 1
        stopService(Intent(this, LiveGazeForegroundService::class.java).setAction(LiveGazeForegroundService.ACTION_STOP))
        liveController?.close()
        liveController = null
        if (liveStatus != "预览") {
            liveStatus = "已停止"
        }
        latestGazePoint = null
        latestDebugFrame = null
        latestModelOutputFrame = null
        lastRawPogMm = null
        gazeDisplayFilter.reset()
        GazeOverlayState.update(null)
        LiveInferenceDebugState.update(null)
        LiveModelOutputState.update(null)
        if (showFeedback) {
            setOperationFeedback("预览已停止", true)
        }
    }

    private fun updateGlobalOverlayEnabled(enabled: Boolean) {
        globalOverlayEnabled = enabled
        if (!enabled) {
            stopService(Intent(this, GazeOverlayService::class.java))
            globalOverlayStatus = "未开启"
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            globalOverlayEnabled = false
            globalOverlayStatus = "需要悬浮窗权限"
            requestOverlayPermission()
            return
        }
        val serviceIntent = Intent(this, GazeOverlayService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        globalOverlayStatus = "已开启"
    }

    private fun requestOverlayPermission() {
        globalOverlayStatus = "需要悬浮窗授权"
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun syncGlobalOverlayPermission() {
        if (globalOverlayStatus.contains("权限") || globalOverlayStatus.contains("授权")) {
            globalOverlayStatus = if (Settings.canDrawOverlays(this)) "已授权，未开启" else "需要悬浮窗权限"
        }
    }

    private fun saveProfileFromFields(): DeviceProfile? {
        return runCatching {
            val profile = buildProfileFromFields()
            profileStore.save(profile)
            profileStatus = "外参已保存"
            intrinsicsStatus = "内参已保存"
            screenStatus = "屏幕信息已确认"
            setOperationFeedback("设备参数已保存", true)
            append("profile_saved runtime_reference=${profile.cameraExtrinsics.runtimeReferencePoint}")
            profile
        }.onFailure {
            screenStatus = "参数错误：${it.message}"
            intrinsicsStatus = "参数错误：${it.message}"
            profileStatus = "参数错误：${it.message}"
            setOperationFeedback("参数保存失败：${it.message}", false)
            append("profile_save_failed=${it.message}")
        }.getOrNull()
    }

    private fun runSmokeTest() {
        setOperationFeedback("模型自检运行", null)
        Thread {
            try {
                append("开始完整 EFE 自检")
                val summary = FullEfeSmokeTester(this).run().formatSummary()
                append(summary)
                setOperationFeedback(if (summary.contains("FAIL")) "模型自检未通过" else "模型自检完成", !summary.contains("FAIL"))
            } catch (error: Throwable) {
                append("android_smoke=FAIL")
                append("smoke_error=${error.message}")
                setOperationFeedback("模型自检失败：${error.message}", false)
            }
        }.start()
    }

    private fun runReplaySoftValidation() {
        val profile = profileStore.load() ?: saveProfileFromFields()
        if (profile == null) {
            append("replay_smoke=FAIL")
            replayStatus = "参数无效"
        setOperationFeedback("回放自检失败：设备参数无效", false)
            return
        }
        replayStatus = "运行"
        setOperationFeedback("回放自检运行", null)
        Thread {
            try {
                val result = ReplayGazeTester(this).run(profile)
                replayStatus = if (result.passed) "通过" else "未通过"
                append(result.formatSummary())
                setOperationFeedback(if (result.passed) "回放自检通过" else "回放自检未通过", result.passed)
            } catch (error: Throwable) {
                replayStatus = "失败"
                append("replay_smoke=FAIL")
                append("replay_error=${error.message}")
                setOperationFeedback("回放自检失败：${error.message}", false)
            }
        }.start()
    }

    private fun runPerformanceBenchmark() {
        setOperationFeedback("性能基准运行", null)
        Thread {
            try {
                val warmup = intent.getIntExtra("benchmark_warmup", 3).coerceAtLeast(0)
                val iterations = intent.getIntExtra("benchmark_iterations", 10).coerceAtLeast(1)
                val includeNnapi = intent.getBooleanExtra("benchmark_include_nnapi", false)
                val candidateOnly = intent.getBooleanExtra("benchmark_candidate_only", false)
                val candidateFilter = intent.getStringExtra("benchmark_candidate_filter")
                val summary = PerformanceBenchmark(this).run(
                    warmup = warmup,
                    iterations = iterations,
                    includeNnapi = includeNnapi,
                    candidateOnly = candidateOnly,
                    candidateFilter = candidateFilter,
                ).formatSummary()
                append(summary)
                setOperationFeedback(if (summary.contains("FAIL")) "性能基准未通过" else "性能基准完成", !summary.contains("FAIL"))
            } catch (error: Throwable) {
                append("benchmark_summary=FAIL")
                append("benchmark_error=${error.message}")
                setOperationFeedback("性能基准失败：${error.message}", false)
            }
        }.start()
    }

    private fun runAndroidProfileProbe() {
        setOperationFeedback("Android Profile 采集", null)
        Thread {
            try {
                val warmup = intent.getIntExtra("profile_warmup", 2).coerceAtLeast(0)
                val iterations = intent.getIntExtra("profile_iterations", 8).coerceAtLeast(1)
                val result = AndroidProfileProbe(this).run(warmup = warmup, iterations = iterations)
                append(result.summary)
                result.cpuProfile?.let { append("android_profile_cpu_file=${it.absolutePath}") }
                result.nnapiProfile?.let { append("android_profile_nnapi_file=${it.absolutePath}") }
                setOperationFeedback("Android Profile 采集完成", true)
            } catch (error: Throwable) {
                append("android_profile_summary=FAIL")
                append("android_profile_error=${error.message}")
                setOperationFeedback("Android Profile 采集失败：${error.message}", false)
            }
        }.start()
    }

    private fun runLivePipelineBenchmark() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            append("live_benchmark_summary=FAIL")
            append("实时基准已跳过：未授予相机权限")
            setOperationFeedback("实时基准需要相机权限", false)
            return
        }
        setOperationFeedback("实时基准运行", null)
        Thread {
            try {
                val preview = benchmarkPreviewView()
                val candidateFilter = intent.getStringExtra("live_benchmark_candidate_filter")
                    ?: intent.getStringExtra("benchmark_candidate_filter")
                    ?: "finetune_v1_static_int8_real"
                val targetFrames = intent.getIntExtra("live_benchmark_frames", 120).coerceAtLeast(1)
                val timeoutMs = intent.getLongExtra("live_benchmark_timeout_ms", 30000L).coerceAtLeast(1000L)
                val useFaceDetector = intent.getBooleanExtra("live_benchmark_use_face_detector", true)
                val fullFrame = intent.getBooleanExtra("live_benchmark_full_frame", false)
                val fullEfe = intent.getBooleanExtra("live_benchmark_full_efe", false)
                val fullEfeModelKey = intent.getStringExtra("live_benchmark_full_efe_model") ?: "default"
                val detectionInterval = intent.getIntExtra("live_benchmark_detection_interval", 1).coerceAtLeast(1)
                val intraOpThreads = intent.getIntExtra("live_benchmark_intra_op_threads", 4).coerceAtLeast(0)
                val profile = if (fullEfe) profileStore.load() ?: saveProfileFromFields() else null
                val summary = LivePipelineBenchmark(
                    context = this,
                    lifecycleOwner = this,
                    previewView = preview,
                    candidateFilter = candidateFilter,
                    targetFrames = targetFrames,
                    timeoutMs = timeoutMs,
                    useFaceDetector = useFaceDetector,
                    fullFrame = fullFrame,
                    fullEfe = fullEfe,
                    fullEfeModelKey = fullEfeModelKey,
                    profile = profile,
                    detectionIntervalFrames = detectionInterval,
                    intraOpThreads = intraOpThreads,
                ).use { benchmark ->
                    benchmark.runBlocking().format()
                }
                append(summary)
                setOperationFeedback(if (summary.contains("FAIL")) "实时基准未通过" else "实时基准完成", !summary.contains("FAIL"))
            } catch (error: Throwable) {
                append("live_benchmark_summary=FAIL")
                append("live_benchmark_error=${error.message}")
                setOperationFeedback("实时基准失败：${error.message}", false)
            }
        }.start()
    }

    private fun benchmarkPreviewView(): PreviewView {
        previewView?.let { return it }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return PreviewView(this)
        }
        val latch = CountDownLatch(1)
        val holder = arrayOfNulls<PreviewView>(1)
        runOnUiThread {
            holder[0] = PreviewView(this)
            latch.countDown()
        }
        if (!latch.await(5, TimeUnit.SECONDS)) {
            throw RuntimeException("Timed out creating benchmark preview view.")
        }
        return holder[0] ?: throw RuntimeException("Benchmark preview view was not created.")
    }

    private fun estimateFirstSmokeSample() {
        val profile = profileStore.load() ?: saveProfileFromFields() ?: run {
            setOperationFeedback("样本估计失败：设备参数无效", false)
            return
        }
        setOperationFeedback("样本估计运行", null)
        Thread {
            try {
                val bundle = MobileBundle(this)
                val sample = bundle.loadSmokeSamples().first()
                val model = bundle.materializeFullEfeModel("default")
                FullEfeOnnxRunner(model.file.absolutePath, height = model.height, width = model.width).use { runner ->
                    val point = GazePointEstimator(runner, profile, calibrationStore.load())
                        .estimate(sample.inputs.faceImg, sample.inputs.resizedCameraMatrix)
                    append("estimate_sample=${sample.id} px=(${point.calibratedPxX}, ${point.calibratedPxY})")
                    setOperationFeedback("样本估计完成", true)
                }
            } catch (error: Throwable) {
                append("estimate_error=${error.message}")
                setOperationFeedback("样本估计失败：${error.message}", false)
            }
        }.start()
    }

    private fun buildProfileFromFields(): DeviceProfile {
        return DeviceProfile.fromMeasuredExtrinsics(
            profileName = "android_device",
            screen = parseScreenSpec(),
            cameraIntrinsics = parseIntrinsics(),
            screenTopCenterMm = Vec3(
                parseFloat(topCenterX, "上边中心 X"),
                parseFloat(topCenterY, "上边中心 Y"),
                parseFloat(topCenterZ, "上边中心 Z"),
            ),
            screenRotationDeg = RotationDeg(
                parseFloat(pitch, "俯仰"),
                parseFloat(yaw, "偏航"),
                parseFloat(roll, "横滚"),
            ),
            baseDisplayRotation = currentSurfaceRotation(),
        )
    }

    private fun parseScreenSpecOrNull(): ScreenSpec? = runCatching { parseScreenSpec() }.getOrNull()

    private fun parseScreenSpec(): ScreenSpec {
        return ScreenSpec(
            widthMm = parsePositiveFloat(screenWidthMm, "屏幕宽度（毫米）"),
            heightMm = parsePositiveFloat(screenHeightMm, "屏幕高度（毫米）"),
            widthPx = parsePositiveInt(screenWidthPx, "屏幕宽度（像素）"),
            heightPx = parsePositiveInt(screenHeightPx, "屏幕高度（像素）"),
        )
    }

    private fun parseIntrinsics(): CameraIntrinsics {
        val imageW = parsePositiveInt(imageWidth, "图像宽度")
        val imageH = parsePositiveInt(imageHeight, "图像高度")
        val fxValue = parsePositiveFloat(fx, "fx")
        val fyValue = parsePositiveFloat(fy, "fy")
        val cxValue = parseFloat(cx, "cx")
        val cyValue = parseFloat(cy, "cy")
        require(cxValue in 0f..imageW.toFloat()) { "cx 必须位于图像宽度范围" }
        require(cyValue in 0f..imageH.toFloat()) { "cy 必须位于图像高度范围" }
        return CameraIntrinsics(
            cameraMatrix = floatArrayOf(fxValue, 0f, cxValue, 0f, fyValue, cyValue, 0f, 0f, 1f),
            distCoeffs = FloatArray(0),
            imageWidth = imageW,
            imageHeight = imageH,
            source = "manual_or_camera2_ui",
            reprojectionError = null,
        )
    }

    private fun setIntrinsicsState(intrinsics: CameraIntrinsics) {
        val k = intrinsics.cameraMatrix
        fx = k[0].toString()
        fy = k[4].toString()
        cx = k[2].toString()
        cy = k[5].toString()
        imageWidth = intrinsics.imageWidth.toString()
        imageHeight = intrinsics.imageHeight.toString()
    }

    @Suppress("DEPRECATION")
    private fun currentSurfaceRotation(): Int {
        return runCatching {
            val manager = getSystemService(WINDOW_SERVICE) as WindowManager
            manager.defaultDisplay.rotation
        }.getOrDefault(0)
    }

    private fun defaultScreenSpec(): ScreenSpec {
        val metrics = resources.displayMetrics
        val widthMm = metrics.widthPixels / (metrics.xdpi.coerceAtLeast(1f) / 25.4f)
        val heightMm = metrics.heightPixels / (metrics.ydpi.coerceAtLeast(1f) / 25.4f)
        return ScreenSpec(widthMm, heightMm, metrics.widthPixels, metrics.heightPixels)
    }

    private fun fallbackManualIntrinsics(): CameraIntrinsics {
        val metrics = resources.displayMetrics
        val focal = maxOf(metrics.widthPixels, metrics.heightPixels).toFloat()
        return CameraIntrinsics(
            cameraMatrix = floatArrayOf(
                focal, 0f, metrics.widthPixels / 2f,
                0f, focal, metrics.heightPixels / 2f,
                0f, 0f, 1f,
            ),
            distCoeffs = FloatArray(0),
            imageWidth = metrics.widthPixels,
            imageHeight = metrics.heightPixels,
            source = "manual_placeholder",
            reprojectionError = null,
        )
    }

    private fun parseFloat(value: String, label: String): Float {
        val parsed = value.trim().toFloatOrNull() ?: throw IllegalArgumentException("$label 必须是数")
        require(parsed.isFinite()) { "$label 必须是有限数" }
        return parsed
    }

    private fun parsePositiveFloat(value: String, label: String): Float {
        val parsed = parseFloat(value, label)
        require(parsed > 0f) { "$label 必须大于 0" }
        return parsed
    }

    private fun parseNonNegativeFloat(value: String, label: String): Float {
        val parsed = parseFloat(value, label)
        require(parsed >= 0f) { "$label must be >= 0" }
        return parsed
    }

    private fun parsePositiveInt(value: String, label: String): Int {
        val parsed = value.trim().toIntOrNull() ?: throw IllegalArgumentException("$label 必须是整数")
        require(parsed > 0) { "$label 必须大于 0" }
        return parsed
    }

    private fun append(message: String) {
        val cleanLines = message.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        cleanLines.forEach { Log.i(TAG, it) }
        runOnUiThread {
            logLines.addAll(cleanLines)
            while (logLines.size > MAX_LOG_LINES) logLines.removeAt(0)
        }
    }

    private fun displayDeveloperLogLine(raw: String): String {
        val line = raw.trim()
        val key = line.substringBefore("=", missingDelimiterValue = line)
        val value = line.substringAfter("=", missingDelimiterValue = "")
        return when (key) {
            "launch_screen" -> "打开页面：${launchScreenLabel(value)}"
            "run_preview" -> "运行预览：已打开"
            "defaults_filled" -> "默认参数已填"
            "care_action" -> "看护需求：$value"
            "keyboard_send" -> "注视输入已发送：$value"
            "run_blocked" -> "启动受限：$value"
            "developer_preview_permission" -> "相机预览需要授权"
            "developer_preview" -> when (value) {
                "REQUESTED" -> "相机预览启动"
                "STARTED" -> "相机预览已启动"
                else -> "相机预览：$value"
            }
            "developer_preview_error" -> "相机预览错误：$value"
            "Camera2 intrinsics unavailable" -> "系统相机参数不可用"
            "Camera2 intrinsics read: ${value}" -> "系统相机参数已读取：$value"
            "five_point_calibration" -> when (value) {
                "START" -> "五点校准已开始"
                "WAITING_FOR_LIVE_SAMPLE" -> "五点校准需要实时样本"
                "PASS" -> "五点校准已完成"
                else -> if (value.startsWith("FAIL")) "calibration failed ${value.removePrefix("FAIL").trim()}" else "calibration $value"
            }
            "five_point_calibration_point" -> "五点校准采集点：$value"
            "live_start" -> "实时跟踪启动"
            "live_smoke" -> if (value == "PASS") "实时链路检查通过" else "实时链路检查未通过"
            "live_gaze px" -> "实时注视点：$value"
            "live_error" -> "实时跟踪错误：$value"
            "profile_saved runtime_reference" -> "设备参数已保存：$value"
            "profile_save_failed" -> "设备参数保存失败：$value"
            "android_smoke" -> if (value == "FAIL") "模型检查未通过" else "模型检查：$value"
            "smoke_error" -> "模型检查错误：$value"
            "replay_smoke" -> if (value == "FAIL") "回放检查未通过" else "回放检查：$value"
            "replay_error" -> "回放检查错误：$value"
            "benchmark_summary" -> if (value == "FAIL") "性能测试未通过" else "性能测试：$value"
            "benchmark_error" -> "性能测试错误：$value"
            "live_benchmark_summary" -> if (value == "FAIL") "实时测试未通过" else "实时测试：$value"
            "live_benchmark_error" -> "实时测试错误：$value"
            "estimate_sample" -> "样本估计完成：$value"
            "estimate_error" -> "样本估计错误：$value"
            else -> when {
                line.startsWith("Camera2 intrinsics read:") -> line.replace("Camera2 intrinsics read:", "系统相机参数已读取：")
                line == "开始完整 EFE 自检" -> "开始完整模型检测"
                else -> line
            }
        }
    }

    private fun launchScreenLabel(value: String): String = when (value.trim()) {
        "home", "main" -> "主页"
        "screen", "screen_info", "screen-info" -> "屏幕信息"
        "intrinsics", "camera", "camera_intrinsics" -> "相机内参"
        "extrinsics", "profile", "camera_extrinsics" -> "相机外参"
        "calibration", "calibrate" -> "五点校准"
        "run", "workspace" -> "眼动跟踪"
        "keyboard", "input" -> "注视输入"
        "care", "nursing" -> "看护助手"
        "developer", "dev" -> "开发者中心"
        else -> value.ifBlank { "未知页面" }
    }

    private fun modelDisplayName(name: String): String = when {
        name.contains("int8", ignoreCase = true) -> "完整注视模型（8 位整数模型）"
        name.contains("fp32", ignoreCase = true) -> "完整注视模型（32 位浮点模型）"
        name.isBlank() -> "未读取"
        else -> "完整注视模型"
    }

    private fun runtimeModelDisplayName(fallbackModel: String): String {
        val runtimeModel = runCatching { MobileBundle(this).fullEfeModelName("int8") }.getOrNull().orEmpty()
        return modelDisplayName(runtimeModel.ifBlank { fallbackModel })
    }

    private fun copyDeveloperLogs() {
        val text = logLines.takeLast(MAX_LOG_LINES).joinToString("\n")
        if (text.isBlank()) {
            append("没有可复制的日志")
            setOperationFeedback("没有可复制的日志", false)
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("raw2gaze 日志", text))
        append("日志已复制到剪贴")
        setOperationFeedback("日志已复制到剪贴", true)
    }

    private fun clearDeveloperLogs() {
        runOnUiThread {
            logLines.clear()
            logLines.add("日志已清空")
        }
        setOperationFeedback("日志已清空", true)
    }

    private enum class AppScreen {
        Home,
        ScreenInfo,
        Intrinsics,
        Extrinsics,
        Calibration,
        Run,
        Keyboard,
        Care,
        Developer,
    }

    private companion object {
        const val TAG = "Raw2Gaze"
        const val REQUEST_CAMERA_INTRINSICS = 10
        const val REQUEST_CAMERA_LIVE = 11
        const val REQUEST_CAMERA_CALIBRATION = 12
        const val REQUEST_CAMERA_PREVIEW = 13
        const val MAX_LOG_LINES = 240
        const val DWELL_TIME_MS = 800L
        const val UI_PREFS = "raw2gaze_ui"
        const val PREF_DARK_THEME = "dark_theme"
        const val PREF_KEYBOARD_MODE = "keyboard_mode"
        const val PREF_KEYBOARD_PHRASE_MODE = "keyboard_phrase_mode"
    }
}
