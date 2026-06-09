package com.raw2gaze.android.geometry

import com.raw2gaze.android.profile.CameraIntrinsics
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class CameraMatrixMathTest {
    @Test
    fun rotatesCameraMatrixClockwiseBeforeResize() {
        val intrinsics = CameraIntrinsics(
            cameraMatrix = floatArrayOf(
                100f, 0f, 320f,
                0f, 100f, 240f,
                0f, 0f, 1f,
            ),
            distCoeffs = FloatArray(0),
            imageWidth = 640,
            imageHeight = 480,
            source = "test",
        )

        val rotated = CameraMatrixMath.rotatedResizedCameraMatrix(
            intrinsics = intrinsics,
            clockwiseDegrees = 90,
            targetWidth = 640,
            targetHeight = 480,
        )

        assertArrayEquals(
            floatArrayOf(
                0f, -133.33333f, 320f,
                75f, 0f, 240f,
                0f, 0f, 1f,
            ),
            rotated,
            0.001f,
        )
    }
}
