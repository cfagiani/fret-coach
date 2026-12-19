package com.fretcoach;

/** Turns a stream of audio into "note struck" and "chord struck" events. Not thread safe. */
public final class Listener {
    public interface Events {
        /** onset is the sample number where the string was struck; midi is -1 if unclear. */
        void note(long onset, double midi);
        void chord(long onset, int chord);
        void tuner(double hz, double level);
        /** A string was struck. More sensitive than note/chord, so the tuner can react to quiet plucks. */
        void pluck();
    }

    static final int HOP = 512, NOTE = 4096, CHORD = 16384, SKIP = 1024, SKIP_NOTE = 2048, SIZE = 32768, LONG = 172;
    private final float[] ring = new float[SIZE];
    private final int sr;
    private final Events out;
    private long total, noteAt = -1, noteOnset, chordAt = -1, lastOnset = -100000, lastPluck = -100000;
    private final double[] recent = new double[6], quiet = new double[LONG];
    private int hops;
    /** Note (MIDI number) the tuner is listening for, or -1. Set from the screen thread. */
    private volatile double target = -1;
    // Two high-pass filter stages (about 70 Hz) remove hum, rumble and DC before anything is measured.
    private final double[] hb = new double[3], ha = new double[3];
    private final double[][] hx = new double[2][2], hy = new double[2][2];

    public void setTarget(double midi) { target = midi; }

    private float highPass(float in) {
        double v = in;
        for (int k = 0; k < 2; k++) {
            double out = hb[0] * v + hb[1] * hx[k][0] + hb[2] * hx[k][1] - ha[1] * hy[k][0] - ha[2] * hy[k][1];
            hx[k][1] = hx[k][0]; hx[k][0] = v;
            hy[k][1] = hy[k][0]; hy[k][0] = out;
            v = out;
        }
        return (float) v;
    }

    public Listener(int sampleRate, Events events) {
        sr = sampleRate;
        out = events;
        double w0 = 2 * Math.PI * 70 / sr, cs = Math.cos(w0), al = Math.sin(w0) / (2 * 0.7071), a0 = 1 + al;
        hb[0] = (1 + cs) / 2 / a0; hb[1] = -(1 + cs) / a0; hb[2] = (1 + cs) / 2 / a0;
        ha[1] = -2 * cs / a0; ha[2] = (1 - al) / a0;
        java.util.Arrays.fill(quiet, 1.0);
    }

    public long samples() { return total; }

    public void feed(float[] x, int n) {
        for (int i = 0; i < n; i++) {
            ring[(int) (total % SIZE)] = highPass(x[i]);
            total++;
            if (total % HOP == 0) step();
        }
    }

    private float[] last(long end, int len) {
        float[] w = new float[len];
        for (int i = 0; i < len; i++) w[i] = ring[(int) ((end - len + i + SIZE) % SIZE)];
        return w;
    }

    private void step() {
        double level = Dsp.rms(last(total, HOP * 2), 0, HOP * 2);
        double floor = recent[0];
        for (double r : recent) floor = Math.min(floor, r);
        boolean primed = hops >= recent.length;
        recent[hops % recent.length] = level;
        quiet[hops % LONG] = level;
        hops++;
        double noise = 1;  // the quietest moment in the last couple of seconds: the room
        for (double q : quiet) noise = Math.min(noise, q);
        // Single plucked notes are much quieter than strums, so notes and the tuner use a gentler trigger.
        double gate = Math.max(0.004, Math.min(0.008, noise * 3));
        if (primed && level > gate && level > floor * 1.4 && total - lastPluck > sr / 5) {
            lastPluck = total;
            noteOnset = total - HOP;
            noteAt = noteOnset + SKIP_NOTE + NOTE;  // measure pitch after the sharp pluck transient
            out.pluck();
        }
        if (primed && level > 0.015 && level > floor * 1.6 && total - lastOnset > sr / 6) {
            lastOnset = total - HOP;
            chordAt = lastOnset + SKIP + CHORD;
        }
        if (noteAt >= 0 && total >= noteAt) {
            double f = Dsp.pitch(last(noteAt, NOTE), sr);
            out.note(noteOnset, f < 0 ? -1 : Dsp.midi(f));
            noteAt = -1;
        }
        if (chordAt >= 0 && total >= chordAt) {
            out.chord(chordAt - CHORD - SKIP, Chords.match(last(chordAt, CHORD), sr));
            chordAt = -1;
        }
        if (hops % 8 == 0) {
            double f = -1;
            if (level > 0.0015) {  // whether it is a clear note is up to the pitch detectors, not a loudness gate
                float[] w = last(total, NOTE);
                f = Dsp.pitch(w, sr);
                double t = target;
                if (f < 0 && t > 0) f = Dsp.pitchNear(w, sr, Dsp.hz(t));  // only when the general detector finds nothing
            }
            out.tuner(f, level);
        }
    }
}
