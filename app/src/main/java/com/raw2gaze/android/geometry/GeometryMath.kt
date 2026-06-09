package com.raw2gaze.android.geometry

import kotlin.math.cos
import kotlin.math.sin

data class Vec3(val x: Float, val y: Float, val z: Float)
data class RotationDeg(val pitch: Float, val yaw: Float, val roll: Float)
data class ScreenRuntimeTransforms(
    val screenTransformation: FloatArray,
    val invScreenTransformation: FloatArray,
)

object GeometryMath {
    fun buildScreenToCameraTransform(positionMm: Vec3, rotationDeg: RotationDeg): FloatArray {
        val pitch = Math.toRadians(rotationDeg.pitch.toDouble())
        val yaw = Math.toRadians(rotationDeg.yaw.toDouble())
        val roll = Math.toRadians(rotationDeg.roll.toDouble())
        val rx = floatArrayOf(
            1f, 0f, 0f,
            0f, cos(pitch).toFloat(), (-sin(pitch)).toFloat(),
            0f, sin(pitch).toFloat(), cos(pitch).toFloat(),
        )
        val ry = floatArrayOf(
            cos(yaw).toFloat(), 0f, sin(yaw).toFloat(),
            0f, 1f, 0f,
            (-sin(yaw)).toFloat(), 0f, cos(yaw).toFloat(),
        )
        val rz = floatArrayOf(
            cos(roll).toFloat(), (-sin(roll)).toFloat(), 0f,
            sin(roll).toFloat(), cos(roll).toFloat(), 0f,
            0f, 0f, 1f,
        )
        val r = mat3Mul(rz, mat3Mul(ry, rx))
        return floatArrayOf(
            r[0], r[1], r[2], positionMm.x,
            r[3], r[4], r[5], positionMm.y,
            r[6], r[7], r[8], positionMm.z,
            0f, 0f, 0f, 1f,
        )
    }

    fun topCenterToTopLeft(positionTopCenterMm: Vec3, rotationDeg: RotationDeg, screenWidthMm: Float): Vec3 {
        val transform = buildScreenToCameraTransform(positionTopCenterMm, rotationDeg)
        val dx = -screenWidthMm / 2f
        return Vec3(
            x = positionTopCenterMm.x + transform[0] * dx,
            y = positionTopCenterMm.y + transform[4] * dx,
            z = positionTopCenterMm.z + transform[8] * dx,
        )
    }

    fun buildRuntimeScreenTransforms(
        positionTopCenterMm: Vec3,
        rotationDeg: RotationDeg,
        screenWidthMm: Float,
    ): ScreenRuntimeTransforms {
        val positionTopLeftMm = topCenterToTopLeft(positionTopCenterMm, rotationDeg, screenWidthMm)
        val screenTransformation = buildScreenToCameraTransform(positionTopLeftMm, rotationDeg)
        return ScreenRuntimeTransforms(
            screenTransformation = screenTransformation,
            invScreenTransformation = invertRigid4x4(screenTransformation),
        )
    }

    fun invertRigid4x4(m: FloatArray): FloatArray {
        val rT = floatArrayOf(
            m[0], m[4], m[8],
            m[1], m[5], m[9],
            m[2], m[6], m[10],
        )
        val t = floatArrayOf(m[3], m[7], m[11])
        val invT = floatArrayOf(
            -(rT[0] * t[0] + rT[1] * t[1] + rT[2] * t[2]),
            -(rT[3] * t[0] + rT[4] * t[1] + rT[5] * t[2]),
            -(rT[6] * t[0] + rT[7] * t[1] + rT[8] * t[2]),
        )
        return floatArrayOf(
            rT[0], rT[1], rT[2], invT[0],
            rT[3], rT[4], rT[5], invT[1],
            rT[6], rT[7], rT[8], invT[2],
            0f, 0f, 0f, 1f,
        )
    }

    fun mat4Mul(a: FloatArray, b: FloatArray): FloatArray {
        require(a.size == 16) { "Left matrix must be row-major 4x4." }
        require(b.size == 16) { "Right matrix must be row-major 4x4." }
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

    fun mapPoint2d(m: FloatArray, x: Float, y: Float): Pair<Float, Float> {
        require(m.size == 16) { "Matrix must be row-major 4x4." }
        return (m[0] * x + m[1] * y + m[3]) to (m[4] * x + m[5] * y + m[7])
    }

    private fun mat3Mul(a: FloatArray, b: FloatArray): FloatArray {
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
