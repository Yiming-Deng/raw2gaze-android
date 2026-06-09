package com.raw2gaze.android.smoke

import android.content.Context
import com.raw2gaze.android.assets.MobileBundle
import com.raw2gaze.android.model.FullEfeOnnxRunner
import kotlin.math.abs
import kotlin.system.measureNanoTime

data class SmokeOutputDiff(
    val name: String,
    val maxAbsDiff: Float,
)

data class SmokeSampleResult(
    val sampleId: String,
    val elapsedMs: Double,
    val diffs: List<SmokeOutputDiff>,
)

data class SmokeTestResult(
    val bundleType: String,
    val defaultModel: String,
    val maxAbsDiffThreshold: Float,
    val fp32PassedByExport: Boolean,
    val int8PassedByExport: Boolean,
    val dynamicInt8PassedByExport: Boolean,
    val samples: List<SmokeSampleResult>,
) {
    val maxAbsDiff: Float = samples
        .flatMap { it.diffs }
        .maxOfOrNull { it.maxAbsDiff } ?: 0f

    fun formatSummary(): String {
        val status = if (maxAbsDiff <= maxAbsDiffThreshold) "PASS" else "FAIL"
        val meanLatency = samples.map { it.elapsedMs }.average().takeIf { !it.isNaN() } ?: 0.0
        return buildString {
            appendLine("bundle=$bundleType")
            appendLine("default_model=$defaultModel")
            appendLine("export_fp32_passed=$fp32PassedByExport export_int8_passed=$int8PassedByExport export_dynamic_int8_passed=$dynamicInt8PassedByExport")
            appendLine("android_smoke=$status max_abs_diff=$maxAbsDiff threshold=$maxAbsDiffThreshold mean_latency_ms=${"%.2f".format(meanLatency)}")
            samples.forEach { sample ->
                appendLine("${sample.sampleId}: ${"%.2f".format(sample.elapsedMs)} ms, max=${sample.diffs.maxOf { it.maxAbsDiff }}")
            }
        }
    }
}

class FullEfeSmokeTester(context: Context) {
    private val bundle = MobileBundle(context)

    fun run(): SmokeTestResult {
        val manifest = bundle.loadManifest()
        val samples = bundle.loadSmokeSamples()
        val model = bundle.materializeFullEfeModel("default")
        FullEfeOnnxRunner(model.file.absolutePath, height = model.height, width = model.width).use { runner ->
            val results = samples.map { sample ->
                var output = sample.references
                val elapsedNs = measureNanoTime {
                    output = runner.run(sample.inputs)
                }
                SmokeSampleResult(
                    sampleId = sample.id,
                    elapsedMs = elapsedNs / 1_000_000.0,
                    diffs = listOf(
                        SmokeOutputDiff("pred_origin_3d", maxAbsDiff(output.predOrigin3d, sample.references.predOrigin3d)),
                        SmokeOutputDiff("pred_gaze_vector", maxAbsDiff(output.predGazeVector, sample.references.predGazeVector)),
                        SmokeOutputDiff("pred_pog_screen", maxAbsDiff(output.predPogScreen, sample.references.predPogScreen)),
                        SmokeOutputDiff("ray_valid", maxAbsDiff(output.rayValid, sample.references.rayValid)),
                    ),
                )
            }
            return SmokeTestResult(
                bundleType = manifest.bundleType,
                defaultModel = manifest.defaultModel,
                maxAbsDiffThreshold = manifest.smokeMaxAbsDiffThreshold,
                fp32PassedByExport = manifest.fp32Passed,
                int8PassedByExport = manifest.int8Passed,
                dynamicInt8PassedByExport = manifest.dynamicInt8Passed,
                samples = results,
            )
        }
    }

    private fun maxAbsDiff(actual: FloatArray, expected: FloatArray): Float {
        require(actual.size == expected.size) { "Size mismatch: actual=${actual.size}, expected=${expected.size}" }
        var max = 0f
        for (index in actual.indices) {
            max = maxOf(max, abs(actual[index] - expected[index]))
        }
        return max
    }
}
