package com.raw2gaze.android.calibration

class CalibrationSession(
    val widthPx: Int,
    val heightPx: Int,
    private val widthMm: Float? = null,
    private val heightMm: Float? = null,
    private val discardFirstFrames: Int = 10,
    private val targetSpace: String = CalibrationModel.TARGET_SPACE_SCREEN_PX,
    targetMode: TargetMode = TargetMode.NINE_POINT,
) {
    enum class TargetMode {
        FIVE_POINT,
        NINE_POINT,
    }

    val targets: List<Pair<Float, Float>> = when (targetMode) {
        TargetMode.FIVE_POINT -> GazeCalibrator.defaultFivePointTargets(widthPx, heightPx)
        TargetMode.NINE_POINT -> GazeCalibrator.defaultNinePointTargets(widthPx, heightPx)
    }
    private val collected = mutableListOf<CalibrationObservation>()
    private val currentRaw = mutableListOf<Pair<Float, Float>>()
    private var currentTargetIndex = 0

    fun currentTarget(): Pair<Float, Float>? = targets.getOrNull(currentTargetIndex)
    fun currentIndex(): Int = currentTargetIndex
    fun collectedCount(): Int = collected.size
    fun currentRawCount(): Int = currentRaw.size

    fun addRawPoint(frameIndexAtTarget: Int, rawPogX: Float, rawPogY: Float) {
        if (frameIndexAtTarget >= discardFirstFrames) {
            currentRaw += rawPogX to rawPogY
        }
    }

    fun finishCurrentTarget() {
        val target = currentTarget() ?: return
        require(currentRaw.isNotEmpty()) { "No accepted raw gaze points for current target." }
        val points = if (targetSpace == CalibrationModel.TARGET_SPACE_UI_MM) {
            currentRaw
        } else {
            currentRaw
        }
        val targetForFit = if (targetSpace == CalibrationModel.TARGET_SPACE_UI_MM) {
            targetPxToUiMm(target.first, target.second)
        } else {
            target
        }
        collected += GazeCalibrator.medianObservation(points, targetForFit.first, targetForFit.second)
        currentRaw.clear()
        currentTargetIndex += 1
    }

    fun isComplete(): Boolean = currentTargetIndex >= targets.size

    fun fit(lambda: Float = 1e-3f): CalibrationModel {
        require(isComplete()) { "Calibration targets are not complete." }
        return GazeCalibrator.fitAffineRidge(collected, lambda, targetSpace)
    }

    private fun targetPxToUiMm(xPx: Float, yPx: Float): Pair<Float, Float> {
        val screenWidthMm = requireNotNull(widthMm) { "Screen width in millimeters is required for UI millimeter calibration." }
        val screenHeightMm = requireNotNull(heightMm) { "Screen height in millimeters is required for UI millimeter calibration." }
        val xMm = xPx / widthPx.coerceAtLeast(1) * screenWidthMm - screenWidthMm / 2f
        val yMm = yPx / heightPx.coerceAtLeast(1) * screenHeightMm
        return xMm to yMm
    }
}
