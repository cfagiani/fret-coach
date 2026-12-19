package android.os;
import java.util.*;
public class SystemClock {
    private static long now = 100000;
    private static final List<Object[]> q = new ArrayList<Object[]>();
    public static long uptimeMillis() { return now; }
    public static void schedule(Runnable r, long ms) { q.add(new Object[]{now + ms, r}); }
    /** Moves the fake clock forward, running anything that came due. */
    public static void advance(long ms) {
        long end = now + ms;
        for (;;) {
            Object[] due = null;
            for (Object[] t : q) if ((Long) t[0] <= end && (due == null || (Long) t[0] < (Long) due[0])) due = t;
            if (due == null) break;
            q.remove(due);
            now = Math.max(now, (Long) due[0]);
            ((Runnable) due[1]).run();
        }
        now = end;
    }
}
