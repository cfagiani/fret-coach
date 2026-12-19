package com.fretcoach;

import android.content.SharedPreferences;
import java.util.ArrayList;

/** Preset chord progressions, plus the player's own progression (kept between sessions). */
public final class Progressions {
    public static final int MAX_CUSTOM = 8;

    /** {pattern, chords...}: the pattern is the Roman-numeral shape, then the chords in one key. */
    static final String[][] PRESETS = {
        {"I-IV-V", "C", "F", "G"},
        {"I-IV-V", "G", "C", "D"},
        {"I-IV-V", "E", "A", "B"},
        {"I-V-vi-IV", "G", "D", "Em", "C"},
        {"I-V-vi-IV", "C", "G", "Am", "F"},
        {"vi-IV-I-V", "Am", "F", "C", "G"},
        {"I-vi-IV-V", "C", "Am", "F", "G"},
        {"I-vi-IV-V", "E", "C#m", "A", "B"},
        {"I-bVII-IV", "E", "D", "A"},
        {"I-bVII-IV", "C", "Bb", "F"},
        {"i-bVII-bVI-V", "Am", "G", "F", "E"}};

    /** Mood of each pattern, shown under the chord diagram. */
    static final String[][] NOTES = {
        {"I-IV-V", "Classic rock and garage rock. Straightforward and driving: good for practising chord changes."},
        {"I-V-vi-IV", "Anthemic pop-rock, big sing-along energy."},
        {"vi-IV-I-V", "The same four chords as I-V-vi-IV, starting on the minor chord for a darker, moodier sound."},
        {"I-vi-IV-V", "50s doo-wop. A throwback feel that works with crisp strumming."},
        {"I-bVII-IV", "Gritty, bluesy rock: the flat 7th gives instant attitude."},
        {"i-bVII-bVI-V", "Dramatic minor descent: a stepping-down bass line for heavier, cinematic sections."}};

    private Progressions() {}

    public static int count() { return PRESETS.length; }

    public static String pattern(int p) { return PRESETS[p][0]; }

    /** The preset's chords as indexes into Chords. */
    public static int[] chords(int p) {
        int[] out = new int[PRESETS[p].length - 1];
        for (int i = 0; i < out.length; i++) out[i] = Chords.index(PRESETS[p][i + 1]);
        return out;
    }

    /** "C - F - G" */
    public static String label(int[] chords) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < chords.length; i++) b.append(i > 0 ? " - " : "").append(Chords.NAMES[chords[i]]);
        return b.toString();
    }

    public static String describe(int p) {
        for (String[] n : NOTES) if (n[0].equals(PRESETS[p][0])) return n[1];
        return "";
    }

    // ---- the player's own progression

    public static ArrayList<Integer> loadCustom(SharedPreferences prefs) {
        ArrayList<Integer> list = new ArrayList<Integer>();
        String saved = prefs.getString("myprog", "");
        if (saved.length() == 0) return list;
        for (String part : saved.split(",")) {
            try {
                int c = Integer.parseInt(part);
                if (c >= 0 && c < Chords.NAMES.length && list.size() < MAX_CUSTOM) list.add(c);
            } catch (NumberFormatException ignored) { }
        }
        return list;
    }

    public static void saveCustom(SharedPreferences prefs, ArrayList<Integer> list) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < list.size(); i++) b.append(i > 0 ? "," : "").append(list.get(i));
        prefs.edit().putString("myprog", b.toString()).apply();
    }
}
