package com.raw2gaze.android.calibration

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class CalibrationModelStore(context: Context) {
    private val preferences = context.getSharedPreferences("raw2gaze_calibration", Context.MODE_PRIVATE)

    fun save(model: CalibrationModel): Boolean {
        if (!model.isUsable()) return false
        return preferences.edit()
            .putString(KEY_MODEL, JSONObject()
                .put("coeff_x", model.coeffX.toJson())
                .put("coeff_y", model.coeffY.toJson())
                .put("target_space", model.targetSpace)
                .toString())
            .commit()
    }

    fun load(): CalibrationModel? {
        val raw = preferences.getString(KEY_MODEL, null) ?: return null
        val json = JSONObject(raw)
        val model = CalibrationModel(
            coeffX = json.getJSONArray("coeff_x").toFloatArray(),
            coeffY = json.getJSONArray("coeff_y").toFloatArray(),
            targetSpace = json.optString("target_space", CalibrationModel.TARGET_SPACE_SCREEN_PX),
        )
        if (!model.isUsable()) {
            clear()
            return null
        }
        return model
    }

    fun clear() {
        preferences.edit().remove(KEY_MODEL).apply()
    }

    private fun FloatArray.toJson(): JSONArray {
        val json = JSONArray()
        forEach { json.put(it.toDouble()) }
        return json
    }

    private fun JSONArray.toFloatArray(): FloatArray {
        return FloatArray(length()) { index -> getDouble(index).toFloat() }
    }

    private companion object {
        const val KEY_MODEL = "model"
    }
}
