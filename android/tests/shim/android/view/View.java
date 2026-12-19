package android.view;
import android.content.Context;
import android.graphics.Canvas;
public class View {
    private int w, h;
    public View(Context c) {}
    public int getWidth() { return w; }
    public int getHeight() { return h; }
    public void size(int w, int h) { this.w = w; this.h = h; }  // shim only
    public void invalidate() {}
    public void postInvalidateOnAnimation() {}
    public boolean post(Runnable r) { r.run(); return true; }
    public boolean postDelayed(Runnable r, long ms) { android.os.SystemClock.schedule(r, ms); return true; }
    protected void onDraw(Canvas c) {}
    public boolean onTouchEvent(MotionEvent e) { return false; }
}
