#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME="${JAVA_HOME:-/home/njkj/.local/android-build-tools/jdk-17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/njkj/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

cd "$ROOT_DIR"

run_id="$(date +%Y%m%d_%H%M%S)"
out_dir="${DEVICE_ACCEPTANCE_DIR:-$ROOT_DIR/device-test-results/$run_id}"
mkdir -p "$out_dir"

echo "== Device readiness =="
if scripts/check_device_ready.sh 2>&1 | tee "$out_dir/device_ready.txt"; then
  device_ready_status=PASS
else
  device_ready_status=FAIL
fi

if [[ "$device_ready_status" != "PASS" ]]; then
  {
    echo "run_id=$run_id"
    echo "adb_serial=${ANDROID_SERIAL:-default}"
    echo "device_model=UNAVAILABLE"
    echo "device_manufacturer=UNAVAILABLE"
    echo "android_version=UNAVAILABLE"
    echo "sdk=UNAVAILABLE"
  } > "$out_dir/device_info.txt"

  : > "$out_dir/device_smoke.txt"
  : > "$out_dir/device_live_smoke.txt"
  : > "$out_dir/device_smoke_logcat.txt"
  : > "$out_dir/device_live_logcat.txt"

  {
    echo "device_ready=FAIL"
    echo "device_smoke=NOT_RUN"
    echo "live_smoke=NOT_RUN"
    echo "manual_profile_calibration=NOT_RECORDED"
    echo "evidence_dir=$out_dir"
  } > "$out_dir/summary.txt"

  echo "== Summary =="
  cat "$out_dir/summary.txt"
  echo "Device is not ready. See $out_dir/device_ready.txt and connect a real Android device before rerunning." >&2
  exit 2
fi

{
  echo "run_id=$run_id"
  echo "adb_serial=$(adb get-serialno | tr -d '\r')"
  echo "device_model=$(adb shell getprop ro.product.model | tr -d '\r')"
  echo "device_manufacturer=$(adb shell getprop ro.product.manufacturer | tr -d '\r')"
  echo "android_version=$(adb shell getprop ro.build.version.release | tr -d '\r')"
  echo "sdk=$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
} > "$out_dir/device_info.txt"

echo "== Device info =="
cat "$out_dir/device_info.txt"

echo "== Full EFE smoke =="
if scripts/run_device_smoke.sh 2>&1 | tee "$out_dir/device_smoke.txt"; then
  smoke_status=PASS
else
  smoke_status=FAIL
fi
adb logcat -d -s Raw2Gaze > "$out_dir/device_smoke_logcat.txt" || true

echo "== Live camera smoke =="
if scripts/run_device_live_smoke.sh 2>&1 | tee "$out_dir/device_live_smoke.txt"; then
  live_status=PASS
else
  live_status=FAIL
fi
adb logcat -d -s Raw2Gaze > "$out_dir/device_live_logcat.txt" || true

{
  echo "device_ready=PASS"
  echo "device_smoke=$smoke_status"
  echo "live_smoke=$live_status"
  echo "manual_profile_calibration=NOT_RECORDED"
  echo "evidence_dir=$out_dir"
} > "$out_dir/summary.txt"

echo "== Summary =="
cat "$out_dir/summary.txt"

if [[ "$smoke_status" == "PASS" && "$live_status" == "PASS" ]]; then
  echo "Automatic device gates passed. Complete the manual profile/calibration checklist in DEVICE_TEST_PROTOCOL.md."
  exit 0
fi

echo "Automatic device gates did not both pass. See $out_dir for logs." >&2
exit 1
