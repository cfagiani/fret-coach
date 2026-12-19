---
schema_version: 1
id: C-android-app
title: Android practice app
lifecycle: accepted
revision: 1
interfaces: [I-packaged-assets, I-listener-events, I-host-controls]
---

The FretCoach Android application: five practice modes (tuner, learn notes, play
song, chords, progressions), microphone capture, the listening pipeline (YIN
pitch detection and chroma-template chord matching), content tables (open chords
with fingerings, progression presets, custom progressions), device-local
preferences, and — from the songs-section feature onward — the packaged-song
loader. Plain Java with custom Views, standard tuning, microphone-only, no
networking.

- Path globs: android/app/**