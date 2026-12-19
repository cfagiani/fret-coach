package com.fretcoach;

/** Open chords. Frets are listed from low E to high E; -1 means don't play that string. */
public final class Chords {
    public static final int[] OPEN = {40, 45, 50, 55, 59, 64};
    // The first eight are the basic open chords; the rest are common extras.
    // Chords made of exactly the same notes (Asus2/Esus4, Asus4/Dsus2) can't be told apart by sound, so only one of each is here.
    public static final String[] NAMES = {"E", "Em", "A", "Am", "D", "Dm", "G", "C",
        "F", "Bm", "E7", "A7", "D7", "G7", "C7", "B7", "Em7", "Am7", "Dm7", "Cmaj7", "Fmaj7",
        "Asus2", "Asus4", "Dsus4", "Cadd9", "B", "C#m", "Bb"};
    public static final String[] FULL = {"E major", "E minor", "A major", "A minor", "D major", "D minor",
        "G major", "C major", "F major", "B minor", "E7", "A7", "D7", "G7", "C7", "B7", "E minor 7",
        "A minor 7", "D minor 7", "C major 7", "F major 7", "A sus2", "A sus4", "D sus4", "C add9", "B major", "C-sharp minor", "B-flat major"};
    public static final int[][] FRETS = {
        {0,2,2,1,0,0}, {0,2,2,0,0,0}, {-1,0,2,2,2,0}, {-1,0,2,2,1,0},
        {-1,-1,0,2,3,2}, {-1,-1,0,2,3,1}, {3,2,0,0,0,3}, {-1,3,2,0,1,0},
        {1,3,3,2,1,1}, {-1,2,4,4,3,2}, {0,2,0,1,0,0}, {-1,0,2,0,2,0}, {-1,-1,0,2,1,2}, {3,2,0,0,0,1},
        {-1,3,2,3,1,0}, {-1,2,1,2,0,2}, {0,2,0,0,0,0}, {-1,0,2,0,1,0}, {-1,-1,0,2,1,1}, {-1,3,2,0,0,0},
        {-1,-1,3,2,1,0}, {-1,0,2,2,0,0}, {-1,0,2,2,3,0}, {-1,-1,0,2,3,3},
        {-1,3,2,0,3,0}, {-1,2,4,4,4,2}, {-1,4,6,6,5,4}, {-1,1,3,3,3,1}};

    /**
     * Which finger presses each string (1 index, 2 middle, 3 ring, 4 pinky; 0 = open or not played), same order
     * as FRETS. A finger that appears on several strings is a barre.
     */
    public static final int[][] FINGERS = {
        {0,2,3,1,0,0}, {0,2,3,0,0,0}, {0,0,1,2,3,0}, {0,0,2,3,1,0},
        {0,0,0,1,3,2}, {0,0,0,2,3,1}, {2,1,0,0,0,3}, {0,3,2,0,1,0},
        {1,3,4,2,1,1}, {0,1,3,4,2,1}, {0,2,0,1,0,0}, {0,0,2,0,3,0}, {0,0,0,2,1,3}, {3,2,0,0,0,1},
        {0,3,2,4,1,0}, {0,2,1,3,0,4}, {0,2,0,0,0,0}, {0,0,2,0,1,0}, {0,0,0,2,1,1}, {0,3,2,0,0,0},
        {0,0,3,2,1,0}, {0,0,1,2,0,0}, {0,0,1,2,3,0}, {0,0,0,1,2,3},
        {0,3,2,0,4,0}, {0,1,2,3,4,1}, {0,1,3,4,2,1}, {0,1,2,3,4,1}};

    /** Index of a chord by its short name (e.g. "Am"), or -1. */
    public static int index(String name) {
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) return i;
        return -1;
    }

    /** What the chroma of a correctly played chord should look like, harmonics included. */
    static double[] template(int chord) {
        double[] t = new double[12];
        for (int s = 0; s < 6; s++) {
            if (FRETS[chord][s] < 0) continue;
            double f = Dsp.hz(OPEN[s] + FRETS[chord][s]);
            for (int h = 1; h <= 6 && f * h < 1500; h++)
                t[((int) Math.round(Dsp.midi(f * h))) % 12] += Math.pow(0.6, h - 1);
        }
        return t;
    }

    static double similarity(double[] a, double[] b) {
        double ab = 0, aa = 0, bb = 0;
        for (int i = 0; i < 12; i++) { ab += a[i] * b[i]; aa += a[i] * a[i]; bb += b[i] * b[i]; }
        return aa == 0 || bb == 0 ? 0 : ab / Math.sqrt(aa * bb);
    }

    /** The notes (MIDI numbers) a chord sounds, one per played string. */
    static int[] notes(int chord) {
        int count = 0;
        for (int f : FRETS[chord]) if (f >= 0) count++;
        int[] out = new int[count];
        for (int s = 0, k = 0; s < 6; s++) if (FRETS[chord][s] >= 0) out[k++] = OPEN[s] + FRETS[chord][s];
        return out;
    }

    /** How clearly a frequency stands out of the spectrum around it (0 = not at all, 3 = very clearly). */
    static double stand(double[] mag, int n, int sr, double f) {
        double bin = (double) sr / n;
        int lo = Math.max(2, (int) Math.floor(f * Math.pow(2, -35 / 1200.0) / bin));
        int hi = Math.min(mag.length - 2, (int) Math.ceil(f * Math.pow(2, 35 / 1200.0) / bin));
        if (hi < lo) return 0;
        double peak = 0;
        for (int i = lo; i <= hi; i++) peak = Math.max(peak, mag[i]);
        int flo = Math.max(2, (int) (f / 1.41 / bin)), fhi = Math.min(mag.length - 1, (int) (f * 1.41 / bin));
        double[] band = java.util.Arrays.copyOfRange(mag, flo, fhi + 1);
        java.util.Arrays.sort(band);
        return Math.min(3.0, Math.max(0, Math.log(peak / (band[band.length / 2] + 1e-9))));
    }

    /** True if no other note in the set has a partial within 40 cents of this note's h-th partial. */
    private static boolean clear(int note, int h, int[] others) {
        double f = Dsp.hz(note) * h;
        for (int m : others) {
            if (m == note) continue;
            for (int k = 1; k <= 8; k++)
                if (Math.abs(1200 * Math.log(f / (Dsp.hz(m) * k)) / Math.log(2)) < 40) return false;
        }
        return true;
    }

    /**
     * Is this note really there? Looks only at partials no other note of the two chords could be producing.
     * Returns NaN when every partial is shared (e.g. E3 hides inside the partials of E2), which means: can't tell.
     */
    static double evidence(int note, int[] all, double[] mag, int n, int sr) {
        double best = -1, second = -1;
        for (int h = 1; h <= PARTIALS && Dsp.hz(note) * h < 1500; h++) {  // high partials are mostly ghosts and noise
            if (!clear(note, h, all)) continue;
            double z = stand(mag, n, sr, Dsp.hz(note) * h);
            if (z > best) { second = best; best = z; } else if (z > second) second = z;
        }
        return best < 0 ? Double.NaN : second < 0 ? best : (best + second) / 2;
    }

    /**
     * Two chords that sound alike differ in only a note or two. Decide between them by listening for exactly
     * those notes: a note one chord has and the other lacks is either in the sound or it is not.
     * a is the current best guess; b replaces it only when the evidence clearly says so.
     */
    static int duel(int a, int b, double[] mag, int n, int sr) {
        int[] na = notes(a), nb = notes(b);
        java.util.TreeSet<Integer> union = new java.util.TreeSet<Integer>(), shared = new java.util.TreeSet<Integer>();
        for (int x : na) union.add(x);
        for (int x : nb) { if (!union.add(x)) shared.add(x); }
        int[] all = new int[union.size()];
        int k = 0;
        for (int x : union) all[k++] = x;
        double sa = 0, sb = 0;
        int ca = 0, cb = 0;
        for (int x : na) if (!shared.contains(x)) { double e = evidence(x, all, mag, n, sr); if (!Double.isNaN(e)) { sa += e; ca++; } }
        for (int x : nb) if (!shared.contains(x)) { double e = evidence(x, all, mag, n, sr); if (!Double.isNaN(e)) { sb += e; cb++; } }
        // What "clearly there" looks like in this recording: the shared notes' own low partials.
        double ref = 0;
        int rc = 0;
        for (int x : shared) for (int h = 1; h <= 3; h++) { ref += stand(mag, n, sr, Dsp.hz(x) * h); rc++; }
        double present = (rc == 0 ? 2.5 : ref / rc) * PRESENT;
        if (ca > 0 && cb > 0) return sb / cb - sa / ca >= DECISIVE ? b : a;  // a is the incumbent: b must clearly beat it
        if (ca > 0) return sa / ca >= present ? a : b;
        if (cb > 0) return sb / cb >= present ? b : a;
        return a;  // nothing to tell them apart by: keep the closer match
    }

    static int PARTIALS = 3;
    static double PRESENT = 0.7;
    static double MARGIN = 0.12;
    static double DECISIVE = 0.8;

    /** Which chord was played? Returns its index, or -1 if nothing fits. */
    public static int match(float[] window, int sr) {
        int n = window.length;
        double[] mag = Dsp.spectrum(window);
        double[] chroma = Dsp.chromaFrom(mag, n, sr);
        double[] sim = new double[NAMES.length];
        double top = 0;
        for (int i = 0; i < NAMES.length; i++) { sim[i] = similarity(chroma, template(i)); top = Math.max(top, sim[i]); }
        if (top < 0.75) return -1;
        // Rank by overall similarity, then settle near-ties between look-alike chords note by note.
        Integer[] order = new Integer[NAMES.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        final double[] s = sim;
        java.util.Arrays.sort(order, new java.util.Comparator<Integer>() {
            public int compare(Integer x, Integer y) { return Double.compare(s[y], s[x]); }
        });
        int win = order[0];
        for (int i = 1; i < order.length && sim[order[i]] >= top - MARGIN; i++) win = duel(win, order[i], mag, n, sr);
        return win;
    }
}
