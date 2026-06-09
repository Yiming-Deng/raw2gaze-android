package com.raw2gaze.android.geometry

import com.raw2gaze.android.profile.CameraIntrinsics

object CameraMatrixMath {
    fun resizedCameraMatrix(
        intrinsics: CameraIntrinsics,
        targetWidth: Int = 640,
        targetHeight: Int = 480,
    ): FloatArray {
        val sx = targetWidth.toFloat() / intrinsics.imageWidth.coerceAtLeast(1)
        val sy = targetHeight.toFloat() / intrinsics.imageHeight.coerceAtLeast(1)
        val k = intrinsics.cameraMatrix
        require(k.size == 9) { "cameraMatrix must be row-major 3x3." }
        return floatArrayOf(
            k[0] * sx, k[1] * sx, k[2] * sx,
            k[3] * sy, k[4] * sy, k[5] * sy,
            k[6], k[7], k[8],
        )
    }

    fun rotatedResizedCameraMatrix(
        intrinsics: CameraIntrinsics,
        clockwiseDegrees: Int,
        targetWidth: Int,
        targetHeight: Int,
    ): FloatArray {
        val sourceWidth = intrinsics.imageWidth.coerceAtLeast(1).toFloat()
        val sourceHeight = intrinsics.imageHeight.coerceAtLeast(1).toFloat()
        val normalizedDegrees = ((clockwiseDegrees % 360) + 360) % 360
        val rotation = when (normalizedDegrees) {
            0 -> floatArrayOf(
                1f, 0f, 0f,
                0f, 1f, 0f,
                0f, 0f, 1f,
            )
            90 -> floatArrayOf(
                0f, -1f, sourceHeight,
                1f, 0f, 0f,
                0f, 0f, 1f,
            )
            180 -> floatArrayOf(
                -1f, 0f, sourceWidth,
                0f, -1f, sourceHeight,
                0f, 0f, 1f,
            )
            270 -> floatArrayOf(
                0f, 1f, 0f,
                -1f, 0f, sourceWidth,
                0f, 0f, 1f,
            )
            else -> throw IllegalArgumentException("Camera matrix rotation must be 0, 90, 180, or 270 degrees.")
        }
        val rotatedWidth = if (normalizedDegrees == 90 || normalizedDegrees == 270) sourceHeight else sourceWidth
        val rotatedHeight = if (normalizedDegrees == 90 || normalizedDegrees == 270) sourceWidth else sourceHeight
        val resize = floatArrayOf(
            targetWidth / rotatedWidth, 0f, 0f,
            0f, targetHeight / rotatedHeight, 0f,
            0f, 0f, 1f,
        )
        return mat3Mul(mat3Mul(resize, rotation), intrinsics.cameraMatrix)
    }

    private fun mat3Mul(a: FloatArray, b: FloatArray): FloatArray {
        require(a.size == 9) { "Left matrix must be row-major 3x3." }
        require(b.size == 9) { "Right matrix must be row-major 3x3." }
        val out = FloatArray(9)
        for (row in 0 until 3) {
            for (col in 0 until 3) {
                var value = 0f
                for (k in 0 until 3) {
                    value += a[row * 3 + k] * b[k * 3 + col]
                }
                out[row * 3 + col] = value
            }
        }
        return out
    }
}
