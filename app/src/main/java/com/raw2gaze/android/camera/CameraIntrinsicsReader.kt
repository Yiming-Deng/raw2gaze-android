package com.raw2gaze.android.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import com.raw2gaze.android.profile.CameraIntrinsics

class CameraIntrinsicsReader(private val context: Context) {
    fun readFirstCameraIntrinsics(
        lensFacing: Int = CameraCharacteristics.LENS_FACING_FRONT,
    ): CameraIntrinsics? {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        for (cameraId in manager.cameraIdList) {
            val characteristics = manager.getCameraCharacteristics(cameraId)
            val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
            if (facing != lensFacing) continue
            val intrinsic = characteristics.get(CameraCharacteristics.LENS_INTRINSIC_CALIBRATION) ?: continue
            val sensorSize = characteristics.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
            if (intrinsic.size < 5 || sensorSize == null) continue
            val fx = intrinsic[0]
            val fy = intrinsic[1]
            val cx = intrinsic[2]
            val cy = intrinsic[3]
            val skew = intrinsic[4]
            return CameraIntrinsics(
                cameraMatrix = floatArrayOf(
                    fx, skew, cx,
                    0f, fy, cy,
                    0f, 0f, 1f,
                ),
                distCoeffs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    characteristics.get(CameraCharacteristics.LENS_DISTORTION)?.copyOf() ?: FloatArray(0)
                } else {
                    FloatArray(0)
                },
                imageWidth = sensorSize.width,
                imageHeight = sensorSize.height,
                source = "camera2_lens_intrinsic_calibration:$cameraId",
                reprojectionError = null,
            )
        }
        return null
    }

    fun readFirstBackCameraIntrinsics(): CameraIntrinsics? {
        return readFirstCameraIntrinsics(CameraCharacteristics.LENS_FACING_BACK)
    }
}
