package android.graphics;
import java.awt.Font;
import java.awt.font.FontRenderContext;
public class Paint {
    public static final int ANTI_ALIAS_FLAG = 1;
    public enum Style { FILL, STROKE, FILL_AND_STROKE }
    public enum Align { LEFT, CENTER, RIGHT }
    int color; float size = 12, stroke = 1; Style style = Style.FILL; Align align = Align.LEFT;
    public Paint(int f) {}
    public void setColor(int c) { color = c; }
    public void setTextSize(float s) { size = s; }
    public void setTextAlign(Align a) { align = a; }
    public void setStyle(Style s) { style = s; }
    public void setStrokeWidth(float w) { stroke = w; }
    Font font() { return new Font(Font.SANS_SERIF, Font.PLAIN, 1).deriveFont(size); }
    public float measureText(String t) {
        return (float) font().getStringBounds(t, new FontRenderContext(null, true, true)).getWidth();
    }
}
