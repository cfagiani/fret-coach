---
schema_version: 1
id: F-tuner
title: Tuner mode
status: implemented
spec_revision: 1
implemented_revision: 1
components: [C-android-app]
change_type: editorial
change_rationale: F-build-hardening reclassified from product feature to delivered engineering activity (owner decision 2026-12-22); dependency reference removed.
---

## Outcome

The owner tunes each string of a standard-tuned guitar by playing it: the app
reports the heard pitch, cents deviation and an in-tune verdict per string.

This definition codifies the existing Tuner tab behavior; the existing app is
the source of truth. Standard tuning only, every string
tuned open (D-standard-tuning). The mode drives the listening pipeline through
the tuner target hint of I-host-controls and reacts to I-listener-events.

## Acceptance criteria

AC-1: String selection and instruction. The mode presents the six strings of
standard tuning (low E to high E, each tuned open) as tappable chips, with
Previous string, Next string and Start over controls. The selected chip is
outlined, tuned chips turn green, and the screen names the string to pluck in
words - ordinal, thickest/thinnest hint, and "hold no fret" - plus the target
note and its frequency. The selected note is announced to the listener as the
tuner target (I-host-controls), which then searches only within about three
semitones of it; the target is cleared once all six strings are tuned.

AC-2: Pitch verdict. After a pluck the app ignores the first 120 ms (the
pitch is not yet steady), then judges the median of up to three readings
against the selected string's open note, folding octave jumps back before
judging. Within 5 cents it reports IN TUNE with the signed cents; otherwise
FLAT or SHARP with the cents below/above the note and guidance scaled by the
deviation - "just a touch" under 15 cents, "a little" up to 50, and "much too
high/low" beyond, always tightening to raise and loosening to lower the
pitch. A reading more than about three semitones from the target is reported
as WRONG STRING, naming the string it sounded like, or NOT SURE when it
matches no string.

AC-3: Confirmation, advance and recheck. A string counts as tuned only after
it holds within 5 cents for 250 ms; the app then waits 1.5 s and moves to the
next untuned string. Hearing the string out of tune unmarks it again. Once
all six are tuned the screen says so and switches to recheck mode: the app
follows whichever string was plucked (within about a semitone and a half of
an open note) and can unmark a tuned string that has drifted.

AC-4: Robust listening. Pluck detection gates on the room-noise floor (the
quietest moment of the last two seconds), fires at most once per 200 ms and
resets the current reading; quiet plucks still register, repeated strikes of
the same string each count, and silence produces no events. On realistic
guitar-like synthetic audio - weak fundamental, room noise, post-attack pitch
glide - every note from E2 to A4 is heard exactly once at the right pitch and
the tuner's median reading stays within 0.15 semitones; on clean synthetic
plucks across all six strings at offsets from -40 to +40 cents the reading
stays within 4 cents. The screen shows a mic level meter (-60 to -10 dB), a
"no clear pitch" hint when sound carries no pitch, dims a reading older than
4 s, and counts the plucks heard.