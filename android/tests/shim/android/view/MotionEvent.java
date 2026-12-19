package android.view;
public class MotionEvent {
    public static final int ACTION_DOWN = 0, ACTION_UP = 1, ACTION_MOVE = 2;
    private final int a; private final float x, y;
    public MotionEvent(int a, float x, float y) { this.a = a; this.x = x; this.y = y; }
    public int getAction() { return a; }
    public float getX() { return x; }
    public float getY() { return y; }
}
