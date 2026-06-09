# raw2gaze-android

Android app for real-time gaze tracking with a front camera and a full EFE ONNX model.

## Current Runtime

- Default model: `app/src/main/assets/mobile_bundle/efe_mobile_v2_fp32.onnx`
- Model input: `1 x 3 x 240 x 320`
- Runtime inputs: `face_img`, `resized_camera_matrix`, `screen_transformation`, `inv_screen_transformation`
- Runtime outputs: `pred_origin_3d`, `pred_gaze_vector`, `pred_pog_screen`, `ray_valid`
- The older INT8 candidate is not included because its gaze point accuracy gate failed.

## Main Features

- Screen, camera intrinsics, and camera extrinsics setup
- Five-point calibration with clear-calibration support
- Real-time gaze tracking from the front camera
- Screen-bound gaze point postprocessing
- Optional gaze smoothing filter
- Global gaze overlay
- Gaze input page
- Care assistant page
- Developer center with model input image, raw model output, frame-rate information, and filter toggle

## Project Layout

```text
app/src/main/java/com/raw2gaze/android/
  assets/          mobile bundle loading
  calibration/     calibration model and fitting
  camera/          CameraX and camera parameter helpers
  debug/           live debug state
  geometry/        camera/screen geometry
  live/            foreground live gaze service
  model/           ONNX runners and postprocessing
  overlay/         global gaze overlay and filter
  performance/     optional local benchmark helpers
  profile/         device profile storage
  smoke/           local model smoke tests

app/src/main/assets/mobile_bundle/
  efe_mobile_v2_fp32.onnx
  mobile_bundle_manifest.json
  android_v2_smoke_vectors/
```

## Build

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Debug APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Install And Launch

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices
& $adb -s <device-id> install -r app\build\outputs\apk\debug\app-debug.apk
& $adb -s <device-id> shell monkey -p com.raw2gaze.android 1
```

## Useful Scripts

- `scripts/build_debug.sh`
- `scripts/test_debug_unit.sh`
- `scripts/install_debug.sh`
- `scripts/launch_debug.sh`
- `scripts/check_device_ready.sh`
- `scripts/run_device_smoke.sh`
- `scripts/run_device_live_smoke.sh`
- `scripts/run_device_acceptance.sh`
- `scripts/run_replay_smoke.sh`
- `scripts/run_soft_acceptance.sh`
- `scripts/run_performance_benchmark.ps1`
- `scripts/run_live_pipeline_benchmark.ps1`
- `scripts/audit_project.sh`

## Notes

- `local.properties`, Gradle caches, Android build outputs, screenshots, logs, and test-result folders are local/generated content and should not be treated as project source.
- The app can run without calibration, but calibration can improve the final screen point if the device profile is correct.
- Runtime model selection should stay on FP32 until a quantized model passes gaze point accuracy on device.
