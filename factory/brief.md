---
schema_version: 1
id: B-fretcoach-brief
title: FretCoach project brief
lifecycle: accepted
revision: 1
---

## Goals

FretCoach is a personal guitar-tutor toolchain for the project owner. The Android
app teaches chord and note fingerings and gamifies practice by listening through
the phone's microphone; a desktop command-line converter turns guitar tabs into a
packaged song format so the owner can learn specific songs in a Guitar-Hero-like
manner.

Success means: the owner practices with the app regularly; the end-to-end
convert-to-phone pipeline works for a song the owner likes; and the codebase stays
clean and extendable, with new ideas becoming small, well-specified features.

## Users

The project owner is the only user and administrator. There are no other roles and
no external stakeholders or integrations.

## Capabilities

### Existing — formalized by milestone 1 (hardening)

1. Tuner: per-string tuning with cents feedback.
2. Learn notes: note-by-note song practice without timing pressure.
3. Play song: timing-scored note highway with hit/miss/streak feedback, adjustable
   tempo and microphone-latency calibration.
4. Chords: 28 open chords with diagrams and fingering guidance, verified physically
   playable.
5. Progressions: 11 preset progressions in 6 patterns plus the player's own custom
   progressions, with auto-advance practice.
6. Hardening: a reproducible, documented build; the desktop-runnable test suite
   retained and extended; existing behavior codified as specifications. No
   behavior changes.

### Planned — later milestones

7. Desktop CLI converter: tab input to packaged song file. Accepted input formats:
   ASCII tabs, Guitar Pro files, MusicXML, ChordPro chord sheets. Standard tuning
   only. Recommended sequencing, not yet committed: ASCII tabs first, then
   MusicXML and ChordPro, Guitar Pro last.
8. Song format contract: a stable, documented schema the app's build ingests.
   Songs are bundled into the APK; a new song set means a rebuild and repackage —
   there is no runtime import.
9. Songs section: multiple bundled songs with selection, bridging the converter
   output into gameplay.
10. Deeper gamification (scoring, ranks, stars): deferred until the owner asks.

## Scope and exclusions

In scope: both applications — the Android app and the desktop converter CLI —
under this project.

Out of scope: Play Store publication, accounts, networking and sync, runtime song
import, alternate tunings, capo, non-guitar instruments.

## Constraints

- The Android app stays plain Java with custom Views; no Kotlin or Jetpack
  migration (D-android-java).
- The converter is a Python command-line tool for macOS (D-converter-python).
- Standard tuning only: low E to high E, no capo (D-standard-tuning).
- Songs are bundled into the APK at build time (D-song-packaging).
- Android baseline: the owner's current phone; the existing build configuration
  (minSdk 24, compileSdk and targetSdk 34) stays unless hardening uncovers a
  problem.
- Personal tool: sideloaded distribution; no store, accounts or network services
  (D-personal-tool).
- Phasing: Android app first; milestone 1 is hardening only (D-phasing).

## Business rules and workflows

- Practice loop: open the app, grant microphone permission, choose a mode, play,
  get feedback.
- Song loop (planned): convert tab(s) on the desktop, song files land in the
  repository's bundled song source, rebuild the APK, sideload, pick the song,
  practice.
- Device-local preferences (latency calibration, tempo, custom progressions)
  persist on the phone between sessions.

## Assumptions (open, not requirements)

- The existing app's behavior is the intended behavior to codify; milestone 1
  changes no behavior.
- "Reproducible build" means a documented, scripted Gradle build that produces an
  installable APK — not CI infrastructure.

## Open questions

- The exact song-format schema (designed when F-song-format is defined).
- Converter input-format sequencing (recommendation above; owner to confirm at
  converter planning).
- Whether a GUI wrapper for the CLI is ever wanted (deferred).