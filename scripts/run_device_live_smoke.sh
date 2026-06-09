#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME="${JAVA_HOME:-/home/njkj/.local/android-build-tools/jdk-17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/njkj/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

cd "$ROOT_DIR"

scripts/check_device_ready.sh

if [[ -n "${APK_PATH:-}" ]]; then
  apk="$APK_PATH"
elif [[ -x "./gradlew" && -f "app/build.gradle" ]]; then
  ./gradlew :app:assembleDebug >/dev/null
  apk="app/build/outputs/apk/debug/app-debug.apk"
elif [[ -f "$ROOT_DIR/app-debug.apk" ]]; then
  apk="$ROOT_DIR/app-debug.apk"
else
  echo "No APK found. Run from the project root or provide APK_PATH=/path/to/app-debug.apk." >&2
  exit 2
fi

adb install -r "$apk" >/dev/null
adb shell pm grant com.raw2gaze.android android.permission.CAMERA >/dev/null 2>&1 || true
adb shell am force-stop com.raw2gaze.android >/dev/null 2>&1 || true
adb logcat -c
adb shell am start -n com.raw2gaze.android/.MainActivity --ez run_live true >/dev/null

timeout_seconds="${LIVE_SMOKE_TIMEOUT_SECONDS:-180}"
deadline=$((SECONDS + timeout_seconds))
while (( SECONDS < deadline )); do
  logs="$(adb logcat -d -s Raw2Gaze)"
  if grep -q "live_smoke=" <<<"$logs"; then
    grep -E "Live camera gaze started|live_smoke=|Live gaze px=|Live gaze error:" <<<"$logs"
    grep -q "live_smoke=PASS" <<<"$logs"
    exit $?
  fi
  sleep 2
done

adb logcat -d -s Raw2Gaze
echo "Timed out waiting for live_smoke result." >&2
exit 1
