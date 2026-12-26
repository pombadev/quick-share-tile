package local.quicksharetile;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;

/** Reads the tile icon from the Quick Share installed on this device. Nothing is bundled here. */
final class DeviceIcon {
    static Icon get(Context c) {
        Bitmap b = load(c);
        return b != null ? Icon.createWithBitmap(b) : Icon.createWithResource(c, R.drawable.ic_tile);
    }

    private static Bitmap load(Context c) {
        PackageManager pm = c.getPackageManager();
        for (String pkg : new String[] {Targets.SAMSUNG, Targets.GMS}) {
            try {
                Intent i = new Intent("android.service.quicksettings.action.QS_TILE").setPackage(pkg);
                // Include disabled tiles: the built-in one may be switched off on this device.
                for (ResolveInfo r : pm.queryIntentServices(i, 0x200 /* MATCH_DISABLED_COMPONENTS */)) {
                    String name = r.serviceInfo.name.toLowerCase(java.util.Locale.ROOT);
                    if (pkg.equals(Targets.GMS) && !name.contains("sharing")) continue;
                    int res = r.serviceInfo.icon;
                    if (res == 0) continue;
                    Drawable d = pm.getDrawable(pkg, res, r.serviceInfo.applicationInfo);
                    Bitmap b = d == null ? null : render(d);
                    if (b != null) return b;
                }
            } catch (RuntimeException e) { /* try the next one */ }
        }
        return null;
    }

    /** Tiles are tinted one color, so reject blank images and solid blocks. */
    private static Bitmap render(Drawable d) {
        int n = 96, solid = 0;
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        d = d.mutate();
        d.setBounds(0, 0, n, n);
        d.draw(new Canvas(b));
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++)
            if (Color.alpha(b.getPixel(x, y)) > 128) solid++;
        return solid < n * n / 50 || solid > n * n * 7 / 10 ? null : b;
    }
}
