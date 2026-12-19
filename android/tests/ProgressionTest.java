package com.fretcoach;

import android.content.Context;
import android.os.SystemClock;
import android.view.MotionEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import android.graphics.Canvas;

public class ProgressionTest {
    static int fails, checks;
    static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FAIL: " + what); } }

    static void tap(GameView g, float x, float y) {
        g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, x, y));
        g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, x, y));
    }
    static void shot(GameView g, int w, int h, String name) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        g.onDraw(new Canvas(img));
        ImageIO.write(img, "png", new File(name));
    }
    static float[] mid(float[] r) { return new float[]{(r[0] + r[2]) / 2, (r[1] + r[3]) / 2}; }

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp";
        // every preset resolves to real chords
        for (int p = 0; p < Progressions.count(); p++) for (int c : Progressions.chords(p))
            check(c >= 0, "preset " + p + " has an unknown chord");
        check(Progressions.count() == 11, "11 presets");
        check(Progressions.label(Progressions.chords(0)).equals("C - F - G"), "label " + Progressions.label(Progressions.chords(0)));
        check(GameView.TABS.length == 5 && GameView.TABS[GameView.PROG].equals("Progressions"), "tab present");

        int w = 1000, h = 480;
        float u = h / 14f;
        Context ctx = new Context();
        GameView g = new GameView(ctx);
        g.size(w, h);
        g.setMode(GameView.PROG);
        check(g.chord == Chords.index("C") && g.step == 0, "starts on first chord of first preset");
        shot(g, w, h, out + "/prog_preset.png");

        // auto-advance cycles through exactly the progression's chords, then wraps
        int[] want = Progressions.chords(0);
        for (int lap = 0; lap < 2; lap++) for (int i = 0; i < want.length; i++) {
            check(g.chord == want[i], "lap " + lap + " step " + i + " shows " + Chords.NAMES[g.chord]);
            SystemClock.advance(700);
            g.chord(want[i]);
        }
        check(g.chord == want[0] && g.lap == 2, "wrapped after two laps: lap=" + g.lap);
        // a wrong chord does not advance
        SystemClock.advance(700);
        g.chord(Chords.index("Em"));
        check(g.chord == want[0] && g.step == 0, "wrong chord stays");
        // auto-next off: stays put
        g.press(2);
        check(!g.progAuto, "auto-next toggles off");
        SystemClock.advance(700);
        g.chord(want[0]);
        check(g.step == 0 && g.stepDone[0], "no advance when off, but marked done");
        g.press(1);
        check(g.step == 1, "next chord button");
        g.press(0); g.press(0);
        check(g.step == want.length - 1, "previous wraps");
        g.press(2);

        // choose another preset by tapping
        float[] r = mid(g.progChip(7, u));  // I-vi-IV-V in E: E C#m A B
        tap(g, r[0], r[1]);
        // chip 7 may be scrolled out of view: scroll first if so
        if (g.progSet != 7) {
            g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, u, 10 * u));
            g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, u, 5 * u));
            g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, u, 2 * u));
            g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, u, 2 * u));
            r = mid(g.progChip(7, u));
            tap(g, r[0], r[1]);
        }
        check(g.progSet == 7 && g.chord == Chords.index("E") && g.step == 0, "picked preset 7: " + g.progSet);
        shot(g, w, h, out + "/prog_preset7.png");
        // last preset reachable by scrolling
        float[] last = g.progChip(Progressions.count() - 1, u);
        check(last[3] <= 12.8f * u + 1 || g.chordScroll > 0, "scrolls");

        // tap a chord in the strip
        float[] s2 = mid(g.stepChip(2, 4, w, u));
        tap(g, s2[0], s2[1]);
        check(g.step == 2 && g.chord == Chords.index("A"), "strip tap jumps to A: " + g.step);

        // my own
        float[] mo = mid(g.modeChip(1, u));
        tap(g, mo[0], mo[1]);
        check(g.custom && g.mine.isEmpty(), "my own starts empty");
        shot(g, w, h, out + "/prog_empty.png");
        for (String n : new String[]{"G", "Em", "C", "D"}) {
            float[] c = mid(g.chordChip(Chords.index(n), u));
            if (c[1] > 12.8f * u) {
                g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, u, 12 * u));
                g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, u, 6 * u));
                g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, u, 1 * u));
                g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, u, 1 * u));
                c = mid(g.chordChip(Chords.index(n), u));
            }
            tap(g, c[0], c[1]);
        }
        check(g.mine.size() == 4 && Progressions.label(g.active()).equals("G - Em - C - D"), "built " + Progressions.label(g.active()));
        check(g.chord == Chords.index("D") && g.step == 3, "shows last added");
        // persisted
        GameView g2 = new GameView(ctx);
        check(g2.mine.size() == 4, "custom progression remembered: " + g2.mine.size());
        // play it: cycles G Em C D
        g.selectStep(0);
        String[] seq = {"G", "Em", "C", "D", "G"};
        for (String n : seq) {
            check(g.chord == Chords.index(n), "custom plays " + n + " got " + Chords.NAMES[g.chord]);
            SystemClock.advance(700);
            g.chord(g.chord);
        }
        check(g.lap == 1, "lap counted");
        shot(g, w, h, out + "/prog_custom.png");
        // undo / clear
        g.press(3);
        check(g.mine.size() == 3, "undo");
        g.press(4);
        check(g.mine.isEmpty(), "clear");
        SystemClock.advance(700);
        g.chord(0);   // no crash with an empty progression
        g.press(0); g.press(1);
        shot(g, w, h, out + "/prog_cleared.png");
        // limit of 8
        for (int i = 0; i < 10; i++) g.addToMine(i);
        check(g.mine.size() == Progressions.MAX_CUSTOM, "max " + g.mine.size());
        shot(g, w, h, out + "/prog_eight.png");
        // narrow screen
        GameView g3 = new GameView(ctx);
        g3.size(820, 400);
        g3.setMode(GameView.PROG);
        g3.selectProgression(10);
        shot(g3, 820, 400, out + "/prog_narrow.png");
        g3.selectProgression(7);
        g3.selectStep(1);
        check(g3.chord == Chords.index("C#m"), "C#m selected");
        shot(g3, 820, 400, out + "/prog_csharpm.png");
        g3.selectStep(3);
        shot(g3, 820, 400, out + "/prog_b.png");
        // other tabs still fine
        g.setMode(GameView.CHORD);
        check(g.mode == GameView.CHORD, "chords tab");
        System.out.println(checks - fails + "/" + checks + " passed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
