---
schema_version: 1
id: A-overview
title: FretCoach architecture overview
lifecycle: accepted
revision: 1
components: [C-android-app, C-tab-converter, C-build-packaging]
interfaces: [I-song-format, I-packaged-assets, I-listener-events, I-host-controls]
change_type: editorial
change_rationale: F-build-hardening reclassified from product feature to delivered engineering activity (owner decision 2026-12-22); feature reference removed.
---

## System boundary

FretCoach is a personal toolchain spanning the owner's devices: an Android app on
the phone and a desktop command-line converter on a macOS machine, tied together
by song files committed to this repository. There are no network services, no
accounts and no store publication; the owner builds, installs and operates
everything.

## External actors

- The project owner: sole user and administrator. Sideloads the APK, runs the
  converter, supplies tab source files.
- The guitar and the phone's microphone: the audio source the listening modes
  analyse.
- Tab source files: ASCII tabs, Guitar Pro, MusicXML or ChordPro documents fed to
  the converter.

## Runtime units

- C-android-app: the Android application — five practice modes (tuner, learn
  notes, play song, chords, progressions), microphone capture, the listening
  pipeline, content tables and the packaged-song loader.
- C-tab-converter: the desktop CLI (later milestone) — parses tab sources and
  emits song files.
- C-build-packaging: the Gradle build — ingests the repository's song directory
  into the APK and runs the desktop-runnable test harness.

## Data ownership

- The repository's song directory owns converted song data: versioned build
  inputs that travel with the app (I-song-format).
- C-android-app owns device-local preferences (SharedPreferences: latency
  calibration, tempo, custom progressions) and the app content tables (chords,
  progression presets).
- C-tab-converter owns parser and emitter logic only; it keeps no persistent data.

## Trust boundaries

- All audio stays on the phone; nothing is stored or transmitted off-device.
- The APK reaches the phone only through the owner's own sideload.
- The converter runs only on the owner's desktop and reads only files the owner
  supplies.

## End-to-end use case

Milestone 1 (exists today, being formalized): the owner opens the app, picks a
mode, and plays; C-android-app listens through the microphone and gives feedback.
A hardening pass made this baseline reproducible, tested and codified without
behavior changes.

Planned song loop: the owner converts a song's tab with C-tab-converter; the song
file lands in the repository's song directory; C-build-packaging ingests it into
a rebuilt APK (I-packaged-assets); the owner sideloads, opens the songs section
of C-android-app, picks the song, and practices on the note highway while the
listening pipeline scores the performance. The converter-to-build handoff is the
I-song-format contract; inside the app, the listening pipeline reports over
I-listener-events and the practice UI drives the activity shell over
I-host-controls. See A-interfaces for the full contracts.