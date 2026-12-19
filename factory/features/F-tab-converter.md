---
schema_version: 1
id: F-tab-converter
title: Desktop tab converter CLI
status: draft
spec_revision: 1
components: [C-tab-converter]
depends_on: [F-song-format]
interfaces: [I-song-format]
decisions: [D-converter-python, D-song-packaging, D-standard-tuning]
---

## Outcome

A Python command-line tool for macOS converts ASCII tabs, Guitar Pro, MusicXML
and ChordPro sources into song files in the song format contract, standard
tuning only.

Seed definition, later milestone; the recommended format sequencing (ASCII tabs
first, then MusicXML and ChordPro, Guitar Pro last) awaits owner confirmation at
planning.