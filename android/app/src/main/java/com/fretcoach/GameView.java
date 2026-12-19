package com.fretcoach;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Arrays;

public class GameView extends View {
    public static final int TUNER = 0, LEARN = 1, PLAY = 2, CHORD = 3, PROG = 4;
    public static final String[] TABS = {"Tuner", "Learn notes", "Play song", "Chords", "Progressions"};

    /** Lets the activity show the buttons that belong to the current tab. */
    public interface Host {
        void controls(int mode, String[] labels);
        /** The note (MIDI number) the tuner is listening for, or -1. */
        void target(double midi);
    }

    static final int[] SPEEDS = {20, 30, 40, 50, 60, 80, 100};
    /** Fret to hold down while tuning each string, low E first. 0 means pluck it open. */
    static final int[] TUNE_FRET = {0, 0, 0, 0, 0, 0};
    static final int NONE = 0, FLAT = 1, SHARP = 2, IN_TUNE = 3, WRONG = 4;
    private static final int AMBER = Color.rgb(255, 180, 60), GREEN = Color.rgb(90, 220, 120),
            BLUE = Color.rgb(90, 170, 255), RED = Color.rgb(255, 100, 100), PANEL = Color.rgb(45, 50, 66);
    /** How far from the beat a strike still counts: generous for slow tempos, tighter for fast ones. */
    private int window() { return (int) Math.max(180, Math.min(350, 21000.0 / bpm)); }
    private static final String[] STRINGS = {"E", "A", "D", "G", "B", "e"};
    private static final String[] STRING_NAME = {"low E", "A", "D", "G", "B", "high E"};
    private static final String[] ORDINAL = {"6th", "5th", "4th", "3rd", "2nd", "1st"};
    // Ode to Joy (public domain), first two phrases. {string index, fret, beats}
    static final int[][] SONG = {
        {5,0,1},{5,0,1},{5,1,1},{5,3,1},{5,3,1},{5,1,1},{5,0,1},{4,3,1},
        {4,1,1},{4,1,1},{4,3,1},{5,0,1},{5,0,1},{4,3,1},{4,3,2},
        {5,0,1},{5,0,1},{5,1,1},{5,3,1},{5,3,1},{5,1,1},{5,0,1},{4,3,1},
        {4,1,1},{4,1,1},{4,3,1},{5,0,1},{4,3,1},{4,1,1},{4,1,2}};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SharedPreferences prefs;
    final int[] state = new int[SONG.length];  // 0 waiting, 1 hit, -1 missed
    private Host host;
    int mode = TUNER, bpm = 60;
    int next, hits;
    private int streak, latency;
    private String playedInstead;  // what was heard since the last note, if it was wrong
    private long lastFrame, modeStart;
    private double songTime;
    String message = "", problem;
    private int msgColor = Color.WHITE;

    // Tuner
    int tuneString, plucks, kind;
    final boolean[] tuned = new boolean[6];
    String verdict = "", guidance = "", heardLine = "";
    private final double[] buf = new double[3];
    private int bn;
    private double cents;
    private long pluckAt, readingAt, inTuneSince, unclearAt;
    double micLevel;
    private boolean tick;
    private final Runnable ticker = new Runnable() {
        public void run() { tick = false; invalidate(); }
    };

    // Chords
    int chord;
    final int[] chordOK = new int[Chords.NAMES.length];
    boolean autoNext;
    float chordScroll;
    private float downX, downY, scrollStart;
    private boolean dragging, pickerTouch;
    private static final int COLS = 3;

    // Progressions
    int progSet;                  // which preset is selected
    boolean custom;               // playing "my own" progression instead of a preset
    final ArrayList<Integer> mine;
    int step, lap;                // where we are in the progression, and how many times round
    boolean progAuto = true;      // cycle on to the next chord when one is played correctly
    final boolean[] stepDone = new boolean[Progressions.MAX_CUSTOM];
    private static final float PRESET_ROW = 2.15f;

    public GameView(Context c) {
        super(c);
        prefs = c.getSharedPreferences("fretcoach", Context.MODE_PRIVATE);
        latency = prefs.getInt("latency", 80);
        int saved = prefs.getInt("bpm", 60);
        for (int v : SPEEDS) if (v == saved) bpm = saved;
        mine = Progressions.loadCustom(prefs);
    }

    private long now() { return SystemClock.uptimeMillis(); }

    public void setHost(Host h) { host = h; announce(); announceTarget(); }

    private void announce() { if (host != null) host.controls(mode, labels()); }

    private void announceTarget() {
        if (host != null) host.target(mode == TUNER && !allTuned() ? target(tuneString) : -1);
    }

    private String[] labels() {
        switch (mode) {
            case TUNER: return new String[]{"< Previous string", "Next string >", "Start over"};
            case LEARN: return new String[]{"Slower", "Faster", "Restart"};
            case PLAY: return new String[]{"Slower", "Faster", "Timing -", "Timing +", "Restart"};
            case PROG:
                return custom ? new String[]{"< Previous chord", "Next chord >", progAuto ? "Auto-next: on" : "Auto-next: off", "Undo last", "Clear"}
                        : new String[]{"< Previous chord", "Next chord >", progAuto ? "Auto-next: on" : "Auto-next: off"};
            default: return new String[]{"< Previous chord", "Next chord >", autoNext ? "Auto-next: on" : "Auto-next: off"};
        }
    }

    public void setMode(int m) {
        mode = m;
        restart();
        if (mode == PROG) { chordScroll = 0; syncChord(); }
        announce();
        invalidate();
    }

    public void press(int i) {
        switch (mode) {
            case TUNER:
                if (i == 0) selectString((tuneString + 5) % 6);
                else if (i == 1) selectString((tuneString + 1) % 6);
                else restart();
                break;
            case LEARN:
            case PLAY:
                if (i < 2) tempo(i == 0 ? -1 : 1);
                else if (mode == PLAY && i < 4) {
                    latency += i == 2 ? -20 : 20;
                    prefs.edit().putInt("latency", latency).apply();
                    say("Mic delay correction: " + latency + " ms", true);
                } else restart();
                break;
            case PROG:
                pressProg(i);
                break;
            default:
                if (i == 0) selectChord((chord + Chords.NAMES.length - 1) % Chords.NAMES.length);
                else if (i == 1) selectChord((chord + 1) % Chords.NAMES.length);
                else { autoNext = !autoNext; announce(); }
        }
        invalidate();
    }

    private void say(String m, boolean good) { message = m; msgColor = good ? GREEN : Color.WHITE; }

    private void tempo(int dir) {
        int idx = 0;
        for (int i = 0; i < SPEEDS.length; i++) if (SPEEDS[i] <= bpm) idx = i;
        bpm = SPEEDS[Math.max(0, Math.min(SPEEDS.length - 1, idx + dir))];
        prefs.edit().putInt("bpm", bpm).apply();  // start here next time
        restart();
        say("Tempo: " + bpm + " bpm", true);
    }

    private void restart() {
        Arrays.fill(state, 0);
        next = hits = streak = 0;
        playedInstead = null;
        songTime = -3000;
        lastFrame = 0;
        modeStart = now();
        message = "";
        Arrays.fill(chordOK, 0);
        step = lap = 0;
        Arrays.fill(stepDone, false);
        Arrays.fill(tuned, false);
        tuneString = plucks = 0;
        clearReading();
        announceTarget();
    }

    void pause() { lastFrame = 0; }
    void error(String m) { problem = m; invalidate(); }

    // ---------------------------------------------------------------- tuner

    static int target(int s) { return Chords.OPEN[s] + TUNE_FRET[s]; }

    static String instruction(int s) {
        String desc = ORDINAL[s] + " string" + (s == 0 ? ", the thickest" : s == 5 ? ", the thinnest" : "");
        return TUNE_FRET[s] == 0
                ? "Pluck the open " + STRING_NAME[s] + " string (" + desc + "). Hold no fret."
                : "Hold fret " + TUNE_FRET[s] + " on the " + STRING_NAME[s] + " string (" + desc + "), then pluck it.";
    }

    boolean allTuned() {
        for (boolean t : tuned) if (!t) return false;
        return true;
    }

    private int nextUntuned(int s) {
        for (int i = 1; i <= 6; i++) if (!tuned[(s + i) % 6]) return (s + i) % 6;
        return s;
    }

    private static double fold(double d) {
        if (Math.abs(d - 12) < 3) return d - 12;   // detector jumped an octave up
        if (Math.abs(d + 12) < 3) return d + 12;   // or down
        return d;
    }

    /** The string whose open note is within about a semitone of m, or -1. */
    private int nearestString(double m) {
        int best = -1;
        double bestD = 1.5;
        for (int k = 0; k < 6; k++) {
            double d = Math.abs(fold(m - target(k)));
            if (d < bestD) { bestD = d; best = k; }
        }
        return best;
    }

    private void clearReading() {
        bn = 0;
        kind = NONE;
        verdict = guidance = heardLine = "";
        inTuneSince = 0;
    }

    void selectString(int i) {
        tuneString = i;
        clearReading();
        announceTarget();
        invalidate();
    }

    /** Called each time the microphone hears a new string being struck. */
    void pluck() {
        if (mode != TUNER) return;
        plucks++;
        pluckAt = now();
        clearReading();
        invalidate();
    }

    /** Called about ten times a second. hz is -1 when there is no clear pitch; level is the loudness (0 to 1). */
    void tuner(double hz, double level) {
        if (mode != TUNER) return;
        micLevel = Math.max(level, micLevel * 0.85);
        long t = now();
        if (hz <= 0) {
            if (level > 0.004 && t - pluckAt > 300) unclearAt = t;  // loud enough to hear, but not a clean note
            invalidate();
            return;
        }
        if (t - pluckAt < 120) return;  // the first moments of a pluck are not a steady pitch
        problem = null;
        unclearAt = 0;
        buf[bn % 3] = Dsp.midi(hz);
        bn++;
        int n = Math.min(bn, 3);
        if (n < 2) return;
        double[] v = Arrays.copyOf(buf, n);
        Arrays.sort(v);
        readingAt = t;
        judge(v[n / 2]);
        announceTarget();
        invalidate();
    }

    private void judge(double m) {
        if (allTuned()) {  // double-checking: follow whichever string was plucked
            int near = nearestString(m);
            if (near >= 0) tuneString = near;
        }
        int s = tuneString;
        double d = fold(m - target(s));
        if (Math.abs(d) > 3) {
            int other = nearestString(m);
            kind = WRONG;
            inTuneSince = 0;
            heardLine = "";
            verdict = other >= 0 ? "WRONG STRING" : "NOT SURE";
            guidance = other >= 0
                    ? "That sounded like the " + STRING_NAME[other] + " string. Pluck the " + STRING_NAME[s] + " string."
                    : "Couldn't match that to a string. Pluck only the " + STRING_NAME[s] + " string.";
            return;
        }
        cents = d * 100;
        int c = (int) Math.round(cents), a = Math.abs(c);
        String name = Dsp.name(target(s));
        if (a <= 5) {
            kind = IN_TUNE;
            verdict = "IN TUNE";
            heardLine = "Right on " + name + " (" + (c > 0 ? "+" : "") + c + " cents)";
            long t = now();
            if (inTuneSince == 0) inTuneSince = t;
            if (t - inTuneSince >= 250 && !tuned[s]) {
                tuned[s] = true;
                final int from = s;
                postDelayed(new Runnable() {
                    public void run() {
                        if (mode == TUNER && tuneString == from && tuned[from] && !allTuned()) selectString(nextUntuned(from));
                    }
                }, 1500);
            }
            guidance = !tuned[s] ? "Hold it steady..."
                    : allTuned() ? "All six strings are in tune!"
                    : "Perfect! Next up: the " + STRING_NAME[nextUntuned(s)] + " string.";
        } else {
            boolean flat = c < 0;
            kind = flat ? FLAT : SHARP;
            verdict = flat ? "FLAT" : "SHARP";
            inTuneSince = 0;
            tuned[s] = false;
            heardLine = a + " cents " + (flat ? "below " : "above ") + name;
            guidance = a >= 50 ? (flat ? "Much too low. Tighten the string until the note rises."
                                       : "Much too high. Loosen the string until the note drops.")
                    : a >= 15 ? (flat ? "Too low. Tighten the string a little." : "Too high. Loosen the string a little.")
                    : (flat ? "Almost there. Tighten it just a touch." : "Almost there. Loosen it just a touch.");
        }
    }

    // ---------------------------------------------------------------- song

    double noteTime(int i) {
        double beats = 0;
        for (int k = 0; k < i; k++) beats += SONG[k][2];
        return beats * 60000 / bpm;
    }

    private int midi(int i) { return Chords.OPEN[SONG[i][0]] + SONG[i][1]; }

    /** Describes a song note in words, e.g. "the open high E string (1st string, the thinnest)". */
    private String describe(int i) {
        int st = SONG[i][0], fret = SONG[i][1];
        String which = STRING_NAME[st] + " string (" + ORDINAL[st] + " string"
                + (st == 0 ? ", the thickest" : st == 5 ? ", the thinnest" : "") + ")";
        return fret == 0 ? "the open " + which : "fret " + fret + " on the " + which;
    }

    /** What a wrong note was, in words: the note name, and when it is the right note in the wrong octave, say so. */
    private String wrongNote(double heard, int want) {
        double d = heard - want;
        long octaves = Math.round(d / 12);
        String name = Dsp.name((int) Math.round(heard));
        if (octaves != 0 && Math.abs(d - 12 * octaves) < 0.45)
            return "Right note, wrong octave: that was " + name + ". You need " + Dsp.name(want) + " - " + describe(next) + ".";
        return "Heard " + name + ", but you need " + Dsp.name(want) + " - " + describe(next) + ".";
    }

    void note(double heard, long when) {
        if ((mode != LEARN && mode != PLAY) || next >= SONG.length || heard < 0) return;
        // Positive offset means the strike was after the beat.
        double offset = songTime - (now() - when + latency) - noteTime(next);
        boolean right = Math.abs(heard - midi(next)) < 0.45;
        if (mode == LEARN) {
            if (right) { state[next++] = 1; hits++; streak++; say("Good", true); }
            else { streak = 0; say(wrongNote(heard, midi(next)), false); }
        } else if (Math.abs(offset) <= window()) {
            if (right) {
                state[next++] = 1; hits++; streak++;
                playedInstead = null;
                say("Hit  " + (offset < 0 ? "early " : "late ") + Math.round(Math.abs(offset)) + " ms", true);
            } else { playedInstead = wrongNote(heard, midi(next)); say(playedInstead, false); }
        } else if (Math.abs(offset) < 800 && !right) playedInstead = wrongNote(heard, midi(next));
    }

    private void advance() {
        long t = now();
        if (lastFrame != 0) songTime += t - lastFrame;
        lastFrame = t;
        if (next >= SONG.length) return;
        if (mode == LEARN) songTime = Math.min(songTime, noteTime(next));
        // Allow time for the detector to report before calling it a miss.
        // Detection reports about 150 ms after the strike, plus the microphone's own delay.
        else if (songTime > noteTime(next) + window() + latency + 450) {
            state[next++] = -1;
            streak = 0;
            say(playedInstead != null ? "Missed. " + playedInstead : "Missed: no note heard in time.", false);
            playedInstead = null;
        }
    }

    // --------------------------------------------------------------- chords

    void selectChord(int c) {
        chord = c;
        ensureVisible(c);
        modeStart = now();
        message = "";
        invalidate();
    }

    void chord(int heard) {
        // Ignore ringing left over from before the chord was shown.
        if (mode == PROG) { progChord(heard); return; }
        if (mode != CHORD || now() - modeStart < 600) return;
        if (heard == chord) {
            chordOK[chord]++;
            streak++;
            say(Chords.FULL[chord] + " - correct!", true);
            if (autoNext) { chord = (chord + 1) % Chords.NAMES.length; ensureVisible(chord); }
            modeStart = now();
        } else {
            streak = 0;
            say(heard < 0 ? "Not clear. Let every string ring and strum again."
                    : "That sounded like " + Chords.FULL[heard] + ". Try " + Chords.FULL[chord] + " again.", false);
        }
        invalidate();
    }

    // ---------------------------------------------------------- progressions

    /** The chords (indexes into Chords) of the progression being practised. */
    int[] active() {
        if (!custom) return Progressions.chords(progSet);
        int[] a = new int[mine.size()];
        for (int i = 0; i < a.length; i++) a[i] = mine.get(i);
        return a;
    }

    private void syncChord() {
        int[] a = active();
        if (a.length == 0) return;
        step = Math.max(0, Math.min(step, a.length - 1));
        chord = a[step];
    }

    private void restartRound() {
        step = lap = 0;
        Arrays.fill(stepDone, false);
        syncChord();
        modeStart = now();
    }

    void selectProgression(int p) {
        progSet = p;
        custom = false;
        restartRound();
        message = "";
        announce();
        invalidate();
    }

    void showMine() {
        custom = true;
        chordScroll = 0;
        restartRound();
        message = mine.isEmpty() ? "Tap chords on the left to build your own progression." : "";
        announce();
        invalidate();
    }

    void selectStep(int i) {
        step = i;
        syncChord();
        modeStart = now();
        message = "";
        invalidate();
    }

    /** Adds a chord from the library to the end of the player's own progression. */
    void addToMine(int c) {
        if (mine.size() >= Progressions.MAX_CUSTOM) {
            say("A progression can have up to " + Progressions.MAX_CUSTOM + " chords. Tap Undo last or Clear.", false);
            return;
        }
        mine.add(c);
        Progressions.saveCustom(prefs, mine);
        Arrays.fill(stepDone, false);
        step = mine.size() - 1;  // show the chord just added
        syncChord();
        modeStart = now();
        message = "";
    }

    private void pressProg(int i) {
        int n = active().length;
        if (i == 0 && n > 0) selectStep((step + n - 1) % n);
        else if (i == 1 && n > 0) selectStep((step + 1) % n);
        else if (i == 2) { progAuto = !progAuto; announce(); }
        else if (i == 3 && custom && !mine.isEmpty()) {
            mine.remove(mine.size() - 1);
            Progressions.saveCustom(prefs, mine);
            Arrays.fill(stepDone, false);
            step = Math.max(0, mine.size() - 1);
            syncChord();
            message = "";
        } else if (i == 4 && custom) {
            mine.clear();
            Progressions.saveCustom(prefs, mine);
            Arrays.fill(stepDone, false);
            step = 0;
            message = "Tap chords on the left to build your own progression.";
        }
    }

    private void progChord(int heard) {
        int[] a = active();
        if (a.length == 0 || now() - modeStart < 600) return;
        if (heard == chord) {
            chordOK[chord]++;
            streak++;
            stepDone[step] = true;
            say(Chords.FULL[chord] + " - correct!", true);
            if (progAuto) {
                if (step + 1 >= a.length) {  // went all the way round: start the next lap
                    lap++;
                    Arrays.fill(stepDone, false);
                    step = 0;
                    say("Round " + lap + " complete! Back to " + Chords.FULL[a[0]] + ".", true);
                } else step++;
                chord = a[step];
            }
            modeStart = now();
        } else {
            streak = 0;
            say(heard < 0 ? "Not clear. Let every string ring and strum again."
                    : "That sounded like " + Chords.FULL[heard] + ". Try " + Chords.FULL[chord] + " again.", false);
        }
        invalidate();
    }

    // -------------------------------------------------------------- touch

    private float[] chip(int i, float w, float u) {  // tuner string buttons
        float cw = Math.min(w / 7.5f, 4.2f * u), gap = cw * 0.15f;
        float x = (w - (6 * cw + 5 * gap)) / 2 + i * (cw + gap);
        return new float[]{x, 0.2f * u, x + cw, 2.4f * u};
    }

    private float pickerTop(float u) { return mode == PROG ? 1.4f * u : 1.0f * u; }
    private boolean presetList() { return mode == PROG && !custom; }

    /** Preset progression row; one per line, so this depends on chordScroll. */
    float[] progChip(int i, float u) {
        float y = pickerTop(u) + i * PRESET_ROW * u - chordScroll;
        return new float[]{0.5f * u, y, 7.0f * u, y + 1.95f * u};
    }

    float[] modeChip(int i, float u) {  // the "Presets" / "My own" switch above the list
        return new float[]{0.5f * u + i * 3.3f * u, 0.1f * u, 3.7f * u + i * 3.3f * u, 1.2f * u};
    }

    /** The progression shown across the top; tapping a chord jumps to it. */
    float[] stepChip(int i, int n, float w, float u) {
        float x0 = 7.6f * u, x1 = w - 0.5f * u, gap = 0.15f * u;
        float cw = Math.min(3.2f * u, (x1 - x0 - (n - 1) * gap) / n);
        return new float[]{x0 + i * (cw + gap), 0.1f * u, x0 + i * (cw + gap) + cw, 0.95f * u};
    }
    private float pickerBottom(float u) { return 12.8f * u; }
    private float rowH(float u) { return 1.9f * u; }

    /** Chord picker button, three per row. The list scrolls, so this depends on chordScroll. */
    float[] chordChip(int i, float u) {
        float cw = 2.0f * u, ch = 1.7f * u;
        float x = 0.5f * u + (i % COLS) * (cw + 0.2f * u);
        float y = pickerTop(u) + (i / COLS) * rowH(u) - chordScroll;
        return new float[]{x, y, x + cw, y + ch};
    }

    private float maxScroll(float u) {
        int rows = presetList() ? Progressions.count() : (Chords.NAMES.length + COLS - 1) / COLS;
        float stride = presetList() ? PRESET_ROW * u : rowH(u);
        return Math.max(0, rows * stride - 0.2f * u - (pickerBottom(u) - pickerTop(u)));
    }

    private void ensureVisible(int i) {
        float u = getHeight() / 14f;
        if (u <= 0) return;
        float top = (i / COLS) * rowH(u), bottom = top + 1.7f * u, visible = pickerBottom(u) - pickerTop(u);
        if (top < chordScroll) chordScroll = top;
        else if (bottom > chordScroll + visible) chordScroll = bottom - visible;
        chordScroll = Math.max(0, Math.min(maxScroll(u), chordScroll));
    }

    private static boolean hit(float[] r, float x, float y, float pad) {
        return x >= r[0] - pad && x <= r[2] + pad && y >= r[1] - pad && y <= r[3] + pad;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float u = getHeight() / 14f, pad = u * 0.1f;
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX(); downY = e.getY(); scrollStart = chordScroll; dragging = false;
                pickerTouch = (mode == CHORD || mode == PROG) && downX < 7.2f * u && downY > pickerTop(u) && downY < pickerBottom(u);
                return mode == TUNER || mode == CHORD || mode == PROG;
            case MotionEvent.ACTION_MOVE:
                if (!pickerTouch) return false;
                if (!dragging && Math.abs(e.getY() - downY) > 0.4f * u) dragging = true;  // a drag scrolls, a tap selects
                if (dragging) {
                    chordScroll = Math.max(0, Math.min(maxScroll(u), scrollStart - (e.getY() - downY)));
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) { dragging = false; return true; }
                if (mode == TUNER) {
                    for (int i = 0; i < 6; i++) if (hit(chip(i, getWidth(), u), e.getX(), e.getY(), pad)) selectString(i);
                } else if (mode == CHORD && pickerTouch) {
                    for (int i = 0; i < Chords.NAMES.length; i++) if (hit(chordChip(i, u), e.getX(), e.getY(), pad)) selectChord(i);
                } else if (mode == PROG) {
                    touchProg(e.getX(), e.getY(), u, pad);
                }
                return true;
            default:
                return false;
        }
    }

    private void touchProg(float x, float y, float u, float pad) {
        int n = active().length;
        for (int i = 0; i < n; i++) if (hit(stepChip(i, n, getWidth(), u), x, y, pad)) { selectStep(i); return; }
        for (int i = 0; i < 2; i++) {
            if (hit(modeChip(i, u), x, y, pad)) { if (i == 0) { chordScroll = 0; selectProgression(progSet); } else showMine(); return; }
        }
        if (!pickerTouch) return;
        if (presetList()) {
            for (int i = 0; i < Progressions.count(); i++) if (hit(progChip(i, u), x, y, pad)) selectProgression(i);
        } else {
            for (int i = 0; i < Chords.NAMES.length; i++) if (hit(chordChip(i, u), x, y, pad)) { addToMine(i); break; }
        }
        invalidate();
    }

    // ------------------------------------------------------------- drawing

    private void fill(int color) { paint.setStyle(Paint.Style.FILL); paint.setColor(color); }

    private void stroke(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);
        paint.setStrokeWidth(width);
    }

    private void draw(Canvas c, String s, float x, float y, float size, int color, Paint.Align a, float maxW) {
        fill(color);
        paint.setTextAlign(a);
        paint.setTextSize(size);
        float wd = paint.measureText(s);
        if (wd > maxW) paint.setTextSize(size * maxW / wd);
        c.drawText(s, x, y, paint);
    }

    private void text(Canvas c, String s, float x, float y, float size, int color) {
        draw(c, s, x, y, size, color, Paint.Align.CENTER, getWidth() * 0.96f);
    }

    /** Left-aligned text wrapped to maxW. Returns the y for whatever comes next. */
    private float wrap(Canvas c, String s, float x, float y, float maxW, float size, int color, boolean show) {
        fill(color);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTextSize(size);
        String line = "";
        for (String word : s.split(" ")) {
            String t = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && paint.measureText(t) > maxW) {
                if (show) c.drawText(line, x, y, paint);
                y += size * 1.3f;
                line = word;
            } else line = t;
        }
        if (!line.isEmpty()) { if (show) c.drawText(line, x, y, paint); y += size * 1.3f; }
        return y;
    }

    private void openMark(Canvas c, float x, float y, float r) {
        stroke(GREEN, r * 0.35f);
        c.drawCircle(x, y, r, paint);
    }

    private void muteMark(Canvas c, float x, float y, float r) {
        stroke(RED, r * 0.35f);
        c.drawLine(x - r, y - r, x + r, y + r, paint);
        c.drawLine(x - r, y + r, x + r, y - r, paint);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        c.drawColor(Color.rgb(18, 20, 28));
        if (mode == TUNER) drawTuner(c, w, h, h / 14);
        else if (mode == CHORD) drawChord(c, w, h, h / 14);
        else if (mode == PROG) drawProg(c, w, h, h / 14);
        else drawHighway(c, w, h, h / 12);
        if (problem != null) {
            fill(Color.rgb(18, 20, 28));
            c.drawRect(0, h * 0.4f, w, h * 0.6f, paint);
            text(c, problem, w / 2, h * 0.53f, h / 14 * 0.8f, RED);
        }
        if (mode == LEARN || mode == PLAY) postInvalidateOnAnimation();
    }

    private void bottom(Canvas c, float w, float h, float u) {
        text(c, message, w / 2, h - u * 0.4f, u * 0.7f, msgColor);
    }

    private void drawTuner(Canvas c, float w, float h, float u) {
        boolean done = allTuned();
        for (int i = 0; i < 6; i++) {
            float[] r = chip(i, w, u);
            fill(tuned[i] ? GREEN : PANEL);
            c.drawRoundRect(r[0], r[1], r[2], r[3], u * 0.3f, u * 0.3f, paint);
            if (i == tuneString && !done) {
                stroke(Color.WHITE, u * 0.14f);
                c.drawRoundRect(r[0], r[1], r[2], r[3], u * 0.3f, u * 0.3f, paint);
            }
            text(c, (6 - i) + " " + STRINGS[i], (r[0] + r[2]) / 2, (r[1] + r[3]) / 2 + u * 0.33f, u * 0.95f,
                    tuned[i] ? Color.BLACK : Color.WHITE);
        }
        if (done) {
            text(c, "All six strings are in tune!", w / 2, 3.9f * u, 0.85f * u, GREEN);
            text(c, "Tuning one string can shift the others. Pluck any string to double-check it.", w / 2, 4.8f * u, 0.55f * u, Color.LTGRAY);
        } else {
            text(c, instruction(tuneString), w / 2, 3.9f * u, 0.8f * u, Color.WHITE);
            int t = target(tuneString);
            text(c, "Target note: " + Dsp.name(t) + " (" + Math.round(Dsp.hz(t)) + " Hz).   Tap a string above to jump to it.",
                    w / 2, 4.8f * u, 0.55f * u, Color.LTGRAY);
        }
        boolean fresh = now() - readingAt < 4000;
        int col = kind == IN_TUNE ? GREEN : kind == WRONG ? RED : AMBER;
        if (!fresh) col = Color.GRAY;  // the last reading, now stale
        if (kind == NONE) {
            text(c, "Listening...", w / 2, 7.3f * u, 1.3f * u, Color.GRAY);
            boolean unclear = now() - unclearAt < 1500;
            text(c, unclear ? "I hear sound but no clear pitch. Pluck just one string and let it ring."
                    : "Pluck the string and let it ring.", w / 2, 8.3f * u, 0.7f * u, unclear ? AMBER : Color.WHITE);
        } else {
            text(c, verdict, w / 2, 7.3f * u, 2.0f * u, col);
            text(c, heardLine, w / 2, 8.3f * u, 0.7f * u, Color.WHITE);
        }
        float cx = w / 2, half = w * 0.38f, top = 9.0f * u, bot = 9.9f * u;
        fill(PANEL);
        c.drawRoundRect(cx - half, top, cx + half, bot, u * 0.2f, u * 0.2f, paint);
        fill(Color.rgb(40, 100, 60));
        c.drawRect(cx - half * 5 / 50, top, cx + half * 5 / 50, bot, paint);
        stroke(Color.GRAY, 2);
        for (int k = -50; k <= 50; k += 25) c.drawLine(cx + half * k / 50, bot, cx + half * k / 50, bot + 0.3f * u, paint);
        if (kind == FLAT || kind == SHARP || kind == IN_TUNE) {
            float x = cx + half * (float) Math.max(-50, Math.min(50, cents)) / 50;
            stroke(col, u * 0.22f);
            c.drawLine(x, top - 0.3f * u, x, bot + 0.3f * u, paint);
        }
        draw(c, "< FLAT (tighten)", cx - half, 11.2f * u, 0.55f * u, Color.LTGRAY, Paint.Align.LEFT, half);
        draw(c, "SHARP (loosen) >", cx + half, 11.2f * u, 0.55f * u, Color.LTGRAY, Paint.Align.RIGHT, half);
        text(c, "0", cx, 11.2f * u, 0.55f * u, Color.LTGRAY);
        text(c, guidance, w / 2, 12.4f * u, 0.85f * u, col);
        draw(c, "Mic", 0.5f * u, 13.0f * u, 0.5f * u, Color.GRAY, Paint.Align.LEFT, 2 * u);
        fill(PANEL);
        c.drawRect(2.2f * u, 12.6f * u, 8.2f * u, 13.05f * u, paint);
        double db = micLevel <= 0 ? -90 : 20 * Math.log10(micLevel);  // -60 dB (silent) to -10 dB (loud)
        fill(micLevel > 0.5 ? RED : GREEN);
        c.drawRect(2.2f * u, 12.6f * u, 2.2f * u + 6 * u * (float) Math.max(0, Math.min(1, (db + 60) / 50)), 13.05f * u, paint);
        if (now() - unclearAt < 1200)
            draw(c, "no clear pitch", 8.6f * u, 13.0f * u, 0.5f * u, AMBER, Paint.Align.LEFT, 6 * u);
        draw(c, "Notes heard: " + plucks, 0.5f * u, 13.7f * u, 0.5f * u, Color.GRAY, Paint.Align.LEFT, 8 * u);
        draw(c, "Tighten = pitch goes up. Loosen = pitch goes down. Pluck again after each turn.",
                w - 0.5f * u, 13.7f * u, 0.5f * u, Color.GRAY, Paint.Align.RIGHT, w - 10 * u);
        if (!tick) { tick = true; postDelayed(ticker, 500); }
    }

    /** Lays out (and, if show, draws) the text panel beside the diagram. Returns the y below its last line. */
    private float panel(Canvas c, boolean show, float k, float x, float pw, int[] fr, float u) {
        int first = -1, last = -1, count = 0;
        StringBuilder skipped = new StringBuilder();
        for (int s = 0; s < 6; s++) {
            if (fr[s] >= 0) { if (first < 0) first = s; last = s; count++; }
            else { if (skipped.length() > 0) skipped.append(", "); skipped.append(STRING_NAME[s]); }
        }
        float y = 3.1f * u;
        y = wrap(c, count == 6 ? "Strum all 6 strings, low E to high E."
                : "Strum " + count + " strings: " + STRING_NAME[first] + " to " + STRING_NAME[last] + ".",
                x, y, pw, 0.65f * u * k, Color.WHITE, show);
        if (skipped.length() > 0) y = wrap(c, "Don't play: " + skipped + ".", x, y, pw, 0.65f * u * k, RED, show);
        y += 0.4f * u * k;
        float tx = x + 1.0f * u * k, tw = pw - 1.0f * u * k, r = 0.3f * u * k;
        if (show) openMark(c, x + 0.4f * u * k, y - 0.2f * u * k, r);
        y = wrap(c, "Open string: no finger, but do strum it.", tx, y, tw, 0.55f * u * k, GREEN, show) + 0.25f * u * k;
        if (show) muteMark(c, x + 0.4f * u * k, y - 0.2f * u * k, r * 0.9f);
        y = wrap(c, "Don't play this string.", tx, y, tw, 0.55f * u * k, RED, show) + 0.25f * u * k;
        if (show) { fill(BLUE); c.drawCircle(x + 0.4f * u * k, y - 0.2f * u * k, r, paint); }
        y = wrap(c, "Number = finger: 1 index, 2 middle, 3 ring, 4 pinky.", tx, y, tw, 0.55f * u * k, BLUE, show) + 0.3f * u * k;
        return wrap(c, "Played correctly: " + chordOK[chord] + (chordOK[chord] == 1 ? " time" : " times"),
                x, y, pw, 0.6f * u * k, Color.LTGRAY, show);
    }

    private void drawChord(Canvas c, float w, float h, float u) {
        draw(c, "Choose a chord (scroll for more)", 0.5f * u, 0.65f * u, 0.5f * u, Color.LTGRAY, Paint.Align.LEFT, 7 * u);
        float pt = pickerTop(u), pb = pickerBottom(u);
        c.save();
        c.clipRect(0, pt, 7.2f * u, pb);
        for (int i = 0; i < Chords.NAMES.length; i++) {
            float[] r = chordChip(i, u);
            if (r[3] < pt || r[1] > pb) continue;
            boolean sel = i == chord;
            fill(sel ? BLUE : PANEL);
            c.drawRoundRect(r[0], r[1], r[2], r[3], u * 0.3f, u * 0.3f, paint);
            draw(c, Chords.NAMES[i], (r[0] + r[2]) / 2, (r[1] + r[3]) / 2 + u * 0.3f, u * 0.85f,
                    sel ? Color.BLACK : Color.WHITE, Paint.Align.CENTER, r[2] - r[0] - 0.3f * u);
            if (chordOK[i] > 0) { fill(GREEN); c.drawCircle(r[2] - u * 0.25f, r[1] + u * 0.25f, u * 0.17f, paint); }
        }
        c.restore();
        float ms = maxScroll(u);
        if (ms > 0) {  // scroll bar
            float vis = pb - pt, bh = vis * vis / (vis + ms);
            fill(Color.GRAY);
            c.drawRoundRect(7.0f * u, pt + (vis - bh) * chordScroll / ms, 7.2f * u, pt + (vis - bh) * chordScroll / ms + bh, u * 0.1f, u * 0.1f, paint);
        }
        drawDiagram(c, w, h, u);
        bottom(c, w, h, u);
    }

    /** The chord diagram and the text beside it: shared by the Chords and Progressions tabs. */
    private void drawDiagram(Canvas c, float w, float h, float u) {
        int[] fr = Chords.FRETS[chord];
        int lo0 = 99, hi0 = 0;  // chords played high up the neck are drawn from their lowest fret, labelled with real fret numbers
        for (int f : fr) if (f > 0) { lo0 = Math.min(lo0, f); hi0 = Math.max(hi0, f); }
        int base = hi0 > 4 ? lo0 : 1;
        float panelX = Math.max(19.5f * u, w * 0.62f), gx = 1.6f * u, top = 3.5f * u, gy = 1.8f * u;
        float left = 7.6f * u + ((panelX - u - 7.6f * u) - 5 * gx) / 2;
        for (int s = 0; s < 6; s++) {
            float x = left + s * gx;
            if (fr[s] == 0) openMark(c, x, 2.4f * u, 0.4f * u);
            else if (fr[s] < 0) muteMark(c, x, 2.4f * u, 0.35f * u);
            stroke(Color.GRAY, u * (0.05f + 0.02f * (5 - s)));
            c.drawLine(x, top, x, top + 4 * gy, paint);
        }
        for (int f = 0; f <= 4; f++) {
            stroke(f == 0 && base == 1 ? Color.WHITE : Color.GRAY, f == 0 && base == 1 ? u * 0.22f : u * 0.06f);
            c.drawLine(left, top + f * gy, left + 5 * gx, top + f * gy, paint);
            if (f > 0) draw(c, "" + (f + base - 1), left - 0.9f * u, top + (f - 0.5f) * gy + 0.25f * u, 0.6f * u, Color.LTGRAY, Paint.Align.CENTER, u);
        }
        int[] fg = Chords.FINGERS[chord];
        for (int f = 1; f <= 4; f++) {  // a finger on several strings is a barre: draw it as one bar
            int lo = -1, hi = -1;
            for (int s = 0; s < 6; s++) if (fg[s] == f) { if (lo < 0) lo = s; hi = s; }
            if (hi > lo) {
                float y = top + (fr[lo] - base + 0.5f) * gy;
                fill(BLUE);
                c.drawRoundRect(left + lo * gx - 0.5f * u, y - 0.5f * u, left + hi * gx + 0.5f * u, y + 0.5f * u, 0.5f * u, 0.5f * u, paint);
            }
        }
        for (int s = 0; s < 6; s++) {
            float x = left + s * gx;
            if (fr[s] > 0) {
                float y = top + (fr[s] - base + 0.5f) * gy;
                fill(BLUE);
                c.drawCircle(x, y, 0.5f * u, paint);
                text(c, "" + fg[s], x, y + 0.24f * u, 0.7f * u, Color.BLACK);  // the finger to use
            }
            text(c, STRINGS[s], x, top + 4 * gy + 0.9f * u, 0.65f * u, Color.LTGRAY);
            String cap = fr[s] < 0 ? "skip" : fr[s] == 0 ? "open" : "fret " + fr[s];
            text(c, cap, x, top + 4 * gy + 1.8f * u, 0.45f * u, fr[s] < 0 ? RED : fr[s] == 0 ? GREEN : BLUE);
        }
        // Right-hand panel: shrink the text until all of it fits, whatever the screen shape.
        float pw = w - panelX - 0.5f * u, k = 1f;
        while (k > 0.45f && panel(c, false, k, panelX, pw, fr, u) > 12.6f * u) k -= 0.05f;
        draw(c, Chords.FULL[chord], panelX, 1.9f * u, 1.3f * u, Color.WHITE, Paint.Align.LEFT, pw);
        panel(c, true, k, panelX, pw, fr, u);
    }

    private void drawProg(Canvas c, float w, float h, float u) {
        float pt = pickerTop(u), pb = pickerBottom(u);
        String[] sw = {"Presets", "My own"};
        for (int i = 0; i < 2; i++) {
            float[] r = modeChip(i, u);
            boolean sel = (i == 1) == custom;
            fill(sel ? BLUE : PANEL);
            c.drawRoundRect(r[0], r[1], r[2], r[3], u * 0.3f, u * 0.3f, paint);
            draw(c, sw[i], (r[0] + r[2]) / 2, (r[1] + r[3]) / 2 + u * 0.22f, u * 0.65f,
                    sel ? Color.BLACK : Color.WHITE, Paint.Align.CENTER, r[2] - r[0] - 0.3f * u);
        }
        c.save();
        c.clipRect(0, pt, 7.2f * u, pb);
        if (presetList()) {
            for (int i = 0; i < Progressions.count(); i++) {
                float[] r = progChip(i, u);
                if (r[3] < pt || r[1] > pb) continue;
                boolean sel = i == progSet;
                fill(sel ? BLUE : PANEL);
                c.drawRoundRect(r[0], r[1], r[2], r[3], u * 0.3f, u * 0.3f, paint);
                draw(c, Progressions.pattern(i), r[0] + 0.3f * u, r[1] + 0.75f * u, u * 0.6f,
                        sel ? Color.BLACK : Color.LTGRAY, Paint.Align.LEFT, r[2] - r[0] - 0.6f * u);
                draw(c, Progressions.label(Progressions.chords(i)), r[0] + 0.3f * u, r[1] + 1.65f * u, u * 0.85f,
                        sel ? Color.BLACK : Color.WHITE, Paint.Align.LEFT, r[2] - r[0] - 0.6f * u);
            }
        } else {
            for (int i = 0; i < Chords.NAMES.length; i++) {
                float[] r = chordChip(i, u);
                if (r[3] < pt || r[1] > pb) continue;
                fill(PANEL);
                c.drawRoundRect(r[0], r[1], r[2], r[3], u * 0.3f, u * 0.3f, paint);
                draw(c, Chords.NAMES[i], (r[0] + r[2]) / 2, (r[1] + r[3]) / 2 + u * 0.3f, u * 0.85f,
                        Color.WHITE, Paint.Align.CENTER, r[2] - r[0] - 0.3f * u);
            }
        }
        c.restore();
        float ms = maxScroll(u);
        if (ms > 0) {  // scroll bar
            float vis = pb - pt, bh = vis * vis / (vis + ms);
            fill(Color.GRAY);
            c.drawRoundRect(7.0f * u, pt + (vis - bh) * chordScroll / ms, 7.2f * u, pt + (vis - bh) * chordScroll / ms + bh, u * 0.1f, u * 0.1f, paint);
        }
        int[] a = active();
        for (int i = 0; i < a.length; i++) {  // the progression, current chord highlighted
            float[] r = stepChip(i, a.length, w, u);
            fill(i == step ? BLUE : PANEL);
            c.drawRoundRect(r[0], r[1], r[2], r[3], u * 0.25f, u * 0.25f, paint);
            draw(c, Chords.NAMES[a[i]], (r[0] + r[2]) / 2, (r[1] + r[3]) / 2 + u * 0.22f, u * 0.6f,
                    i == step ? Color.BLACK : Color.WHITE, Paint.Align.CENTER, r[2] - r[0] - 0.2f * u);
            if (stepDone[i]) { fill(GREEN); c.drawCircle(r[2] - u * 0.15f, r[1] + u * 0.15f, u * 0.13f, paint); }
        }
        if (a.length == 0) {
            text(c, "Your progression is empty.", (w + 7.6f * u) / 2, 5 * u, u * 0.9f, Color.WHITE);
            text(c, "Tap chords on the left to add them, in the order you want to play them.", (w + 7.6f * u) / 2, 6.4f * u, u * 0.6f, Color.LTGRAY);
        } else drawDiagram(c, w, h, u);
        if (message.isEmpty() && !custom && a.length > 0)
            text(c, Progressions.describe(progSet), w / 2, h - u * 0.4f, u * 0.55f, Color.GRAY);
        else if (message.isEmpty() && custom && a.length > 0)
            text(c, "Tap a chord on the left to add it (" + a.length + "/" + Progressions.MAX_CUSTOM + "). Tap a chord at the top to jump to it.",
                    w / 2, h - u * 0.4f, u * 0.55f, Color.GRAY);
        else bottom(c, w, h, u);
    }

    private void drawHighway(Canvas c, float w, float h, float u) {
        advance();
        float line = w * 0.18f, perMs = w * 0.25f / (60000f / bpm);
        for (int s = 0; s < 6; s++) {
            float y = u * (8.5f - s * 1.3f);  // low E at the bottom, as in tab
            fill(Color.DKGRAY);
            c.drawRect(0, y - 2, w, y + 2, paint);
            text(c, (6 - s) + " " + STRINGS[s], u * 0.95f, y + u * 0.25f, u * 0.6f, Color.LTGRAY);
        }
        fill(Color.WHITE);
        c.drawRect(line - 3, u, line + 3, u * 9.2f, paint);
        for (int i = 0; i < SONG.length; i++) {
            float x = line + (float) (noteTime(i) - songTime) * perMs;
            if (x < -u || x > w + u) continue;
            float y = u * (8.5f - SONG[i][0] * 1.3f);
            fill(state[i] > 0 ? Color.GREEN : state[i] < 0 ? Color.RED : Color.rgb(90, 170, 255));
            c.drawCircle(x, y, u * 0.55f, paint);
            text(c, "" + SONG[i][1], x, y + u * 0.28f, u * 0.8f, Color.BLACK);
        }
        String top = next >= SONG.length ? "Done: " + hits + "/" + SONG.length + ". Tap Restart to retry."
                : "Play " + describe(next);
        text(c, top, w / 2, u * 0.8f, u * 0.7f, Color.WHITE);
        if (next < SONG.length)
            draw(c, "Next note: " + Dsp.name(midi(next)) + "  (" + (SONG[next][1] == 0 ? "open " : "fret " + SONG[next][1] + " on the ")
                    + STRING_NAME[SONG[next][0]] + " string)", u * 0.4f, u * 10.5f, u * 0.85f, Color.WHITE, Paint.Align.LEFT, w * 0.62f);
        draw(c, "Tempo " + bpm + " bpm    streak " + streak, w - u * 0.4f, u * 10.4f, u * 0.6f, Color.LTGRAY, Paint.Align.RIGHT, w / 3);
        bottom(c, w, h, u);
    }
}
