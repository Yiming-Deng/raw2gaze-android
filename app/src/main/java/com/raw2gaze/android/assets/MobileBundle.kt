package com.raw2gaze.android.assets

import android.content.Context
import com.raw2gaze.android.model.FullEfeInputs
import com.raw2gaze.android.model.FullEfeOutputs
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class MobileBundleManifest(
    val bundleType: String,
    val defaultModel: String,
    val smokeVectorsDir: String,
    val smokeMaxAbsDiffThreshold: Float,
    val fp32Passed: Boolean,
    val int8Passed: Boolean,
    val dynamicInt8Passed: Boolean,
)

data class SmokeVectorSample(
    val id: String,
    val inputs: FullEfeInputs,
    val references: FullEfeOutputs,
)

data class GazeOnlyCandidateModel(
    val label: String,
    val file: File,
    val height: Int,
    val width: Int,
)

data class FullEfeModel(
    val label: String,
    val file: File,
    val height: Int,
    val width: Int,
)

class MobileBundle(context: Context, private val root: String = "mobile_bundle") {
    private val context = context.applicationContext
    private val assets = context.assets

    fun loadManifest(): MobileBundleManifest {
        val json = readJson("$root/mobile_bundle_manifest.json")
        return MobileBundleManifest(
            bundleType = json.getString("bundle_type"),
            defaultModel = json.getString("default_model"),
            smokeVectorsDir = json.getString("smoke_vectors"),
            smokeMaxAbsDiffThreshold = json.optDouble("smoke_max_abs_diff_threshold", 1e-3).toFloat(),
            fp32Passed = json.getJSONObject("fp32").getBoolean("passed"),
            int8Passed = json.getJSONObject("int8").getBoolean("passed"),
            dynamicInt8Passed = json.optJSONObject("dynamic_int8")?.getBoolean("passed") ?: false,
        )
    }

    fun loadDefaultModelBytes(): ByteArray {
        val modelName = defaultFullEfeModelName(readJson("$root/mobile_bundle_manifest.json"))
        return readBytes("$root/$modelName")
    }

    fun materializeDefaultModelFile(): File {
        val modelName = defaultFullEfeModelName(readJson("$root/mobile_bundle_manifest.json"))
        return materializeModelFile(modelName)
    }

    fun materializeFullEfeModelFile(modelKey: String): File {
        return materializeFullEfeModel(modelKey).file
    }

    fun fullEfeModelName(modelKey: String): String? {
        val normalizedKey = modelKey.trim().lowercase()
        val manifestJson = readJson("$root/mobile_bundle_manifest.json")
        val modelJson = when (normalizedKey) {
            "", "default" -> defaultFullEfeModelObject(manifestJson)
            "fp32" -> modelObject("fp32", manifestJson.optJSONObject("fp32")?.optString("model").orEmpty(), manifestJson.optJSONObject("fp32"))
            "int8", "static_int8" -> modelObject("static_int8", manifestJson.optJSONObject("int8")?.optString("model").orEmpty(), manifestJson.optJSONObject("int8"))
            "dynamic_int8" -> modelObject("dynamic_int8", manifestJson.optJSONObject("dynamic_int8")?.optString("model").orEmpty(), manifestJson.optJSONObject("dynamic_int8"))
            else -> findFullEfeCandidate(manifestJson, normalizedKey)
        }
        return modelJson?.optString("model")?.takeIf { it.isNotBlank() }
    }

    fun isFullEfeModelAvailable(modelKey: String): Boolean {
        val modelName = fullEfeModelName(modelKey) ?: return false
        return isModelAvailable(modelName)
    }

    fun materializeFullEfeModel(modelKey: String): FullEfeModel {
        val normalizedKey = modelKey.trim().lowercase()
        val manifestJson = readJson("$root/mobile_bundle_manifest.json")
        val modelJson = when (normalizedKey) {
            "", "default" -> defaultFullEfeModelObject(manifestJson)
            "fp32" -> modelObject("fp32", manifestJson.optJSONObject("fp32")?.optString("model").orEmpty(), manifestJson.optJSONObject("fp32"))
            "int8", "static_int8" -> modelObject("static_int8", manifestJson.optJSONObject("int8")?.optString("model").orEmpty(), manifestJson.optJSONObject("int8"))
            "dynamic_int8" -> modelObject("dynamic_int8", manifestJson.optJSONObject("dynamic_int8")?.optString("model").orEmpty(), manifestJson.optJSONObject("dynamic_int8"))
            else -> findFullEfeCandidate(manifestJson, normalizedKey)
        } ?: throw IllegalArgumentException("No full EFE model configured for key: $modelKey")
        val model = modelJson.getString("model")
        val inputShape = modelJson.optJSONArray("input_shape")
        val height = inputShape?.optInt(2, 480) ?: 480
        val width = inputShape?.optInt(3, 640) ?: 640
        return FullEfeModel(
            label = modelJson.optString("label", normalizedKey.ifBlank { "default" }),
            file = materializeModelFile(model),
            height = height,
            width = width,
        )
    }

    fun materializeDynamicInt8ModelFile(): File? {
        val manifestJson = readJson("$root/mobile_bundle_manifest.json")
        val model = manifestJson.optJSONObject("dynamic_int8")?.optString("model").orEmpty()
        if (model.isBlank()) {
            return null
        }
        return runCatching { materializeModelFile(model) }.getOrNull()
    }

    fun materializeGazeOnlyCandidateModels(labelFilter: String? = null): List<GazeOnlyCandidateModel> {
        val manifestJson = readJson("$root/mobile_bundle_manifest.json")
        val candidates = manifestJson.optJSONArray("gaze_only_candidates") ?: return emptyList()
        return List(candidates.length()) { index ->
            candidates.getJSONObject(index)
        }.mapNotNull { candidate ->
            val label = candidate.optString("label").orEmpty()
            val model = candidate.optString("model").orEmpty()
            val normalizedFilter = labelFilter?.trim().orEmpty()
            if (label.isBlank() || model.isBlank()) {
                null
            } else if (normalizedFilter.isNotEmpty() && !label.contains(normalizedFilter, ignoreCase = true)) {
                null
            } else {
                runCatching {
                    val inputShape = candidate.optJSONArray("input_shape")
                    val height = inputShape?.optInt(2, 480) ?: 480
                    val width = inputShape?.optInt(3, 640) ?: 640
                    GazeOnlyCandidateModel(
                        label = label,
                        file = materializeModelFile(model),
                        height = height,
                        width = width,
                    )
                }.getOrNull()
            }
        }
    }

    private fun modelObject(label: String, model: String, source: JSONObject?): JSONObject? {
        if (model.isBlank()) {
            return null
        }
        val output = JSONObject()
        output.put("label", label)
        output.put("model", model)
        val inputShape = source?.optJSONArray("input_shape")
        if (inputShape != null) {
            output.put("input_shape", inputShape)
        }
        return output
    }

    private fun defaultFullEfeModelName(manifestJson: JSONObject): String {
        return defaultFullEfeModelObject(manifestJson)?.getString("model")
            ?: throw IllegalStateException("No default full EFE model configured.")
    }

    private fun defaultFullEfeModelObject(manifestJson: JSONObject): JSONObject? {
        val explicitDefault = manifestJson.optString("default_model").trim()
        val explicitDefaultSection = findModelSection(manifestJson, explicitDefault)
        if (explicitDefault.isNotBlank() && explicitDefaultSection?.optBoolean("passed", false) == true) {
            return modelObject("default", explicitDefault, explicitDefaultSection)
        }

        val fp32 = manifestJson.optJSONObject("fp32")
        val fp32Model = fp32?.optString("model").orEmpty()
        if (fp32Model.isNotBlank() && fp32?.optBoolean("passed", false) == true) {
            return modelObject("default_fp32", fp32Model, fp32)
        }

        if (explicitDefault.isNotBlank()) {
            return modelObject("default", explicitDefault, explicitDefaultSection ?: fp32)
        }
        return null
    }

    private fun findModelSection(manifestJson: JSONObject, modelName: String): JSONObject? {
        if (modelName.isBlank()) return null
        return listOf("fp32", "int8", "dynamic_int8")
            .mapNotNull { manifestJson.optJSONObject(it) }
            .firstOrNull { it.optString("model") == modelName }
    }

    private fun findFullEfeCandidate(manifestJson: JSONObject, normalizedKey: String): JSONObject? {
        val candidates = manifestJson.optJSONArray("full_efe_candidates") ?: return null
        for (index in 0 until candidates.length()) {
            val candidate = candidates.getJSONObject(index)
            val label = candidate.optString("label").trim().lowercase()
            if (label == normalizedKey) {
                return candidate
            }
        }
        return null
    }

    fun materializeModelFile(modelName: String): File {
        val outputDir = File(context.filesDir, root)
        val output = File(outputDir, modelName)
        val assetLength = assetLength("$root/$modelName")
        val shouldCopyAsset = assetLength != null && (!output.exists() || output.length() != assetLength)
        if (shouldCopyAsset || !output.exists() || output.length() <= 0L) {
            outputDir.mkdirs()
            val copiedFromAssets = runCatching {
                assets.open("$root/$modelName").use { input ->
                    output.outputStream().use { fileOut -> input.copyTo(fileOut) }
                }
            }.isSuccess
            if (!copiedFromAssets) {
                if (output.exists() && output.length() <= 0L) {
                    output.delete()
                }
                val externalModel = externalModelCandidates(modelName).firstOrNull { it.exists() && it.length() > 0L }
                    ?: throw IllegalStateException("Model not found in assets or external model directory: $modelName")
                return externalModel
            }
        }
        return output
    }

    private fun assetLength(path: String): Long? {
        return runCatching {
            assets.openFd(path).use { it.length }
        }.getOrNull()
    }

    private fun isModelAvailable(modelName: String): Boolean {
        if (externalModelCandidates(modelName).any { it.exists() && it.length() > 0L }) {
            return true
        }
        return runCatching {
            assets.openFd("$root/$modelName").use { true }
        }.getOrElse {
            runCatching {
                assets.open("$root/$modelName").use { true }
            }.getOrDefault(false)
        }
    }

    private fun externalModelCandidates(modelName: String): List<File> {
        val appExternalModels = context.getExternalFilesDir(null)?.let { File(File(it, "models"), modelName) }
        val appInternalModels = File(File(context.filesDir, "models"), modelName)
        return listOfNotNull(appExternalModels, appInternalModels)
    }

    fun loadSmokeSamples(): List<SmokeVectorSample> {
        val manifest = loadManifest()
        val vectorsRoot = "$root/${manifest.smokeVectorsDir}"
        val vectorsJson = readJson("$vectorsRoot/manifest.json")
        val samplesJson = vectorsJson.getJSONArray("samples")
        return List(samplesJson.length()) { index ->
            val sampleJson = samplesJson.getJSONObject(index)
            SmokeVectorSample(
                id = sampleJson.getString("id"),
                inputs = FullEfeInputs(
                    faceImg = readFloatAsset(vectorsRoot, sampleJson, "inputs", "face_img"),
                    resizedCameraMatrix = readFloatAsset(vectorsRoot, sampleJson, "inputs", "resized_camera_matrix"),
                    screenTransformation = readFloatAsset(vectorsRoot, sampleJson, "inputs", "screen_transformation"),
                    invScreenTransformation = readFloatAsset(vectorsRoot, sampleJson, "inputs", "inv_screen_transformation"),
                ),
                references = FullEfeOutputs(
                    predOrigin3d = readFloatAsset(vectorsRoot, sampleJson, "outputs", "pred_origin_3d"),
                    predGazeVector = readFloatAsset(vectorsRoot, sampleJson, "outputs", "pred_gaze_vector"),
                    predPogScreen = readFloatAsset(vectorsRoot, sampleJson, "outputs", "pred_pog_screen"),
                    rayValid = readFloatAsset(vectorsRoot, sampleJson, "outputs", "ray_valid"),
                ),
            )
        }
    }

    private fun readFloatAsset(root: String, sampleJson: JSONObject, section: String, name: String): FloatArray {
        val fileName = sampleJson.getJSONObject(section).getJSONObject(name).getString("raw")
        return bytesToFloatArray(readBytes("$root/$fileName"))
    }

    private fun readJson(path: String): JSONObject {
        return JSONObject(String(readBytes(path), Charsets.UTF_8))
    }

    private fun readBytes(path: String): ByteArray {
        return assets.open(path).use { it.readBytes() }
    }

    private fun bytesToFloatArray(bytes: ByteArray): FloatArray {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
        return FloatArray(buffer.remaining()).also { buffer.get(it) }
    }
}
