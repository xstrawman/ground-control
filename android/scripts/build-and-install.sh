#!/usr/bin/env bash
# Build Ground Control APK and install on connected device
set -euo pipefail

ANDROID_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
HCC_TOOLS="/home/mountaindewurbest/housing-command-center/android/.tools"
TOOLS="$ANDROID_ROOT/.tools"
JDK_DIR="${HCC_TOOLS}/jdk-17"
SDK_DIR="${HCC_TOOLS}/android-sdk"
APK_OUT="$ANDROID_ROOT/app/build/outputs/apk/debug/app-debug.apk"

if [[ ! -x "$JDK_DIR/bin/java" ]]; then
  echo "JDK not found at $JDK_DIR — run housing-command-center build first or install JDK 17"
  exit 1
fi

export JAVA_HOME="$JDK_DIR"
export ANDROID_HOME="$SDK_DIR"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"

cd "$ANDROID_ROOT"
echo "Building Ground Control APK…"
./gradlew assembleDebug --no-daemon

echo ""
echo "Built: $APK_OUT"
ls -lh "$APK_OUT"

DEVICE=$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')
if [[ -z "$DEVICE" ]]; then
  echo "No device connected — APK built but not installed."
  exit 0
fi

echo "Installing on $DEVICE…"
adb -s "$DEVICE" install -r "$APK_OUT"
echo "Ground Control installed on $DEVICE"