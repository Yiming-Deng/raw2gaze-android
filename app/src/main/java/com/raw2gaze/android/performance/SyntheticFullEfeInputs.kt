package com.raw2gaze.android.performance

import com.raw2gaze.android.model.FullEfeInputs

internal fun syntheticFullEfeInputs(height: Int, width: Int): FullEfeInputs {
    val face = FloatArray(3 * height * width)
    val camera = floatArrayOf(
        width.toFloat(), 0f, width / 2f,
        0f, height.toFloat(), height / 2f,
        0f, 0f, 1f,
    )
    val identity4 = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f,
    )
    return FullEfeInputs(
        faceImg = face,
        resizedCameraMatrix = camera,
        screenTransformation = identity4,
        invScreenTransformation = identity4,
    )
}
