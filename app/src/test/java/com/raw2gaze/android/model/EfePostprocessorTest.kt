package com.raw2gaze.android.model

import com.raw2gaze.android.calibration.CalibrationModel
import com.raw2gaze.android.geometry.CanonicalGazeGeometry
import com.raw2gaze.android.geometry.RotationDeg
import com.raw2gaze.android.geometry.Vec3
import com.raw2gaze.android.profile.CameraIntrinsics
import com.raw2gaze.android.profile.DeviceProfile
import com.raw2gaze.android.profile.ScreenSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class EfePostprocessorTest {
    private val screen = ScreenSpec(
        widthMm = 300f,
        heightMm = 200f,
        widthPx = 1200,
        heightPx = 800,
    )

    @Test
    fun mapsModelMillimetersToUiMillimetersAndPixelsLikeGazeUi() {
        val result = EfePostprocessor(screen).process(floatArrayOf(210f, 50f, 0f))

        assertEquals(210f, result.modelScreenMmX, 0.001f)
        assertEquals(50f, result.modelScreenMmY, 0.001f)
        assertEquals(60f, result.uiMmX, 0.001f)
        assertEquals(50f, result.uiMmY, 0.001f)
        assertEquals(840f, result.rawPxX, 0.001f)
        assertEquals(200f, result.rawPxY, 0.001f)
        assertEquals(840f, result.calibratedPxX, 0.001f)
        assertEquals(200f, result.calibratedPxY, 0.001f)
    }

    @Test
    fun appliesNewCalibrationInUiMillimeterSpace() {
        val calibration = CalibrationModel(
            coeffX = floatArrayOf(1f, 0f, 10f),
            coeffY = floatArrayOf(0f, 1f, 5f),
            targetSpace = CalibrationModel.TARGET_SPACE_UI_MM,
        )

        val result = EfePostprocessor(screen, calibration).process(floatArrayOf(210f, 50f))

        assertEquals(880f, result.calibratedPxX, 0.001f)
        assertEquals(220f, result.calibratedPxY, 0.001f)
    }

    @Test
    fun keepsLegacyPixelCalibrationCompatible() {
        val calibration = CalibrationModel(
            coeffX = floatArrayOf(4f, 0f, 0f),
            coeffY = floatArrayOf(0f, 4f, 0f),
            targetSpace = CalibrationModel.TARGET_SPACE_SCREEN_PX,
        )

        val result = EfePostprocessor(screen, calibration).process(floatArrayOf(210f, 50f))

        assertEquals(840f, result.calibratedPxX, 0.001f)
        assertEquals(200f, result.calibratedPxY, 0.001f)
    }

    @Test
    fun replacesInvalidModelOutputWithZero() {
        val result = EfePostprocessor(screen).process(floatArrayOf(Float.NaN, Float.POSITIVE_INFINITY))

        assertEquals(0f, result.modelScreenMmX, 0.001f)
        assertEquals(0f, result.modelScreenMmY, 0.001f)
        assertEquals(0f, result.rawPxX, 0.001f)
        assertEquals(0f, result.rawPxY, 0.001f)
    }

    @Test
    fun keepsRuntimeOutputInSavedScreenSpace() {
        val profile = DeviceProfile.fromMeasuredExtrinsics(
            profileName = "portrait",
            screen = ScreenSpec(widthMm = 200f, heightMm = 300f, widthPx = 800, heightPx = 1200),
            cameraIntrinsics = CameraIntrinsics(
                cameraMatrix = floatArrayOf(1000f, 0f, 320f, 0f, 1000f, 240f, 0f, 0f, 1f),
                distCoeffs = FloatArray(0),
                imageWidth = 640,
                imageHeight = 480,
                source = "test",
            ),
            screenTopCenterMm = Vec3(0f, 0f, 600f),
            screenRotationDeg = RotationDeg(0f, 0f, 0f),
        )
        val runtime = CanonicalGazeGeometry.runtime(profile, displaySurfaceRotation = 0)

        val result = EfePostprocessor(runtime.modelScreen, runtimeGeometry = runtime).process(floatArrayOf(100f, 50f))

        assertEquals(100f, result.modelScreenMmX, 0.001f)
        assertEquals(50f, result.modelScreenMmY, 0.001f)
        assertEquals(0f, result.uiMmX, 0.001f)
        assertEquals(50f, result.uiMmY, 0.001f)
        assertEquals(400f, result.rawPxX, 0.001f)
        assertEquals(200f, result.rawPxY, 0.001f)
    }
}
