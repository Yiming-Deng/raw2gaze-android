package com.raw2gaze.android.calibration

data class CalibrationObservation(
    val rawPogX: Float,
    val rawPogY: Float,
    val targetX: Float,
    val targetY: Float,
)

data class CalibrationModel(
    val coeffX: FloatArray,
    val coeffY: FloatArray,
    val targetSpace: String = TARGET_SPACE_SCREEN_PX,
) {
    fun apply(rawPogX: Float, rawPogY: Float): Pair<Float, Float> {
        val x = coeffX[0] * rawPogX + coeffX[1] * rawPogY + coeffX[2]
        val y = coeffY[0] * rawPogX + coeffY[1] * rawPogY + coeffY[2]
        return x to y
    }

    fun isUsable(): Boolean {
        if (coeffX.size != 3 || coeffY.size != 3) return false
        if ((coeffX.asSequence() + coeffY.asSequence()).any { !it.isFinite() }) return false
        if (targetSpace != TARGET_SPACE_SCREEN_PX && targetSpace != TARGET_SPACE_UI_MM) return false
        val xGain = kotlin.math.hypot(coeffX[0].toDouble(), coeffX[1].toDouble()).toFloat()
        val yGain = kotlin.math.hypot(coeffY[0].toDouble(), coeffY[1].toDouble()).toFloat()
        return xGain in MIN_LINEAR_GAIN..MAX_LINEAR_GAIN && yGain in MIN_LINEAR_GAIN..MAX_LINEAR_GAIN
    }

    companion object {
        const val TARGET_SPACE_SCREEN_PX = "screen_px"
        const val TARGET_SPACE_UI_MM = "ui_mm"
        private const val MIN_LINEAR_GAIN = 0.02f
        private const val MAX_LINEAR_GAIN = 10_000f
    }
}

object GazeCalibrator {
    fun fitAffineRidge(
        observations: List<CalibrationObservation>,
        lambda: Float = 1e-3f,
        targetSpace: String = CalibrationModel.TARGET_SPACE_SCREEN_PX,
    ): CalibrationModel {
        require(observations.size >= 3) { "At least 3 calibration observations are required." }
        val xtx = Array(3) { DoubleArray(3) }
        val xtyX = DoubleArray(3)
        val xtyY = DoubleArray(3)
        observations.forEach { observation ->
            val features = doubleArrayOf(
                observation.rawPogX.toDouble(),
                observation.rawPogY.toDouble(),
                1.0,
            )
            for (row in 0 until 3) {
                for (col in 0 until 3) {
                    xtx[row][col] += features[row] * features[col]
                }
                xtyX[row] += features[row] * observation.targetX.toDouble()
                xtyY[row] += features[row] * observation.targetY.toDouble()
            }
        }
        val regularization = lambda.toDouble()
        if (regularization > 0.0) {
            for (index in 0 until 3) {
                xtx[index][index] += regularization.coerceAtLeast(1e-6)
            }
        }
        val model = CalibrationModel(
            coeffX = solve3x3(xtx, xtyX),
            coeffY = solve3x3(xtx, xtyY),
            targetSpace = targetSpace,
        )
        require(model.isUsable()) { "校准样本变化不足" }
        validateFitSpan(observations, model)
        return model
    }

    fun medianObservation(rawPoints: List<Pair<Float, Float>>, targetX: Float, targetY: Float): CalibrationObservation {
        require(rawPoints.isNotEmpty()) { "No raw points to aggregate." }
        return CalibrationObservation(
            rawPogX = rawPoints.map { it.first }.median(),
            rawPogY = rawPoints.map { it.second }.median(),
            targetX = targetX,
            targetY = targetY,
        )
    }

    fun defaultNinePointTargets(widthPx: Int, heightPx: Int, insetRatio: Float = 0.12f): List<Pair<Float, Float>> {
        val xs = listOf(insetRatio, 0.5f, 1f - insetRatio).map { it * widthPx }
        val ys = listOf(insetRatio, 0.5f, 1f - insetRatio).map { it * heightPx }
        return ys.flatMap { y -> xs.map { x -> x to y } }
    }

    fun defaultFivePointTargets(widthPx: Int, heightPx: Int, insetRatio: Float = 0.08f): List<Pair<Float, Float>> {
        val left = insetRatio * widthPx
        val right = (1f - insetRatio) * widthPx
        val top = insetRatio * heightPx
        val bottom = (1f - insetRatio) * heightPx
        val centerX = widthPx * 0.5f
        val centerY = heightPx * 0.5f
        return listOf(
            left to top,
            right to top,
            right to bottom,
            left to bottom,
            centerX to centerY,
        )
    }

    private fun solve3x3(matrix: Array<DoubleArray>, rhs: DoubleArray): FloatArray {
        val a = Array(3) { row -> DoubleArray(4) { col -> if (col < 3) matrix[row][col] else rhs[row] } }
        for (pivot in 0 until 3) {
            var best = pivot
            for (row in pivot + 1 until 3) {
                if (kotlin.math.abs(a[row][pivot]) > kotlin.math.abs(a[best][pivot])) {
                    best = row
                }
            }
            val tmp = a[pivot]
            a[pivot] = a[best]
            a[best] = tmp
            val pivotValue = a[pivot][pivot]
            require(kotlin.math.abs(pivotValue) > 1e-12) { "校准样本变化不足" }
            for (col in pivot until 4) {
                a[pivot][col] /= pivotValue
            }
            for (row in 0 until 3) {
                if (row == pivot) continue
                val factor = a[row][pivot]
                for (col in pivot until 4) {
                    a[row][col] -= factor * a[pivot][col]
                }
            }
        }
        return FloatArray(3) { row -> a[row][3].toFloat() }
    }

    private fun validateFitSpan(observations: List<CalibrationObservation>, model: CalibrationModel) {
        val targetXSpan = observations.spanOf { it.targetX }
        val targetYSpan = observations.spanOf { it.targetY }
        val predicted = observations.map { model.apply(it.rawPogX, it.rawPogY) }
        val predictedXSpan = predicted.spanOf { it.first }
        val predictedYSpan = predicted.spanOf { it.second }
        if (targetXSpan > 1f) {
            require(predictedXSpan >= targetXSpan * 0.25f) { "校准样本变化不足" }
        }
        if (targetYSpan > 1f) {
            require(predictedYSpan >= targetYSpan * 0.25f) { "校准样本变化不足" }
        }
    }

    private inline fun <T> List<T>.spanOf(selector: (T) -> Float): Float {
        var minValue = Float.POSITIVE_INFINITY
        var maxValue = Float.NEGATIVE_INFINITY
        forEach {
            val value = selector(it)
            if (value < minValue) minValue = value
            if (value > maxValue) maxValue = value
        }
        return if (minValue.isFinite() && maxValue.isFinite()) maxValue - minValue else 0f
    }

    private fun List<Float>.median(): Float {
        val sorted = sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2f
        } else {
            sorted[middle]
        }
    }
}
