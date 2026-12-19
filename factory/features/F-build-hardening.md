---
schema_version: 1
id: F-build-hardening
title: Reproducible build and codified behavior baseline
status: implemented
spec_revision: 1
implemented_revision: 1
components: [C-android-app, C-build-packaging]
decisions: [D-android-java, D-phasing]
---

## Outcome

The existing Android app builds reproducibly from a documented, scripted Gradle
invocation; its behavior is codified as specifications; the desktop-runnable
test suite is retained and extended. No behavior changes (milestone 1).

The existing app behavior is the source of truth. This feature's acceptance
criteria and the desktop test suite pin the baseline behavior; the detailed
per-mode behavior specifications land in the dependent mode features (F-tuner,
F-learn-notes, F-play-song, F-chords, F-progressions).

## Acceptance criteria

AC-1: A single documented, scripted invocation committed to the repository
builds the app from a clean checkout with the Gradle wrapper and produces the
installable debug-signed APK at
android/app/build/outputs/apk/debug/app-debug.apk; re-running it on the same
checkout succeeds. The README's stale reference to the missing build.sh is
resolved by the script.

AC-2: The scripted build preserves the accepted baseline: plain Java with
custom Views (D-android-java), the project's existing Gradle wrapper and AGP
versions, minSdk 24, compileSdk 34 and targetSdk 34 (brief constraint), and no
new runtime dependencies. Deviations are made only where hardening uncovers a
problem, and any such deviation is recorded.

AC-3: The existing desktop test suite (DspTest, FingeringTest, GameViewTest,
PlayTest, ProgressionTest, Render) is retained, compiles and passes when run
by the documented invocation, with no phone attached.

AC-4: The test suite is extended with tests for behavior gaps that hardening
identifies; the delivery evidence lists the tests added.

AC-5: No behavior changes: the app behaves exactly as before hardening and the
pre-existing tests pass unmodified. Any behavior change discovered is recorded
and routed through the revision line instead of being fixed here.
