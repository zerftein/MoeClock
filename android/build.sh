#!/usr/bin/env bash
# Convenience wrapper around the Gradle build.
# Requires JDK 17+ and an Android SDK (set ANDROID_HOME or edit local.properties).
set -euo pipefail
cd "$(dirname "$0")"

if [[ -z "${ANDROID_HOME:-}" && ! -f local.properties ]]; then
    echo "Set ANDROID_HOME (path to the Android SDK) or create local.properties." >&2
    exit 1
fi

./gradlew "$@" assembleDebug
echo
echo "APK: $(pwd)/app/build/outputs/apk/debug/app-debug.apk"
