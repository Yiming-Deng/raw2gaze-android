#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME="${JAVA_HOME:-/home/njkj/.local/android-build-tools/jdk-17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/njkj/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

TIMEOUT_SECONDS="${TIMEOUT_SECONDS:-900}"
INTERVAL_SECONDS="${INTERVAL_SECONDS:-5}"

cd "$ROOT_DIR"

deadline=$((SECONDS + TIMEOUT_SECONDS))
echo "acceptance_wait_timeout_seconds=$TIMEOUT_SECONDS"

while (( SECONDS <= deadline )); do
  if scripts/check_device_ready.sh; then
    echo "device_ready_wait=PASS"
    exec scripts/run_device_acceptance.sh
  fi

  echo "device_ready_wait=WAITING"
  sleep "$INTERVAL_SECONDS"
done

echo "device_ready_wait=TIMEOUT"
exit 2
