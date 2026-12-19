package com.fretcoach;

/** Checks the fingering table is something a human hand could actually play. */
public class FingeringTest {
    static int fails, checks;
    static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FAIL " + what); } }

    public static void main(String[] args) {
        check(Chords.FINGERS.length == Chords.FRETS.length && Chords.NAMES.length == Chords.FRETS.length
                && Chords.FULL.length == Chords.FRETS.length, "tables have the same length");
        for (int c = 0; c < Chords.FRETS.length; c++) {
            String n = Chords.NAMES[c];
            int[] fr = Chords.FRETS[c], fg = Chords.FINGERS[c];
            check(fr.length == 6 && fg.length == 6, n + " has six strings");
            int[] fretOf = new int[5];  // fret each finger presses, 0 = unused
            for (int s = 0; s < 6; s++) {
                check((fr[s] > 0) == (fg[s] > 0), n + " string " + s + ": a finger exactly where a fret is pressed");
                if (fg[s] < 1) continue;
                check(fg[s] <= 4, n + " uses at most four fingers");
                check(fretOf[fg[s]] == 0 || fretOf[fg[s]] == fr[s], n + " finger " + fg[s] + " is on two different frets");
                fretOf[fg[s]] = fr[s];
            }
            for (int f = 1; f <= 4; f++) {  // a barre needs every string under it to be pressed at least that hard
                int lo = -1, hi = -1;
                for (int s = 0; s < 6; s++) if (fg[s] == f) { if (lo < 0) lo = s; hi = s; }
                for (int s = lo + 1; s < hi; s++) check(fr[s] >= fretOf[f], n + " barre by finger " + f + " has a loose string under it");
            }
            for (int i = 1; i <= 4; i++) for (int j = i + 1; j <= 4; j++)  // fingers run in order up the neck
                if (fretOf[i] > 0 && fretOf[j] > 0) check(fretOf[i] <= fretOf[j], n + " finger " + i + " is higher up the neck than finger " + j);
        }
        System.out.println((checks - fails) + "/" + checks + " passed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
