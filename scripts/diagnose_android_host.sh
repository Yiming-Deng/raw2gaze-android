#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME="${JAVA_HOME:-/home/njkj/.local/android-build-tools/jdk-17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/njkj/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

cd "$ROOT_DIR"

echo "== Host =="
uname -a || true
if grep -qi microsoft /proc/version 2>/dev/null; then
  echo "wsl_detected=YES"
  if [[ -r /proc/sys/fs/binfmt_misc/WSLInterop ]] && grep -q '^enabled$' /proc/sys/fs/binfmt_misc/WSLInterop; then
    echo "wsl_interop=ENABLED"
  else
    echo "wsl_interop=UNKNOWN_OR_DISABLED"
  fi
  case ":$PATH:" in
    *:/mnt/c/*) echo "windows_path_imported=YES" ;;
    *) echo "windows_path_imported=NO" ;;
  esac
else
  echo "wsl_detected=NO"
fi

echo "== Android environment =="
echo "JAVA_HOME=$JAVA_HOME"
echo "ANDROID_HOME=$ANDROID_HOME"
echo "ANDROID_SDK_ROOT=$ANDROID_SDK_ROOT"
if command -v adb >/dev/null 2>&1; then
  echo "adb_path=$(command -v adb)"
  adb version | head -n 1 || true
else
  echo "adb_path=NOT_FOUND"
fi

echo "== adb devices =="
if command -v adb >/dev/null 2>&1; then
  adb devices -l || true
else
  echo "adb is not available on PATH."
fi

echo "== WSL USB hints =="
if grep -qi microsoft /proc/version 2>/dev/null; then
  usbipd_cmd=""
  if command -v usbipd.exe >/dev/null 2>&1; then
    usbipd_cmd="$(command -v usbipd.exe)"
    usbipd_source="PATH"
  else
    for candidate in \
      "/mnt/c/Program Files/usbipd-win/usbipd.exe" \
      "/mnt/c/Program Files (x86)/usbipd-win/usbipd.exe" \
      "/mnt/c/Windows/System32/usbipd.exe"; do
      if [[ -x "$candidate" ]]; then
        usbipd_cmd="$candidate"
        usbipd_source="COMMON_PATH"
        break
      fi
    done
  fi

  if [[ -n "$usbipd_cmd" ]]; then
    echo "usbipd_available=YES"
    echo "usbipd_source=$usbipd_source"
    echo "usbipd_path=$usbipd_cmd"
    "$usbipd_cmd" list || true
  else
    echo "usbipd_available=NO"
    if command -v winget.exe >/dev/null 2>&1; then
      echo "winget_available=YES"
      echo "usbipd_install_hint=winget.exe install --interactive --exact dorssel.usbipd-win"
    else
      echo "winget_available=NO"
    fi
    echo "If Windows can see the phone but WSL cannot, install/use usbipd from Windows or run the device scripts where adb can see the phone."
  fi
else
  echo "Not running under WSL."
fi

echo "== Device readiness =="
if scripts/check_device_ready.sh; then
  echo "diagnose_android_host=PASS"
else
  echo "diagnose_android_host=DEVICE_NOT_READY"
  echo "usb_wait_hint=scripts/wait_for_android_device.sh"
  echo "wireless_adb_hint=scripts/connect_wireless_adb.sh --pair <phone_ip:pair_port> --code <pair_code> --connect <phone_ip:connect_port>"
fi
