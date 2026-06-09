package com.raw2gaze.android.overlay

import java.util.concurrent.CopyOnWriteArrayList

data class OverlayGazePoint(
    val xPx: Float,
    val yPx: Float,
    val valid: Boolean,
    val constrained: Boolean = false,
    val rawScreenMmX: Float? = null,
    val rawScreenMmY: Float? = null,
    val rawUiMmX: Float? = null,
    val rawUiMmY: Float? = null,
    val source: OverlayGazeSource = OverlayGazeSource.Measurement,
)

enum class OverlayGazeSource {
    Measurement,
    Prediction,
}

object GazeOverlayState {
    private val listeners = CopyOnWriteArrayList<(OverlayGazePoint?) -> Unit>()
    private val renderListeners = CopyOnWriteArrayList<(Boolean) -> Unit>()
    @Volatile private var latest: OverlayGazePoint? = null
    @Volatile private var renderEnabled = true

    fun update(point: OverlayGazePoint?) {
        latest = point
        listeners.forEach { it(point) }
    }

    fun current(): OverlayGazePoint? = latest

    fun setRenderEnabled(enabled: Boolean) {
        renderEnabled = enabled
        renderListeners.forEach { it(enabled) }
    }

    fun isRenderEnabled(): Boolean = renderEnabled

    fun addListener(listener: (OverlayGazePoint?) -> Unit) {
        listeners += listener
        listener(latest)
    }

    fun removeListener(listener: (OverlayGazePoint?) -> Unit) {
        listeners -= listener
    }

    fun addRenderListener(listener: (Boolean) -> Unit) {
        renderListeners += listener
        listener(renderEnabled)
    }

    fun removeRenderListener(listener: (Boolean) -> Unit) {
        renderListeners -= listener
    }
}
