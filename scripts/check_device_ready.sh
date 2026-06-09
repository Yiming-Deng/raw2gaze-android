#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME="${JAVA_HOME:-/home/njkj/.local/android-build-tools/jdk-17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/njkj/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

cd "$ROOT_DIR"

if ! command -v adb >/dev/null 2>&1; then
  echo "device_ready=FAIL"
  echo "adb was not found. Set ANDROID_HOME or add Android SDK platform-tools to PATH." >&2
  exit 2
fi

echo "== adb =="
adb version | head -n 1

echo "== devices =="
adb devices -l

if [[ -n "${ANDROID_SERIAL:-}" ]]; then
  if adb -s "$ANDROID_SERIAL" get-state >/dev/null 2>&1; then
    echo "device_ready=PASS"
    echo "selected_serial=$ANDROID_SERIAL"
    exit 0
  fi
  echo "device_ready=FAIL"
  echo "ANDROID_SERIAL=$ANDROID_SERIAL is not ready. Check USB debugging authorization and device state." >&2
  exit 2
fi

device_count="$(adb devices | awk 'NR > 1 && $2 == "device" { count += 1 } END { print count + 0 }')"
unauthorized_count="$(adb devices | awk 'NR > 1 && $2 == "unauthorized" { count += 1 } END { print count + 0 }')"
offline_count="$(adb devices | awk 'NR > 1 && $2 == "offline" { count += 1 } END { print count + 0 }')"

if [[ "$device_count" -gt 0 ]]; then
  if [[ "$device_count" -gt 1 ]]; then
    echo "device_ready=FAIL"
    echo "Multiple devices are ready. Set ANDROID_SERIAL=<serial> before running acceptance tests." >&2
    exit 2
  fi
  echo "device_ready=PASS"
  echo "ready_devices=$device_count"
  echo "selected_serial=$(adb get-serialno | tr -d '\r')"
  exit 0
fi

echo "device_ready=FAIL"
if [[ "$unauthorized_count" -gt 0 ]]; then
  echo "At least one device is unauthorized. Confirm the USB debugging prompt on the phone." >&2
elif [[ "$offline_count" -gt 0 ]]; then
  echo "At least one device is offline. Replug the device or restart adb with 'adb kill-server && adb start-server'." >&2
else
  echo "No Android device is connected. Enable USB debugging and confirm 'adb devices' lists one device." >&2
  if grep -qi microsoft /proc/version 2>/dev/null; then
    echo "WSL detected. If the phone is attached to Windows but not visible here, attach the USB device to WSL with usbipd or run the handoff scripts from an environment where adb can see the phone." >&2
  fi
fi
exit 2
