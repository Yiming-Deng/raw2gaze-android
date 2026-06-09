package com.raw2gaze.android.performance

import ai.onnxruntime.OrtEnvironment
import android.content.Context
import com.raw2gaze.android.assets.MobileBundle
import com.raw2gaze.android.model.FullEfeInputs
import com.raw2gaze.android.model.FullEfeOnnxRunner
import com.raw2gaze.android.model.RunnerOptions
import java.io.File
import kotlin.system.measureNanoTime
import org.json.JSONArray
import org.json.JSONObject

data class AndroidProfileProbeResult(
    val summary: String,
    val cpuProfile: File?,
    val nnapiProfile: File?,
)

class AndroidProfileProbe(private val context: Context) {
    private val bundle = MobileBundle(context)

    fun run(warmup: Int = 2, iterations: Int = 8): AndroidProfileProbeResult {
        val model = bundle.materializeFullEfeModel("int8")
        val inputs = syntheticFullEfeInputs(model.height, model.width)
        val availableProviders = OrtEnvironment.getAvailableProviders().joinToString(",")
        val runtimeVersion = OrtEnvironment.getEnvironment().version
        val cpu = profileRun(
            label = "cpu_intra4",
            modelPath = model.file.absolutePath,
            height = model.height,
            width = model.width,
            inputs = inputs,
            options = RunnerOptions(intraOpThreads = 4, interOpThreads = 1),
            warmup = warmup,
            iterations = iterations,
        ) { FullEfeOnnxRunner(model.file.absolutePath, it, model.height, model.width) }
        val nnapi = profileRun(
            label = "nnapi",
            modelPath = model.file.absolutePath,
            height = model.height,
            width = model.width,
            inputs = inputs,
            options = RunnerOptions(useNnapi = true),
            warmup = warmup,
            iterations = iterations,
        ) { FullEfeOnnxRunner(model.file.absolutePath, it, model.height, model.width) }
        val lines = buildList {
            add("android_profile_runtime=onnxruntime-android version=$runtimeVersion available_providers=$availableProviders")
            add("android_profile_model=${model.file.name} label=${model.label} bytes=${model.file.length()} input_shape=1x3x${model.height}x${model.width}")
            add(cpu.format("android_profile_cpu"))
            add(nnapi.format("android_profile_nnapi"))
            add("android_profile_summary=PASS")
        }.joinToString("\n")
        return AndroidProfileProbeResult(lines, cpu.profileFile, nnapi.profileFile)
    }

    private fun profileRun(
        label: String,
        modelPath: String,
        height: Int,
        width: Int,
        inputs: FullEfeInputs,
        options: RunnerOptions,
        warmup: Int,
        iterations: Int,
        factory: (RunnerOptions) -> FullEfeOnnxRunner,
    ): ProfileRunSummary {
        val profilePrefix = File(context.filesDir, "ort_profile_${label}_${System.currentTimeMillis()}").absolutePath
        val runOptions = options.copy(profilingPrefix = profilePrefix)
        val samples = ArrayList<Double>()
        val profilePath = runCatching {
            factory(runOptions).use { runner ->
                repeat(warmup) { runner.run(inputs) }
                repeat(iterations) {
                    val ms = measureNanoTime { runner.run(inputs) } / 1_000_000.0
                    samples += ms
                }
                runner.endProfiling()
            }
        }.getOrElse { error ->
            return ProfileRunSummary(
                label = label,
                available = false,
                error = error.message ?: error::class.java.simpleName,
                samplesMs = emptyList(),
                profileFile = null,
                providers = emptyMap(),
                cpuFallbackOps = emptyMap(),
                largestCpuGroup = "",
            )
        }
        val profileFile = File(profilePath)
        val profile = parseProfile(profileFile)
        return ProfileRunSummary(
            label = label,
            available = true,
            error = "",
            samplesMs = samples,
            profileFile = profileFile,
            providers = profile.providers,
            cpuFallbackOps = profile.cpuFallbackOps,
            largestCpuGroup = profile.largestCpuGroup,
        )
    }

    private fun parseProfile(file: File): ParsedProfile {
        if (!file.exists()) {
            return ParsedProfile(emptyMap(), emptyMap(), "")
        }
        val events = JSONArray(file.readText())
        val providers = linkedMapOf<String, Int>()
        val cpuOps = linkedMapOf<String, Int>()
        val cpuGroup = ArrayList<String>()
        var largestCpuGroup = emptyList<String>()
        for (index in 0 until events.length()) {
            val event = events.optJSONObject(index) ?: continue
            if (event.optString("cat") != "Node") continue
            val args = event.optJSONObject("args") ?: JSONObject()
            val provider = args.optString("provider").ifBlank { "unknown" }
            providers[provider] = (providers[provider] ?: 0) + 1
            val opName = nodeOpName(event.optString("name"))
            if (provider.contains("CPU", ignoreCase = true)) {
                cpuOps[opName] = (cpuOps[opName] ?: 0) + 1
                cpuGroup += opName
            } else {
                if (cpuGroup.size > largestCpuGroup.size) largestCpuGroup = cpuGroup.toList()
                cpuGroup.clear()
            }
        }
        if (cpuGroup.size > largestCpuGroup.size) largestCpuGroup = cpuGroup.toList()
        return ParsedProfile(
            providers = providers,
            cpuFallbackOps = cpuOps,
            largestCpuGroup = largestCpuGroup.joinToString(">").take(240),
        )
    }

    private fun nodeOpName(name: String): String {
        val kernelSuffix = "_kernel_time"
        val clean = name.removeSuffix(kernelSuffix)
        return clean.substringAfterLast('/').substringBefore('_')
            .ifBlank { clean.take(64) }
    }
}

private data class ParsedProfile(
    val providers: Map<String, Int>,
    val cpuFallbackOps: Map<String, Int>,
    val largestCpuGroup: String,
)

private data class ProfileRunSummary(
    val label: String,
    val available: Boolean,
    val error: String,
    val samplesMs: List<Double>,
    val profileFile: File?,
    val providers: Map<String, Int>,
    val cpuFallbackOps: Map<String, Int>,
    val largestCpuGroup: String,
) {
    private val stats = BenchmarkStats(label, samplesMs)

    fun format(prefix: String): String {
        if (!available) return "$prefix available=false error=${error.replace('\n', ' ')}"
        val providerText = providers.entries.joinToString(",") { "${it.key}:${it.value}" }.ifBlank { "none" }
        val fallbackText = cpuFallbackOps.entries
            .sortedByDescending { it.value }
            .take(24)
            .joinToString(",") { "${it.key}:${it.value}" }
            .ifBlank { "none" }
        val fps = if (stats.p95Ms > 0.0) 1000.0 / stats.p95Ms else 0.0
        return "$prefix available=true count=${stats.count} min_ms=${stats.minMs.fmt()} mean_ms=${stats.meanMs.fmt()} " +
            "p50_ms=${stats.p50Ms.fmt()} p90_ms=${stats.p90Ms.fmt()} p95_ms=${stats.p95Ms.fmt()} " +
            "p99_ms=${stats.p99Ms.fmt()} max_ms=${stats.maxMs.fmt()} p95_fps=${fps.fmt()} " +
            "providers=$providerText cpu_fallback_ops=$fallbackText largest_cpu_group=${largestCpuGroup.ifBlank { "none" }} " +
            "profile=${profileFile?.absolutePath.orEmpty()}"
    }
}

private fun Double.fmt(): String = "%.3f".format(this)
