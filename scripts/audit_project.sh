#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME="${JAVA_HOME:-/home/njkj/.local/android-build-tools/jdk-17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/njkj/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

cd "$ROOT_DIR"

echo "== Shell script syntax =="
for script in scripts/*.sh; do
  bash -n "$script"
done

if compgen -G "scripts/*.ps1" >/dev/null; then
  echo "== PowerShell script syntax =="
  if command -v powershell.exe >/dev/null 2>&1; then
    for script in scripts/*.ps1; do
      powershell.exe -NoProfile -ExecutionPolicy Bypass -Command "\$path = '$script'; \$errors = \$null; [System.Management.Automation.PSParser]::Tokenize((Get-Content -Raw -LiteralPath \$path), [ref]\$errors) > \$null; if (\$errors.Count -gt 0) { \$errors | Format-List; exit 1 }"
    done
  else
    echo "powershell.exe not found; skipping PowerShell syntax checks."
  fi
fi

if [[ -x "./gradlew" && -f "app/build.gradle" ]]; then
  echo "== Unit tests =="
  ./gradlew :app:testDebugUnitTest

  echo "== Debug APK build =="
  ./gradlew :app:assembleDebug

  echo "== Android lint =="
  ./gradlew :app:lintDebug

  APK="app/build/outputs/apk/debug/app-debug.apk"
else
  echo "== Project checks =="
  echo "Gradle project not present; running APK-only handoff audit."
  APK="${APK_PATH:-$ROOT_DIR/app-debug.apk}"
fi

if [[ ! -f "$APK" ]]; then
  echo "APK not found: $APK" >&2
  exit 2
fi

echo "== APK =="
ls -lh "$APK"

echo "== Required assets =="
if command -v zipinfo >/dev/null 2>&1; then
  apk_entries="$(zipinfo -1 "$APK")"
elif command -v unzip >/dev/null 2>&1; then
  apk_entries="$(unzip -Z1 "$APK")"
elif command -v jar >/dev/null 2>&1; then
  apk_entries="$(jar tf "$APK")"
else
  echo "No zip listing tool found. Install zipinfo/unzip or provide a JDK with jar." >&2
  exit 2
fi
grep -E 'assets/mobile_bundle/(mobile_bundle_manifest|efe_mobile_v2_fp32|android_v2_smoke_vectors/manifest)' <<<"$apk_entries"

echo "== APK permissions =="
aapt_bin="${AAPT_BIN:-}"
if [[ -z "$aapt_bin" && -x "$ANDROID_HOME/build-tools/35.0.0/aapt" ]]; then
  aapt_bin="$ANDROID_HOME/build-tools/35.0.0/aapt"
fi
if [[ -z "$aapt_bin" ]]; then
  aapt_bin="$(find "$ANDROID_HOME/build-tools" -mindepth 2 -maxdepth 2 -name aapt -type f -executable 2>/dev/null | sort -V | tail -n 1 || true)"
fi
if [[ -z "$aapt_bin" ]]; then
  echo "No aapt found. Set AAPT_BIN=/path/to/aapt or install Android SDK build-tools." >&2
  exit 2
fi
"$aapt_bin" dump permissions "$APK" | grep -E 'package:|android.permission.CAMERA'

echo "== Connected devices =="
if scripts/check_device_ready.sh; then
  echo "device_smoke_ready=true"
else
  echo "device_smoke_ready=false"
  echo "No connected Android device; run scripts/run_device_smoke.sh after connecting one."
fi
