package com.raw2gaze.android.model

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.min

object FaceImagePreprocessor {
    private val mean = floatArrayOf(0.485f, 0.456f, 0.406f)
    private val std = floatArrayOf(0.229f, 0.224f, 0.225f)

    fun bitmapToNchw(bitmap: Bitmap, width: Int = 640, height: Int = 480): FloatArray {
        val resized = if (bitmap.width == width && bitmap.height == height) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, width, height, true)
        }
        val pixels = IntArray(width * height)
        resized.getPixels(pixels, 0, width, 0, 0, width, height)
        val output = FloatArray(1 * 3 * height * width)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = pixels[y * width + x]
                val r = ((pixel shr 16) and 0xff) / 255f
                val g = ((pixel shr 8) and 0xff) / 255f
                val b = (pixel and 0xff) / 255f
                val base = y * width + x
                output[base] = (r - mean[0]) / std[0]
                output[height * width + base] = (g - mean[1]) / std[1]
                output[2 * height * width + base] = (b - mean[2]) / std[2]
            }
        }
        if (resized !== bitmap) {
            resized.recycle()
        }
        return output
    }

    fun centerCropBitmapToNchw(bitmap: Bitmap, width: Int, height: Int): FloatArray {
        val side = min(bitmap.width, bitmap.height).coerceAtLeast(1)
        val left = (bitmap.width - side) / 2
        val top = (bitmap.height - side) / 2
        return cropRectToNchw(bitmap, Rect(left, top, left + side, top + side), width, height)
    }

    fun cropRectToNchw(bitmap: Bitmap, cropRect: Rect, width: Int, height: Int): FloatArray {
        val safeLeft = cropRect.left.coerceIn(0, bitmap.width - 1)
        val safeTop = cropRect.top.coerceIn(0, bitmap.height - 1)
        val safeRight = cropRect.right.coerceIn(safeLeft + 1, bitmap.width)
        val safeBottom = cropRect.bottom.coerceIn(safeTop + 1, bitmap.height)
        val cropWidth = safeRight - safeLeft
        val cropHeight = safeBottom - safeTop
        val sourcePixels = IntArray(cropWidth * cropHeight)
        bitmap.getPixels(sourcePixels, 0, cropWidth, safeLeft, safeTop, cropWidth, cropHeight)
        val output = FloatArray(1 * 3 * height * width)
        for (y in 0 until height) {
            val srcY = ((y + 0.5f) * cropHeight / height).toInt().coerceIn(0, cropHeight - 1)
            for (x in 0 until width) {
                val srcX = ((x + 0.5f) * cropWidth / width).toInt().coerceIn(0, cropWidth - 1)
                val pixel = sourcePixels[srcY * cropWidth + srcX]
                val r = ((pixel shr 16) and 0xff) / 255f
                val g = ((pixel shr 8) and 0xff) / 255f
                val b = (pixel and 0xff) / 255f
                val base = y * width + x
                output[base] = (r - mean[0]) / std[0]
                output[height * width + base] = (g - mean[1]) / std[1]
                output[2 * height * width + base] = (b - mean[2]) / std[2]
            }
        }
        return output
    }
}
