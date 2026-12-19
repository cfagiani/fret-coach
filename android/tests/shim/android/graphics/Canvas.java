package android.graphics;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
public class Canvas {
    public final BufferedImage img;
    private final Graphics2D g;
    public Canvas(BufferedImage i) {
        img = i;
        g = i.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
    private final java.util.ArrayDeque<Shape> clips = new java.util.ArrayDeque<Shape>();
    public int save() { clips.push(g.getClip() == null ? new Rectangle(0, 0, img.getWidth(), img.getHeight()) : g.getClip()); return clips.size(); }
    public void restore() { g.setClip(clips.pop()); }
    public boolean clipRect(float l, float t, float r, float b) { g.clip(new Rectangle2D.Float(l, t, r - l, b - t)); return true; }
    private void use(Paint p) {
        g.setColor(new java.awt.Color(p.color, true));
        g.setStroke(new BasicStroke(p.stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
    }
    private void shape(Shape s, Paint p) { use(p); if (p.style == Paint.Style.STROKE) g.draw(s); else g.fill(s); }
    public void drawColor(int c) { g.setColor(new java.awt.Color(c, true)); g.fillRect(0, 0, img.getWidth(), img.getHeight()); }
    public void drawRect(float l, float t, float r, float b, Paint p) { shape(new Rectangle2D.Float(l, t, r - l, b - t), p); }
    public void drawRoundRect(float l, float t, float r, float b, float rx, float ry, Paint p) {
        shape(new RoundRectangle2D.Float(l, t, r - l, b - t, rx * 2, ry * 2), p);
    }
    public void drawCircle(float x, float y, float r, Paint p) { shape(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r), p); }
    public void drawLine(float a, float b, float c, float d, Paint p) { use(p); g.draw(new Line2D.Float(a, b, c, d)); }
    public void drawText(String s, float x, float y, Paint p) {
        use(p);
        g.setFont(p.font());
        float w = p.measureText(s);
        g.drawString(s, p.align == Paint.Align.CENTER ? x - w / 2 : p.align == Paint.Align.RIGHT ? x - w : x, y);
    }
}
