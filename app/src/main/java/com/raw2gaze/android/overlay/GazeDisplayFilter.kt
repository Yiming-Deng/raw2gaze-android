package com.raw2gaze.android.overlay

import kotlin.math.hypot
import kotlin.math.max
import com.raw2gaze.android.overlay.OverlayGazeSource.Prediction

/**
 * Keeps the display gaze point screen-bound and stable without changing the
 * model/calibration output used for diagnostics.
 */
class GazeDisplayFilter {
    private var stateX: Float? = null
    private var stateY: Float? = null
    private var lastMeasurementX: Float? = null
    private var lastMeasurementY: Float? = null
    private var fixationX: Float? = null
    private var fixationY: Float? = null
    private var stableX: Float? = null
    private var stableY: Float? = null
    private var stillFrames = 0
    private var motionFrames = 0
    private var invalidFrames = 0
    private var outputVelocityX = 0f
    private var outputVelocityY = 0f
    private var measurementVelocityX = 0f
    private var measurementVelocityY = 0f
    private val historyX = mutableListOf<Float>()
    private val historyY = mutableListOf<Float>()

    @Synchronized
    fun reset() {
        stateX = null
        stateY = null
        lastMeasurementX = null
        lastMeasurementY = null
        fixationX = null
        fixationY = null
        stableX = null
        stableY = null
        stillFrames = 0
        motionFrames = 0
        invalidFrames = 0
        outputVelocityX = 0f
        outputVelocityY = 0f
        measurementVelocityX = 0f
        measurementVelocityY = 0f
        historyX.clear()
        historyY.clear()
    }

    @Synchronized
    fun update(
        rawX: Float,
        rawY: Float,
        rayValid: Boolean,
        screenWidthPx: Int,
        screenHeightPx: Int,
        config: GazeTuningConfig = GazeTuningConfig.DEFAULT,
    ): OverlayGazePoint {
        val tuning = config.normalized()
        val maxX = screenWidthPx.coerceAtLeast(1).toFloat()
        val maxY = screenHeightPx.coerceAtLeast(1).toFloat()
        val usable = rawX.isUsableFinite() && rawY.isUsableFinite()
        if (!usable) {
            val holdX = stateX
            val holdY = stateY
            if (holdX != null && holdY != null && invalidFrames < INVALID_HOLD_FRAMES) {
                invalidFrames += 1
                measurementVelocityX *= 0.5f
                measurementVelocityY *= 0.5f
                return OverlayGazePoint(holdX, holdY, valid = true, source = Prediction)
            }
            reset()
            return OverlayGazePoint(0f, 0f, valid = false)
        }
        invalidFrames = 0

        val measuredX = rawX.coerceIn(0f, maxX)
        val measuredY = rawY.coerceIn(0f, maxY)
        val constrained = rawX != measuredX || rawY != measuredY
        val targetX = medianOfRecent(historyX, measuredX)
        val targetY = medianOfRecent(historyY, measuredY)

        val currentX = stateX
        val currentY = stateY
        if (currentX == null || currentY == null) {
            stateX = targetX
            stateY = targetY
            lastMeasurementX = targetX
            lastMeasurementY = targetY
            fixationX = targetX
            fixationY = targetY
            stableX = targetX
            stableY = targetY
            outputVelocityX = 0f
            outputVelocityY = 0f
            measurementVelocityX = 0f
            measurementVelocityY = 0f
            return OverlayGazePoint(targetX, targetY, valid = true, constrained = constrained)
        }

        val previousStateX = currentX
        val previousStateY = currentY
        val previousMeasurementX = lastMeasurementX ?: targetX
        val previousMeasurementY = lastMeasurementY ?: targetY
        val inputDeltaX = targetX - previousMeasurementX
        val inputDeltaY = targetY - previousMeasurementY
        val inputSpeed = distance(targetX, targetY, previousMeasurementX, previousMeasurementY)
        val trackingError = distance(targetX, targetY, currentX, currentY)
        val activity = max(inputSpeed * 0.6f, trackingError)
        var alpha = tuning.minAlpha +
            (tuning.maxAlpha - tuning.minAlpha) *
            smoothstep(tuning.errorLowPx, tuning.errorHighPx, activity)

        var effectiveX = targetX
        var effectiveY = targetY
        val oldFixationX = fixationX ?: targetX
        val oldFixationY = fixationY ?: targetY
        if (inputSpeed <= tuning.fixationSpeedPx && trackingError <= tuning.fixationRadiusPx) {
            val nextFixationX = lerp(oldFixationX, targetX, tuning.fixationAnchorAlpha)
            val nextFixationY = lerp(oldFixationY, targetY, tuning.fixationAnchorAlpha)
            fixationX = nextFixationX
            fixationY = nextFixationY
            effectiveX = nextFixationX
            effectiveY = nextFixationY
            alpha *= tuning.fixationAlphaScale
        } else {
            fixationX = targetX
            fixationY = targetY
        }

        val oldStableX = stableX ?: targetX
        val oldStableY = stableY ?: targetY
        val stableDistance = distance(targetX, targetY, oldStableX, oldStableY)
        val stableCandidate = inputSpeed <= tuning.stableEnterSpeedPx &&
            trackingError <= tuning.stableRadiusPx &&
            stableDistance <= tuning.stableRadiusPx
        val strongMotion = inputSpeed >= tuning.stableReleaseSpeedPx ||
            trackingError >= tuning.fixationRadiusPx * 1.15f

        if (stableCandidate) {
            stillFrames += 1
            motionFrames = 0
        } else if (strongMotion) {
            motionFrames += 1
            stillFrames = 0
        } else {
            stillFrames = (stillFrames - 1).coerceAtLeast(0)
            motionFrames = (motionFrames - 1).coerceAtLeast(0)
        }

        if (motionFrames >= STABLE_RELEASE_FRAMES) {
            stableX = targetX
            stableY = targetY
        }

        val nextStableX = lerp(stableX ?: targetX, targetX, tuning.stableCenterAlpha)
        val nextStableY = lerp(stableY ?: targetY, targetY, tuning.stableCenterAlpha)
        stableX = nextStableX
        stableY = nextStableY

        if (stillFrames >= STABLE_ENTER_FRAMES) {
            val stableError = distance(targetX, targetY, nextStableX, nextStableY)
            if (stableError <= tuning.stableJitterFloorPx && inputSpeed <= tuning.fixationSpeedPx) {
                stateX = lerp(currentX, nextStableX, 0.75f)
                stateY = lerp(currentY, nextStableY, 0.75f)
                alpha = 0f
            } else {
                effectiveX = lerp(effectiveX, nextStableX, tuning.stableBiasStrength)
                effectiveY = lerp(effectiveY, nextStableY, tuning.stableBiasStrength)
                alpha *= tuning.stableLockAlpha
            }
        }

        var nextX = stateX ?: currentX
        var nextY = stateY ?: currentY
        if (alpha > 0f) {
            nextX = lerp(nextX, effectiveX, alpha)
            nextY = lerp(nextY, effectiveY, alpha)
        }
        if (distance(nextX, nextY, effectiveX, effectiveY) <= tuning.settleDeadzonePx) {
            nextX = effectiveX
            nextY = effectiveY
        }

        if (tuning.snapErrorPx > 0f && inputSpeed <= tuning.fixationSpeedPx * 0.5f && trackingError <= tuning.snapErrorPx) {
            val anchorX = if (stillFrames >= STABLE_ENTER_FRAMES) stableX else fixationX
            val anchorY = if (stillFrames >= STABLE_ENTER_FRAMES) stableY else fixationY
            if (anchorX != null && anchorY != null) {
                nextX = anchorX
                nextY = anchorY
            }
        }

        val limited = clampStep(currentX, currentY, nextX, nextY, tuning.maxDisplayStepPx)
        nextX = limited.first
        nextY = limited.second
        stateX = nextX.coerceIn(0f, maxX)
        stateY = nextY.coerceIn(0f, maxY)
        val stateStepX = (stateX ?: nextX) - previousStateX
        val stateStepY = (stateY ?: nextY) - previousStateY
        val mix = tuning.measurementVelocityMix
        measurementVelocityX = measurementVelocityX * (1f - mix) + inputDeltaX * mix
        measurementVelocityY = measurementVelocityY * (1f - mix) + inputDeltaY * mix
        outputVelocityX = outputVelocityX * (1f - mix) + stateStepX * mix
        outputVelocityY = outputVelocityY * (1f - mix) + stateStepY * mix
        lastMeasurementX = targetX
        lastMeasurementY = targetY

        return OverlayGazePoint(
            xPx = stateX ?: targetX,
            yPx = stateY ?: targetY,
            valid = true,
            constrained = constrained,
        )
    }

    @Synchronized
    fun advanceWithoutMeasurement(
        screenWidthPx: Int,
        screenHeightPx: Int,
        config: GazeTuningConfig = GazeTuningConfig.DEFAULT,
    ): OverlayGazePoint? {
        val tuning = config.normalized()
        val currentX = stateX ?: return null
        val currentY = stateY ?: return null
        val measurementX = lastMeasurementX ?: return null
        val measurementY = lastMeasurementY ?: return null
        val previousStateX = currentX
        val previousStateY = currentY
        val motionSpeed = distance(0f, 0f, measurementVelocityX, measurementVelocityY)
        val predicted = if (motionSpeed > tuning.predictionSpeedPx) {
            val lead = clampVector(
                measurementVelocityX * tuning.predictionLeadScale,
                measurementVelocityY * tuning.predictionLeadScale,
                tuning.maxPredictionPx,
            )
            Triple(measurementX + lead.first, measurementY + lead.second, tuning.predictionAlphaFast)
        } else {
            val predictedX: Float
            val predictedY: Float
            if (stillFrames >= STABLE_ENTER_FRAMES && stableX != null && stableY != null) {
                predictedX = stableX ?: measurementX
                predictedY = stableY ?: measurementY
            } else {
                predictedX = fixationX ?: measurementX
                predictedY = fixationY ?: measurementY
            }
            Triple(predictedX, predictedY, tuning.predictionAlphaSlow)
        }

        val targetX = predicted.first
        val targetY = predicted.second
        val trackingError = distance(targetX, targetY, currentX, currentY)
        var nextX: Float
        var nextY: Float
        if (trackingError <= tuning.settleDeadzonePx) {
            nextX = targetX
            nextY = targetY
        } else if (tuning.snapErrorPx > 0f && motionSpeed <= tuning.fixationSpeedPx * 0.5f && trackingError <= tuning.snapErrorPx) {
            nextX = fixationX ?: targetX
            nextY = fixationY ?: targetY
        } else {
            nextX = currentX + (targetX - currentX) * predicted.third
            nextY = currentY + (targetY - currentY) * predicted.third
        }

        val maxX = screenWidthPx.coerceAtLeast(1).toFloat()
        val maxY = screenHeightPx.coerceAtLeast(1).toFloat()
        nextX = nextX.coerceIn(0f, maxX)
        nextY = nextY.coerceIn(0f, maxY)
        val stateStepX = nextX - previousStateX
        val stateStepY = nextY - previousStateY
        outputVelocityX = outputVelocityX * tuning.predictionDecay + stateStepX * (1f - tuning.predictionDecay)
        outputVelocityY = outputVelocityY * tuning.predictionDecay + stateStepY * (1f - tuning.predictionDecay)
        measurementVelocityX *= tuning.predictionDecay
        measurementVelocityY *= tuning.predictionDecay
        stateX = nextX
        stateY = nextY
        return OverlayGazePoint(nextX, nextY, valid = true, constrained = false, source = Prediction)
    }

    private fun Float.isUsableFinite(): Boolean = java.lang.Float.isFinite(this)

    private companion object {
        const val HISTORY_SIZE = 3
        const val INVALID_HOLD_FRAMES = 3
        const val STABLE_ENTER_FRAMES = 4
        const val STABLE_RELEASE_FRAMES = 1

        fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float =
            hypot((x1 - x2).toDouble(), (y1 - y2).toDouble()).toFloat()

        fun lerp(start: Float, stop: Float, amount: Float): Float =
            start + (stop - start) * amount.coerceIn(0f, 1f)

        fun smoothstep(edge0: Float, edge1: Float, value: Float): Float {
            if (edge1 <= edge0) return if (value >= edge1) 1f else 0f
            val t = ((value - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }

        fun clampVector(x: Float, y: Float, maxNorm: Float): Pair<Float, Float> {
            val norm = distance(0f, 0f, x, y)
            if (norm <= maxNorm || norm == 0f) return x to y
            val scale = maxNorm / norm
            return x * scale to y * scale
        }

        fun clampStep(fromX: Float, fromY: Float, toX: Float, toY: Float, maxStep: Float): Pair<Float, Float> {
            val dx = toX - fromX
            val dy = toY - fromY
            val step = distance(0f, 0f, dx, dy)
            if (step <= maxStep || step == 0f) return toX to toY
            val scale = maxStep / step
            return fromX + dx * scale to fromY + dy * scale
        }

        fun medianOfRecent(history: MutableList<Float>, value: Float): Float {
            history += value
            while (history.size > HISTORY_SIZE) {
                history.removeAt(0)
            }
            val sorted = history.sorted()
            return sorted[sorted.size / 2]
        }
    }
}
