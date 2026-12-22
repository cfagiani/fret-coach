---
schema_version: 1
id: F-play-song
title: Play song mode
status: implemented
spec_revision: 1
implemented_revision: 1
components: [C-android-app]
change_type: editorial
change_rationale: F-build-hardening reclassified from product feature to delivered engineering activity (owner decision 2026-12-22); dependency reference removed.
---

## Outcome

The owner plays a song on a Guitar-Hero-like note highway: strikes are scored
against the beat timeline with hit/miss feedback and streaks, at an adjustable
tempo, with microphone-latency calibration.

This definition codifies the existing Play song tab behavior; the existing app
is the source of truth. The mode scores note onsets from
the listening pipeline (I-listener-events) against the beat timeline; the song
is bundled with the app (D-song-packaging) and its notation follows standard
tuning (D-standard-tuning).

## Acceptance criteria

AC-1: Note highway and beat timeline. The song plays as a Guitar-Hero-like
note highway: the six strings are lanes with low E at the bottom, a white
strike line sits at 18% of the width, and each of the 30 song notes scrolls
toward the line positioned by its beat time at the current tempo. The clock
runs in real time while the mode is active. Pending notes draw blue on their
string lane showing the fret number; the header instructs "Play <where>" and,
once the last note is done, reports the score: "Done: <hits>/30. Tap Restart
to retry."

AC-2: Tempo control. Slower and Faster step the tempo along the fixed ladder
20, 30, 40, 50, 60, 80, 100 bpm, clamped at both ends, restart the song at the
new tempo and announce it ("Tempo: N bpm"). The chosen tempo is persisted and
is the starting tempo of the next launch; a fresh install starts at 60 bpm.
Restart replays from the first note, clearing hits, streak and note states.

AC-3: Strike scoring. A strike is scored against the beat of the next note.
The hit window is generous for slow tempos and tighter for fast ones:
max(180, min(350, 21000/bpm)) milliseconds. A strike whose pitch is within
0.45 semitones of the wanted note and whose timing offset is within the window
counts as a hit: the note turns green, the hit and streak count, and the app
reports the timing ("Hit  early 40 ms" or "Hit  late 25 ms"; a positive offset
means the strike was after the beat). A wrong pitch inside the window keeps
the note pending and explains what was heard instead ("Heard <note>, but you
need <note> - <where>", or the wrong-octave wording). Playing the wanted note
in the wrong octave scores no hits.

AC-4: Miss detection. The detector reports about 150 ms after a strike, on top
of the microphone's own delay, so a note is only declared missed once the
clock has passed its beat plus the hit window plus the latency correction plus
450 ms. A missed note turns red, resets the streak, and says what happened:
"Missed. <what was heard>" when a wrong note was struck, or "Missed: no note
heard in time." otherwise.

AC-5: Microphone-latency calibration. Timing - and Timing + adjust the
microphone-latency correction by -20 and +20 ms, announce it ("Mic delay
correction: N ms") and persist it; a fresh install starts at 80 ms and the
calibration survives relaunches. Strike timing is computed from the onset
timestamp the listener reports, corrected by this persisted latency, so a
player who has calibrated scores hits on the beat despite the microphone and
detector delay.
