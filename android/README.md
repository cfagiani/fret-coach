# FretCoach

Android practice app: tuner, learn notes, play song, chords and progressions,
listening through the phone's microphone. Plain Java with custom Views
(no Kotlin, no Jetpack), standard tuning, microphone only, no networking.

## Build

    ./build.sh

The scripted, documented build invocation. It runs the desktop test suite
first, then builds the installable, debug-signed APK with the Gradle wrapper:
`app/build/outputs/apk/debug/app-debug.apk`. Install it on the phone with:

    adb install -r app/build/outputs/apk/debug/app-debug.apk

Prerequisites: JDK 17 or newer (`javac` and `java` on PATH) and the Android
SDK (`ANDROID_HOME` set, or `sdk.dir=<path>` in `local.properties`). The
folder also opens in Android Studio; the script uses the same wrapper and
build files.

## Tests (no phone needed)

`./build.sh` compiles `tests/shim` — a desktop stand-in for the `android.*`
classes the UI uses — together with the shimmed app sources (`Dsp`, `Chords`,
`Listener`, `GameView`, `Progressions`) and every `tests/*.java`, then runs
each one:

- `DspTest` — pitch detection and chord matching on synthetic guitar audio.
- `FingeringTest` — every chord fingering is physically playable.
- `GameViewTest` — the five screens' logic on the shim, end to end.
- `PlayTest` — plays the whole song into the real listener and scorer.
- `ProgressionTest` — progression presets, auto-advance and custom ones.
- `HostControlsTest` — host-control announcements and the tuner target hint.
- `PrefsTest` — persisted latency calibration across relaunches.
- `ContentTest` — tuning, chord library, song and tempo data validity.
- `ManifestTest` — manifest wiring (microphone permission, exported
  activities).
- `Render` — renders the screens to PNGs in `build/desktop-tests/render`
  (visual check, not assertions).

A test is any `tests/*.java` with a `main()` that exits non-zero on failure;
the script picks up new ones automatically.

## Source map

- Listening logic: `Dsp.java`, `Chords.java`, `Listener.java`.
- Screens: `GameView.java`. Mic and buttons: `MainActivity.java`.
- Splash screen: `SplashActivity.java` shows `logo.png`
  (`res/drawable-nodpi/logo.png`) on launch.
- Songs are the `SONG` array in `GameView.java`: `{string 0-5 from low E,
  fret, beats}`.
- Tuner: `TUNE_FRET` in `GameView.java` sets the fret to hold for each string
  (all 0 = open strings).
