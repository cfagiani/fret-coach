---
schema_version: 1
id: F-learn-notes
title: Learn notes mode
status: implemented
spec_revision: 1
implemented_revision: 1
components: [C-android-app]
change_type: editorial
change_rationale: F-build-hardening reclassified from product feature to delivered engineering activity (owner decision 2026-12-22); dependency reference removed.
---

## Outcome

The owner plays a song note by note without timing pressure: the app waits for
the correct note before advancing and gives feedback on wrong notes.

This definition codifies the existing Learn notes tab behavior; the existing
app is the source of truth. The mode reacts to note events
of the listening pipeline (I-listener-events); the song is bundled with the
app (D-song-packaging) and its notation follows standard tuning
(D-standard-tuning).

## Acceptance criteria

AC-1: Song and progression. The built-in song is the first two phrases of Ode
to Joy (public domain): 30 notes given as string, fret and beats triplets, all
on the B and high E strings. Notes scroll toward a strike line on a tab-style
highway with the six strings as lanes, low E at the bottom. The mode waits for
the correct note before advancing: the beat clock never runs past the next
note's beat, so there is no timing pressure and a note is never missed while
learning.

AC-2: Note feedback. A note counts as correct when the heard pitch is within
0.45 semitones of the wanted note; the app answers "Good" in green, advances
and counts the hit and the streak. The first note is accepted immediately,
with no count-in wait. A wrong note resets the streak and explains itself in
words: "Heard <note>, but you need <note> - <where>", where <where> names the
wanted position in words (string name, ordinal, thickest/thinnest hint and
open or fret). When the wanted note was played in the wrong octave the app
says so: "Right note, wrong octave: that was <note>. You need <note> -
<where>."

AC-3: Tempo and restart. Slower and Faster step the tempo along the fixed
ladder 20, 30, 40, 50, 60, 80, 100 bpm, clamped at both ends, restart the song
at the new tempo and announce it ("Tempo: N bpm"). The chosen tempo is
persisted and is the starting tempo of the next launch; a fresh install starts
at 60 bpm. Restart replays from the first note, clearing hits, streak and
note states. Learn notes has no timing-calibration control - unlike Play song,
its third button is Restart, and using it leaves the microphone-latency
calibration untouched.

AC-4: Guidance display. While a note is pending the header instructs "Play
<where>" for the wanted note and the footer names it ("Next note: E4 (open
high E string)") beside the current tempo and streak ("Tempo 60 bpm streak
3"). Upcoming notes draw as circles on their string lane showing the fret
number, blue while waiting and green once hit. When the last note is done the
header reports the score and offers the retry: "Done: 28/30. Tap Restart to
retry."
