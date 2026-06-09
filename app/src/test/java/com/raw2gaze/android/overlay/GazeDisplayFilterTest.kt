package com.raw2gaze.android.overlay

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GazeDisplayFilterTest {
    @Test
    fun clampsDisplayPointToScreenBounds() {
        val filter = GazeDisplayFilter()

        val point = filter.update(
            rawX = -42f,
            rawY = 2600f,
            rayValid = true,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
        )

        assertTrue(point.valid)
        assertTrue(point.constrained)
        assertEquals(0.0, point.xPx.toDouble(), 1e-4)
        assertEquals(2400.0, point.yPx.toDouble(), 1e-4)
    }

    @Test
    fun smoothsLargeJumpWithoutOvershoot() {
        val filter = GazeDisplayFilter()
        filter.update(100f, 100f, rayValid = true, screenWidthPx = 1000, screenHeightPx = 1000)

        val point = filter.update(900f, 900f, rayValid = true, screenWidthPx = 1000, screenHeightPx = 1000)

        assertTrue(point.xPx > 100f)
        assertTrue(point.yPx > 100f)
        assertTrue(point.xPx < 900f)
        assertTrue(point.yPx < 900f)
    }

    @Test
    fun suppressesSmallStationaryJitter() {
        val filter = GazeDisplayFilter()
        val first = filter.update(320f, 480f, rayValid = true, screenWidthPx = 1080, screenHeightPx = 2400)
        val jittered = filter.update(320.7f, 479.4f, rayValid = true, screenWidthPx = 1080, screenHeightPx = 2400)

        val rawDelta = hypot(0.7, -0.6)
        val displayedDelta = hypot(
            (jittered.xPx - first.xPx).toDouble(),
            (jittered.yPx - first.yPx).toDouble(),
        )

        assertTrue(displayedDelta < rawDelta * 0.2)
    }

    @Test
    fun shortInvalidMeasurementHoldsLastDisplayPoint() {
        val filter = GazeDisplayFilter()
        filter.update(100f, 100f, rayValid = true, screenWidthPx = 1000, screenHeightPx = 1000)

        val invalid = filter.update(Float.NaN, 200f, rayValid = true, screenWidthPx = 1000, screenHeightPx = 1000)
        val nextValid = filter.update(600f, 600f, rayValid = true, screenWidthPx = 1000, screenHeightPx = 1000)

        assertTrue(invalid.valid)
        assertEquals(100.0, invalid.xPx.toDouble(), 1e-4)
        assertEquals(100.0, invalid.yPx.toDouble(), 1e-4)
        assertTrue(nextValid.xPx > 100f)
        assertTrue(nextValid.xPx < 600f)
        assertTrue(nextValid.yPx > 100f)
        assertTrue(nextValid.yPx < 600f)
    }

    @Test
    fun repeatedInvalidMeasurementsEventuallyResetFilter() {
        val filter = GazeDisplayFilter()
        filter.update(100f, 100f, rayValid = true, screenWidthPx = 1000, screenHeightPx = 1000)

        var point = filter.update(Float.NaN, 200f, rayValid = true, screenWidthPx = 1000, screenHeightPx = 1000)
        repeat(10) {
            point = filter.update(Float.NaN, 200f, rayValid = true, screenWidthPx = 1000, screenHeightPx = 1000)
        }

        assertFalse(point.valid)
    }
}
