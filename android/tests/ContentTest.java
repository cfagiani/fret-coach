package com.fretcoach;

/** The content tables are valid data the game logic can rely on: standard
 *  tuning, the open-chord library, the built-in song, the tempo ladder and
 *  the mode tabs. */
public class ContentTest {
    static int fails, checks;
    static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FAIL " + what); } }

    public static void main(String[] args) {
        // Standard tuning only (D-standard-tuning): low E to high E, open strings.
        check(Chords.OPEN.length == 6, "six strings");
        int[] std = {40, 45, 50, 55, 59, 64};  // E2 A2 D3 G3 B3 E4
        for (int s = 0; s < 6; s++)
            check(Chords.OPEN[s] == std[s], "string " + s + " opens at midi " + Chords.OPEN[s]);
        check(GameView.TUNE_FRET.length == 6, "a tune fret per string");
        for (int s = 0; s < 6; s++)
            check(GameView.TUNE_FRET[s] == 0, "string " + s + " is tuned open");

        // The chord library: 28 open chords with consistent tables.
        check(Chords.NAMES.length == 28, "28 chords: " + Chords.NAMES.length);
        for (int c = 0; c < Chords.NAMES.length; c++) {
            check(Chords.FRETS[c].length == 6 && Chords.FINGERS[c].length == 6,
                    Chords.NAMES[c] + " has six strings");
            check(Chords.FULL[c] != null && !Chords.FULL[c].equals(""), Chords.NAMES[c] + " has a display name");
            for (int s = 0; s < 6; s++) {
                int f = Chords.FRETS[c][s];
                check(f == -1 || (f >= 0 && f <= 22), Chords.NAMES[c] + " string " + s + " fret " + f);
            }
        }

        // The built-in song: every note names a real string, fret and beats.
        check(GameView.SONG.length > 0, "the song has notes");
        for (int i = 0; i < GameView.SONG.length; i++) {
            int[] n = GameView.SONG[i];
            check(n.length == 3, "song note " + i + " has string, fret and beats");
            check(n[0] >= 0 && n[0] <= 5, "song note " + i + " string " + n[0]);
            check(n[1] >= 0 && n[1] <= 22, "song note " + i + " fret " + n[1]);
            check(n[2] >= 1, "song note " + i + " beats " + n[2]);
        }

        // The tempo ladder climbs and the default tempo sits on it.
        check(GameView.SPEEDS.length > 1, "the tempo ladder has steps");
        for (int i = 1; i < GameView.SPEEDS.length; i++)
            check(GameView.SPEEDS[i] > GameView.SPEEDS[i - 1],
                    "tempo " + GameView.SPEEDS[i] + " above " + GameView.SPEEDS[i - 1]);
        boolean onLadder = false;
        for (int v : GameView.SPEEDS) if (v == 60) onLadder = true;
        check(onLadder, "the default tempo 60 is on the ladder");

        // The five mode tabs, in mode order.
        String[] want = {"Tuner", "Learn notes", "Play song", "Chords", "Progressions"};
        check(GameView.TABS.length == 5, "five tabs");
        for (int i = 0; i < 5 && i < GameView.TABS.length; i++)
            check(GameView.TABS[i].equals(want[i]), "tab " + i + " is '" + GameView.TABS[i] + "'");

        System.out.println((checks - fails) + "/" + checks + " passed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
