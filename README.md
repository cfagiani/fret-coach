# FretCoach

FretCoach is a personal guitar-tutor toolchain: an Android app that teaches chord
and note fingerings and gamifies practice by listening through the phone's
microphone, plus a desktop command-line converter (planned) that turns guitar
tabs into a packaged song format for Guitar-Hero-like song learning.

It is a personal tool for the project owner: sideloaded distribution, no store
publication, no accounts, no networking. All audio stays on the phone.

## What's in this repository

| Path | Contents |
| --- | --- |
| `android/` | The Android practice app — tuner, learn notes, play song, chords and progressions. Plain Java with custom Views (no Kotlin, no Jetpack), standard tuning, microphone only, no networking. See the [android README](android/README.md) for building, tests and the source map. |
| `factory/` | The project's factory documentation: brief, architecture, components, features, decisions and deliveries (see below). |

## The app

Five practice modes, listening through the phone's microphone:

1. **Tuner** — per-string tuning with cents feedback.
2. **Learn notes** — note-by-note song practice without timing pressure.
3. **Play song** — timing-scored note highway with hit/miss/streak feedback, adjustable tempo and microphone-latency calibration.
4. **Chords** — 28 open chords with diagrams and fingering guidance, verified physically playable.
5. **Progressions** — 11 preset progressions in 6 patterns plus custom progressions, with auto-advance practice.

Building, the desktop test suite (no phone needed), and a map of the app's
source live in the [android README](android/README.md).

## Planned: song loop

- **Desktop tab converter CLI** — a Python command-line tool for macOS that
  parses tab sources (ASCII tabs, MusicXML, ChordPro, Guitar Pro) and emits
  song files.
- **Song format contract** — a stable, documented schema (JSON, one file per
  song) that the build ingests; the build fails loudly on malformed song data.
- **Songs section** — converted songs are bundled into the APK at build time
  from the repository's song directory; a new song set means a rebuild and
  re-sideload (no runtime import).

## Project documentation (factory/)

This project is run by the [personal-software-factory](https://github.com/cfagiani/personal-software-factory/tree/main); its documentation lives under
`factory/`:

- [brief.md](factory/brief.md) — goals, users, capabilities, scope, constraints.
- [architecture/overview.md](factory/architecture/overview.md) — system boundary, runtime units, data ownership, trust boundaries, end-to-end use cases.
- [architecture/interfaces.md](factory/architecture/interfaces.md) — the interface contracts: song format, packaged assets, listener events, host controls.
- [components/](factory/components/) — component definitions: Android app, tab converter, build & packaging.
- [features/](factory/features/) — feature specs per capability (tuner, learn notes, play song, chords, progressions, build hardening, converter, song format, songs section, gamification).
- [decisions/](factory/decisions/) — recorded architectural decisions: plain Java/custom Views, Python converter CLI, standard-tuning-only, build-time song packaging, sideloaded personal tool, Android-first phasing.
- [deliveries/](factory/deliveries/) — feature delivery records.