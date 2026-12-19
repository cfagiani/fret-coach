package com.fretcoach;

import android.content.Context;
import android.os.SystemClock;
import android.graphics.Canvas;
import android.view.MotionEvent;
import java.awt.image.BufferedImage;

public class GameViewTest {
    static int fails, checks;
    static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FAIL " + what); } }

    static void hear(GameView g, double midi, int n) {
        for (int i = 0; i < n; i++) { SystemClock.advance(93); g.tuner(Dsp.hz(midi), 0.05); }
    }

    static void pluckAndHear(GameView g, double midi, int n) {
        g.pluck();
        SystemClock.advance(200);
        hear(g, midi, n);
    }

    static void tap(GameView g, float x, float y) {
        g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, x, y));
        g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, x, y));
    }

    public static void main(String[] args) {
        Context ctx = new Context();
        GameView g = new GameView(ctx);
        g.size(1300, 600);
        final String[][] seen = new String[1][];
        final double[] targets = {-2};
        g.setHost(new GameView.Host() { public void controls(int m, String[] l) { seen[0] = l; }
            public void target(double midi) { targets[0] = midi; } });
        g.setMode(GameView.TUNER);
        check(seen[0].length == 3, "tuner buttons");

        // Every pluck re-displays the verdict, starting from a cleared screen.
        pluckAndHear(g, 39.7, 4);
        check(g.kind == GameView.FLAT && g.guidance.contains("Tighten") && g.heardLine.contains("30 cents below E2"),
                "flat: " + g.guidance + " / " + g.heardLine);
        g.pluck();
        check(g.kind == GameView.NONE && g.plucks == 2, "cleared on new pluck");
        SystemClock.advance(200); hear(g, 40.2, 4);
        check(g.kind == GameView.SHARP && g.guidance.contains("Loosen") && g.heardLine.contains("20 cents above"),
                "sharp: " + g.guidance + " / " + g.heardLine);
        pluckAndHear(g, 40.5, 4);
        check(g.guidance.contains("Much too high") || g.guidance.contains("Too high"), "big sharp: " + g.guidance);
        pluckAndHear(g, 40.02, 6);
        check(g.kind == GameView.IN_TUNE && g.tuned[0], "in tune");
        check(g.tuneString == 0, "waits before advancing");
        SystemClock.advance(1600);
        check(g.tuneString == 1 && !g.tuned[1], "advanced to A");

        // Wrong string and octave handling.
        pluckAndHear(g, 40.0, 4);
        check(g.kind == GameView.WRONG && g.guidance.contains("low E"), "wrong string: " + g.guidance);
        pluckAndHear(g, 57.0, 6);
        check(g.kind == GameView.IN_TUNE && g.tuned[1], "octave error folded");
        SystemClock.advance(1600);
        check(g.tuneString == 2, "advanced to D");

        // Finish the rest, then re-check mode follows the plucked string.
        for (int s = 2; s < 6; s++) { pluckAndHear(g, Chords.OPEN[s], 6); SystemClock.advance(1600); }
        check(g.allTuned(), "all tuned");
        pluckAndHear(g, Chords.OPEN[3] + 0.08, 4);
        check(g.tuneString == 3 && g.kind == GameView.SHARP && !g.tuned[3] && !g.allTuned(), "recheck follows string");

        // Chips and buttons.
        float u = 600 / 14f;
        tap(g, 1300 / 2f - 5 * u, 1.3f * u);
        check(g.tuneString >= 0 && g.tuneString < 6, "chip tap");
        g.press(1);
        int before = g.tuneString;
        g.press(0);
        check(g.tuneString == (before + 5) % 6, "previous string button");
        g.press(2);
        check(!g.tuned[0] && g.tuneString == 0, "start over");

        // Learn mode accepts the right note immediately (no count-in wait), and rejects a wrong one.
        g.setMode(GameView.LEARN);
        g.note(64.1, SystemClock.uptimeMillis());
        check(g.message.equals("Good"), "learn accepts first note: " + g.message);
        g.note(60.0, SystemClock.uptimeMillis());
        check(g.message.startsWith("Heard"), "learn wrong note: " + g.message);

        // The tuner asks the listener to search near the string being tuned.
        g.setMode(GameView.TUNER);
        check(targets[0] == 40, "target low E: " + targets[0]);
        g.selectString(3);
        check(targets[0] == 55, "target G: " + targets[0]);
        g.setMode(GameView.LEARN);
        check(targets[0] == -1, "no target outside tuner");

        // Tuner shows when it hears sound but no clear pitch.
        g.setMode(GameView.TUNER);
        g.pluck(); SystemClock.advance(500);
        g.tuner(-1, 0.05);
        BufferedImage im = new BufferedImage(1300, 600, 1);
        g.onDraw(new Canvas(im));

        // Tempo goes down to 20 bpm and stops there.
        g.setMode(GameView.PLAY);
        for (int i = 0; i < 12; i++) g.press(0);
        check(g.bpm == 20, "slowest tempo " + g.bpm);
        g.press(1);
        check(g.bpm == 30, "faster " + g.bpm);
        g.press(0);
        check(new GameView(ctx).bpm == 20, "tempo remembered across launches");
        check(new GameView(new Context()).bpm == 60, "default tempo is 60");

        // Wrong octave and wrong note explain themselves, and a miss says what was heard.
        g.setMode(GameView.LEARN);
        g.note(40.0, SystemClock.uptimeMillis());
        check(g.message.contains("wrong octave") && g.message.contains("open high E string"), "octave msg: " + g.message);
        g.note(50.0, SystemClock.uptimeMillis());
        check(g.message.startsWith("Heard D3, but you need E4"), "wrong note msg: " + g.message);

        // Chord picker.
        g.setMode(GameView.CHORD);
        float[] c5 = g.chordChip(5, u);  // Dm
        tap(g, (c5[0] + c5[2]) / 2, (c5[1] + c5[3]) / 2);
        check(g.chord == 5, "picked chord " + g.chord);

        // The list scrolls by dragging; a drag does not select, and a chip scrolled into view can be picked.
        check(g.chordScroll == 0, "starts unscrolled");
        g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, u, 8 * u));
        g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, u, 4 * u));
        g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, u, 1.5f * u));
        g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE, u, 0.5f * u));
        g.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, u, 0.5f * u));
        check(g.chordScroll > 0 && g.chord == 5, "drag scrolls without selecting: scroll=" + g.chordScroll + " chord=" + g.chord);
        float[] last = g.chordChip(Chords.NAMES.length - 1, u);
        check(last[3] <= 12.8f * u + 1, "last chord reachable by scrolling");
        tap(g, (last[0] + last[2]) / 2, (last[1] + last[3]) / 2);
        check(g.chord == Chords.NAMES.length - 1, "picked last chord " + g.chord);
        g.press(1);
        check(g.chord == 0 && g.chordScroll == 0, "next chord wraps and scrolls back: " + g.chordScroll);
        g.press(0);
        check(g.chord == Chords.NAMES.length - 1 && g.chordScroll > 0, "previous chord scrolls into view");
        g.selectChord(5);
        SystemClock.advance(700);
        g.chord(5);
        check(g.chordOK[5] == 1 && g.chord == 5, "stays on chord when auto-next is off");
        g.press(2);
        SystemClock.advance(700);
        g.chord(5);
        check(g.chordOK[5] == 2 && g.chord == 6, "auto-next moves on");
        g.chord(2);
        SystemClock.advance(700);
        g.chord(2);
        check(g.message.contains("sounded like"), "wrong chord message: " + g.message);

        System.out.println((checks - fails) + "/" + checks + " passed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
