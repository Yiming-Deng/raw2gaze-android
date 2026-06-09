package com.raw2gaze.android.geometry

import com.raw2gaze.android.profile.CameraIntrinsics
import com.raw2gaze.android.profile.DeviceProfile
import com.raw2gaze.android.profile.ScreenSpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class CanonicalGazeGeometryTest {
    @Test
    fun portraitBaseKeepsSavedScreenAndExtrinsicsWithLandscapeModelInputRotation() {
        val profile = portraitProfile()
        val runtime = CanonicalGazeGeometry.runtime(profile, displaySurfaceRotation = 0)

        assertEquals(200f, runtime.modelScreen.widthMm, 0.001f)
        assertEquals(300f, runtime.modelScreen.heightMm, 0.001f)
        assertEquals(800, runtime.modelScreen.widthPx)
        assertEquals(1200, runtime.modelScreen.heightPx)
        assertEquals(200f, runtime.displayScreen.widthMm, 0.001f)
        assertEquals(300f, runtime.displayScreen.heightMm, 0.001f)
        assertEquals(1, runtime.modelSurfaceRotation)
        assertArrayEquals(profile.cameraExtrinsics.screenTransformation, runtime.modelScreenTransformation, 0.001f)
    }

    @Test
    fun mapModelPointDoesNotAdaptToDisplayRotation() {
        val runtime = CanonicalGazeGeometry.runtime(portraitProfile(), displaySurfaceRotation = 0)
        val displayPoint = CanonicalGazeGeometry.mapModelMmToDisplayMm(runtime, modelX = 100f, modelY = 50f)

        assertEquals(100f, displayPoint.first, 0.001f)
        assertEquals(50f, displayPoint.second, 0.001f)
    }

    @Test
    fun landscapeBaseKeepsModelTransformIdentity() {
        val profile = landscapeProfile()
        val runtime = CanonicalGazeGeometry.runtime(profile, displaySurfaceRotation = 0)

        assertEquals(profile.screen.widthMm, runtime.modelScreen.widthMm, 0.001f)
        assertEquals(profile.screen.heightMm, runtime.modelScreen.heightMm, 0.001f)
        assertArrayEquals(profile.cameraExtrinsics.screenTransformation, runtime.modelScreenTransformation, 0.001f)
        assertEquals(0, runtime.modelSurfaceRotation)
    }

    private fun portraitProfile(): DeviceProfile {
        return DeviceProfile.fromMeasuredExtrinsics(
            profileName = "portrait",
            screen = ScreenSpec(widthMm = 200f, heightMm = 300f, widthPx = 800, heightPx = 1200),
            cameraIntrinsics = intrinsics(),
            screenTopCenterMm = Vec3(0f, 0f, 600f),
            screenRotationDeg = RotationDeg(0f, 0f, 0f),
            baseDisplayRotation = 0,
        )
    }

    private fun landscapeProfile(): DeviceProfile {
        return DeviceProfile.fromMeasuredExtrinsics(
            profileName = "landscape",
            screen = ScreenSpec(widthMm = 300f, heightMm = 200f, widthPx = 1200, heightPx = 800),
            cameraIntrinsics = intrinsics(),
            screenTopCenterMm = Vec3(0f, 0f, 600f),
            screenRotationDeg = RotationDeg(0f, 0f, 0f),
            baseDisplayRotation = 0,
        )
    }

    private fun intrinsics(): CameraIntrinsics {
        return CameraIntrinsics(
            cameraMatrix = floatArrayOf(1000f, 0f, 320f, 0f, 1000f, 240f, 0f, 0f, 1f),
            distCoeffs = FloatArray(0),
            imageWidth = 640,
            imageHeight = 480,
            source = "test",
        )
    }
}
