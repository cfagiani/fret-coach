---
schema_version: 1
id: F-build-hardening
title: Reproducible build and codified behavior baseline
status: draft
spec_revision: 1
components: [C-android-app, C-build-packaging]
decisions: [D-android-java, D-phasing]
---

## Outcome

The existing Android app builds reproducibly from a documented, scripted Gradle
invocation; its behavior is codified as specifications; the desktop-runnable
test suite is retained and extended. No behavior changes (milestone 1).

Seed definition; acceptance criteria are written when this feature is defined.
The existing app behavior is the source of truth.