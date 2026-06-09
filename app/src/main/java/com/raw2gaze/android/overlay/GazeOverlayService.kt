package com.raw2gaze.android.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.raw2gaze.android.R

class GazeOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var overlayView: GazeOverlayView? = null
    private val listener: (OverlayGazePoint?) -> Unit = { point ->
        overlayView?.post {
            overlayView?.setPoint(if (GazeOverlayState.isRenderEnabled()) point else null)
        }
    }
    private val renderListener: (Boolean) -> Unit = { enabled ->
        overlayView?.post {
            overlayView?.setPoint(if (enabled) GazeOverlayState.current() else null)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, buildNotification())
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(WindowManager::class.java)
        overlayView = GazeOverlayView(this).also { view ->
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
            }
            windowManager?.addView(view, params)
        }
        GazeOverlayState.addListener(listener)
        GazeOverlayState.addRenderListener(renderListener)
    }

    override fun onDestroy() {
        GazeOverlayState.removeRenderListener(renderListener)
        GazeOverlayState.removeListener(listener)
        overlayView?.let { view -> windowManager?.removeView(view) }
        overlayView = null
        windowManager = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification() =
        NotificationCompat.Builder(this, ensureChannel()).apply {
            setSmallIcon(android.R.drawable.ic_menu_view)
            setContentTitle("眼动跟踪")
            setContentText("全局注视点正在显示")
            setOngoing(true)
            priority = NotificationCompat.PRIORITY_LOW
        }.build()

    private fun ensureChannel(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "注视点悬浮窗",
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(channel)
        }
        return CHANNEL_ID
    }

    private companion object {
        const val CHANNEL_ID = "gaze_overlay"
        const val NOTIFICATION_ID = 41
    }
}
