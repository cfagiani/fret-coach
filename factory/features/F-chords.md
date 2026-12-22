---
schema_version: 1
id: F-chords
title: Chords mode
status: implemented
spec_revision: 1
implemented_revision: 1
components: [C-android-app]
change_type: editorial
change_rationale: F-build-hardening reclassified from product feature to delivered engineering activity (owner decision 2026-12-22); dependency reference removed.
---

## Outcome

The owner practices the open-chord library: chord diagrams and fingering
guidance are shown, the app listens for the played chord and confirms it, and
every fingering in the library is physically playable.

This definition codifies the existing Chords tab behavior; the existing app is
the source of truth. The mode reacts to chord events of
the listening pipeline (I-listener-events); the library is bundled with the
app (D-song-packaging) and its frets follow standard tuning (D-standard-tuning).

## Acceptance criteria

AC-1: Chord library. The library holds 28 open chords: the eight basic open
chords (E, Em, A, Am, D, Dm, G, C) plus common extras (F, Bm, E7, A7, D7, G7,
C7, B7, Em7, Am7, Dm7, Cmaj7, Fmaj7, Asus2, Asus4, Dsus4, Cadd9, B, C#m, Bb).
Each chord is defined by its six frets from low E to high E, where -1 means
the string is not played. Chords made of exactly the same notes cannot be told
apart by sound (Asus2 and Esus4, Asus4 and Dsus2), so only one of each such
pair is kept.

AC-2: Picker and navigation. The chords are offered in a scrollable picker of
three chords per row with a scroll bar: dragging scrolls the list without
selecting, and tapping a chip selects it (the selected chip is highlighted).
Previous chord and Next chord buttons step through the library wrapping at
both ends and scroll the selection back into view. An Auto-next toggle
(default off) moves to the next chord after a correct one. A chip that has
been played correctly carries a green dot.

AC-3: Diagram and fingering guidance. The selected chord is drawn as a
fretboard diagram: open strings marked with a ring, strings not played with an
x, and fretted strings with a dot carrying the finger to use (1 index, 2
middle, 3 ring, 4 pinky); a finger pressing several strings is drawn as one
barre bar; chords played high up the neck are drawn from their lowest fret and
labelled with real fret numbers; every string is captioned skip, open or fret
N. A text panel beside it says which strings to strum ("Strum all 6 strings,
low E to high E." or "Strum N strings: <first> to <last>.", plus "Don't play:
<skipped strings>."), legends the open, mute and finger-number marks, and
counts how many times the chord has been played correctly.

AC-4: Physical playability. Every fingering in the library is something a
human hand can actually play: a finger is marked exactly on the strings that
are fretted, no chord uses more than four fingers, one finger never presses
two different frets unless it is a barre, a barre presses every string under
it, and fingers run in order up the neck (a lower finger number is never
higher up the neck than a higher one).

AC-5: Listening, confirmation and progress. A strummed chord is recognised
from its sound: the played chord's pitch-class profile, harmonics included, is
matched against the library's templates and the best match must reach a
similarity of 0.75 or the app says "Not clear. Let every string ring and
strum again." Look-alike chords within a 0.12 similarity margin are settled
note by note, a candidate replacing the incumbent only when the evidence for
the notes it alone has is decisive. A correct chord is confirmed ("<chord> -
correct!"), counts toward that chord's success total, and advances when
Auto-next is on. A wrong chord answers "That sounded like <heard>. Try
<wanted> again." Chord events arriving within 600 ms of a chord being shown
are ignored, so ringing left over from the previous chord does not count.
