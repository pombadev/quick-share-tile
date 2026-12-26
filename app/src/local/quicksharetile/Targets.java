package local.quicksharetile;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import java.util.List;

/** The Quick Share screens this tablet may have. A target is "package/class" or "action:NAME". */
final class Targets {
    static final String SAMSUNG = "com.samsung.android.app.sharelive";
    static final String GMS = "com.google.android.gms";
    /** Tried in this order: Google first, Samsung as the fallback. */
    private static final String[] KNOWN = {
        GMS + "/" + GMS + ".nearby.sharing.ReceiveSurfaceActivity",
        "action:" + GMS + ".RECEIVE_NEARBY",
        SAMSUNG + "/" + SAMSUNG + ".presentation.main.TileServiceMainActivity",
    };

    static String saved(Context c) {
        return c.getSharedPreferences("p", 0).getString("target", null);
    }

    static void save(Context c, String target) {
        c.getSharedPreferences("p", 0).edit().putString("target", target).apply();
    }

    static boolean open(Activity a, String target) {
        Intent i = new Intent();
        if (target.startsWith("action:")) {
            i.setAction(target.substring(7)).setPackage(GMS).setType("*/*");
        } else {
            int s = target.indexOf('/');
            i.setClassName(target.substring(0, s), target.substring(s + 1));
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            a.startActivity(i);
            return true;
        } catch (RuntimeException e) { // screen not found, or not open to other apps
            return false;
        }
    }

    static boolean openBest(Activity a) {
        String s = saved(a);
        if (s != null && open(a, s)) return true;
        for (String t : KNOWN) if (open(a, t)) return true;
        return false;
    }

    /** Known screens first, then any other openable sharing screens found on this device. */
    static List<String> all(Context c) {
        List<String> out = new ArrayList<>();
        List<String> found = new ArrayList<>();
        for (String pkg : new String[] {SAMSUNG, GMS}) {
            try {
                PackageInfo p = c.getPackageManager().getPackageInfo(pkg, PackageManager.GET_ACTIVITIES);
                if (p.activities == null) continue;
                for (ActivityInfo x : p.activities) {
                    if (!x.exported || x.permission != null) continue;
                    if (pkg.equals(GMS) && !x.name.contains("nearby.sharing")) continue;
                    found.add(pkg + "/" + x.name);
                }
            } catch (Exception e) { /* package absent, or its list is too large */ }
        }
        for (String k : KNOWN) if (k.startsWith("action:") || found.contains(k)) out.add(k);
        for (String f : found) if (!out.contains(f)) out.add(f);
        return out;
    }
}
