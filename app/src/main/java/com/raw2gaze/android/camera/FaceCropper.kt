package com.raw2gaze.android.camera

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.Closeable
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

class FaceCropper(
    private val detectionTimeoutMs: Long = 50L,
    private val useDetector: Boolean = true,
) : Closeable {
    private val detector: FaceDetector? by lazy {
        if (useDetector) {
            FaceDetection.getClient(
                FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                    .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                    .setContourMode(FaceDetectorOptions.CONTOUR_MODE_NONE)
                    .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
                    .build(),
            )
        } else {
            null
        }
    }

    fun crop(bitmap: Bitmap): Bitmap {
        val cropRect = cropRect(bitmap)
        return Bitmap.createBitmap(bitmap, cropRect.left, cropRect.top, cropRect.width(), cropRect.height())
    }

    fun cropRect(bitmap: Bitmap): Rect {
        if (!useDetector) {
            return centerCropRect(bitmap.width, bitmap.height)
        }
        val faces = try {
            Tasks.await(requireNotNull(detector).process(InputImage.fromBitmap(bitmap, 0)), detectionTimeoutMs, TimeUnit.MILLISECONDS)
        } catch (_: Throwable) {
            emptyList()
        }
        val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
        val cropRect = if (face == null) {
            centerCropRect(bitmap.width, bitmap.height)
        } else {
            expandedFaceRect(face, bitmap.width, bitmap.height)
        }
        return cropRect
    }

    override fun close() {
        detector?.close()
    }

    private fun expandedFaceRect(face: Face, width: Int, height: Int): Rect {
        val box = face.boundingBox
        val centerX = box.centerX()
        val centerY = box.centerY()
        val side = (max(box.width(), box.height()) * 1.7f).toInt().coerceAtLeast(1)
        val left = (centerX - side / 2).coerceIn(0, max(0, width - 1))
        val top = (centerY - side / 2).coerceIn(0, max(0, height - 1))
        val right = min(width, left + side)
        val bottom = min(height, top + side)
        return Rect(left, top, max(left + 1, right), max(top + 1, bottom))
    }

    private fun centerCropRect(width: Int, height: Int): Rect {
        val side = min(width, height).coerceAtLeast(1)
        val left = (width - side) / 2
        val top = (height - side) / 2
        return Rect(left, top, left + side, top + side)
    }
}
