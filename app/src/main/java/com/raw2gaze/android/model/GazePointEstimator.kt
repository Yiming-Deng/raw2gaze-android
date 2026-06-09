package com.raw2gaze.android.model

import com.raw2gaze.android.calibration.CalibrationModel
import com.raw2gaze.android.geometry.CanonicalGazeGeometry
import com.raw2gaze.android.geometry.RuntimeGazeGeometry
import com.raw2gaze.android.profile.DeviceProfile

data class GazePoint(
    val rawScreenMmX: Float,
    val rawScreenMmY: Float,
    val rawUiMmX: Float,
    val rawUiMmY: Float,
    val rawPxX: Float,
    val rawPxY: Float,
    val calibratedPxX: Float,
    val calibratedPxY: Float,
    val rayValid: Boolean,
    val screenPointMode: String = EfePostprocessor.SCREEN_POINT_NORMAL,
    val predOrigin3d: FloatArray = FloatArray(0),
    val predGazeVector: FloatArray = FloatArray(0),
    val predPogScreen: FloatArray = FloatArray(0),
    val rayValidRaw: FloatArray = FloatArray(0),
)

class GazePointEstimator(
    private val runner: FullEfeOnnxRunner,
    private val profile: DeviceProfile,
    private val calibrationModel: CalibrationModel? = null,
) {
    fun estimate(
        faceImg: FloatArray,
        resizedCameraMatrix: FloatArray,
        runtimeGeometry: RuntimeGazeGeometry = CanonicalGazeGeometry.runtime(profile, profile.baseDisplayRotation),
    ): GazePoint {
        val outputs = runner.run(
            FullEfeInputs(
                faceImg = faceImg,
                resizedCameraMatrix = resizedCameraMatrix,
                screenTransformation = runtimeGeometry.modelScreenTransformation,
                invScreenTransformation = runtimeGeometry.modelInvScreenTransformation,
            ),
        )
        val postprocessed = EfePostprocessor(runtimeGeometry.modelScreen, calibrationModel, runtimeGeometry = runtimeGeometry).process(outputs.predPogScreen)
        return GazePoint(
            rawScreenMmX = postprocessed.modelScreenMmX,
            rawScreenMmY = postprocessed.modelScreenMmY,
            rawUiMmX = postprocessed.uiMmX,
            rawUiMmY = postprocessed.uiMmY,
            rawPxX = postprocessed.rawPxX,
            rawPxY = postprocessed.rawPxY,
            calibratedPxX = postprocessed.calibratedPxX,
            calibratedPxY = postprocessed.calibratedPxY,
            rayValid = (outputs.rayValid.firstOrNull() ?: 0f) >= 0.5f,
            screenPointMode = postprocessed.screenPointMode,
            predOrigin3d = outputs.predOrigin3d,
            predGazeVector = outputs.predGazeVector,
            predPogScreen = outputs.predPogScreen,
            rayValidRaw = outputs.rayValid,
        )
    }
}
