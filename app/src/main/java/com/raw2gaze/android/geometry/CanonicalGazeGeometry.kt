package com.raw2gaze.android.geometry

import com.raw2gaze.android.profile.DeviceProfile
import com.raw2gaze.android.profile.ScreenSpec

data class RuntimeGazeGeometry(
    val modelScreen: ScreenSpec,
    val displayScreen: ScreenSpec,
    val modelScreenTransformation: FloatArray,
    val modelInvScreenTransformation: FloatArray,
    val modelToDisplayMm: FloatArray,
    val modelSurfaceRotation: Int,
    val displaySurfaceRotation: Int,
)

object CanonicalGazeGeometry {
    fun runtime(profile: DeviceProfile, displaySurfaceRotation: Int): RuntimeGazeGeometry {
        val modelRotation = modelSurfaceRotation(profile)
        val displayRotation = normalizeSurfaceRotation(displaySurfaceRotation)

        return RuntimeGazeGeometry(
            modelScreen = profile.screen,
            displayScreen = profile.screen,
            modelScreenTransformation = profile.cameraExtrinsics.screenTransformation,
            modelInvScreenTransformation = profile.cameraExtrinsics.invScreenTransformation,
            modelToDisplayMm = IDENTITY_4X4.copyOf(),
            modelSurfaceRotation = modelRotation,
            displaySurfaceRotation = displayRotation,
        )
    }

    fun modelSurfaceRotation(profile: DeviceProfile): Int {
        val baseRotation = normalizeSurfaceRotation(profile.baseDisplayRotation)
        val screenIsPortrait = profile.screen.heightPx > profile.screen.widthPx
        return normalizeSurfaceRotation(if (screenIsPortrait) baseRotation + 1 else baseRotation)
    }

    fun mapModelMmToDisplayMm(runtime: RuntimeGazeGeometry, modelX: Float, modelY: Float): Pair<Float, Float> {
        return GeometryMath.mapPoint2d(runtime.modelToDisplayMm, modelX, modelY)
    }

    fun normalizeSurfaceRotation(rotation: Int): Int = ((rotation % 4) + 4) % 4

    private val IDENTITY_4X4 = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f,
    )
}
