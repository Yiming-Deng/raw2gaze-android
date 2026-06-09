package com.raw2gaze.android.performance

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.raw2gaze.android.assets.GazeOnlyCandidateModel
import com.raw2gaze.android.assets.MobileBundle
import com.raw2gaze.android.model.FaceImagePreprocessor
import com.raw2gaze.android.model.FullEfeInputs
import com.raw2gaze.android.model.FullEfeOnnxRunner
import com.raw2gaze.android.model.GazeOnlyOnnxRunner
import com.raw2gaze.android.model.RunnerOptions
import kotlin.math.ceil
import kotlin.math.max
import kotlin.system.measureNanoTime

data class BenchmarkStats(
    val name: String,
    val samplesMs: List<Double>,
) {
    val count: Int = samplesMs.size
    val minMs: Double = samplesMs.minOrNull() ?: 0.0
    val maxMs: Double = samplesMs.maxOrNull() ?: 0.0
    val meanMs: Double = samplesMs.average().takeIf { !it.isNaN() } ?: 0.0
    val p50Ms: Double = percentile(50.0)
    val p90Ms: Double = percentile(90.0)
    val p95Ms: Double = percentile(95.0)
    val p99Ms: Double = percentile(99.0)

    fun format(prefix: String = "benchmark"): String {
        return "$prefix=$name count=$count min_ms=${minMs.fmt()} mean_ms=${meanMs.fmt()} " +
            "p50_ms=${p50Ms.fmt()} p90_ms=${p90Ms.fmt()} p95_ms=${p95Ms.fmt()} " +
            "p99_ms=${p99Ms.fmt()} max_ms=${maxMs.fmt()}"
    }

    private fun percentile(percent: Double): Double {
        if (samplesMs.isEmpty()) return 0.0
        val sorted = samplesMs.sorted()
        val rank = ceil((percent / 100.0) * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1]
    }
}

data class PerformanceBenchmarkResult(
    val warmup: Int,
    val iterations: Int,
    val candidateFilter: String?,
    val modelOnly: List<BenchmarkStats>,
    val preprocessExistingSize: BenchmarkStats,
    val preprocessResize: BenchmarkStats,
) {
    val bestModelOnly: BenchmarkStats = modelOnly.minBy { it.p95Ms }
    val targetFps: Double = if (bestModelOnly.p95Ms <= 0.0) 0.0 else 1000.0 / bestModelOnly.p95Ms
    val target10FpsMet: Boolean = bestModelOnly.p95Ms <= 100.0

    fun formatSummary(): String {
        return buildString {
            appendLine("benchmark_config=warmup:$warmup iterations:$iterations candidate_filter:${candidateFilter.orEmpty()}")
            modelOnly.forEach { appendLine(it.format()) }
            appendLine(preprocessExistingSize.format())
            appendLine(preprocessResize.format())
            appendLine("benchmark_best_model_only=${bestModelOnly.name} p95_ms=${bestModelOnly.p95Ms.fmt()}")
            appendLine("benchmark_model_only_p95_fps=${targetFps.fmt()} benchmark_target_10fps=${if (target10FpsMet) "PASS" else "FAIL"}")
            appendLine("benchmark_summary=${if (target10FpsMet) "PASS" else "FAIL"}")
        }
    }
}

class PerformanceBenchmark(private val context: Context) {
    private val bundle = MobileBundle(context)

    fun run(
        warmup: Int = 5,
        iterations: Int = 50,
        includeNnapi: Boolean = false,
        candidateOnly: Boolean = false,
        candidateFilter: String? = null,
    ): PerformanceBenchmarkResult {
        require(warmup >= 0) { "warmup must be non-negative" }
        require(iterations > 0) { "iterations must be positive" }
        val defaultModel = bundle.materializeFullEfeModel("default")
        val benchmarkInput = syntheticFullEfeInputs(defaultModel.height, defaultModel.width)

        val modelStats = if (candidateOnly) {
            benchmarkFullEfeCandidateIfPresent(warmup, iterations, includeNnapi, candidateFilter) +
                benchmarkGazeOnlyCandidatesIfPresent(benchmarkInput, warmup, iterations, includeNnapi, candidateFilter)
        } else {
            benchmarkModelOptions(
                modelPath = defaultModel.file.absolutePath,
                modelLabel = defaultModel.label,
                inputs = benchmarkInput,
                warmup = warmup,
                iterations = iterations,
                includeNnapi = includeNnapi,
                height = defaultModel.height,
                width = defaultModel.width,
            ) + benchmarkFullEfeCandidateIfPresent(warmup, iterations, includeNnapi, "int8") +
                benchmarkDynamicInt8IfPresent(benchmarkInput, warmup, iterations, includeNnapi) +
                benchmarkGazeOnlyCandidatesIfPresent(benchmarkInput, warmup, iterations, includeNnapi, candidateFilter)
        }

        val existingSizeBitmap = bitmapFromFaceImg(benchmarkInput, width = defaultModel.width, height = defaultModel.height)
        val resizeBitmap = Bitmap.createScaledBitmap(existingSizeBitmap, max(1, defaultModel.width / 2), max(1, defaultModel.height / 2), false)
        val existingStats = try {
            repeat(warmup) {
                FaceImagePreprocessor.bitmapToNchw(existingSizeBitmap, width = defaultModel.width, height = defaultModel.height)
            }
            BenchmarkStats(
                name = "preprocess_bitmap_${defaultModel.width}x${defaultModel.height}",
                samplesMs = runTimed(iterations) {
                    FaceImagePreprocessor.bitmapToNchw(existingSizeBitmap, width = defaultModel.width, height = defaultModel.height)
                },
            )
        } finally {
            existingSizeBitmap.recycle()
        }
        val resizeStats = try {
            repeat(warmup) {
                FaceImagePreprocessor.bitmapToNchw(resizeBitmap, width = defaultModel.width, height = defaultModel.height)
            }
            BenchmarkStats(
                name = "preprocess_resize_${resizeBitmap.width}x${resizeBitmap.height}_to_${defaultModel.width}x${defaultModel.height}",
                samplesMs = runTimed(iterations) {
                    FaceImagePreprocessor.bitmapToNchw(resizeBitmap, width = defaultModel.width, height = defaultModel.height)
                },
            )
        } finally {
            resizeBitmap.recycle()
        }

        return PerformanceBenchmarkResult(
            warmup = warmup,
            iterations = iterations,
            candidateFilter = candidateFilter,
            modelOnly = modelStats,
            preprocessExistingSize = existingStats,
            preprocessResize = resizeStats,
        )
    }

    private fun benchmarkModelOptions(
        modelPath: String,
        modelLabel: String,
        inputs: FullEfeInputs,
        warmup: Int,
        iterations: Int,
        includeNnapi: Boolean,
        height: Int = 480,
        width: Int = 640,
    ): List<BenchmarkStats> {
        val cpuOptions = listOf(
            "model_only_${modelLabel}_default" to RunnerOptions(intraOpThreads = 0, interOpThreads = 0),
            "model_only_${modelLabel}_intra1" to RunnerOptions(intraOpThreads = 1, interOpThreads = 1),
            "model_only_${modelLabel}_intra2" to RunnerOptions(intraOpThreads = 2, interOpThreads = 1),
            "model_only_${modelLabel}_intra4" to RunnerOptions(intraOpThreads = 4, interOpThreads = 1),
            "model_only_${modelLabel}_intra8" to RunnerOptions(intraOpThreads = 8, interOpThreads = 1),
        )
        val nnapiOptions = listOf(
            "model_only_${modelLabel}_nnapi" to RunnerOptions(useNnapi = true),
            "model_only_${modelLabel}_nnapi_fp16" to RunnerOptions(useNnapi = true, nnapiUseFp16 = true),
        )
        val options = if (includeNnapi) cpuOptions + nnapiOptions else cpuOptions
        return options.map { (name, runnerOptions) ->
            try {
                FullEfeOnnxRunner(modelPath, runnerOptions, height = height, width = width).use { runner ->
                    repeat(warmup) {
                        runner.run(inputs)
                    }
                    BenchmarkStats(
                        name = name,
                        samplesMs = runTimed(iterations) {
                            runner.run(inputs)
                        },
                    )
                }
            } catch (_: Throwable) {
                BenchmarkStats(name = "${name}_unavailable", samplesMs = emptyList())
            }
        }
    }

    private fun benchmarkDynamicInt8IfPresent(
        inputs: FullEfeInputs,
        warmup: Int,
        iterations: Int,
        includeNnapi: Boolean,
    ): List<BenchmarkStats> {
        val dynamicModel = bundle.materializeDynamicInt8ModelFile() ?: return emptyList()
        return benchmarkModelOptions(
            modelPath = dynamicModel.absolutePath,
            modelLabel = "dynamic_int8",
            inputs = inputs,
            warmup = warmup,
            iterations = iterations,
            includeNnapi = includeNnapi,
        )
    }

    private fun benchmarkFullEfeCandidateIfPresent(
        warmup: Int,
        iterations: Int,
        includeNnapi: Boolean,
        candidateKey: String?,
    ): List<BenchmarkStats> {
        val key = candidateKey?.trim().orEmpty()
        if (key.isBlank()) {
            return emptyList()
        }
        return runCatching {
            val selected = bundle.materializeFullEfeModel(key)
            val inputs = syntheticFullEfeInputs(selected.height, selected.width)
            benchmarkModelOptions(
                modelPath = selected.file.absolutePath,
                modelLabel = selected.label,
                inputs = inputs,
                warmup = warmup,
                iterations = iterations,
                includeNnapi = includeNnapi,
                height = selected.height,
                width = selected.width,
            )
        }.getOrDefault(emptyList())
    }

    private fun benchmarkGazeOnlyCandidatesIfPresent(
        inputs: FullEfeInputs,
        warmup: Int,
        iterations: Int,
        includeNnapi: Boolean,
        candidateFilter: String?,
    ): List<BenchmarkStats> {
        return bundle.materializeGazeOnlyCandidateModels(candidateFilter).flatMap { candidate ->
            val faceImg = candidateFaceImg(inputs, candidate)
            benchmarkGazeOnlyModelOptions(
                candidate = candidate,
                faceImg = faceImg,
                warmup = warmup,
                iterations = iterations,
                includeNnapi = includeNnapi,
            )
        }
    }

    private fun benchmarkGazeOnlyModelOptions(
        candidate: GazeOnlyCandidateModel,
        faceImg: FloatArray,
        warmup: Int,
        iterations: Int,
        includeNnapi: Boolean,
    ): List<BenchmarkStats> {
        val modelLabel = candidate.label
        val cpuOptions = listOf(
            "model_only_${modelLabel}_default" to RunnerOptions(intraOpThreads = 0, interOpThreads = 0),
            "model_only_${modelLabel}_intra1" to RunnerOptions(intraOpThreads = 1, interOpThreads = 1),
            "model_only_${modelLabel}_intra2" to RunnerOptions(intraOpThreads = 2, interOpThreads = 1),
            "model_only_${modelLabel}_intra4" to RunnerOptions(intraOpThreads = 4, interOpThreads = 1),
            "model_only_${modelLabel}_intra8" to RunnerOptions(intraOpThreads = 8, interOpThreads = 1),
        )
        val nnapiOptions = listOf(
            "model_only_${modelLabel}_nnapi" to RunnerOptions(useNnapi = true),
            "model_only_${modelLabel}_nnapi_fp16" to RunnerOptions(useNnapi = true, nnapiUseFp16 = true),
        )
        val options = if (includeNnapi) cpuOptions + nnapiOptions else cpuOptions
        return options.map { (name, runnerOptions) ->
            try {
                GazeOnlyOnnxRunner(
                    modelPath = candidate.file.absolutePath,
                    height = candidate.height,
                    width = candidate.width,
                    options = runnerOptions,
                ).use { runner ->
                    repeat(warmup) {
                        runner.run(faceImg)
                    }
                    BenchmarkStats(
                        name = name,
                        samplesMs = runTimed(iterations) {
                            runner.run(faceImg)
                        },
                    )
                }
            } catch (_: Throwable) {
                BenchmarkStats(name = "${name}_unavailable", samplesMs = emptyList())
            }
        }
    }

    private fun candidateFaceImg(inputs: FullEfeInputs, candidate: GazeOnlyCandidateModel): FloatArray {
        if (candidate.height == 480 && candidate.width == 640) {
            return inputs.faceImg
        }
        val source = bitmapFromFaceImg(inputs, width = 640, height = 480)
        return try {
            FaceImagePreprocessor.bitmapToNchw(source, width = candidate.width, height = candidate.height)
        } finally {
            source.recycle()
        }
    }

    private fun runTimed(iterations: Int, block: () -> Unit): List<Double> {
        return List(iterations) {
            measureNanoTime { block() } / 1_000_000.0
        }
    }

    private fun bitmapFromFaceImg(inputs: FullEfeInputs, width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        val channelSize = width * height
        for (index in pixels.indices) {
            val r = denormalize(inputs.faceImg[index], 0.485f, 0.229f)
            val g = denormalize(inputs.faceImg[channelSize + index], 0.456f, 0.224f)
            val b = denormalize(inputs.faceImg[2 * channelSize + index], 0.406f, 0.225f)
            pixels[index] = Color.rgb(r, g, b)
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }

    private fun denormalize(value: Float, mean: Float, std: Float): Int {
        return (max(0f, minOf(1f, value * std + mean)) * 255f).toInt().coerceIn(0, 255)
    }
}

private fun Double.fmt(): String = "%.3f".format(this)
