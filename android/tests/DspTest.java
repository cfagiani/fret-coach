import com.fretcoach.*;
import java.util.*;

public class DspTest {
    static final int SR = 44100;
    static int fails, checks;
    static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FAIL " + what); } }

    /** Synthetic plucked string: decaying harmonics, slightly different strengths each. */
    static void pluck(float[] buf, int at, double hz, double amp, Random r) {
        for (int h = 1; h <= 8; h++) {
            double a = amp / h * (0.6 + 0.8 * r.nextDouble()), ph = r.nextDouble() * 6.28;
            for (int i = at; i < buf.length; i++) {
                double t = (i - at) / (double) SR;
                buf[i] += a * Math.sin(6.283185307 * hz * h * t + ph) * Math.exp(-t * (1.2 + h * 0.5));
            }
        }
    }

    /** Harder, guitar-like sound: weak fundamental (phone mics roll off bass), stretched harmonics,
     *  sharp pitch glide just after the pluck, pick noise, room noise. */
    static float[] guitar(double hz, double fund, double noise, double amp, Random r) {
        float[] a = noise(SR, r);
        for (int i = 0; i < a.length; i++) a[i] = (float) (r.nextGaussian() * noise);
        int at = 5000;
        for (int h = 1; h <= 10; h++) {
            double g = (h == 1 ? fund : 1.0 / Math.pow(h, 0.7)) * amp, ph = r.nextDouble() * 6.28;
            double f = hz * h * Math.sqrt(1 + 0.0004 * h * h);
            for (int i = at; i < a.length; i++) {
                double t = (i - at) / (double) SR;
                a[i] += g * Math.sin(6.2831853 * f * (1 + 0.012 * Math.exp(-t * 12)) * t + ph) * Math.exp(-t * (1.0 + 0.4 * h));
            }
        }
        for (int i = at; i < at + 600; i++) a[i] += (float) (r.nextGaussian() * amp * 0.5 * Math.exp(-(i - at) / 150.0));
        return a;
    }

    /** Harsh guitar-like strum: mistuned strings, uneven loudness, varied picking, weak bass, varied strum speed. */
    static float[] harshStrum(int chord, Random r) {
        int len = SR * 2, start = 8000;
        float[] a = new float[len];
        double noise = 0.002 + 0.004 * r.nextDouble(), level = 0.05 + 0.08 * r.nextDouble();
        for (int i = 0; i < len; i++) a[i] = (float) (r.nextGaussian() * noise);
        boolean down = r.nextDouble() < 0.8;
        double gap = 0.008 + 0.03 * r.nextDouble(), alpha = 0.4 + 0.7 * r.nextDouble(), pos = 0.12 + 0.18 * r.nextDouble();
        int k = 0;
        for (int si = 0; si < 6; si++) {
            int s = down ? si : 5 - si, fret = Chords.FRETS[chord][s];
            if (fret < 0) continue;
            double detune = Math.max(-25, Math.min(25, r.nextGaussian() * 10));
            double f0 = Dsp.hz(Chords.OPEN[s] + fret + detune / 100.0), g = level * Math.pow(10, r.nextGaussian() * 4 / 20.0);
            int at = start + (int) ((k++) * gap * SR);
            for (int h = 1; h <= 12; h++) {
                double f = f0 * h * Math.sqrt(1 + 0.0003 * h * h);
                if (f > 6000) break;
                double amp = g / Math.pow(h, alpha) * (0.25 + 0.75 * Math.abs(Math.sin(Math.PI * h * pos)))
                        * Math.min(1.0, Math.pow(f / 200.0, 1.5)) * (0.7 + 0.6 * r.nextDouble());
                double ph = r.nextDouble() * 6.283, dec = 0.8 + 0.35 * h;
                for (int i = at; i < len; i++) {
                    double t = (i - at) / (double) SR, e = Math.exp(-t * dec);
                    if (e < 0.002) break;
                    a[i] += amp * Math.sin(6.2831853 * f * t + ph) * e;
                }
            }
        }
        return a;
    }

    static List<double[]> run(float[] audio) {
        final List<double[]> got = new ArrayList<double[]>();
        final Listener[] ref = new Listener[1];
        Listener l = new Listener(SR, new Listener.Events() {
            public void note(long on, double m) { got.add(new double[]{0, on, m}); }
            public void chord(long on, int c) { got.add(new double[]{1, on, c}); }
            public void tuner(double hz, double level) { if (hz > 0) got.add(new double[]{3, ref[0].samples(), hz}); }
            public void pluck() { got.add(new double[]{2, ref[0].samples(), 0}); }
        });
        ref[0] = l;
        l.feed(audio, audio.length);
        return got;
    }

    static float[] noise(int n, Random r) {
        float[] a = new float[n];
        for (int i = 0; i < n; i++) a[i] = (float) (r.nextGaussian() * 0.002);
        return a;
    }

    public static void main(String[] args) {
        Random r = new Random(1);
        // Every note from low E (40) to the 12th fret of high E (76), struck once.
        for (int m = 40; m <= 76; m++) {
            float[] a = noise(SR, r);
            pluck(a, 10000, Dsp.hz(m), 0.2, r);
            int n = 0; boolean ok = false;
            for (double[] e : run(a)) if (e[0] == 0) { n++; ok = Math.abs(e[2] - m) < 0.3 && Math.abs(e[1] - 10000) < 1500; }
            check(n == 1 && ok, "note " + Dsp.name(m) + " events=" + n);
        }
        // Same note twice must count as two strikes.
        float[] a = noise(SR * 2, r);
        pluck(a, 10000, Dsp.hz(45), 0.15, r); pluck(a, 40000, Dsp.hz(45), 0.25, r);
        int n = 0;
        for (double[] e : run(a)) if (e[0] == 0) n++;
        check(n == 2, "repeat strikes=" + n);
        // Tuner: one pluck event per strike, and readings accurate to a few cents.
        double[] offsets = {-40, -15, -5, 0, 5, 15, 40};
        for (int s = 0; s < 6; s++) for (double off : offsets) {
            float[] t = noise(SR, r);
            pluck(t, 10000, Dsp.hz(Chords.OPEN[s] + off / 100), 0.1, r);
            int plucks = 0; List<Double> v = new ArrayList<Double>();
            for (double[] e : run(t)) {
                if (e[0] == 2) plucks++;
                if (e[0] == 3 && e[1] > 10000 + 0.2 * SR && e[1] < 10000 + 0.8 * SR) v.add(Dsp.midi(e[2]));
            }
            Collections.sort(v);
            double err = v.isEmpty() ? 999 : (v.get(v.size() / 2) - Chords.OPEN[s]) * 100 - off;
            check(plucks == 1 && Math.abs(err) < 4, "tuner string " + s + " off " + off + " plucks=" + plucks + " err=" + err);
        }
        // A quiet pluck must still register for the tuner.
        float[] q = noise(SR, r);
        pluck(q, 10000, Dsp.hz(45), 0.03, r);
        int qp = 0, qr = 0;
        for (double[] e : run(q)) { if (e[0] == 2) qp++; if (e[0] == 3) qr++; }
        check(qp == 1 && qr >= 3, "quiet pluck plucks=" + qp + " readings=" + qr);
        // Plucking the same string again while it still rings must count again.
        float[] rp = noise(SR * 3, r);
        pluck(rp, 10000, Dsp.hz(50), 0.15, r); pluck(rp, 10000 + SR * 7 / 10, Dsp.hz(50), 0.15, r);
        pluck(rp, 10000 + SR * 14 / 10, Dsp.hz(50), 0.15, r);
        int rc = 0;
        for (double[] e : run(rp)) if (e[0] == 2) rc++;
        check(rc == 3, "repeat plucks=" + rc);
        // Realistic sound, as heard by a phone: every note E2..A4 must be heard once, with the right pitch.
        for (double fund : new double[]{1.0, 0.3, 0.05}) for (double nz : new double[]{0.002, 0.01})
            for (double amp : new double[]{0.08, 0.03}) {
                if (nz > 0.005 && amp < 0.05) continue;  // drowned in noise: not a fair test
                int bad = 0; String which = "";
                for (int m = 40; m <= 69; m++) {
                    int notes = 0; boolean good = false; List<Double> v = new ArrayList<Double>();
                    for (double[] e : run(guitar(Dsp.hz(m), fund, nz, amp, r))) {
                        if (e[0] == 0) { notes++; good = Math.abs(e[2] - m) < 0.3; }
                        if (e[0] == 3 && e[1] > 5000 + 0.25 * SR) v.add(Dsp.midi(e[2]));
                    }
                    Collections.sort(v);
                    boolean tunerOk = !v.isEmpty() && Math.abs(v.get(v.size() / 2) - m) < 0.15;
                    if (!(notes == 1 && good && tunerOk)) { bad++; which += Dsp.name(m) + (notes != 1 ? "(n" + notes + ")" : good ? "(tuner)" : "(pitch)") + " "; }
                }
                check(bad == 0, "realistic fund=" + fund + " noise=" + nz + " amp=" + amp + " bad " + bad + ": " + which);
            }
        // Look-alike chords (a plain chord and its 7th, sus and add9 cousins) must not be confused, even on harsh sound.
        String[] fam = {"E", "Em", "E7", "Em7", "A", "A7", "Asus2", "Am", "Am7", "G", "G7", "C", "Cmaj7", "Cadd9", "C7", "F", "Fmaj7", "D", "D7", "Dm", "Dm7"};
        int famRight = 0, famTotal = 0;
        for (String name : fam) {
            int c = Arrays.asList(Chords.NAMES).indexOf(name), good = 0;
            for (int k = 0; k < 12; k++) {
                int heard = -2;
                for (double[] e : run(harshStrum(c, r))) if (e[0] == 1) heard = (int) e[2];
                if (heard == c) good++;
            }
            famRight += good; famTotal += 12;
            check(good >= 10, "harsh chord " + name + " right " + good + "/12");
        }
        check(famRight >= famTotal * 0.97, "harsh look-alike chords overall " + famRight + "/" + famTotal);
        // Silence must produce nothing.
        check(run(noise(SR, r)).isEmpty(), "silence");
        // Each open chord, strummed, several times with random tone.
        for (int c = 0; c < Chords.NAMES.length; c++) for (int k = 0; k < 10; k++) {
            float[] b = noise(SR, r);
            int at = 10000;
            for (int s = 0; s < 6; s++) if (Chords.FRETS[c][s] >= 0) {
                pluck(b, at, Dsp.hz(Chords.OPEN[s] + Chords.FRETS[c][s]), 0.08, r);
                at += 300;
            }
            int heard = -2;
            for (double[] e : run(b)) if (e[0] == 1) heard = (int) e[2];
            check(heard == c, "chord " + Chords.NAMES[c] + " heard " + (heard < 0 ? "none" : Chords.NAMES[heard]));
        }
        System.out.println((checks - fails) + "/" + checks + " passed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
