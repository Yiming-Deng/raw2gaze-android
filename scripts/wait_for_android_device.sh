#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME="${JAVA_HOME:-/home/njkj/.local/android-build-tools/jdk-17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/njkj/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-120}"
INTERVAL_SECONDS="${INTERVAL_SECONDS:-3}"
ANDROID_USB_PATTERN="${ANDROID_USB_PATTERN:-Android|ADB|MTP|SAMSUNG|Samsung|Pixel|Xiaomi|HUAWEI|HONOR|OnePlus|OPPO|vivo|motorola|Lenovo|Sony|Nokia|realme}"

cd "$ROOT_DIR"

find_usbipd() {
  if command -v usbipd.exe >/dev/null 2>&1; then
    command -v usbipd.exe
    return 0
  fi

  for candidate in \
    "/mnt/c/Program Files/usbipd-win/usbipd.exe" \
    "/mnt/c/Program Files (x86)/usbipd-win/usbipd.exe" \
    "/mnt/c/Windows/System32/usbipd.exe"; do
    if [[ -x "$candidate" ]]; then
      printf '%s\n' "$candidate"
      return 0
    fi
  done

  return 1
}

adb_has_device() {
  adb devices -l | awk 'NR > 1 && NF > 0 { found = 1 } END { exit found ? 0 : 1 }'
}

deadline=$((SECONDS + TIMEOUT_SECONDS))
usbipd_cmd="${USBIPD_EXE:-}"
if [[ -z "$usbipd_cmd" ]]; then
  usbipd_cmd="$(find_usbipd || true)"
fi

echo "wait_timeout_seconds=$TIMEOUT_SECONDS"
if [[ -n "$usbipd_cmd" ]]; then
  echo "usbipd_path=$usbipd_cmd"
else
  echo "usbipd_path=NOT_FOUND"
fi

last_state=""
while (( SECONDS <= deadline )); do
  adb_state="$(adb devices -l 2>&1 || true)"
  if [[ -n "$usbipd_cmd" ]]; then
    usb_state="$("$usbipd_cmd" list 2>&1 || true)"
  else
    usb_state="usbipd not found"
  fi

  current_state=$'ADB:\n'"$adb_state"$'\nUSBIPD:\n'"$usb_state"
  if [[ "$current_state" != "$last_state" ]]; then
    echo "== device poll $(date +%H:%M:%S) =="
    printf '%s\n' "$adb_state"
    printf '%s\n' "$usb_state"
    last_state="$current_state"
  fi

  if adb_has_device; then
    echo "device_seen_by_adb=YES"
    scripts/check_device_ready.sh
    exit 0
  fi

  if grep -Eiq "$ANDROID_USB_PATTERN" <<<"$usb_state"; then
    echo "android_candidate_seen_by_usbipd=YES"
    echo "Run from WSL or Windows PowerShell:"
    echo "  powershell.exe -ExecutionPolicy Bypass -File scripts/setup_wsl_usbipd.ps1 -BusId <BUSID>"
    echo "Then rerun:"
    echo "  scripts/check_device_ready.sh"
    exit 3
  fi

  sleep "$INTERVAL_SECONDS"
done

echo "device_poll_result=NO_ANDROID_DEVICE"
exit 2
