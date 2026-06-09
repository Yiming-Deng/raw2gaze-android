package com.raw2gaze.android.model

data class FullEfeInputs(
    val faceImg: FloatArray,
    val resizedCameraMatrix: FloatArray,
    val screenTransformation: FloatArray,
    val invScreenTransformation: FloatArray,
)

data class FullEfeOutputs(
    val predOrigin3d: FloatArray,
    val predGazeVector: FloatArray,
    val predPogScreen: FloatArray,
    val rayValid: FloatArray,
)
