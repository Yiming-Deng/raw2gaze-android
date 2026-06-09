package com.raw2gaze.android.profile

import com.raw2gaze.android.geometry.RotationDeg
import com.raw2gaze.android.geometry.Vec3

data class DeviceSetupDraft(
    var profileName: String = "android_device",
    var screen: ScreenSpec? = null,
    var cameraIntrinsics: CameraIntrinsics? = null,
    var screenTopCenterMm: Vec3? = null,
    var screenRotationDeg: RotationDeg = RotationDeg(pitch = 0f, yaw = 0f, roll = 0f),
) {
    fun buildProfile(): DeviceProfile {
        val finalScreen = requireNotNull(screen) { "Screen spec is required." }
        val finalIntrinsics = requireNotNull(cameraIntrinsics) { "Camera intrinsics are required." }
        val finalTopCenter = requireNotNull(screenTopCenterMm) { "Screen top-center position is required." }
        return DeviceProfile.fromMeasuredExtrinsics(
            profileName = profileName,
            screen = finalScreen,
            cameraIntrinsics = finalIntrinsics,
            screenTopCenterMm = finalTopCenter,
            screenRotationDeg = screenRotationDeg,
        )
    }
}
