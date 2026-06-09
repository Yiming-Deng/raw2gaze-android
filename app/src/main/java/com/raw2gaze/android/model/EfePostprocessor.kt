package com.raw2gaze.android.model

import com.raw2gaze.android.calibration.CalibrationModel
import com.raw2gaze.android.geometry.CanonicalGazeGeometry
import com.raw2gaze.android.geometry.RuntimeGazeGeometry
import com.raw2gaze.android.profile.ScreenSpec
import kotlin.math.roundToInt

data class EfePostprocessResult(
    val modelScreenMmX: Float,
    val modelScreenMmY: Float,
    val uiMmX: Float,
    val uiMmY: Float,
    val rawPxX: Float,
    val rawPxY: Float,
    val calibratedPxX: Float,
    val calibratedPxY: Float,
    val screenPointMode: String,
)

class EfePostprocessor(
    private val modelScreen: ScreenSpec,
    private val calibrationModel: CalibrationModel? = null,
    private val screenPointMode: String = SCREEN_POINT_NORMAL,
    private val runtimeGeometry: RuntimeGazeGeometry? = null,
) {
    private val displayScreen: ScreenSpec = runtimeGeometry?.displayScreen ?: modelScreen

    fun process(predPogScreen: FloatArray): EfePostprocessResult {
        val rawModelX = predPogScreen.getOrNull(0).cleanFinite()
        val rawModelY = predPogScreen.getOrNull(1).cleanFinite()
        val modelX = if (screenPointMode == SCREEN_POINT_MIRROR_X) {
            modelScreen.widthMm - rawModelX
        } else {
            rawModelX
        }
        val modelY = rawModelY
        val displayMm = runtimeGeometry?.let {
            CanonicalGazeGeometry.mapModelMmToDisplayMm(it, modelX, modelY)
        } ?: (modelX to modelY)
        val displayX = displayMm.first.coerceIn(0f, displayScreen.widthMm)
        val displayY = displayMm.second.coerceIn(0f, displayScreen.heightMm)
        val uiX = displayX - displayScreen.widthMm / 2f
        val uiY = displayY
        val rawPxX = displayMmToPxX(displayX)
        val rawPxY = displayMmToPxY(displayY)

        val calibratedPx = when (calibrationModel?.targetSpace) {
            CalibrationModel.TARGET_SPACE_UI_MM -> {
                val calibratedUi = calibrationModel.apply(uiX, uiY)
                uiMmToPx(calibratedUi.first, calibratedUi.second)
            }
            CalibrationModel.TARGET_SPACE_SCREEN_PX -> {
                calibrationModel.apply(modelX, modelY)
            }
            else -> {
                rawPxX to rawPxY
            }
        }

        return EfePostprocessResult(
            modelScreenMmX = modelX,
            modelScreenMmY = modelY,
            uiMmX = uiX,
            uiMmY = uiY,
            rawPxX = rawPxX,
            rawPxY = rawPxY,
            calibratedPxX = calibratedPx.first.coerceIn(0f, displayScreen.widthPx.toFloat()),
            calibratedPxY = calibratedPx.second.coerceIn(0f, displayScreen.heightPx.toFloat()),
            screenPointMode = screenPointMode,
        )
    }

    private fun displayMmToPxX(xMm: Float): Float =
        (xMm * displayScreen.pxPerMm[0]).roundToInt().toFloat().coerceIn(0f, displayScreen.widthPx.toFloat())

    private fun displayMmToPxY(yMm: Float): Float =
        (yMm * displayScreen.pxPerMm[1]).roundToInt().toFloat().coerceIn(0f, displayScreen.heightPx.toFloat())

    private fun uiMmToPx(xMm: Float, yMm: Float): Pair<Float, Float> {
        val x = ((displayScreen.widthMm / 2f + xMm) / displayScreen.widthMm * displayScreen.widthPx).roundToInt().toFloat()
        val y = (yMm / displayScreen.heightMm * displayScreen.heightPx).roundToInt().toFloat()
        return x to y
    }

    private fun Float?.cleanFinite(): Float =
        if (this != null && isFinite()) this else 0f

    companion object {
        const val SCREEN_POINT_NORMAL = "normal"
        const val SCREEN_POINT_MIRROR_X = "mirror_x"
    }
}
