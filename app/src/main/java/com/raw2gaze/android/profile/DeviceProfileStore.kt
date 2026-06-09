package com.raw2gaze.android.profile

import android.content.Context
import org.json.JSONObject

class DeviceProfileStore(context: Context) {
    private val preferences = context.getSharedPreferences("raw2gaze_device_profile", Context.MODE_PRIVATE)

    fun save(profile: DeviceProfile) {
        preferences.edit()
            .putString(KEY_PROFILE, profile.toJson().toString())
            .apply()
    }

    fun load(): DeviceProfile? {
        val raw = preferences.getString(KEY_PROFILE, null) ?: return null
        return DeviceProfile.fromJson(JSONObject(raw))
    }

    fun clear() {
        preferences.edit().remove(KEY_PROFILE).apply()
    }

    private companion object {
        const val KEY_PROFILE = "profile"
    }
}
