package local.quicksharetile;

import android.app.Activity;
import android.app.StatusBarManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.function.Consumer;

public class MainActivity extends Activity {
    private static final int FILL = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private LinearLayout page;
    private boolean failed, expanded;
    private int bg, card, primary, onPrimary, tonal, onTonal, ink, muted;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        failed = getIntent().getBooleanExtra("failed", false);
        expanded = b != null ? b.getBoolean("expanded") : failed;
        pickColors();

        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(48), dp(24), dp(32));
        // Keep a comfortable column width on tablets instead of stretching edge to edge.
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, dp(560));
        FrameLayout center = new FrameLayout(this);
        center.addView(page, new FrameLayout.LayoutParams(width, WRAP, Gravity.CENTER_HORIZONTAL));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);
        scroll.setFillViewport(true);
        scroll.addView(center, new FrameLayout.LayoutParams(FILL, WRAP));
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        draw();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        failed = i.getBooleanExtra("failed", false);
        if (failed) expanded = true;
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putBoolean("expanded", expanded);
    }

    private void draw() {
        page.removeAllViews();

        ImageView badge = icon(DeviceIcon.get(this), onPrimary);
        badge.setBackground(shape(primary, 24));
        badge.setPadding(dp(18), dp(18), dp(18), dp(18));
        page.addView(badge, new LinearLayout.LayoutParams(dp(72), dp(72)));

        page.addView(label("Quick Share Tile", 32, ink, true), gap(24));
        page.addView(label(failed ? "Quick Share didn\u2019t open. Try another screen below."
                : "Open Quick Share straight from your Quick Settings.", 16, muted, false), gap(8));

        boolean added = getSharedPreferences("p", 0).getBoolean("added", false);
        if (added) {
            page.addView(note("\u2713  Tile is in your Quick Settings"), gap(32));
        } else if (Build.VERSION.SDK_INT >= 33) {
            page.addView(pill("Add tile", primary, onPrimary, new View.OnClickListener() {
                @Override public void onClick(View v) { addTile(); }
            }), gap(32));
        } else {
            page.addView(note("Swipe down twice, tap Edit, then drag Quick Share into your tiles."), gap(32));
        }
        page.addView(pill("Open Quick Share", added ? primary : tonal, added ? onPrimary : onTonal,
                new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!Targets.openBest(MainActivity.this)) {
                    failed = expanded = true;
                    draw();
                }
            }
        }), gap(12));

        page.addView(screensCard(), gap(32));
    }

    private View screensCard() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(shape(card, 28));
        c.setPadding(dp(8), dp(8), dp(8), dp(8));

        c.addView(row("Opens the wrong screen?", expanded ? "Tap one to open it and use it for the tile"
                : "Choose a different one", expanded ? "\u2212" : "+", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                expanded = !expanded;
                draw();
            }
        }));
        if (!expanded) return c;

        final String saved = Targets.saved(this);
        c.addView(row("Automatic", "Best match for this device", saved == null ? "\u2713" : "",
                saved == null, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Targets.save(MainActivity.this, null);
                draw();
            }
        }));
        for (final String t : Targets.all(this)) {
            boolean on = t.equals(saved);
            c.addView(row(friendly(t), t.startsWith(Targets.SAMSUNG) ? "Samsung" : "Google",
                    on ? "\u2713" : "", on, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (Targets.open(MainActivity.this, t)) {
                        Targets.save(MainActivity.this, t);
                        failed = false;
                        draw();
                    } else toast("That screen can\u2019t be opened");
                }
            }));
        }
        return c;
    }

    private static String friendly(String t) {
        String n = t.substring(t.lastIndexOf('.') + 1);
        if (n.equals("TileServiceMainActivity")) return "Quick Share";
        if (n.equals("ReceiveSurfaceActivity")) return "Receive";
        if (n.equals("RECEIVE_NEARBY")) return "Receive (alternative)";
        n = n.replaceAll("Activity$", "").replaceAll("([a-z0-9])([A-Z])", "$1 $2");
        return n.isEmpty() ? "Other" : n;
    }

    private void addTile() {
        try {
            StatusBarManager m = (StatusBarManager) getSystemService("statusbar");
            m.requestAddTileService(new ComponentName(this, ShareTileService.class), "Quick Share",
                    DeviceIcon.get(this),
                    new java.util.concurrent.Executor() {
                        @Override public void execute(Runnable r) { runOnUiThread(r); }
                    },
                    new Consumer<Integer>() {
                        @Override public void accept(Integer r) {
                            if (r == 1 || r == 2) {
                                getSharedPreferences("p", 0).edit().putBoolean("added", true).apply();
                                draw();
                            } else toast("Not added. You can drag it in from the Edit screen.");
                        }
                    });
        } catch (RuntimeException e) {
            toast("Drag it in from the Quick Settings Edit screen");
        }
    }

    // ---- look ----

    private void pickColors() {
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        if (dark) {
            bg = sys("neutral1_900", 0xFF0F1513);        card = sys("neutral1_800", 0xFF1D2523);
            primary = sys("accent1_200", 0xFF82D5C6);    onPrimary = sys("accent1_800", 0xFF00382F);
            tonal = sys("accent2_700", 0xFF334B46);      onTonal = sys("accent2_100", 0xFFCDE8E0);
            ink = sys("neutral1_100", 0xFFDEE4E1);       muted = sys("neutral2_200", 0xFFBEC9C5);
        } else {
            bg = sys("neutral1_50", 0xFFF4FBF8);         card = sys("neutral1_0", 0xFFFFFFFF);
            primary = sys("accent1_600", 0xFF00695C);    onPrimary = sys("accent1_0", 0xFFFFFFFF);
            tonal = sys("accent2_100", 0xFFCDE8E0);      onTonal = sys("accent2_900", 0xFF06201B);
            ink = sys("neutral1_900", 0xFF171D1B);       muted = sys("neutral2_700", 0xFF3F4946);
        }
        int flags = 0;
        if (!dark) flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (Build.VERSION.SDK_INT >= 26 ? 0x10 : 0);
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(!dark && Build.VERSION.SDK_INT < 26 ? Color.BLACK : bg);
    }

    /** Wallpaper-based system color on Android 12+, otherwise the built-in teal palette. */
    private int sys(String name, int fallback) {
        if (Build.VERSION.SDK_INT < 31) return fallback;
        int id = getResources().getIdentifier("system_" + name, "color", "android");
        return id == 0 ? fallback : getColor(id);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private Drawable pressable(int color, int radius, int over) {
        return new RippleDrawable(ColorStateList.valueOf((over & 0xFFFFFF) | 0x24000000),
                shape(color, radius), shape(Color.WHITE, radius));
    }

    private LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(FILL, WRAP);
        p.topMargin = dp(top);
        return p;
    }

    private ImageView icon(Icon image, int tint) {
        ImageView v = new ImageView(this);
        v.setImageIcon(image);
        v.setImageTintList(ColorStateList.valueOf(tint));
        return v;
    }

    private TextView label(String s, int sp, int color, boolean strong) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (strong) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    private View note(String s) {
        TextView t = label(s, 15, onTonal, true);
        t.setBackground(shape(tonal, 20));
        t.setPadding(dp(20), dp(16), dp(20), dp(16));
        return t;
    }

    private View pill(String s, int fill, int color, View.OnClickListener l) {
        TextView t = label(s, 16, color, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(56));
        t.setBackground(pressable(fill, 28, color));
        t.setFocusable(true);
        t.setOnClickListener(l);
        return t;
    }

    private View row(String title, String sub, String mark, boolean on, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(64));
        r.setPadding(dp(16), dp(10), dp(16), dp(10));
        r.setBackground(pressable(on ? tonal : card, 20, ink));
        r.setFocusable(true);
        r.setSelected(on);
        r.setOnClickListener(l);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(label(title, 16, on ? onTonal : ink, true));
        words.addView(label(sub, 14, on ? onTonal : muted, false));
        r.addView(words, new LinearLayout.LayoutParams(0, WRAP, 1));
        r.addView(label(mark, 22, on ? onTonal : muted, false));
        return r;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
