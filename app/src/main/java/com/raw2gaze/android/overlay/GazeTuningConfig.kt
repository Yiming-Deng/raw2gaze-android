package com.raw2gaze.android.overlay

import android.content.Context

data class GazeTuningConfig(
    val filterEnabled: Boolean = DEFAULT_FILTER_ENABLED,
    val minAlpha: Float = DEFAULT_MIN_ALPHA,
    val maxAlpha: Float = DEFAULT_MAX_ALPHA,
    val errorLowPx: Float = DEFAULT_ERROR_LOW_PX,
    val errorHighPx: Float = DEFAULT_ERROR_HIGH_PX,
    val settleDeadzonePx: Float = DEFAULT_SETTLE_DEADZONE_PX,
    val maxDisplayStepPx: Float = DEFAULT_MAX_DISPLAY_STEP_PX,
    val fixationRadiusPx: Float = DEFAULT_FIXATION_RADIUS_PX,
    val fixationSpeedPx: Float = DEFAULT_FIXATION_SPEED_PX,
    val fixationAnchorAlpha: Float = DEFAULT_FIXATION_ANCHOR_ALPHA,
    val fixationAlphaScale: Float = DEFAULT_FIXATION_ALPHA_SCALE,
    val stableRadiusPx: Float = DEFAULT_STABLE_RADIUS_PX,
    val stableEnterSpeedPx: Float = DEFAULT_STABLE_ENTER_SPEED_PX,
    val stableReleaseSpeedPx: Float = DEFAULT_STABLE_RELEASE_SPEED_PX,
    val stableCenterAlpha: Float = DEFAULT_STABLE_CENTER_ALPHA,
    val stableLockAlpha: Float = DEFAULT_STABLE_LOCK_ALPHA,
    val stableBiasStrength: Float = DEFAULT_STABLE_BIAS_STRENGTH,
    val stableJitterFloorPx: Float = DEFAULT_STABLE_JITTER_FLOOR_PX,
    val snapErrorPx: Float = DEFAULT_SNAP_ERROR_PX,
    val measurementVelocityMix: Float = DEFAULT_MEASUREMENT_VELOCITY_MIX,
    val predictionSpeedPx: Float = DEFAULT_PREDICTION_SPEED_PX,
    val predictionLeadScale: Float = DEFAULT_PREDICTION_LEAD_SCALE,
    val predictionAlphaFast: Float = DEFAULT_PREDICTION_ALPHA_FAST,
    val predictionAlphaSlow: Float = DEFAULT_PREDICTION_ALPHA_SLOW,
    val predictionDecay: Float = DEFAULT_PREDICTION_DECAY,
    val maxPredictionPx: Float = DEFAULT_MAX_PREDICTION_PX,
    val bubbleRadiusRatio: Float = DEFAULT_BUBBLE_RADIUS_RATIO,
    val bubbleMinRadiusPx: Float = DEFAULT_BUBBLE_MIN_RADIUS_PX,
    val bubbleMaxRadiusPx: Float = DEFAULT_BUBBLE_MAX_RADIUS_PX,
    val trackingBaseRadiusPx: Float = DEFAULT_TRACKING_BASE_RADIUS_PX,
    val trackingOuterRingScale: Float = DEFAULT_TRACKING_OUTER_RING_SCALE,
    val trackingClearHoleRatio: Float = DEFAULT_TRACKING_CLEAR_HOLE_RATIO,
    val trackingDamping: Float = DEFAULT_TRACKING_DAMPING,
    val trackingMaxVelocityPx: Float = DEFAULT_TRACKING_MAX_VELOCITY_PX,
    val trackingSpringConstant: Float = DEFAULT_TRACKING_SPRING_CONSTANT,
    val trackingDeformReferenceSpeedPx: Float = DEFAULT_TRACKING_DEFORM_REFERENCE_SPEED_PX,
    val trackingSquashRecoveryRate: Float = DEFAULT_TRACKING_SQUASH_RECOVERY_RATE,
    val trackingPositionSmoothingFactor: Float = DEFAULT_TRACKING_POSITION_SMOOTHING_FACTOR,
) {
    fun normalized(): GazeTuningConfig {
        val safeMinAlpha = minAlpha.safe(0f, 0.95f, DEFAULT_MIN_ALPHA)
        val safeMaxAlpha = maxAlpha.safe(safeMinAlpha, 1f, DEFAULT_MAX_ALPHA)
        val safeErrorLow = errorLowPx.safe(0f, 4000f, DEFAULT_ERROR_LOW_PX)
        val safeErrorHigh = errorHighPx.safe(safeErrorLow + 1f, 8000f, DEFAULT_ERROR_HIGH_PX)
        val safeBubbleMin = bubbleMinRadiusPx.safe(8f, 3000f, DEFAULT_BUBBLE_MIN_RADIUS_PX)
        val safeBubbleMax = bubbleMaxRadiusPx.safe(safeBubbleMin, 4000f, DEFAULT_BUBBLE_MAX_RADIUS_PX)
        return copy(
            filterEnabled = filterEnabled,
            minAlpha = safeMinAlpha,
            maxAlpha = safeMaxAlpha,
            errorLowPx = safeErrorLow,
            errorHighPx = safeErrorHigh,
            settleDeadzonePx = settleDeadzonePx.safe(0f, 200f, DEFAULT_SETTLE_DEADZONE_PX),
            maxDisplayStepPx = maxDisplayStepPx.safe(1f, 4000f, DEFAULT_MAX_DISPLAY_STEP_PX),
            fixationRadiusPx = fixationRadiusPx.safe(0f, 2000f, DEFAULT_FIXATION_RADIUS_PX),
            fixationSpeedPx = fixationSpeedPx.safe(0f, 2000f, DEFAULT_FIXATION_SPEED_PX),
            fixationAnchorAlpha = fixationAnchorAlpha.safe(0f, 1f, DEFAULT_FIXATION_ANCHOR_ALPHA),
            fixationAlphaScale = fixationAlphaScale.safe(0f, 1f, DEFAULT_FIXATION_ALPHA_SCALE),
            stableRadiusPx = stableRadiusPx.safe(0f, 2000f, DEFAULT_STABLE_RADIUS_PX),
            stableEnterSpeedPx = stableEnterSpeedPx.safe(0f, 2000f, DEFAULT_STABLE_ENTER_SPEED_PX),
            stableReleaseSpeedPx = stableReleaseSpeedPx.safe(0f, 4000f, DEFAULT_STABLE_RELEASE_SPEED_PX),
            stableCenterAlpha = stableCenterAlpha.safe(0f, 1f, DEFAULT_STABLE_CENTER_ALPHA),
            stableLockAlpha = stableLockAlpha.safe(0f, 1f, DEFAULT_STABLE_LOCK_ALPHA),
            stableBiasStrength = stableBiasStrength.safe(0f, 1f, DEFAULT_STABLE_BIAS_STRENGTH),
            stableJitterFloorPx = stableJitterFloorPx.safe(0f, 1000f, DEFAULT_STABLE_JITTER_FLOOR_PX),
            snapErrorPx = snapErrorPx.safe(0f, 1000f, DEFAULT_SNAP_ERROR_PX),
            measurementVelocityMix = measurementVelocityMix.safe(0f, 1f, DEFAULT_MEASUREMENT_VELOCITY_MIX),
            predictionSpeedPx = predictionSpeedPx.safe(0f, 4000f, DEFAULT_PREDICTION_SPEED_PX),
            predictionLeadScale = predictionLeadScale.safe(0f, 4f, DEFAULT_PREDICTION_LEAD_SCALE),
            predictionAlphaFast = predictionAlphaFast.safe(0f, 1f, DEFAULT_PREDICTION_ALPHA_FAST),
            predictionAlphaSlow = predictionAlphaSlow.safe(0f, 1f, DEFAULT_PREDICTION_ALPHA_SLOW),
            predictionDecay = predictionDecay.safe(0f, 1f, DEFAULT_PREDICTION_DECAY),
            maxPredictionPx = maxPredictionPx.safe(0f, 4000f, DEFAULT_MAX_PREDICTION_PX),
            bubbleRadiusRatio = bubbleRadiusRatio.safe(0.005f, 1f, DEFAULT_BUBBLE_RADIUS_RATIO),
            bubbleMinRadiusPx = safeBubbleMin,
            bubbleMaxRadiusPx = safeBubbleMax,
            trackingBaseRadiusPx = trackingBaseRadiusPx.safe(1f, 4000f, DEFAULT_TRACKING_BASE_RADIUS_PX),
            trackingOuterRingScale = trackingOuterRingScale.safe(1f, 4f, DEFAULT_TRACKING_OUTER_RING_SCALE),
            trackingClearHoleRatio = trackingClearHoleRatio.safe(0f, 1f, DEFAULT_TRACKING_CLEAR_HOLE_RATIO),
            trackingDamping = trackingDamping.safe(0f, 1f, DEFAULT_TRACKING_DAMPING),
            trackingMaxVelocityPx = trackingMaxVelocityPx.safe(1f, 10000f, DEFAULT_TRACKING_MAX_VELOCITY_PX),
            trackingSpringConstant = trackingSpringConstant.safe(0f, 1f, DEFAULT_TRACKING_SPRING_CONSTANT),
            trackingDeformReferenceSpeedPx = trackingDeformReferenceSpeedPx.safe(1f, 10000f, DEFAULT_TRACKING_DEFORM_REFERENCE_SPEED_PX),
            trackingSquashRecoveryRate = trackingSquashRecoveryRate.safe(0f, 1f, DEFAULT_TRACKING_SQUASH_RECOVERY_RATE),
            trackingPositionSmoothingFactor = trackingPositionSmoothingFactor.safe(0f, 1f, DEFAULT_TRACKING_POSITION_SMOOTHING_FACTOR),
        )
    }

    private fun Float.safe(min: Float, max: Float, fallback: Float): Float =
        if (java.lang.Float.isFinite(this)) coerceIn(min, max) else fallback

    companion object {
        const val DEFAULT_FILTER_ENABLED = true
        const val DEFAULT_MIN_ALPHA = 0.34f
        const val DEFAULT_MAX_ALPHA = 0.92f
        const val DEFAULT_ERROR_LOW_PX = 12.0f
        const val DEFAULT_ERROR_HIGH_PX = 220.0f
        const val DEFAULT_SETTLE_DEADZONE_PX = 3.0f
        const val DEFAULT_MAX_DISPLAY_STEP_PX = 900.0f
        const val DEFAULT_FIXATION_RADIUS_PX = 28.0f
        const val DEFAULT_FIXATION_SPEED_PX = 22.0f
        const val DEFAULT_FIXATION_ANCHOR_ALPHA = 0.22f
        const val DEFAULT_FIXATION_ALPHA_SCALE = 0.62f
        const val DEFAULT_STABLE_RADIUS_PX = 18.0f
        const val DEFAULT_STABLE_ENTER_SPEED_PX = 10.0f
        const val DEFAULT_STABLE_RELEASE_SPEED_PX = 36.0f
        const val DEFAULT_STABLE_CENTER_ALPHA = 0.18f
        const val DEFAULT_STABLE_LOCK_ALPHA = 0.70f
        const val DEFAULT_STABLE_BIAS_STRENGTH = 0.35f
        const val DEFAULT_STABLE_JITTER_FLOOR_PX = 6.0f
        const val DEFAULT_SNAP_ERROR_PX = 0.0f
        const val DEFAULT_MEASUREMENT_VELOCITY_MIX = 0.25f
        const val DEFAULT_PREDICTION_SPEED_PX = 80.0f
        const val DEFAULT_PREDICTION_LEAD_SCALE = 0.0f
        const val DEFAULT_PREDICTION_ALPHA_FAST = 0.45f
        const val DEFAULT_PREDICTION_ALPHA_SLOW = 0.20f
        const val DEFAULT_PREDICTION_DECAY = 0.70f
        const val DEFAULT_MAX_PREDICTION_PX = 0.0f
        const val DEFAULT_BUBBLE_RADIUS_RATIO = 0.112f
        const val DEFAULT_BUBBLE_MIN_RADIUS_PX = 200f
        const val DEFAULT_BUBBLE_MAX_RADIUS_PX = 200f
        const val DEFAULT_TRACKING_BASE_RADIUS_PX = 200f
        const val DEFAULT_TRACKING_OUTER_RING_SCALE = 1.028f
        const val DEFAULT_TRACKING_CLEAR_HOLE_RATIO = 0.68f
        const val DEFAULT_TRACKING_DAMPING = 0.92f
        const val DEFAULT_TRACKING_MAX_VELOCITY_PX = 500f
        const val DEFAULT_TRACKING_SPRING_CONSTANT = 0.01f
        const val DEFAULT_TRACKING_DEFORM_REFERENCE_SPEED_PX = 50f
        const val DEFAULT_TRACKING_SQUASH_RECOVERY_RATE = 0.12f
        const val DEFAULT_TRACKING_POSITION_SMOOTHING_FACTOR = 0.6f

        val DEFAULT = GazeTuningConfig()

        val RESPONSIVE = DEFAULT.copy(
            minAlpha = 0.52f,
            maxAlpha = 0.98f,
            maxDisplayStepPx = 1600f,
            fixationAlphaScale = 0.90f,
            stableLockAlpha = 0.95f,
            stableBiasStrength = 0.10f,
            predictionAlphaFast = 0.65f,
            predictionAlphaSlow = 0.35f,
        )
    }
}

class GazeTuningConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        if (prefs.getInt(KEY_CONFIG_VERSION, 0) != CONFIG_VERSION) {
            save(GazeTuningConfig.DEFAULT)
        }
    }

    fun load(): GazeTuningConfig = GazeTuningConfig(
        filterEnabled = prefs.getBoolean(KEY_FILTER_ENABLED, GazeTuningConfig.DEFAULT_FILTER_ENABLED),
        minAlpha = getFloat(KEY_MIN_ALPHA, GazeTuningConfig.DEFAULT_MIN_ALPHA),
        maxAlpha = getFloat(KEY_MAX_ALPHA, GazeTuningConfig.DEFAULT_MAX_ALPHA),
        errorLowPx = getFloat(KEY_ERROR_LOW_PX, GazeTuningConfig.DEFAULT_ERROR_LOW_PX),
        errorHighPx = getFloat(KEY_ERROR_HIGH_PX, GazeTuningConfig.DEFAULT_ERROR_HIGH_PX),
        settleDeadzonePx = getFloat(KEY_SETTLE_DEADZONE_PX, GazeTuningConfig.DEFAULT_SETTLE_DEADZONE_PX),
        maxDisplayStepPx = getFloat(KEY_MAX_DISPLAY_STEP_PX, GazeTuningConfig.DEFAULT_MAX_DISPLAY_STEP_PX),
        fixationRadiusPx = getFloat(KEY_FIXATION_RADIUS_PX, GazeTuningConfig.DEFAULT_FIXATION_RADIUS_PX),
        fixationSpeedPx = getFloat(KEY_FIXATION_SPEED_PX, GazeTuningConfig.DEFAULT_FIXATION_SPEED_PX),
        fixationAnchorAlpha = getFloat(KEY_FIXATION_ANCHOR_ALPHA, GazeTuningConfig.DEFAULT_FIXATION_ANCHOR_ALPHA),
        fixationAlphaScale = getFloat(KEY_FIXATION_ALPHA_SCALE, GazeTuningConfig.DEFAULT_FIXATION_ALPHA_SCALE),
        stableRadiusPx = getFloat(KEY_STABLE_RADIUS_PX, GazeTuningConfig.DEFAULT_STABLE_RADIUS_PX),
        stableEnterSpeedPx = getFloat(KEY_STABLE_ENTER_SPEED_PX, GazeTuningConfig.DEFAULT_STABLE_ENTER_SPEED_PX),
        stableReleaseSpeedPx = getFloat(KEY_STABLE_RELEASE_SPEED_PX, GazeTuningConfig.DEFAULT_STABLE_RELEASE_SPEED_PX),
        stableCenterAlpha = getFloat(KEY_STABLE_CENTER_ALPHA, GazeTuningConfig.DEFAULT_STABLE_CENTER_ALPHA),
        stableLockAlpha = getFloat(KEY_STABLE_LOCK_ALPHA, GazeTuningConfig.DEFAULT_STABLE_LOCK_ALPHA),
        stableBiasStrength = getFloat(KEY_STABLE_BIAS_STRENGTH, GazeTuningConfig.DEFAULT_STABLE_BIAS_STRENGTH),
        stableJitterFloorPx = getFloat(KEY_STABLE_JITTER_FLOOR_PX, GazeTuningConfig.DEFAULT_STABLE_JITTER_FLOOR_PX),
        snapErrorPx = getFloat(KEY_SNAP_ERROR_PX, GazeTuningConfig.DEFAULT_SNAP_ERROR_PX),
        measurementVelocityMix = getFloat(KEY_MEASUREMENT_VELOCITY_MIX, GazeTuningConfig.DEFAULT_MEASUREMENT_VELOCITY_MIX),
        predictionSpeedPx = getFloat(KEY_PREDICTION_SPEED_PX, GazeTuningConfig.DEFAULT_PREDICTION_SPEED_PX),
        predictionLeadScale = getFloat(KEY_PREDICTION_LEAD_SCALE, GazeTuningConfig.DEFAULT_PREDICTION_LEAD_SCALE),
        predictionAlphaFast = getFloat(KEY_PREDICTION_ALPHA_FAST, GazeTuningConfig.DEFAULT_PREDICTION_ALPHA_FAST),
        predictionAlphaSlow = getFloat(KEY_PREDICTION_ALPHA_SLOW, GazeTuningConfig.DEFAULT_PREDICTION_ALPHA_SLOW),
        predictionDecay = getFloat(KEY_PREDICTION_DECAY, GazeTuningConfig.DEFAULT_PREDICTION_DECAY),
        maxPredictionPx = getFloat(KEY_MAX_PREDICTION_PX, GazeTuningConfig.DEFAULT_MAX_PREDICTION_PX),
        bubbleRadiusRatio = getFloat(KEY_BUBBLE_RADIUS_RATIO, GazeTuningConfig.DEFAULT_BUBBLE_RADIUS_RATIO),
        bubbleMinRadiusPx = getFloat(KEY_BUBBLE_MIN_RADIUS_PX, GazeTuningConfig.DEFAULT_BUBBLE_MIN_RADIUS_PX),
        bubbleMaxRadiusPx = getFloat(KEY_BUBBLE_MAX_RADIUS_PX, GazeTuningConfig.DEFAULT_BUBBLE_MAX_RADIUS_PX),
        trackingBaseRadiusPx = getFloat(KEY_TRACKING_BASE_RADIUS_PX, GazeTuningConfig.DEFAULT_TRACKING_BASE_RADIUS_PX),
        trackingOuterRingScale = getFloat(KEY_TRACKING_OUTER_RING_SCALE, GazeTuningConfig.DEFAULT_TRACKING_OUTER_RING_SCALE),
        trackingClearHoleRatio = getFloat(KEY_TRACKING_CLEAR_HOLE_RATIO, GazeTuningConfig.DEFAULT_TRACKING_CLEAR_HOLE_RATIO),
        trackingDamping = getFloat(KEY_TRACKING_DAMPING, GazeTuningConfig.DEFAULT_TRACKING_DAMPING),
        trackingMaxVelocityPx = getFloat(KEY_TRACKING_MAX_VELOCITY_PX, GazeTuningConfig.DEFAULT_TRACKING_MAX_VELOCITY_PX),
        trackingSpringConstant = getFloat(KEY_TRACKING_SPRING_CONSTANT, GazeTuningConfig.DEFAULT_TRACKING_SPRING_CONSTANT),
        trackingDeformReferenceSpeedPx = getFloat(KEY_TRACKING_DEFORM_REFERENCE_SPEED_PX, GazeTuningConfig.DEFAULT_TRACKING_DEFORM_REFERENCE_SPEED_PX),
        trackingSquashRecoveryRate = getFloat(KEY_TRACKING_SQUASH_RECOVERY_RATE, GazeTuningConfig.DEFAULT_TRACKING_SQUASH_RECOVERY_RATE),
        trackingPositionSmoothingFactor = getFloat(KEY_TRACKING_POSITION_SMOOTHING_FACTOR, GazeTuningConfig.DEFAULT_TRACKING_POSITION_SMOOTHING_FACTOR),
    ).normalized()

    fun save(config: GazeTuningConfig) {
        val value = config.normalized()
        prefs.edit()
            .putInt(KEY_CONFIG_VERSION, CONFIG_VERSION)
            .putBoolean(KEY_FILTER_ENABLED, value.filterEnabled)
            .putFloat(KEY_MIN_ALPHA, value.minAlpha)
            .putFloat(KEY_MAX_ALPHA, value.maxAlpha)
            .putFloat(KEY_ERROR_LOW_PX, value.errorLowPx)
            .putFloat(KEY_ERROR_HIGH_PX, value.errorHighPx)
            .putFloat(KEY_SETTLE_DEADZONE_PX, value.settleDeadzonePx)
            .putFloat(KEY_MAX_DISPLAY_STEP_PX, value.maxDisplayStepPx)
            .putFloat(KEY_FIXATION_RADIUS_PX, value.fixationRadiusPx)
            .putFloat(KEY_FIXATION_SPEED_PX, value.fixationSpeedPx)
            .putFloat(KEY_FIXATION_ANCHOR_ALPHA, value.fixationAnchorAlpha)
            .putFloat(KEY_FIXATION_ALPHA_SCALE, value.fixationAlphaScale)
            .putFloat(KEY_STABLE_RADIUS_PX, value.stableRadiusPx)
            .putFloat(KEY_STABLE_ENTER_SPEED_PX, value.stableEnterSpeedPx)
            .putFloat(KEY_STABLE_RELEASE_SPEED_PX, value.stableReleaseSpeedPx)
            .putFloat(KEY_STABLE_CENTER_ALPHA, value.stableCenterAlpha)
            .putFloat(KEY_STABLE_LOCK_ALPHA, value.stableLockAlpha)
            .putFloat(KEY_STABLE_BIAS_STRENGTH, value.stableBiasStrength)
            .putFloat(KEY_STABLE_JITTER_FLOOR_PX, value.stableJitterFloorPx)
            .putFloat(KEY_SNAP_ERROR_PX, value.snapErrorPx)
            .putFloat(KEY_MEASUREMENT_VELOCITY_MIX, value.measurementVelocityMix)
            .putFloat(KEY_PREDICTION_SPEED_PX, value.predictionSpeedPx)
            .putFloat(KEY_PREDICTION_LEAD_SCALE, value.predictionLeadScale)
            .putFloat(KEY_PREDICTION_ALPHA_FAST, value.predictionAlphaFast)
            .putFloat(KEY_PREDICTION_ALPHA_SLOW, value.predictionAlphaSlow)
            .putFloat(KEY_PREDICTION_DECAY, value.predictionDecay)
            .putFloat(KEY_MAX_PREDICTION_PX, value.maxPredictionPx)
            .putFloat(KEY_BUBBLE_RADIUS_RATIO, value.bubbleRadiusRatio)
            .putFloat(KEY_BUBBLE_MIN_RADIUS_PX, value.bubbleMinRadiusPx)
            .putFloat(KEY_BUBBLE_MAX_RADIUS_PX, value.bubbleMaxRadiusPx)
            .putFloat(KEY_TRACKING_BASE_RADIUS_PX, value.trackingBaseRadiusPx)
            .putFloat(KEY_TRACKING_OUTER_RING_SCALE, value.trackingOuterRingScale)
            .putFloat(KEY_TRACKING_CLEAR_HOLE_RATIO, value.trackingClearHoleRatio)
            .putFloat(KEY_TRACKING_DAMPING, value.trackingDamping)
            .putFloat(KEY_TRACKING_MAX_VELOCITY_PX, value.trackingMaxVelocityPx)
            .putFloat(KEY_TRACKING_SPRING_CONSTANT, value.trackingSpringConstant)
            .putFloat(KEY_TRACKING_DEFORM_REFERENCE_SPEED_PX, value.trackingDeformReferenceSpeedPx)
            .putFloat(KEY_TRACKING_SQUASH_RECOVERY_RATE, value.trackingSquashRecoveryRate)
            .putFloat(KEY_TRACKING_POSITION_SMOOTHING_FACTOR, value.trackingPositionSmoothingFactor)
            .apply()
    }

    fun reset() {
        save(GazeTuningConfig.DEFAULT)
    }

    private fun getFloat(key: String, fallback: Float): Float =
        runCatching { prefs.getFloat(key, fallback) }.getOrDefault(fallback)

    private companion object {
        const val PREFS_NAME = "raw2gaze_gaze_tuning"
        const val CONFIG_VERSION = 4
        const val KEY_CONFIG_VERSION = "config_version"
        const val KEY_FILTER_ENABLED = "filter_enabled"
        const val KEY_MIN_ALPHA = "min_alpha"
        const val KEY_MAX_ALPHA = "max_alpha"
        const val KEY_ERROR_LOW_PX = "error_low_px"
        const val KEY_ERROR_HIGH_PX = "error_high_px"
        const val KEY_SETTLE_DEADZONE_PX = "settle_deadzone_px"
        const val KEY_MAX_DISPLAY_STEP_PX = "max_display_step_px"
        const val KEY_FIXATION_RADIUS_PX = "fixation_radius_px"
        const val KEY_FIXATION_SPEED_PX = "fixation_speed_px"
        const val KEY_FIXATION_ANCHOR_ALPHA = "fixation_anchor_alpha"
        const val KEY_FIXATION_ALPHA_SCALE = "fixation_alpha_scale"
        const val KEY_STABLE_RADIUS_PX = "stable_radius_px"
        const val KEY_STABLE_ENTER_SPEED_PX = "stable_enter_speed_px"
        const val KEY_STABLE_RELEASE_SPEED_PX = "stable_release_speed_px"
        const val KEY_STABLE_CENTER_ALPHA = "stable_center_alpha"
        const val KEY_STABLE_LOCK_ALPHA = "stable_lock_alpha"
        const val KEY_STABLE_BIAS_STRENGTH = "stable_bias_strength"
        const val KEY_STABLE_JITTER_FLOOR_PX = "stable_jitter_floor_px"
        const val KEY_SNAP_ERROR_PX = "snap_error_px"
        const val KEY_MEASUREMENT_VELOCITY_MIX = "measurement_velocity_mix"
        const val KEY_PREDICTION_SPEED_PX = "prediction_speed_px"
        const val KEY_PREDICTION_LEAD_SCALE = "prediction_lead_scale"
        const val KEY_PREDICTION_ALPHA_FAST = "prediction_alpha_fast"
        const val KEY_PREDICTION_ALPHA_SLOW = "prediction_alpha_slow"
        const val KEY_PREDICTION_DECAY = "prediction_decay"
        const val KEY_MAX_PREDICTION_PX = "max_prediction_px"
        const val KEY_BUBBLE_RADIUS_RATIO = "bubble_radius_ratio"
        const val KEY_BUBBLE_MIN_RADIUS_PX = "bubble_min_radius_px"
        const val KEY_BUBBLE_MAX_RADIUS_PX = "bubble_max_radius_px"
        const val KEY_TRACKING_BASE_RADIUS_PX = "tracking_base_radius_px"
        const val KEY_TRACKING_OUTER_RING_SCALE = "tracking_outer_ring_scale"
        const val KEY_TRACKING_CLEAR_HOLE_RATIO = "tracking_clear_hole_ratio"
        const val KEY_TRACKING_DAMPING = "tracking_damping"
        const val KEY_TRACKING_MAX_VELOCITY_PX = "tracking_max_velocity_px"
        const val KEY_TRACKING_SPRING_CONSTANT = "tracking_spring_constant"
        const val KEY_TRACKING_DEFORM_REFERENCE_SPEED_PX = "tracking_deform_reference_speed_px"
        const val KEY_TRACKING_SQUASH_RECOVERY_RATE = "tracking_squash_recovery_rate"
        const val KEY_TRACKING_POSITION_SMOOTHING_FACTOR = "tracking_position_smoothing_factor"
    }
}
