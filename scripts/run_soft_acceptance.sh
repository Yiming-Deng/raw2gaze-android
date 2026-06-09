#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME="${JAVA_HOME:-/home/njkj/.local/android-build-tools/jdk-17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/njkj/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

cd "$ROOT_DIR"

run_id="$(date +%Y%m%d_%H%M%S)"
out_dir="${SOFT_ACCEPTANCE_DIR:-$ROOT_DIR/soft-test-results/$run_id}"
mkdir -p "$out_dir"

echo "== Local Android audit =="
if scripts/audit_project.sh 2>&1 | tee "$out_dir/audit_project.txt"; then
  local_audit=PASS
else
  local_audit=FAIL
fi

echo "== Replay runtime smoke =="
if scripts/check_device_ready.sh > "$out_dir/device_ready.txt" 2>&1; then
  if scripts/run_replay_smoke.sh 2>&1 | tee "$out_dir/replay_smoke.txt"; then
    replay_smoke=PASS
  else
    replay_smoke=FAIL
  fi
else
  cat "$out_dir/device_ready.txt"
  : > "$out_dir/replay_smoke.txt"
  replay_smoke=SKIPPED_NO_ADB_DEVICE
fi

{
  echo "local_audit=$local_audit"
  echo "replay_smoke=$replay_smoke"
  echo "final_device_gate=NOT_REPLACED"
  echo "evidence_dir=$out_dir"
} > "$out_dir/summary.txt"

echo "== Summary =="
cat "$out_dir/summary.txt"

if [[ "$local_audit" != "PASS" ]]; then
  exit 1
fi

if [[ "$replay_smoke" == "FAIL" ]]; then
  exit 1
fi

exit 0
