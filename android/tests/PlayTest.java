package com.fretcoach;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import java.awt.image.BufferedImage;
import java.util.Random;

/** Plays the whole song into the real listener and scorer, with a given microphone delay. */
public class PlayTest {
    static final int SR = 44100;

    static void pluck(float[] a, int at, double hz, Random r) {
        for (int h = 1; h <= 8; h++) {
            double g = 0.1 / h * (0.7 + 0.6 * r.nextDouble()), ph = r.nextDouble() * 6.28;
            for (int i = at; i < Math.min(a.length, at + SR * 2); i++) {
                double t = (i - at) / (double) SR;
                a[i] += g * Math.sin(6.2831853 * hz * h * t + ph) * Math.exp(-t * (1.0 + 0.4 * h));
            }
        }
    }

    /** offsetMs: how late (+) or early (-) the player strikes. wrongNote: play a different string instead. */
    static int play(int bpm, int micDelay, double offsetMs, boolean wrongNote) {
        Context ctx = new Context();
        ctx.getSharedPreferences("fretcoach", 0).edit().putInt("latency", micDelay).apply();  // a user who has calibrated Timing
        final GameView g = new GameView(ctx);
        g.size(300, 200);
        g.bpm = bpm;
        g.setMode(GameView.PLAY);
        final long[] count = new long[1];
        Listener l = new Listener(SR, new Listener.Events() {
            public void note(long onset, double midi) {
                g.note(midi, SystemClock.uptimeMillis() - (count[0] - onset) * 1000 / SR);
            }
            public void chord(long onset, int chord) {}
            public void tuner(double hz, double level) {}
            public void pluck() {}
        });
        BufferedImage im = new BufferedImage(60, 40, 1);
        Canvas c = new Canvas(im);
        long start = SystemClock.uptimeMillis();
        g.onDraw(c);
        int songMs = (int) g.noteTime(GameView.SONG.length - 1) + 3000 + 3000;
        float[] audio = new float[(int) ((long) songMs * SR / 1000) + SR];
        Random r = new Random(5);
        for (int i = 0; i < audio.length; i++) audio[i] = (float) (r.nextGaussian() * 0.002);
        for (int i = 0; i < GameView.SONG.length; i++) {
            double strike = 3000 + g.noteTime(i) + offsetMs;
            int midi = Chords.OPEN[GameView.SONG[i][0]] + GameView.SONG[i][1];
            pluck(audio, (int) (strike * SR / 1000), Dsp.hz(wrongNote ? midi - 12 : midi), r);
        }
        float[] chunk = new float[512];
        for (int wall = 0; wall < songMs; wall += 2) {
            SystemClock.advance(2);
            if (wall % 16 == 0) g.onDraw(c);
            // The phone hands over each 512-sample block a little after it was heard.
            while (start + (count[0] + 512) * 1000L / SR + micDelay <= SystemClock.uptimeMillis() && count[0] + 512 <= audio.length) {
                System.arraycopy(audio, (int) count[0], chunk, 0, 512);
                count[0] += 512;
                l.feed(chunk, 512);
            }
        }
        return g.hits;
    }

    public static void main(String[] a) {
        int n = GameView.SONG.length, fails = 0;
        for (int bpm : new int[]{60, 20, 100})
            for (int delay : new int[]{40, 80, 150, 250})
                for (double off : new double[]{0, -100, 100}) {
                    int hits = play(bpm, delay, off, false);
                    boolean ok = hits >= n - 1;  // a note struck while the previous one still rings can be misread
                    if (!ok) fails++;
                    System.out.println((ok ? "ok   " : "FAIL ") + "bpm " + bpm + " micDelay " + delay + " strike " + off + "ms -> " + hits + "/" + n);
                }
        int wrong = play(60, 80, 0, true);
        System.out.println((wrong == 0 ? "ok   " : "FAIL ") + "wrong octave scores " + wrong + "/" + n);
        if (wrong != 0) fails++;
        System.exit(fails == 0 ? 0 : 1);
    }
}
