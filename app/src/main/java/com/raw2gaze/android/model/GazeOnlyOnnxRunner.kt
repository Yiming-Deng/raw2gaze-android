package com.raw2gaze.android.model

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OnnxValue
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import java.io.Closeable
import java.nio.FloatBuffer
import java.util.EnumSet

class GazeOnlyOnnxRunner(
    modelPath: String,
    private val height: Int = 480,
    private val width: Int = 640,
    options: RunnerOptions = RunnerOptions(),
) : Closeable {
    private val environment: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val session: OrtSession = environment.createSession(modelPath, sessionOptions(options))

    fun run(faceImg: FloatArray): FloatArray {
        val input = OnnxTensor.createTensor(environment, FloatBuffer.wrap(faceImg), longArrayOf(1, 3, height.toLong(), width.toLong()))
        try {
            val result = session.run(mapOf("face_img" to input))
            try {
                return result.floatOutput("pred_gaze_vector")
            } finally {
                result.close()
            }
        } finally {
            input.close()
        }
    }

    override fun close() {
        session.close()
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
