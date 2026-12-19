package com.fretcoach;

import android.content.Context;
import android.os.SystemClock;

/** The host-control contract (I-host-controls): every mode announces its
 *  controls and its state, and the tuner announces the note it expects. */
public class HostControlsTest {
    static int fails, checks;
    static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FAIL " + what); } }

    static final class Host implements GameView.Host {
        int mode = -1;
        String[] labels = null;
        double target = -2;
        public void controls(int m, String[] l) { mode = m; labels = l; }
        public void target(double midi) { target = midi; }
    }

    static void hear(GameView g, double midi, int n) {
        for (int i = 0; i < n; i++) { SystemClock.advance(93); g.tuner(Dsp.hz(midi), 0.05); }
    }

    public static void main(String[] args) {
        Context ctx = new Context();
        GameView g = new GameView(ctx);
        Host h = new Host();
        g.setHost(h);

        // Attaching the host announces the initial mode (tuner) and its buttons.
        check(h.mode == GameView.TUNER && h.labels.length == 3, "setHost announces tuner controls");
        check(h.target == 40, "initial target is low E: " + h.target);

        // Every mode announces itself with its own control set.
        g.setMode(GameView.LEARN);
        check(h.mode == GameView.LEARN && h.labels.length == 3 && h.labels[0].equals("Slower"),
                "learn controls");
        g.setMode(GameView.PLAY);
        check(h.mode == GameView.PLAY && h.labels.length == 5
                        && h.labels[2].equals("Timing -") && h.labels[3].equals("Timing +"),
                "play controls");
        g.setMode(GameView.CHORD);
        check(h.mode == GameView.CHORD && h.labels.length == 3 && h.labels[2].equals("Auto-next: off"),
                "chord controls start with auto-next off");
        g.setMode(GameView.PROG);
        check(h.mode == GameView.PROG && h.labels.length == 3, "progression controls");

        // Toggling auto-next re-announces the chord controls with the new state.
        g.setMode(GameView.CHORD);
        g.press(2);
        check(h.labels[2].equals("Auto-next: on"), "auto-next on announced");
        g.press(2);
        check(h.labels[2].equals("Auto-next: off"), "auto-next off announced");

        // A custom progression announces the extra buttons.
        g.custom = true;
        g.setMode(GameView.PROG);
        check(h.labels.length == 5 && h.labels[3].equals("Undo last") && h.labels[4].equals("Clear"),
                "custom progression controls");
        g.custom = false;

        // The tuner target follows the selected string and disappears when all are tuned.
        g.setMode(GameView.TUNER);
        g.selectString(3);
        check(h.target == 55, "target G string: " + h.target);
        g.selectString(0);
        check(h.target == 40, "target back to low E: " + h.target);
        for (int s = 0; s < 6; s++) {
            g.pluck();
            SystemClock.advance(200);
            hear(g, Chords.OPEN[s], 6);
            SystemClock.advance(1600);
        }
        check(g.allTuned(), "all tuned");
        g.selectString(0);
        check(h.target == -1, "no target when all tuned: " + h.target);

        System.out.println((checks - fails) + "/" + checks + " passed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
