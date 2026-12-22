---
schema_version: 1
id: F-progressions
title: Progressions mode
status: implemented
spec_revision: 1
implemented_revision: 1
components: [C-android-app]
change_type: editorial
change_rationale: F-build-hardening reclassified from product feature to delivered engineering activity (owner decision 2026-12-22); dependency reference removed.
---

## Outcome

The owner practices chord progressions — preset or the player's own — moving
through the progression chord by chord as each is played correctly, with
auto-advance.

This definition codifies the existing Progressions tab behavior; the existing
app is the source of truth. The mode reacts to chord
events of the listening pipeline (I-listener-events) and reuses the chord
library and matcher of the Chords mode; the presets are bundled with the app
(D-song-packaging).

## Acceptance criteria

AC-1: Preset library. The mode offers 11 preset progressions across six
Roman-numeral patterns — I-IV-V, I-V-vi-IV, vi-IV-I-V, I-vi-IV-V, I-bVII-IV
and i-bVII-bVI-V — each realised in one or more keys, with a short mood
description of its pattern shown under the chord diagram. A Presets / My own
switch selects between the preset list and the player's own progression.
Tapping a preset selects it and restarts the round from its first chord; the
mode starts on the first chord of the first preset (I-IV-V in C: C - F - G).

AC-2: Progression display and navigation. The active progression's chords are
shown as a strip of chips across the top; tapping a chord jumps to it, and a
chord already played correctly carries a green done dot. Previous chord and
Next chord buttons step through the progression wrapping at both ends. The
chord diagram and fingering guidance of the current chord are shown as in the
Chords mode.

AC-3: Listening and progression. Each chord is recognised from its sound by
the same matcher as the Chords mode. A correct chord is confirmed
("<chord> - correct!"), marked done, counts toward the streak and — with
Auto-next on, the default — advances to the next chord; after the last chord
the round wraps and the app announces "Round N complete! Back to <first
chord>." A wrong chord never advances: it answers "That sounded like <heard>.
Try <wanted> again." or, when nothing fitted, "Not clear. Let every string
ring and strum again." Chord events arriving within 600 ms of a chord being
shown are ignored. The Auto-next toggle can be turned off, in which case a
correct chord is marked done but the progression stays put.

AC-4: The player's own progression. In My own mode the player builds a
progression by tapping chords from the library, up to a maximum of 8; adding
beyond that answers "A progression can have up to 8 chords. Tap Undo last or
Clear." and the chord just added is shown. Undo last removes the last chord
and Clear empties the progression. The custom progression is persisted and
survives relaunches. An empty progression shows "Tap chords on the left to
build your own progression." and handles chord events without crashing.
