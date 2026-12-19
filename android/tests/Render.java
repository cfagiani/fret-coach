package com.fretcoach;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class Render {
    static void shot(GameView g, int w, int h, String name) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        g.onDraw(new Canvas(img));
        ImageIO.write(img, "png", new File(name));
    }

    public static void main(String[] a) throws Exception {
        String out = a[0];
        int[][] sizes = {{1300, 600}, {1000, 480}, {820, 400}};
        for (int[] sz : sizes) {
            int w = sz[0], h = sz[1];
            String t = out + "/" + w + "_";
            GameView g = new GameView(new Context());
            g.size(w, h);
            g.setMode(GameView.TUNER);
            shot(g, w, h, t + "tuner_idle.png");
            g.pluck(); SystemClock.advance(200);
            for (int i = 0; i < 4; i++) { SystemClock.advance(93); g.tuner(Dsp.hz(39.7), 0.05); }
            shot(g, w, h, t + "tuner_flat.png");
            g.pluck(); SystemClock.advance(200);
            for (int i = 0; i < 6; i++) { SystemClock.advance(93); g.tuner(Dsp.hz(40.02), 0.05); }
            shot(g, w, h, t + "tuner_intune.png");
            SystemClock.advance(1600);
            g.pluck(); SystemClock.advance(200);
            for (int i = 0; i < 4; i++) { SystemClock.advance(93); g.tuner(Dsp.hz(40), 0.05); }
            shot(g, w, h, t + "tuner_wrong.png");
            for (int s = 1; s < 6; s++) {
                g.pluck(); SystemClock.advance(200);
                for (int i = 0; i < 6; i++) { SystemClock.advance(93); g.tuner(Dsp.hz(Chords.OPEN[s]), 0.05); }
                SystemClock.advance(1600);
            }
            shot(g, w, h, t + "tuner_done.png");

            g.setMode(GameView.LEARN);
            for (int i = 0; i < 6; i++) { SystemClock.advance(100); g.onDraw(new Canvas(new BufferedImage(w, h, 1))); }
            shot(g, w, h, t + "learn.png");
            g.setMode(GameView.PLAY);
            for (int i = 0; i < 12; i++) g.press(0);
            for (int i = 0; i < 60; i++) { SystemClock.advance(100); g.onDraw(new Canvas(new BufferedImage(w, h, 1))); }
            shot(g, w, h, t + "play20.png");

            g.setMode(GameView.CHORD);
            int[] which = {0, 1, 2, 5, 7, 9, 14, 18};
            g.chordScroll = 0;
            for (int c : which) { g.selectChord(c); shot(g, w, h, t + "chord_" + Chords.NAMES[c] + ".png"); }
        }
    }
}
