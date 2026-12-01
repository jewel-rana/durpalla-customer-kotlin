#!/usr/bin/env bash
# Release build (APK and/or AAB bundle) signed with release keystore.
set -euo pipefail
cd "$(dirname "$0")/.."

ROOT="$(pwd)"
APK="$ROOT/app/build/outputs/apk/release/app-release.apk"
AAB="$ROOT/app/build/outputs/bundle/release/app-release.aab"

export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
export PATH="${ANDROID_HOME}/platform-tools:${PATH}"

if [[ ! -f local.properties ]] && [[ -n "${ANDROID_HOME:-}" ]]; then
  echo "sdk.dir=$ANDROID_HOME" > local.properties
  echo "Wrote local.properties → sdk.dir=$ANDROID_HOME"
fi

TARGET="${1:-all}"
GRADLE_TASKS=()

case "$TARGET" in
  apk)
    GRADLE_TASKS=("assembleRelease")
    ;;
  aab|bundle)
    GRADLE_TASKS=("bundleRelease")
    ;;
  all)
    GRADLE_TASKS=("assembleRelease" "bundleRelease")
    ;;
  *)
    GRADLE_TASKS=("$@")
    ;;
esac

echo "==> Durpalla Customer (Kotlin) · release build"
echo "    cwd: $ROOT"
echo "    tasks: ${GRADLE_TASKS[*]}"
echo

./gradlew --console=plain "${GRADLE_TASKS[@]}"

echo
echo "==> Release build completed successfully!"

if [[ -f "$APK" ]] && [[ "$TARGET" == "apk" || "$TARGET" == "all" ]]; then
  echo
  echo "--- Signed Release APK ---"
  ls -lh "$APK"
fi

if [[ -f "$AAB" ]] && [[ "$TARGET" == "aab" || "$TARGET" == "bundle" || "$TARGET" == "all" ]]; then
  echo
  echo "--- Signed Release App Bundle (Play Store) ---"
  ls -lh "$AAB"
fi
