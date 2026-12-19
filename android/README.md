# FretCoach (starter)
- Open this folder in Android Studio (Gradle files are untested), or run ./build.sh on Ubuntu.
- Listening logic: Dsp.java, Chords.java, Listener.java. Screens: GameView.java. Mic and buttons: MainActivity.java.
- Splash screen: SplashActivity.java shows logo.png (res/drawable-nodpi/logo.png) on launch; launcher icon art generated from icon.png into res/mipmap-*.
- Songs are the SONG array in GameView.java: {string 0-5 from low E, fret, beats}.
- Tuner: TUNE_FRET in GameView.java sets the fret to hold for each string (all 0 = open strings).
- FingeringTest.java checks every chord fingering is physically playable.
- Tests (no phone needed; PlayTest.java plays the whole song into the real listener and scorer):
  - Audio: javac -d /tmp/t app/src/main/java/com/fretcoach/{Dsp,Chords,Listener}.java tests/DspTest.java && java -cp /tmp/t DspTest
  - Screens: compile tests/shim (a desktop stand-in for Android drawing) with GameView.java and tests/GameViewTest.java or tests/Render.java.
