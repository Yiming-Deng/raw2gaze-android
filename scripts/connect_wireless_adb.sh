#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

export JAVA_HOME="${JAVA_HOME:-/home/njkj/.local/android-build-tools/jdk-17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/njkj/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

PAIR_TARGET="${PAIR_TARGET:-}"
PAIR_CODE="${PAIR_CODE:-}"
CONNECT_TARGET="${CONNECT_TARGET:-}"

usage() {
  cat <<'TXT'
Connect an Android device over Wireless debugging.

On the phone:
  1. Enable Developer options > Wireless debugging.
  2. Tap "Pair device with pairing code".
  3. Keep that screen open and copy the IP:port and pairing code.
  4. After pairing, copy the main Wireless debugging IP:port for adb connect.

Usage:
  scripts/connect_wireless_adb.sh --pair <ip:pair_port> --code <pair_code> --connect <ip:connect_port>
  scripts/connect_wireless_adb.sh --connect <ip:connect_port>

Environment equivalents:
  PAIR_TARGET=<ip:pair_port> PAIR_CODE=<pair_code> CONNECT_TARGET=<ip:connect_port> scripts/connect_wireless_adb.sh

Notes:
  - The pairing port and connect port are usually different.
  - The computer and phone must be on the same reachable network.
  - If multiple devices are connected after this, set ANDROID_SERIAL=<serial>.
TXT
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --pair)
      PAIR_TARGET="${2:-}"
      shift 2
      ;;
    --code)
      PAIR_CODE="${2:-}"
      shift 2
      ;;
    --connect)
      CONNECT_TARGET="${2:-}"
      shift 2
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 2
      ;;
  esac
done

cd "$ROOT_DIR"

echo "== adb =="
adb version | head -n 1
adb start-server >/dev/null

if [[ -z "$PAIR_TARGET" && -z "$CONNECT_TARGET" ]]; then
  usage
  echo
  echo "== current adb devices =="
  adb devices -l
  exit 2
fi

if [[ -n "$PAIR_TARGET" || -n "$PAIR_CODE" ]]; then
  if [[ -z "$PAIR_TARGET" || -z "$PAIR_CODE" ]]; then
    echo "Both --pair <ip:pair_port> and --code <pair_code> are required for pairing." >&2
    exit 2
  fi

  echo "== adb pair $PAIR_TARGET =="
  pair_output="$(adb pair "$PAIR_TARGET" "$PAIR_CODE" 2>&1 || true)"
  printf '%s\n' "$pair_output"
  if ! grep -Eiq 'Successfully paired|already paired' <<<"$pair_output"; then
    echo "wireless_pair=FAIL" >&2
    exit 1
  fi
  echo "wireless_pair=PASS"
fi

if [[ -n "$CONNECT_TARGET" ]]; then
  echo "== adb connect $CONNECT_TARGET =="
  connect_output="$(adb connect "$CONNECT_TARGET" 2>&1 || true)"
  printf '%s\n' "$connect_output"
  if ! grep -Eiq 'connected to|already connected' <<<"$connect_output"; then
    echo "wireless_connect=FAIL" >&2
    exit 1
  fi
  echo "wireless_connect=PASS"
fi

echo "== devices =="
adb devices -l

scripts/check_device_ready.sh
