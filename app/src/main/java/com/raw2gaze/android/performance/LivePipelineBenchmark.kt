package com.raw2gaze.android.performance

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.raw2gaze.android.assets.GazeOnlyCandidateModel
import com.raw2gaze.android.assets.MobileBundle
import com.raw2gaze.android.camera.FaceCropper
import com.raw2gaze.android.geometry.CameraMatrixMath
import com.raw2gaze.android.model.FaceImagePreprocessor
import com.raw2gaze.android.model.FullEfeInputs
import com.raw2gaze.android.model.FullEfeOnnxRunner
import com.raw2gaze.android.model.GazeOnlyOnnxRunner
import com.raw2gaze.android.model.RunnerOptions
import com.raw2gaze.android.profile.DeviceProfile
import java.io.Closeable
import java.nio.ByteBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.ceil
import kotlin.system.measureNanoTime

data class LivePipelineBenchmarkSummary(
    val label: String,
    val targetFrames: Int,
    val processedFrames: Int,
    val droppedFrames: Int,
    val timeoutMs: Long,
    val timedOut: Boolean,
    val stats: BenchmarkStats,
    val stageStats: List<BenchmarkStats>,
    val fpsByP95: Double,
    val target10FpsMet: Boolean,
) {
    fun format(): String {
        return buildString {
            appendLine(
                "live_benchmark_config=label:$label target_frames:$targetFrames timeout_ms:$timeoutMs"
            )
            appendLine("live_benchmark_processed_frames=$processedFrames dropped_frames=$droppedFrames timed_out=$timedOut")
            appendLine(stats.format(prefix = "live_benchmark"))
            stageStats.forEach { appendLine(it.format(prefix = "live_benchmark")) }
            appendLine("live_benchmark_p95_fps=${fpsByP95.fmt()} live_benchmark_target_10fps=${if (target10FpsMet) "PASS" else "FAIL"}")
            appendLine("live_benchmark_summary=${if (target10FpsMet && processedFrames >= targetFrames && !timedOut) "PASS" else "FAIL"}")
        }
    }
}

class LivePipelineBenchmark(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    private val candidateFilter: String,
    private val targetFrames: Int = 120,
    private val timeoutMs: Long = 30000L,
    private val useFaceDetector: Boolean = true,
    private val fullFrame: Boolean = false,
    private val fullEfe: Boolean = false,
    private val fullEfeModelKey: String = "default",
    private val profile: DeviceProfile? = null,
    private val detectionIntervalFrames: Int = 1,
    private val intraOpThreads: Int = 4,
) : Closeable {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val runningInference = AtomicBoolean(false)
    private val completed = AtomicBoolean(false)
    private val faceCropper: FaceCropper? = if (fullFrame) null else FaceCropper(useDetector = useFaceDetector)
    private var cameraProvider: ProcessCameraProvider? = null
    private var runner: GazeOnlyOnnxRunner? = null
    private var fullEfeRunner: FullEfeOnnxRunner? = null
    private var candidate: GazeOnlyCandidateModel? = null
    private var fullEfeInputHeight = 480
    private var fullEfeInputWidth = 640
    private var fullEfeInputs: FullEfeStaticInputs? = null
    private val samplesMs = mutableListOf<Double>()
    private val copySamplesMs = mutableListOf<Double>()
    private val cropSamplesMs = mutableListOf<Double>()
    private val preprocessSamplesMs = mutableListOf<Double>()
    private val inferenceSamplesMs = mutableListOf<Double>()
    private var droppedFrames = 0
    private var frameIndex = 0
    private var lastCropRect: Rect? = null
    private var error: Throwable? = null

    fun runBlocking(): LivePipelineBenchmarkSummary {
        val bundle = MobileBundle(context)
        val runnerOptions = RunnerOptions(intraOpThreads = intraOpThreads, interOpThreads = if (intraOpThreads > 0) 1 else 0)
        val label = if (fullEfe) {
            val selectedProfile = profile ?: throw IllegalArgumentException("Full EFE benchmark requires a device profile.")
            val selected = bundle.materializeFullEfeModel(fullEfeModelKey)
            fullEfeInputHeight = selected.height
            fullEfeInputWidth = selected.width
            fullEfeInputs = FullEfeStaticInputs(
                resizedCameraMatrix = CameraMatrixMath.resizedCameraMatrix(
                    selectedProfile.cameraIntrinsics,
                    targetWidth = selected.width,
                    targetHeight = selected.height,
                ),
                screenTransformation = selectedProfile.cameraExtrinsics.screenTransformation,
                invScreenTransformation = selectedProfile.cameraExtrinsics.invScreenTransformation,
            )
            fullEfeRunner = FullEfeOnnxRunner(
                modelPath = selected.file.absolutePath,
                options = runnerOptions,
                height = selected.height,
                width = selected.width,
            )
            "full_efe_pog_${selected.label}"
        } else {
            candidate = bundle.materializeGazeOnlyCandidateModels(candidateFilter).firstOrNull()
                ?: throw IllegalArgumentException("No gaze-only candidate matches filter: $candidateFilter")
            val selected = requireNotNull(candidate)
            runner = GazeOnlyOnnxRunner(
                modelPath = selected.file.absolutePath,
                height = selected.height,
                width = selected.width,
                options = runnerOptions,
            )
            selected.label
        }

        bindCameraOnMainThread()

        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        while (!completed.get() && System.nanoTime() < deadline) {
            Thread.sleep(50)
        }
        val timedOut = !completed.get()
        close()
        error?.let { throw it }

        val stats = BenchmarkStats(
            name = "pipeline_${label}_${threadLabel()}",
            samplesMs = samplesMs.toList(),
        )
        val fpsByP95 = if (stats.count == 0 || stats.p95Ms <= 0.0) 0.0 else 1000.0 / stats.p95Ms
        return LivePipelineBenchmarkSummary(
            label = label,
            targetFrames = targetFrames,
            processedFrames = samplesMs.size,
            droppedFrames = droppedFrames,
            timeoutMs = timeoutMs,
            timedOut = timedOut,
            stats = stats,
            stageStats = stageStats(),
            fpsByP95 = fpsByP95,
            target10FpsMet = stats.count > 0 && stats.p95Ms <= 100.0,
        )
    }

    override fun close() {
        completed.set(true)
        unbindCameraOnMainThread()
        faceCropper?.close()
        runner?.close()
        runner = null
        fullEfeRunner?.close()
        fullEfeRunner = null
        executor.shutdownNow()
    }

    private fun analyzeImage(image: ImageProxy) {
        if (!runningInference.compareAndSet(false, true)) {
            droppedFrames += 1
            image.close()
            return
        }
        try {
            val selected = candidate
            val activeRunner = runner
            val activeFullEfeRunner = fullEfeRunner
            val staticFullEfeInputs = fullEfeInputs
            val elapsedMs = measureNanoTime {
                val bitmap: Bitmap
                val copyMs = measureNanoTime {
                    bitmap = image.toBitmapRgba()
                } / 1_000_000.0
                copySamplesMs += copyMs
                try {
                    val faceImg: FloatArray
                    if (fullEfe) {
                        cropSamplesMs += 0.0
                        val preprocessMs = measureNanoTime {
                            faceImg = FaceImagePreprocessor.bitmapToNchw(
                                bitmap,
                                width = fullEfeInputWidth,
                                height = fullEfeInputHeight,
                            )
                        } / 1_000_000.0
                        preprocessSamplesMs += preprocessMs
                    } else if (fullFrame) {
                        val activeCandidate = requireNotNull(selected)
                        cropSamplesMs += 0.0
                        val preprocessMs = measureNanoTime {
                            faceImg = FaceImagePreprocessor.bitmapToNchw(
                                bitmap,
                                width = activeCandidate.width,
                                height = activeCandidate.height,
                            )
                        } / 1_000_000.0
                        preprocessSamplesMs += preprocessMs
                    } else if (useFaceDetector) {
                        val activeCandidate = requireNotNull(selected)
                        val cropRect: Rect
                        val cropMs = measureNanoTime {
                            val shouldDetect = frameIndex == 0 ||
                                detectionIntervalFrames <= 1 ||
                                frameIndex % detectionIntervalFrames == 0 ||
                                lastCropRect == null
                            cropRect = if (shouldDetect) {
                                requireNotNull(faceCropper).cropRect(bitmap).also { lastCropRect = Rect(it) }
                            } else {
                                Rect(requireNotNull(lastCropRect))
                            }
                        } / 1_000_000.0
                        cropSamplesMs += cropMs
                        val preprocessMs = measureNanoTime {
                            faceImg = FaceImagePreprocessor.cropRectToNchw(
                                bitmap,
                                cropRect,
                                width = activeCandidate.width,
                                height = activeCandidate.height,
                            )
                        } / 1_000_000.0
                        preprocessSamplesMs += preprocessMs
                    } else {
                        val activeCandidate = requireNotNull(selected)
                        cropSamplesMs += 0.0
                        val preprocessMs = measureNanoTime {
                            faceImg = FaceImagePreprocessor.centerCropBitmapToNchw(
                                bitmap,
                                width = activeCandidate.width,
                                height = activeCandidate.height,
                            )
                        } / 1_000_000.0
                        preprocessSamplesMs += preprocessMs
                    }
                    val inferenceMs = measureNanoTime {
                        if (fullEfe) {
                            val staticInputs = requireNotNull(staticFullEfeInputs)
                            requireNotNull(activeFullEfeRunner).run(
                                FullEfeInputs(
                                    faceImg = faceImg,
                                    resizedCameraMatrix = staticInputs.resizedCameraMatrix,
                                    screenTransformation = staticInputs.screenTransformation,
                                    invScreenTransformation = staticInputs.invScreenTransformation,
                                ),
                            )
                        } else {
                            requireNotNull(activeRunner).run(faceImg)
                        }
                    } / 1_000_000.0
                    inferenceSamplesMs += inferenceMs
                } finally {
                    bitmap.recycle()
                }
            } / 1_000_000.0
            samplesMs += elapsedMs
            frameIndex += 1
            if (samplesMs.size >= targetFrames) {
                completed.set(true)
            }
        } catch (throwable: Throwable) {
            error = throwable
            completed.set(true)
        } finally {
            runningInference.set(false)
            image.close()
        }
    }

    private fun stageStats(): List<BenchmarkStats> {
        return listOf(
            BenchmarkStats("stage_copy_rgba_to_bitmap", copySamplesMs.toList()),
            BenchmarkStats("stage_roi_selection", cropSamplesMs.toList()),
            BenchmarkStats("stage_preprocess_to_nchw", preprocessSamplesMs.toList()),
            BenchmarkStats("stage_model_inference", inferenceSamplesMs.toList()),
        )
    }

    private fun threadLabel(): String = if (intraOpThreads > 0) "intra$intraOpThreads" else "default"

    private fun bindCameraOnMainThread() {
        val latch = CountDownLatch(1)
        val failure = arrayOfNulls<Throwable>(1)
        ContextCompat.getMainExecutor(context).execute {
            try {
                val provider = ProcessCameraProvider.getInstance(context).get(5, TimeUnit.SECONDS)
                cameraProvider = provider
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(640, 480))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                analysis.setAnalyzer(executor) { image -> analyzeImage(image) }
                provider.unbindAll()
                val cameraSelector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, analysis)
            } catch (throwable: Throwable) {
                failure[0] = throwable
            } finally {
                latch.countDown()
            }
        }
        if (!latch.await(8, TimeUnit.SECONDS)) {
            throw RuntimeException("Timed out binding CameraX live benchmark pipeline.")
        }
        failure[0]?.let { throw it }
    }

    private fun unbindCameraOnMainThread() {
        val provider = cameraProvider ?: return
        cameraProvider = null
        val latch = CountDownLatch(1)
        ContextCompat.getMainExecutor(context).execute {
            try {
                provider.unbindAll()
            } finally {
                latch.countDown()
            }
        }
        latch.await(5, TimeUnit.SECONDS)
    }

    private fun ImageProxy.toBitmapRgba(): Bitmap {
        val plane = planes.first()
        val source = plane.buffer
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        if (plane.rowStride == width * 4 && plane.pixelStride == 4) {
            bitmap.copyPixelsFromBuffer(source)
            return bitmap
        }
        val tight = ByteBuffer.allocate(width * height * 4)
        val row = ByteArray(plane.rowStride)
        for (y in 0 until height) {
            source.position(y * plane.rowStride)
            source.get(row, 0, plane.rowStride)
            tight.put(row, 0, width * 4)
        }
        tight.rewind()
        bitmap.copyPixelsFromBuffer(tight)
        return bitmap
    }
}

private fun Double.fmt(): String = "%.3f".format(this)

private data class FullEfeStaticInputs(
    val resizedCameraMatrix: FloatArray,
    val screenTransformation: FloatArray,
    val invScreenTransformation: FloatArray,
)
