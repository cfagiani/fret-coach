---
schema_version: 1
id: F-song-format
title: Song format contract and build ingestion
status: draft
spec_revision: 1
components: [C-tab-converter, C-build-packaging]
interfaces: [I-song-format, I-packaged-assets]
decisions: [D-song-packaging, D-standard-tuning]
---

## Outcome

A stable, documented song schema (JSON recommended) that the converter emits and
the app's build ingests: songs in the repository's song directory are packaged
into the APK, and the build fails loudly on malformed song data.

Seed definition, later milestone; the exact schema is designed here.