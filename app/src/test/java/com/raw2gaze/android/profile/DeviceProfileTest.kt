package com.raw2gaze.android.profile

import com.raw2gaze.android.geometry.RotationDeg
import com.raw2gaze.android.geometry.Vec3
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceProfileTest {
    @Test
    fun measuredExtrinsicsBuildRuntimeTopLeftTransform() {
        val profile = sampleProfile()
        assertEquals("screen_top_center", profile.cameraExtrinsics.referencePoint)
        assertEquals("screen_top_left", profile.cameraExtrinsics.runtimeReferencePoint)
        assertEquals(-150.0, profile.cameraExtrinsics.screenTransformation[3].toDouble(), 1e-4)
        assertEquals(0.0, profile.cameraExtrinsics.screenTransformation[7].toDouble(), 1e-4)
        assertEquals(600.0, profile.cameraExtrinsics.screenTransformation[11].toDouble(), 1e-4)
    }

    @Test
    fun jsonRoundTripPreservesProfile() {
        val profile = sampleProfile()
        val roundTrip = DeviceProfile.fromJson(profile.toJson())

        assertEquals(profile.profileName, roundTrip.profileName)
        assertEquals(profile.screen.widthMm, roundTrip.screen.widthMm, 1e-4f)
        assertEquals(profile.baseDisplayRotation, roundTrip.baseDisplayRotation)
        assertArrayEquals(profile.cameraIntrinsics.cameraMatrix, roundTrip.cameraIntrinsics.cameraMatrix, 1e-4f)
        assertArrayEquals(profile.cameraExtrinsics.screenTransformation, roundTrip.cameraExtrinsics.screenTransformation, 1e-4f)
    }

    private fun sampleProfile(): DeviceProfile {
        return DeviceProfile.fromMeasuredExtrinsics(
            profileName = "test",
            screen = ScreenSpec(widthMm = 300f, heightMm = 180f, widthPx = 2400, heightPx = 1080),
            cameraIntrinsics = CameraIntrinsics(
                cameraMatrix = floatArrayOf(
                    1000f, 0f, 320f,
                    0f, 1000f, 240f,
                    0f, 0f, 1f,
                ),
                distCoeffs = FloatArray(0),
                imageWidth = 640,
                imageHeight = 480,
                source = "test",
            ),
            screenTopCenterMm = Vec3(0f, 0f, 600f),
            screenRotationDeg = RotationDeg(pitch = 0f, yaw = 0f, roll = 0f),
            baseDisplayRotation = 1,
        )
    }
}
