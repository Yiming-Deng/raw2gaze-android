package com.raw2gaze.android.model

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OnnxValue
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import java.io.Closeable
import java.nio.FloatBuffer
import java.util.EnumSet

class FullEfeOnnxRunner : Closeable {
    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val session: OrtSession
    private val height: Int
    private val width: Int

    constructor(
        modelBytes: ByteArray,
        options: RunnerOptions = RunnerOptions(),
        height: Int = 480,
        width: Int = 640,
    ) {
        this.height = height
        this.width = width
        session = environment.createSession(modelBytes, sessionOptions(options))
    }

    constructor(
        modelPath: String,
        options: RunnerOptions = RunnerOptions(),
        height: Int = 480,
        width: Int = 640,
    ) {
        this.height = height
        this.width = width
        session = environment.createSession(modelPath, sessionOptions(options))
    }

    fun run(inputs: FullEfeInputs): FullEfeOutputs {
        val inputTensors = linkedMapOf(
            "face_img" to tensor(inputs.faceImg, longArrayOf(1, 3, height.toLong(), width.toLong())),
            "resized_camera_matrix" to tensor(inputs.resizedCameraMatrix, longArrayOf(1, 3, 3)),
            "screen_transformation" to tensor(inputs.screenTransformation, longArrayOf(1, 4, 4)),
            "inv_screen_transformation" to tensor(inputs.invScreenTransformation, longArrayOf(1, 4, 4)),
        )
        try {
            val result = session.run(inputTensors)
            try {
                return FullEfeOutputs(
                    predOrigin3d = result.floatOutput("pred_origin_3d"),
                    predGazeVector = result.floatOutput("pred_gaze_vector"),
                    predPogScreen = result.floatOutput("pred_pog_screen"),
                    rayValid = result.floatOutput("ray_valid"),
                )
            } finally {
                result.close()
            }
        } finally {
            inputTensors.values.forEach { it.close() }
        }
    }

    override fun close() {
        session.close()
    }

    fun endProfiling(): String = session.endProfiling()

    private fun tensor(values: FloatArray, shape: LongArray): OnnxTensor {
        return OnnxTensor.createTensor(environment, FloatBuffer.wrap(values), shape)
    }

    private fun sessionOptions(options: RunnerOptions): OrtSession.SessionOptions {
        return OrtSession.SessionOptions().apply {
            if (options.intraOpThreads > 0) {
                setIntraOpNumThreads(options.intraOpThreads)
            }
            if (options.interOpThreads > 0) {
                setInterOpNumThreads(options.interOpThreads)
            }
            if (options.enableAllOptimizations) {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            }
            if (options.useNnapi) {
                val flags = EnumSet.noneOf(NNAPIFlags::class.java)
                if (options.nnapiUseFp16) {
                    flags.add(NNAPIFlags.USE_FP16)
                }
                addNnapi(flags)
            }
            options.profilingPrefix?.let { enableProfiling(it) }
        }
    }

    private fun OrtSession.Result.floatOutput(name: String): FloatArray {
        val value = this[name].orElseThrow { IllegalStateException("Missing ONNX output: $name") }
        return flattenFloatValue(value)
    }

    private fun flattenFloatValue(value: OnnxValue): FloatArray {
        val raw = (value as OnnxTensor).value
        val output = ArrayList<Float>()
        appendFloats(raw, output)
        return output.toFloatArray()
    }

    private fun appendFloats(value: Any?, output: MutableList<Float>) {
        when (value) {
            is FloatArray -> value.forEach { output.add(it) }
            is Array<*> -> value.forEach { appendFloats(it, output) }
            is Number -> output.add(value.toFloat())
            else -> throw IllegalStateException("Unsupported ONNX tensor value: ${value?.javaClass}")
        }
    }

}

data class RunnerOptions(
    val intraOpThreads: Int = 0,
    val interOpThreads: Int = 0,
    val enableAllOptimizations: Boolean = true,
    val useNnapi: Boolean = false,
    val nnapiUseFp16: Boolean = false,
    val profilingPrefix: String? = null,
)
