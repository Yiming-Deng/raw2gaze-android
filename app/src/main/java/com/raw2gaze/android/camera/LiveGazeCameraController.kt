package com.raw2gaze.android.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.raw2gaze.android.assets.MobileBundle
import com.raw2gaze.android.calibration.CalibrationModel
import com.raw2gaze.android.debug.LiveInferenceDebugFrame
import com.raw2gaze.android.geometry.CameraMatrixMath
import com.raw2gaze.android.geometry.CanonicalGazeGeometry
import com.raw2gaze.android.model.FaceImagePreprocessor
import com.raw2gaze.android.model.FullEfeOnnxRunner
import com.raw2gaze.android.model.GazePoint
import com.raw2gaze.android.model.GazePointEstimator
import com.raw2gaze.android.model.RunnerOptions
import com.raw2gaze.android.profile.DeviceProfile
import java.io.Closeable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class LiveGazeCameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView?,
    private val profile: DeviceProfile,
    private val calibrationModel: CalibrationModel?,
    private val surfaceRotationProvider: () -> Int = { profile.baseDisplayRotation },
    private val onResult: (GazePoint) -> Unit,
    private val onDebugFrame: ((LiveInferenceDebugFrame) -> Unit)? = null,
    private val onError: (Throwable) -> Unit,
) : Closeable {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val runningInference = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)
    private var runner: FullEfeOnnxRunner? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var inputWidth = 640
    private var inputHeight = 480
    private var lastDebugFrameNs = 0L

    fun start() {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                if (closed.get()) {
                    provider.unbindAll()
                    return@addListener
                }
                cameraProvider = provider
                val preview = previewView?.let { view ->
                    Preview.Builder().build().also {
                        it.setSurfaceProvider(view.surfaceProvider)
                    }
                }
                val modelSurfaceRotation = CanonicalGazeGeometry.modelSurfaceRotation(profile)
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(640, 480))
                    .setTargetRotation(modelSurfaceRotation)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                val selectedModel = MobileBundle(context).materializeFullEfeModel("default")
                inputWidth = selectedModel.width
                inputHeight = selectedModel.height
                Log.i(TAG, "live_model=${selectedModel.file.name} input=${selectedModel.width}x${selectedModel.height}")
                runner = FullEfeOnnxRunner(
                    modelPath = selectedModel.file.absolutePath,
                    options = RunnerOptions(intraOpThreads = 4, interOpThreads = 1),
                    height = selectedModel.height,
                    width = selectedModel.width,
                )
                val estimator = GazePointEstimator(requireNotNull(runner), profile, calibrationModel)
                analysis.setAnalyzer(executor) { image ->
                    analyzeImage(image, estimator)
                }
                provider.unbindAll()
                if (preview != null) {
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
                } else {
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, analysis)
                }
            } catch (error: Throwable) {
                onError(error)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) {
            return
        }
        cameraProvider?.unbindAll()
        cameraProvider = null
        runCatching {
            executor.execute {
                runner?.close()
                runner = null
            }
        }.onFailure {
            runner?.close()
            runner = null
        }
        executor.shutdown()
    }

    private fun analyzeImage(
        image: ImageProxy,
        estimator: GazePointEstimator,
    ) {
        if (closed.get()) {
            image.close()
            return
        }
        if (!runningInference.compareAndSet(false, true)) {
            image.close()
            return
        }
        try {
            val bitmap = image.toBitmapRgba()
            try {
                val nowNs = System.nanoTime()
                val publishDebugFrame = onDebugFrame != null && nowNs - lastDebugFrameNs >= DEBUG_FRAME_INTERVAL_NS
                val imageRotationDegrees = image.imageInfo.rotationDegrees
                val modelInputBitmap = bitmap.copyModelInputBitmap(inputWidth, inputHeight, imageRotationDegrees)
                val fullFrame = FaceImagePreprocessor.bitmapToNchw(
                    modelInputBitmap,
                    width = inputWidth,
                    height = inputHeight,
                )
                val runtimeGeometry = CanonicalGazeGeometry.runtime(profile, surfaceRotationProvider())
                val resizedCameraMatrix = CameraMatrixMath.rotatedResizedCameraMatrix(
                    profile.cameraIntrinsics,
                    clockwiseDegrees = imageRotationDegrees,
                    targetWidth = inputWidth,
                    targetHeight = inputHeight,
                )
                val point = estimator.estimate(fullFrame, resizedCameraMatrix, runtimeGeometry)
                if (publishDebugFrame) {
                    lastDebugFrameNs = nowNs
                    onDebugFrame?.invoke(
                        LiveInferenceDebugFrame(
                            timestampNanos = nowNs,
                            inputBitmap = modelInputBitmap,
                            inputWidth = inputWidth,
                            inputHeight = inputHeight,
                            imageRotationDegrees = imageRotationDegrees,
                            modelSurfaceRotation = runtimeGeometry.modelSurfaceRotation,
                            displaySurfaceRotation = runtimeGeometry.displaySurfaceRotation,
                            displayWidthPx = runtimeGeometry.displayScreen.widthPx,
                            displayHeightPx = runtimeGeometry.displayScreen.heightPx,
                            predOrigin3d = point.predOrigin3d,
                            predGazeVector = point.predGazeVector,
                            predPogScreen = point.predPogScreen,
                            rayValid = point.rayValidRaw,
                            modelScreenMmX = point.rawScreenMmX,
                            modelScreenMmY = point.rawScreenMmY,
                            uiMmX = point.rawUiMmX,
                            uiMmY = point.rawUiMmY,
                            rawPxX = point.rawPxX,
                            rawPxY = point.rawPxY,
                            calibratedPxX = point.calibratedPxX,
                            calibratedPxY = point.calibratedPxY,
                            screenPointMode = point.screenPointMode,
                        ),
                    )
                } else {
                    modelInputBitmap.recycle()
                }
                if (!closed.get()) {
                    onResult(point)
                }
            } finally {
                bitmap.recycle()
            }
        } catch (error: Throwable) {
            if (!closed.get()) {
                onError(error)
            }
        } finally {
            runningInference.set(false)
            image.close()
        }
    }

    private fun Bitmap.copyModelInputBitmap(width: Int, height: Int, clockwiseDegrees: Int): Bitmap {
        val rotated = rotateClockwise(clockwiseDegrees)
        return if (rotated.width == width && rotated.height == height) {
            rotated.copy(Bitmap.Config.ARGB_8888, false).also {
                if (rotated !== this) rotated.recycle()
            }
        } else {
            Bitmap.createScaledBitmap(rotated, width, height, true).also {
                if (rotated !== this) rotated.recycle()
            }
        }
    }

    private fun Bitmap.rotateClockwise(clockwiseDegrees: Int): Bitmap {
        val normalizedDegrees = ((clockwiseDegrees % 360) + 360) % 360
        if (normalizedDegrees == 0) return this
        val matrix = Matrix().apply { postRotate(normalizedDegrees.toFloat()) }
        return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }

    private fun ImageProxy.toBitmapRgba(): Bitmap {
        val plane = planes.first()
        val source = plane.buffer
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        val row = ByteArray(plane.rowStride)
        for (y in 0 until height) {
            source.position(y * plane.rowStride)
            source.get(row, 0, plane.rowStride)
            for (x in 0 until width) {
                val offset = x * plane.pixelStride
                val r = row[offset].toInt() and 0xff
                val g = row[offset + 1].toInt() and 0xff
                val b = row[offset + 2].toInt() and 0xff
                pixels[y * width + x] = (0xff shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }

    companion object {
        private const val TAG = "Raw2Gaze"
        private const val DEBUG_FRAME_INTERVAL_NS = 120_000_000L
    }
}
