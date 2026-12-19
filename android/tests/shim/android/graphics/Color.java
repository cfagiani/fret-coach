package android.graphics;
public class Color {
    public static final int BLACK = 0xFF000000, DKGRAY = 0xFF444444, GRAY = 0xFF888888, LTGRAY = 0xFFCCCCCC,
            WHITE = 0xFFFFFFFF, RED = 0xFFFF0000, GREEN = 0xFF00FF00;
    public static int rgb(int r, int g, int b) { return 0xFF000000 | r << 16 | g << 8 | b; }
}
