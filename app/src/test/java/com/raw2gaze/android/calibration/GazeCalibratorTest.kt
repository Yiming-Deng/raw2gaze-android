package com.raw2gaze.android.calibration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GazeCalibratorTest {
    @Test
    fun affineRidgeRecoversSimpleMapping() {
        val observations = listOf(
            CalibrationObservation(0f, 0f, 10f, 20f),
            CalibrationObservation(1f, 0f, 12f, 20f),
            CalibrationObservation(0f, 1f, 10f, 23f),
            CalibrationObservation(1f, 1f, 12f, 23f),
            CalibrationObservation(2f, 1f, 14f, 23f),
        )

        val model = GazeCalibrator.fitAffineRidge(observations, lambda = 0f)
        val point = model.apply(1.5f, 2f)

        assertEquals(13.0, point.first.toDouble(), 1e-4)
        assertEquals(26.0, point.second.toDouble(), 1e-4)
    }

    @Test
    fun medianObservationAggregatesRawPoints() {
        val observation = GazeCalibrator.medianObservation(
            rawPoints = listOf(1f to 10f, 100f to 12f, 3f to 14f),
            targetX = 200f,
            targetY = 300f,
        )

        assertEquals(3.0, observation.rawPogX.toDouble(), 1e-4)
        assertEquals(12.0, observation.rawPogY.toDouble(), 1e-4)
        assertEquals(200.0, observation.targetX.toDouble(), 1e-4)
        assertEquals(300.0, observation.targetY.toDouble(), 1e-4)
    }

    @Test
    fun affineRidgeRejectsNearlyDegenerateSamples() {
        val observations = listOf(
            CalibrationObservation(10f, 20f, 0f, 0f),
            CalibrationObservation(10.001f, 20f, 100f, 0f),
            CalibrationObservation(10f, 20.001f, 100f, 100f),
            CalibrationObservation(10.001f, 20.001f, 0f, 100f),
            CalibrationObservation(10.0005f, 20.0005f, 50f, 50f),
        )

        val error = assertThrows(IllegalArgumentException::class.java) {
            GazeCalibrator.fitAffineRidge(observations)
        }

        assertEquals("校准样本变化不足", error.message)
    }

    @Test
    fun collapsedCalibrationModelIsNotUsable() {
        val model = CalibrationModel(
            coeffX = floatArrayOf(3.4e-8f, 3.0e-8f, 0f),
            coeffY = floatArrayOf(0.24f, 0.22f, 0f),
            targetSpace = CalibrationModel.TARGET_SPACE_UI_MM,
        )

        assertFalse(model.isUsable())
    }
}
