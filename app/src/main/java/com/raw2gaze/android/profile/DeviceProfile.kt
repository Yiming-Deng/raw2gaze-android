package com.raw2gaze.android.profile

import com.raw2gaze.android.geometry.GeometryMath
import com.raw2gaze.android.geometry.RotationDeg
import com.raw2gaze.android.geometry.Vec3
import org.json.JSONArray
import org.json.JSONObject

data class ScreenSpec(
    val widthMm: Float,
    val heightMm: Float,
    val widthPx: Int,
    val heightPx: Int,
) {
    val pxPerMm: FloatArray = floatArrayOf(widthPx / widthMm, heightPx / heightMm)
}

data class CameraIntrinsics(
    val cameraMatrix: FloatArray,
    val distCoeffs: FloatArray,
    val imageWidth: Int,
    val imageHeight: Int,
    val source: String,
    val reprojectionError: Float? = null,
)

data class CameraExtrinsics(
    val referencePoint: String,
    val runtimeReferencePoint: String,
    val screenTopCenterMm: Vec3,
    val screenRotationDeg: RotationDeg,
    val screenTransformation: FloatArray,
    val invScreenTransformation: FloatArray,
)

data class DeviceProfile(
    val profileName: String,
    val screen: ScreenSpec,
    val cameraIntrinsics: CameraIntrinsics,
    val cameraExtrinsics: CameraExtrinsics,
    val baseDisplayRotation: Int = 0,
) {
    fun toJson(): JSONObject {
        return JSONObject()
            .put("profile_name", profileName)
            .put("screen", JSONObject()
                .put("width_mm", screen.widthMm)
                .put("height_mm", screen.heightMm)
                .put("width_px", screen.widthPx)
                .put("height_px", screen.heightPx))
            .put("camera_intrinsics", JSONObject()
                .put("camera_matrix", flatArray(cameraIntrinsics.cameraMatrix))
                .put("dist_coeffs", flatArray(cameraIntrinsics.distCoeffs))
                .put("image_width", cameraIntrinsics.imageWidth)
                .put("image_height", cameraIntrinsics.imageHeight)
                .put("source", cameraIntrinsics.source)
                .put("reprojection_error", cameraIntrinsics.reprojectionError))
            .put("camera_extrinsics", JSONObject()
                .put("reference_point", cameraExtrinsics.referencePoint)
                .put("runtime_reference_point", cameraExtrinsics.runtimeReferencePoint)
                .put("screen_top_center_mm", vec3(cameraExtrinsics.screenTopCenterMm))
                .put("screen_rotation_deg", rotation(cameraExtrinsics.screenRotationDeg))
                .put("screen_transformation", flatArray(cameraExtrinsics.screenTransformation))
                .put("inv_screen_transformation", flatArray(cameraExtrinsics.invScreenTransformation)))
            .put("base_display_rotation", baseDisplayRotation)
    }

    companion object {
        fun fromMeasuredExtrinsics(
            profileName: String,
            screen: ScreenSpec,
            cameraIntrinsics: CameraIntrinsics,
            screenTopCenterMm: Vec3,
            screenRotationDeg: RotationDeg,
            baseDisplayRotation: Int = 0,
        ): DeviceProfile {
            val transforms = GeometryMath.buildRuntimeScreenTransforms(
                positionTopCenterMm = screenTopCenterMm,
                rotationDeg = screenRotationDeg,
                screenWidthMm = screen.widthMm,
            )
            return DeviceProfile(
                profileName = profileName,
                screen = screen,
                cameraIntrinsics = cameraIntrinsics,
                cameraExtrinsics = CameraExtrinsics(
                    referencePoint = "screen_top_center",
                    runtimeReferencePoint = "screen_top_left",
                    screenTopCenterMm = screenTopCenterMm,
                    screenRotationDeg = screenRotationDeg,
                    screenTransformation = transforms.screenTransformation,
                    invScreenTransformation = transforms.invScreenTransformation,
                ),
                baseDisplayRotation = baseDisplayRotation,
            )
        }

        fun fromJson(json: JSONObject): DeviceProfile {
            val screenJson = json.getJSONObject("screen")
            val intrinsicsJson = json.getJSONObject("camera_intrinsics")
            val extrinsicsJson = json.getJSONObject("camera_extrinsics")
            return DeviceProfile(
                profileName = json.getString("profile_name"),
                screen = ScreenSpec(
                    widthMm = screenJson.getDouble("width_mm").toFloat(),
                    heightMm = screenJson.getDouble("height_mm").toFloat(),
                    widthPx = screenJson.getInt("width_px"),
                    heightPx = screenJson.getInt("height_px"),
                ),
                cameraIntrinsics = CameraIntrinsics(
                    cameraMatrix = floatArray(intrinsicsJson.getJSONArray("camera_matrix")),
                    distCoeffs = floatArray(intrinsicsJson.getJSONArray("dist_coeffs")),
                    imageWidth = intrinsicsJson.getInt("image_width"),
                    imageHeight = intrinsicsJson.getInt("image_height"),
                    source = intrinsicsJson.getString("source"),
                    reprojectionError = if (intrinsicsJson.isNull("reprojection_error")) null else intrinsicsJson.getDouble("reprojection_error").toFloat(),
                ),
                cameraExtrinsics = CameraExtrinsics(
                    referencePoint = extrinsicsJson.getString("reference_point"),
                    runtimeReferencePoint = extrinsicsJson.getString("runtime_reference_point"),
                    screenTopCenterMm = vec3(extrinsicsJson.getJSONObject("screen_top_center_mm")),
                    screenRotationDeg = rotation(extrinsicsJson.getJSONObject("screen_rotation_deg")),
                    screenTransformation = floatArray(extrinsicsJson.getJSONArray("screen_transformation")),
                    invScreenTransformation = floatArray(extrinsicsJson.getJSONArray("inv_screen_transformation")),
                ),
                baseDisplayRotation = json.optInt("base_display_rotation", 0),
            )
        }

        private fun vec3(json: JSONObject): Vec3 = Vec3(
            x = json.getDouble("x").toFloat(),
            y = json.getDouble("y").toFloat(),
            z = json.getDouble("z").toFloat(),
        )

        private fun rotation(json: JSONObject): RotationDeg = RotationDeg(
            pitch = json.getDouble("pitch").toFloat(),
            yaw = json.getDouble("yaw").toFloat(),
            roll = json.getDouble("roll").toFloat(),
        )

        private fun vec3(value: Vec3): JSONObject = JSONObject()
            .put("x", value.x)
            .put("y", value.y)
            .put("z", value.z)

        private fun rotation(value: RotationDeg): JSONObject = JSONObject()
            .put("pitch", value.pitch)
            .put("yaw", value.yaw)
            .put("roll", value.roll)

        private fun flatArray(values: FloatArray): JSONArray {
            val json = JSONArray()
            values.forEach { json.put(it.toDouble()) }
            return json
        }

        private fun floatArray(json: JSONArray): FloatArray {
            return FloatArray(json.length()) { index -> json.getDouble(index).toFloat() }
        }
    }
}
