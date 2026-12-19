package android.content;
import java.util.*;
public class Context {
    public static final int MODE_PRIVATE = 0;
    private final Map<String, Object> m = new HashMap<String, Object>();
    public SharedPreferences getSharedPreferences(String n, int mode) {
        return new SharedPreferences() {
            public int getInt(String k, int d) { return m.containsKey(k) ? (Integer) m.get(k) : d; }
            public String getString(String k, String d) { return m.containsKey(k) ? (String) m.get(k) : d; }
            public Editor edit() {
                return new Editor() {
                    public Editor putInt(String k, int v) { m.put(k, v); return this; }
                    public Editor putString(String k, String v) { m.put(k, v); return this; }
                    public void apply() {}
                };
            }
        };
    }
}
