---
schema_version: 1
id: A-interfaces
title: FretCoach interface contracts
lifecycle: accepted
revision: 1
interfaces: [I-song-format, I-packaged-assets, I-listener-events, I-host-controls]
---

## I-song-format

- Producer: C-tab-converter
- Consumer: C-build-packaging
- Contract: one JSON document per song under the repository's song directory,
  carrying the song's identity and its ordered note events — string index from
  low E, fret, and beat duration — in standard tuning. The exact schema is
  defined by F-song-format.
- Failure behavior: the converter exits non-zero with diagnostics when input
  cannot be parsed; the build fails loudly on a malformed or missing song file.
- Data owner: the repository's song directory (versioned build input).

## I-packaged-assets

- Producer: C-build-packaging
- Consumer: C-android-app
- Contract: every song in the song directory is packaged into the APK as an asset
  in the form the app's song loader reads; the app can enumerate and load each
  packaged song.
- Failure behavior: build-time validation rejects malformed song data before
  packaging; if a packaged song cannot be loaded at runtime, the app reports the
  problem for that song instead of crashing.
- Data owner: the Android build output; source data owned by the song directory.

## I-listener-events

- Producer: C-android-app (listening pipeline: Dsp, Chords, Listener)
- Consumer: C-android-app (practice UI)
- Contract: real-time events — note onsets with MIDI pitch, chord identity, tuner
  readings (frequency and level) and pluck detections — plus a tuner target hint
  that narrows the pitch search to the string being tuned.
- Failure behavior: unclear input yields no event or a negative sentinel; the UI
  treats it as a miss or "nothing heard".
- Data owner: none — transient runtime events.

## I-host-controls

- Producer: C-android-app (practice UI)
- Consumer: C-android-app (activity shell)
- Contract: the UI announces the active mode, its per-mode control labels and the
  tuner's expected note, so the activity shell renders the right buttons and the
  listening pipeline can search near the expected note.
- Failure behavior: announcements with no host attached are dropped.
- Data owner: none.