package com.fretcoach;

import android.content.Context;

/** Persisted practice preferences: the microphone-latency calibration
 *  starts at 80 ms, steps by 20 ms in Play mode and survives relaunches. */
public class PrefsTest {
    static int fails, checks;
    static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FAIL " + what); } }

    public static void main(String[] args) {
        Context ctx = new Context();

        // A fresh install calibrates from the 80 ms default.
        GameView g = new GameView(ctx);
        g.setMode(GameView.PLAY);
        g.press(2);
        check(g.message.equals("Mic delay correction: 60 ms"), "timing minus from default: " + g.message);
        g.press(3);
        g.press(3);
        check(g.message.equals("Mic delay correction: 100 ms"), "timing plus twice: " + g.message);

        // The calibration survives a relaunch on the same device.
        GameView g2 = new GameView(ctx);
        g2.setMode(GameView.PLAY);
        g2.press(3);
        check(g2.message.equals("Mic delay correction: 120 ms"), "persisted calibration: " + g2.message);

        // Learn mode has no timing buttons: its third button restarts and
        // leaves the calibration untouched.
        g2.setMode(GameView.LEARN);
        g2.press(2);
        check(g2.message.equals(""), "learn restarts without a timing message: '" + g2.message + "'");
        g2.setMode(GameView.PLAY);
        g2.press(3);
        check(g2.message.equals("Mic delay correction: 140 ms"), "calibration untouched by learn: " + g2.message);

        // Another device starts from the default again.
        GameView g3 = new GameView(new Context());
        g3.setMode(GameView.PLAY);
        g3.press(2);
        check(g3.message.equals("Mic delay correction: 60 ms"), "fresh default: " + g3.message);

        System.out.println((checks - fails) + "/" + checks + " passed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
