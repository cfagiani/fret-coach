package com.fretcoach;

/** Signal processing with no Android dependencies, so it can be tested on a PC. */
public final class Dsp {
    public static final String[] NAMES = {"C","C#","D","D#","E","F","F#","G","G#","A","A#","B"};

    public static double midi(double hz) { return 69 + 12 * Math.log(hz / 440.0) / Math.log(2); }
    public static double hz(double midi) { return 440 * Math.pow(2, (midi - 69) / 12.0); }
    public static String name(int midi) { return NAMES[midi % 12] + (midi / 12 - 1); }

    public static double rms(float[] x, int from, int len) {
        double s = 0;
        for (int i = from; i < from + len; i++) s += x[i] * x[i];
        return Math.sqrt(s / len);
    }

    /** YIN pitch detector. Returns Hz, or -1 if the sound has no clear pitch. */
    public static double pitch(float[] x, int sr) {
        int maxLag = sr / 70, minLag = sr / 1100, w = x.length - maxLag;
        double[] d = new double[maxLag + 1];
        double sum = 0;
        d[0] = 1;
        for (int lag = 1; lag <= maxLag; lag++) {
            double s = 0;
            for (int i = 0; i < w; i++) { double e = x[i] - x[i + lag]; s += e * e; }
            sum += s;
            d[lag] = sum == 0 ? 1 : s * lag / sum;
        }
        int best = -1;
        for (int lag = minLag; lag < maxLag; lag++) {
            if (d[lag] < 0.15) {
                while (lag + 1 < maxLag && d[lag + 1] < d[lag]) lag++;
                best = lag;
                break;
            }
        }
        if (best < 0) {
            // No clean dip (real strings are noisy and decaying). Take the deepest dip if it is still fairly clear.
            double lo = 1;
            for (int lag = minLag + 1; lag < maxLag - 1; lag++)
                if (d[lag] < d[lag - 1] && d[lag] <= d[lag + 1] && d[lag] < lo) { lo = d[lag]; best = lag; }
            if (best < 0 || lo > 0.4) return -1;
            // Avoid landing an octave (or two) too low: a shorter period that is nearly as good wins.
            for (int k = 4; k >= 2; k--) {
                int c = best / k;
                for (int l = Math.max(minLag + 1, c - 3); l <= c + 3 && l < maxLag - 1; l++)
                    if (d[l] < d[l - 1] && d[l] <= d[l + 1] && d[l] < lo + 0.1) { best = l; lo = d[l]; }
            }
        }
        int lag = best;
        double a = d[lag - 1], b = d[lag], c2 = d[lag + 1], den = a - 2 * b + c2;
        double shift = den == 0 ? 0 : 0.5 * (a - c2) / den;
        return sr / (lag + shift);
    }

    /**
     * Pitch near a known target (the string being tuned), within about three semitones either side.
     * Much more forgiving of noise than the general detector, and cannot jump octaves. Returns Hz or -1.
     */
    public static double pitchNear(float[] x, int sr, double hz) {
        int lo = (int) Math.floor(sr / (hz * 1.19)), hi = (int) Math.ceil(sr / (hz / 1.19));
        int w = x.length - hi - 1;
        if (lo < 2 || w < 2 * hi) return -1;
        double[] n = new double[hi + 2];
        double max = 0;
        for (int lag = lo - 1; lag <= hi + 1; lag++) {
            double ac = 0, e = 0;
            for (int i = 0; i < w; i++) { ac += x[i] * x[i + lag]; e += x[i] * x[i] + x[i + lag] * x[i + lag]; }
            n[lag] = e == 0 ? 0 : 2 * ac / e;
            if (lag >= lo && lag <= hi) max = Math.max(max, n[lag]);
        }
        if (max < 0.7) return -1;
        for (int lag = lo; lag <= hi; lag++) {  // the first strong peak, so a double-length period never wins
            if (n[lag] >= 0.9 * max && n[lag] >= n[lag - 1] && n[lag] >= n[lag + 1]) {
                double a = n[lag - 1], b = n[lag], c = n[lag + 1], den = a - 2 * b + c;
                return sr / (lag + (den == 0 ? 0 : 0.5 * (a - c) / den));
            }
        }
        return -1;
    }

    static void fft(double[] re, double[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) { double t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2 * Math.PI / len;
            for (int i = 0; i < n; i += len) {
                for (int k = 0; k < len / 2; k++) {
                    double c = Math.cos(ang * k), s = Math.sin(ang * k);
                    int p = i + k, q = p + len / 2;
                    double vr = re[q] * c - im[q] * s, vi = re[q] * s + im[q] * c;
                    re[q] = re[p] - vr; im[q] = im[p] - vi;
                    re[p] += vr; im[p] += vi;
                }
            }
        }
    }

    /** Magnitude spectrum (Hann window). x.length must be a power of two; returns x.length / 2 values. */
    public static double[] spectrum(float[] x) {
        int n = x.length;
        double[] re = new double[n], im = new double[n], mag = new double[n / 2];
        for (int i = 0; i < n; i++) re[i] = x[i] * (0.5 - 0.5 * Math.cos(2 * Math.PI * i / (n - 1)));
        fft(re, im);
        for (int i = 0; i < n / 2; i++) mag[i] = Math.hypot(re[i], im[i]);
        return mag;
    }

    /** Energy per note name (C..B), taken from spectral peaks of a spectrum made from n samples. */
    public static double[] chromaFrom(double[] mag, int n, int sr) {
        double max = 0;
        for (double m : mag) max = Math.max(max, m);
        double[] out = new double[12];
        int lo = Math.max(2, 75 * n / sr), hi = 1500 * n / sr;
        for (int i = lo; i < hi; i++) {
            if (mag[i] < max * 0.03 || mag[i] < mag[i - 1] || mag[i] <= mag[i + 1]) continue;
            double a = mag[i - 1], b = mag[i], c = mag[i + 1];
            double f = (i + 0.5 * (a - c) / (a - 2 * b + c)) * sr / n;
            out[((int) Math.round(midi(f))) % 12] += b;
        }
        return out;
    }

    public static double[] chroma(float[] x, int sr) { return chromaFrom(spectrum(x), x.length, sr); }
}
