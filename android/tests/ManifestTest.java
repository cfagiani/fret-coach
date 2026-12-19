package com.fretcoach;

import java.io.File;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** The manifest wiring the app depends on: the microphone permission, an
 *  exported launcher splash activity and a main activity that stays private.
 *  Run from the android/ directory (or pass the manifest path as argument). */
public class ManifestTest {
    static int fails, checks;
    static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FAIL " + what); } }

    static boolean hasPermission(Document doc, String permission) {
        NodeList uses = doc.getElementsByTagName("uses-permission");
        for (int i = 0; i < uses.getLength(); i++) {
            Element e = (Element) uses.item(i);
            if (permission.equals(e.getAttribute("android:name"))) return true;
        }
        return false;
    }

    static Element activityNamed(Document doc, String name) {
        NodeList acts = doc.getElementsByTagName("activity");
        for (int i = 0; i < acts.getLength(); i++) {
            Element e = (Element) acts.item(i);
            if (name.equals(e.getAttribute("android:name"))) return e;
        }
        return null;
    }

    static boolean launches(Element activity) {
        NodeList filters = activity.getElementsByTagName("intent-filter");
        for (int i = 0; i < filters.getLength(); i++) {
            Element f = (Element) filters.item(i);
            boolean main = false, launcher = false;
            NodeList actions = f.getElementsByTagName("action");
            for (int j = 0; j < actions.getLength(); j++)
                if ("android.intent.action.MAIN".equals(((Element) actions.item(j)).getAttribute("android:name"))) main = true;
            NodeList cats = f.getElementsByTagName("category");
            for (int j = 0; j < cats.getLength(); j++)
                if ("android.intent.category.LAUNCHER".equals(((Element) cats.item(j)).getAttribute("android:name"))) launcher = true;
            if (main && launcher) return true;
        }
        return false;
    }

    public static void main(String[] args) throws Exception {
        File manifest = new File(args.length > 0 ? args[0] : "app/src/main/AndroidManifest.xml");
        check(manifest.isFile(), "manifest found at " + manifest.getPath());
        if (!manifest.isFile()) { System.exit(1); }

        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        Document doc = f.newDocumentBuilder().parse(manifest);

        // The listening modes need the microphone.
        check(hasPermission(doc, "android.permission.RECORD_AUDIO"), "RECORD_AUDIO permission declared");

        // The launcher is the splash screen; the shell it opens stays private.
        Element splash = activityNamed(doc, ".SplashActivity");
        check(splash != null, "splash activity declared");
        if (splash != null) {
            check("true".equals(splash.getAttribute("android:exported")), "splash activity exported");
            check(launches(splash), "splash activity is the launcher");
        }
        Element main = activityNamed(doc, ".MainActivity");
        check(main != null, "main activity declared");
        if (main != null) {
            check("false".equals(main.getAttribute("android:exported")), "main activity not exported");
            check(!launches(main), "main activity is not a launcher");
        }

        System.out.println((checks - fails) + "/" + checks + " passed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
