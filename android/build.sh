#!/bin/sh
# FretCoach build script - the documented, scripted build invocation.
#
# What it does:
#   1. Compiles and runs the desktop test suite (android/tests) against the
#      shim tree - no phone or emulator needed.
#   2. Builds the installable, debug-signed APK with the Gradle wrapper.
#
# Prerequisites:
#   - JDK 17 or newer (javac and java on PATH)
#   - Android SDK: ANDROID_HOME set, or sdk.dir in android/local.properties
#
# Usage: ./build.sh   (works from any directory)
set -eu

cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1 || ! command -v java >/dev/null 2>&1; then
    echo "build.sh: a JDK (17 or newer) with javac and java is required." >&2
    exit 1
fi
if [ -z "${ANDROID_HOME:-}" ] && [ ! -f local.properties ]; then
    echo "build.sh: the Android SDK is required; set ANDROID_HOME or write" >&2
    echo "build.sh: sdk.dir=<sdk path> into android/local.properties." >&2
    exit 1
fi

OUT=build/desktop-tests
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/render"

# --- desktop test suite ------------------------------------------------------
# Every tests/*.java is a standalone program with a main(); the shims under
# tests/shim stand in for the android.* classes the UI uses. Compile the
# shims, the shimmed app sources and all tests in one pass, then run each
# test; a failing test exits non-zero and stops the build.
{
    find tests/shim -name '*.java'
    for f in Dsp Chords Listener GameView Progressions; do
        echo "app/src/main/java/com/fretcoach/$f.java"
    done
    find tests -maxdepth 1 -name '*.java'
} > "$OUT/sources.txt"
javac -d "$OUT/classes" @"$OUT/sources.txt"

for f in tests/*.java; do
    cls=$(basename "$f" .java)
    pkg=$(sed -n 's/^package \([A-Za-z0-9_.]*\);.*/\1/p' "$f")
    if [ -n "$pkg" ]; then main="$pkg.$cls"; else main="$cls"; fi
    echo "== $main"
    case "$cls" in
        # The screenshot writers take an output directory; the rest ignore it.
        Render|ProgressionTest) java -cp "$OUT/classes" "$main" "$OUT/render" ;;
        *) java -cp "$OUT/classes" "$main" ;;
    esac
done

# --- installable APK ----------------------------------------------------------
./gradlew assembleDebug

APK=app/build/outputs/apk/debug/app-debug.apk
if [ ! -f "$APK" ]; then
    echo "build.sh: expected the APK at $APK but it is not there." >&2
    exit 1
fi
echo "APK: $PWD/$APK"
