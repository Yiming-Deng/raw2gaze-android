package com.raw2gaze.android.smoke

import android.content.Context
import com.raw2gaze.android.assets.MobileBundle
import com.raw2gaze.android.calibration.CalibrationSession
import com.raw2gaze.android.model.FullEfeOnnxRunner
import com.raw2gaze.android.profile.DeviceProfile
import kotlin.math.abs
import kotlin.system.measureNanoTime

data class ReplayFrameResult(
    val sampleId: String,
    val elapsedMs: Double,
    val rawScreenMmX: Float,
    val rawScreenMmY: Float,
    val calibratedPxX: Float,
    val calibratedPxY: Float,
    val rayValid: Boolean,
)

data class ReplayCalibrationResult(
    val targets: Int,
    val meanAbsErrorPx: Float,
    val maxAbsErrorPx: Float,
)

data class ReplayGazeResult(
    val frames: List<ReplayFrameResult>,
    val calibration: ReplayCalibrationResult,
) {
    val passed: Boolean = frames.isNotEmpty() &&
        frames.all { it.rayValid } &&
        calibration.maxAbsErrorPx <= CALIBRATION_MAX_ABS_ERROR_THRESHOLD_PX

    fun formatSummary(): String {
        val meanLatency = frames.map { it.elapsedMs }.average().takeIf { !it.isNaN() } ?: 0.0
        return buildString {
            appendLine("replay_smoke=${if (passed) "PASS" else "FAIL"} frames=${frames.size} mean_latency_ms=${"%.2f".format(meanLatency)}")
            appendLine("replay_calibration=targets=${calibration.targets} mean_abs_error_px=${"%.3f".format(calibration.meanAbsErrorPx)} max_abs_error_px=${"%.3f".format(calibration.maxAbsErrorPx)}")
            appendLine("Replay 说明：使用内置 smoke vectors 完成 ONNX 推理、原始 PoG 输出和合成 9 点校准验证；不依赖真实相机。")
            frames.forEach { frame ->
                appendLine(
                    "replay_frame=${frame.sampleId} raw_mm=(${"%.3f".format(frame.rawScreenMmX)}, ${"%.3f".format(frame.rawScreenMmY)}) " +
                        "px=(${"%.1f".format(frame.calibratedPxX)}, ${"%.1f".format(frame.calibratedPxY)}) valid=${frame.rayValid} elapsed_ms=${"%.2f".format(frame.elapsedMs)}",
                )
            }
        }
    }

    private companion object {
        const val CALIBRATION_MAX_ABS_ERROR_THRESHOLD_PX = 1.0f
    }
}

class ReplayGazeTester(context: Context) {
    private val bundle = MobileBundle(context)

    fun run(profile: DeviceProfile): ReplayGazeResult {
        val samples = bundle.loadSmokeSamples()
        val model = bundle.materializeFullEfeModel("default")
        FullEfeOnnxRunner(model.file.absolutePath, height = model.height, width = model.width).use { runner ->
            val frames = samples.map { sample ->
                var rawX = 0f
                var rawY = 0f
                var rayValid = false
                val elapsedNs = measureNanoTime {
                    val output = runner.run(sample.inputs)
                    rawX = output.predPogScreen[0]
                    rawY = output.predPogScreen[1]
                    rayValid = (output.rayValid.firstOrNull() ?: 0f) >= 0.5f
                }
                ReplayFrameResult(
                    sampleId = sample.id,
                    elapsedMs = elapsedNs / 1_000_000.0,
                    rawScreenMmX = rawX,
                    rawScreenMmY = rawY,
                    calibratedPxX = rawX * profile.screen.pxPerMm[0],
                    calibratedPxY = rawY * profile.screen.pxPerMm[1],
                    rayValid = rayValid,
                )
            }
            return ReplayGazeResult(
                frames = frames,
                calibration = runSyntheticCalibration(profile),
            )
        }
    }

    private fun runSyntheticCalibration(profile: DeviceProfile): ReplayCalibrationResult {
        val session = CalibrationSession(profile.screen.widthPx, profile.screen.heightPx, discardFirstFrames = 0)
        while (!session.isComplete()) {
            val target = requireNotNull(session.currentTarget())
            val rawX = target.first / profile.screen.pxPerMm[0]
            val rawY = target.second / profile.screen.pxPerMm[1]
            session.addRawPoint(frameIndexAtTarget = 0, rawPogX = rawX, rawPogY = rawY)
            session.addRawPoint(frameIndexAtTarget = 1, rawPogX = rawX + 0.02f, rawPogY = rawY - 0.02f)
            session.addRawPoint(frameIndexAtTarget = 2, rawPogX = rawX - 0.02f, rawPogY = rawY + 0.02f)
            session.finishCurrentTarget()
        }
        val model = session.fit()
        var count = 0
        var totalAbs = 0f
        var maxAbs = 0f
        CalibrationSession(profile.screen.widthPx, profile.screen.heightPx).targets.forEach { target ->
            val rawX = target.first / profile.screen.pxPerMm[0]
            val rawY = target.second / profile.screen.pxPerMm[1]
            val calibrated = model.apply(rawX, rawY)
            val dx = abs(calibrated.first - target.first)
            val dy = abs(calibrated.second - target.second)
            totalAbs += dx + dy
            maxAbs = maxOf(maxAbs, dx, dy)
            count += 2
        }
        return ReplayCalibrationResult(
            targets = count / 2,
            meanAbsErrorPx = if (count == 0) Float.POSITIVE_INFINITY else totalAbs / count,
            maxAbsErrorPx = maxAbs,
        )
    }
}
