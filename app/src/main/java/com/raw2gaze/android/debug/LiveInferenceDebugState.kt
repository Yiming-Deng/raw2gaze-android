package com.raw2gaze.android.debug

import android.graphics.Bitmap
import java.util.concurrent.CopyOnWriteArrayList

data class LiveInferenceDebugFrame(
    val timestampNanos: Long,
    val inputBitmap: Bitmap,
    val inputWidth: Int,
    val inputHeight: Int,
    val imageRotationDegrees: Int = 0,
    val modelSurfaceRotation: Int = 0,
    val displaySurfaceRotation: Int = 0,
    val displayWidthPx: Int = inputWidth,
    val displayHeightPx: Int = inputHeight,
    val predOrigin3d: FloatArray,
    val predGazeVector: FloatArray,
    val predPogScreen: FloatArray,
    val rayValid: FloatArray,
    val modelScreenMmX: Float,
    val modelScreenMmY: Float,
    val uiMmX: Float,
    val uiMmY: Float,
    val rawPxX: Float,
    val rawPxY: Float,
    val calibratedPxX: Float,
    val calibratedPxY: Float,
    val screenPointMode: String,
)

object LiveInferenceDebugState {
    private val listeners = CopyOnWriteArrayList<(LiveInferenceDebugFrame?) -> Unit>()
    @Volatile private var latest: LiveInferenceDebugFrame? = null

    fun update(frame: LiveInferenceDebugFrame?) {
        latest = frame
        listeners.forEach { it(frame) }
    }

    fun current(): LiveInferenceDebugFrame? = latest

    fun addListener(listener: (LiveInferenceDebugFrame?) -> Unit) {
        listeners += listener
        listener(latest)
    }

    fun removeListener(listener: (LiveInferenceDebugFrame?) -> Unit) {
        listeners -= listener
    }
}
