---
schema_version: 1
id: C-build-packaging
title: Build, packaging and test harness
lifecycle: accepted
revision: 1
interfaces: [I-song-format, I-packaged-assets]
---

The Gradle build that produces the installable APK, ingests the repository's
song directory into the app package, and fails loudly on malformed song data;
plus the desktop-runnable test harness that verifies app behavior without a
phone.

- Path globs: android/build.gradle
- Path globs: android/settings.gradle
- Path globs: android/gradle/**
- Path globs: android/tests/**
- Path globs: songs/**