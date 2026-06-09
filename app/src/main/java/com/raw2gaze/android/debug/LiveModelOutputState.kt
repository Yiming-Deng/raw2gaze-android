package com.raw2gaze.android.debug

import java.util.concurrent.CopyOnWriteArrayList

data class LiveModelOutputFrame(
    val timestampNanos: Long,
    val valid: Boolean,
)

object LiveModelOutputState {
    private val listeners = CopyOnWriteArrayList<(LiveModelOutputFrame?) -> Unit>()
    @Volatile private var latest: LiveModelOutputFrame? = null

    fun update(frame: LiveModelOutputFrame?) {
        latest = frame
        listeners.forEach { it(frame) }
    }

    fun current(): LiveModelOutputFrame? = latest

    fun addListener(listener: (LiveModelOutputFrame?) -> Unit) {
        listeners += listener
        listener(latest)
    }

    fun removeListener(listener: (LiveModelOutputFrame?) -> Unit) {
        listeners -= listener
    }
}
