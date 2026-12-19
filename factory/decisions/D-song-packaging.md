---
schema_version: 1
id: D-song-packaging
title: Songs are bundled into the APK at build time
lifecycle: accepted
revision: 1
features: [F-song-format, F-tab-converter, F-songs-section]
---

Converted songs are packaged into the app: song files live in the repository as
versioned build inputs and the Gradle build ingests them into the APK. Updating
the song set means rebuilding and re-sideloading; there is no runtime song
import or sync. The song format is a stable, documented schema (JSON
recommended; the exact schema is defined with F-song-format). Recorded at
project definition (2026-12-19).