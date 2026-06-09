package com.raw2gaze.android.geometry

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class GeometryMathTest {
    @Test
    fun topCenterToTopLeftUsesFullRotationColumn() {
        val position = Vec3(10f, 20f, 600f)
        val rotation = RotationDeg(pitch = 0f, yaw = 30f, roll = 0f)
        val width = 200f

        val topLeft = GeometryMath.topCenterToTopLeft(position, rotation, width)
        val yaw = Math.toRadians(30.0)
        val dx = -width / 2f

        assertEquals((10f + cos(yaw).toFloat() * dx).toDouble(), topLeft.x.toDouble(), 1e-4)
        assertEquals(20.0, topLeft.y.toDouble(), 1e-4)
        assertEquals((600f - sin(yaw).toFloat() * dx).toDouble(), topLeft.z.toDouble(), 1e-4)
    }

    @Test
    fun rigidInverseMultipliesBackToIdentity() {
        val transform = GeometryMath.buildScreenToCameraTransform(
            positionMm = Vec3(10f, -5f, 600f),
            rotationDeg = RotationDeg(pitch = 5f, yaw = -8f, roll = 2f),
        )
        val inverse = GeometryMath.invertRigid4x4(transform)
        val product = mat4Mul(transform, inverse)
        assertArrayEquals(
            floatArrayOf(
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                0f, 0f, 0f, 1f,
            ),
            product,
            1e-3f,
        )
    }

    private fun mat4Mul(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(16)
        for (row in 0 until 4) {
            for (col in 0 until 4) {
                var value = 0f
                for (k in 0 until 4) {
                    value += a[row * 4 + k] * b[k * 4 + col]
                }
                out[row * 4 + col] = value
            }
        }
        return out
    }
}
