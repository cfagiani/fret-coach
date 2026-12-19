package com.fretcoach;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;

public class MainActivity extends Activity implements GameView.Host {
    private GameView game;
    private LinearLayout tabs, controls;
    private volatile boolean running;
    private volatile double tuneTarget = -1;
    private Thread mic;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        game = new GameView(this);
        tabs = new LinearLayout(this);
        controls = new LinearLayout(this);
        for (int i = 0; i < GameView.TABS.length; i++) {
            final int id = i;
            tabs.addView(button(GameView.TABS[i], new View.OnClickListener() {
                public void onClick(View v) { game.setMode(id); }
            }), params());
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(18, 20, 28));
        root.addView(tabs);
        root.addView(controls);
        root.addView(game, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        game.setHost(this);
        if (!allowed()) requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
    }

    private LinearLayout.LayoutParams params() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(2, 2, 2, 2);
        return p;
    }

    private Button button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(Color.WHITE);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(8, pad, 8, pad);
        b.setOnClickListener(l);
        return b;
    }

    /** Highlights the current tab and shows the buttons that belong to it. */
    public void controls(int mode, String[] labels) {
        for (int i = 0; i < tabs.getChildCount(); i++)
            tabs.getChildAt(i).setBackgroundColor(i == mode ? Color.rgb(40, 110, 200) : Color.rgb(60, 64, 80));
        controls.removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            final int id = i;
            Button b = button(labels[i], new View.OnClickListener() {
                public void onClick(View v) { game.press(id); }
            });
            b.setBackgroundColor(Color.rgb(85, 90, 110));
            controls.addView(b, params());
        }
    }

    /** The tuner tells the listener which note to expect, so it can search near it. */
    public void target(double midi) { tuneTarget = midi; }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    private boolean allowed() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    @Override protected void onResume() { super.onResume(); startMic(); }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] results) {
        if (allowed()) startMic();
        else game.error("Microphone permission is needed. Enable it in Settings, then reopen.");
    }

    @Override protected void onPause() {
        super.onPause();
        running = false;
        if (mic != null) {
            try { mic.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            mic = null;
        }
        game.pause();
    }

    private void startMic() {
        if (mic != null || !allowed()) return;
        running = true;
        mic = new Thread(new Runnable() {
            public void run() { listen(); }
        });
        mic.start();
    }

    private void listen() {
        // Lint's MissingPermission check wants the permission test and the SecurityException handler right here.
        if (!allowed()) {
            post("Microphone permission is needed. Enable it in Settings, then reopen.");
            return;
        }
        final int sr = 44100;
        int min = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        AudioRecord rec;
        try {
            rec = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,  // no automatic gain
                    sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 8192));
        } catch (SecurityException e) {
            post("Microphone permission is needed. Enable it in Settings, then reopen.");
            return;
        }
        if (rec.getState() != AudioRecord.STATE_INITIALIZED) {
            rec.release();
            post("Could not open the microphone.");
            return;
        }
        final long[] count = new long[1];
        final Listener listener = new Listener(sr, new Listener.Events() {
            // Converts the sample position of a strike into phone clock time.
            private long when(long onset) { return SystemClock.uptimeMillis() - (count[0] - onset) * 1000 / sr; }
            public void note(long onset, final double midi) {
                final long t = when(onset);
                game.post(new Runnable() { public void run() { game.note(midi, t); } });
            }
            public void chord(long onset, final int chord) {
                game.post(new Runnable() { public void run() { game.chord(chord); } });
            }
            public void tuner(final double hz, final double level) {
                game.post(new Runnable() { public void run() { game.tuner(hz, level); } });
            }
            public void pluck() {
                game.post(new Runnable() { public void run() { game.pluck(); } });
            }
        });
        short[] in = new short[512];
        float[] buf = new float[512];
        try {
            rec.startRecording();
        } catch (SecurityException e) {
            rec.release();
            post("Microphone permission is needed. Enable it in Settings, then reopen.");
            return;
        }
        while (running) {
            int n = rec.read(in, 0, in.length);
            if (n < 0) { post("The microphone stopped. Reopen the app."); break; }
            for (int i = 0; i < n; i++) buf[i] = in[i] / 32768f;
            count[0] += n;
            listener.setTarget(tuneTarget);
            listener.feed(buf, n);
        }
        rec.stop();
        rec.release();
    }

    private void post(final String message) {
        game.post(new Runnable() { public void run() { game.error(message); } });
    }
}
