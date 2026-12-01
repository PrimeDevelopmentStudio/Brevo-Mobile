package com.razxmobile.game.ui.spawn;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.razxmobile.game.R;

import java.util.ArrayList;
import java.util.List;

/**
 * BrevoMobile RP - in-game spawn selection.
 * Opened by the gamemode with the chat line
 *   ~em~spawn|seconds|Name_Surname|exit|bus|house|apartment|faction|family
 * Every option field is "1,x,y" (open, with a map pin), "1" (open, no street position),
 * "0" (not available) or "2" (family only: in a family without a house).
 * Left: flat map. Right: the 6 options and the SPAWN button with an auto-spawn countdown.
 * The choice goes back as /brevomobilespawn <id>; the server answers ~em~spawnok or ~em~spawnerr|text.
 */
public final class BrevoMobileSpawnSelect {

    public interface Sender { void send(String command); }

    private static final int C_BG = 0xF2070709;
    private static final int C_PANEL = 0xFF101117;
    private static final int C_LINE = 0x1AFFFFFF;
    private static final int C_TEXT = 0xFFF2F1F5;
    private static final int C_MUTED = 0xFF8A8D9C;
    private static final int C_ACCENT = 0xFFFF2D55;
    private static final int C_PIN = 0xFF8A90A6;

    /** id, short code, title, text when open, text when closed */
    private static final String[][] DEFS = {
            {"1", "EX", "Exit point", "Where you left the game", "No exit point saved yet"},
            {"2", "BS", "Bus stand", "Central bus station", ""},
            {"3", "HS", "House", "Inside your house", "You do not own a house"},
            {"4", "AP", "Apartment", "Inside your apartment", "You do not have an apartment"},
            {"5", "FC", "Faction", "Your faction base", "You are not in a faction"},
            {"6", "FM", "Family", "Your family house", "You are not in a family"},
    };

    private static BrevoMobileSpawnSelect current;

    private final Activity a;
    private final Sender sender;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<Option> options = new ArrayList<>();
    private FrameLayout root;
    private BrevoMobileSpawnMapView map;
    private LinearLayout list;
    private TextView spawnBtn, timerText, error, infoTitle, infoText;
    private ProgressBar spin, timerBar;
    private int chosen = -1, secondsLeft, totalSeconds;
    private boolean sent;

    private static final class Option {
        int id, pin = -1;
        boolean open;
        String code, title, note;
        LinearLayout card;
        TextView icon, check;
    }

    private BrevoMobileSpawnSelect(Activity a, Sender sender) { this.a = a; this.sender = sender; }

    // ------------------------------------------------------------------ entry points (UI thread)

    public static void show(Activity a, String data, Sender sender) {
        if (current != null) current.dismiss(false);
        current = new BrevoMobileSpawnSelect(a, sender);
        current.build(data == null ? "" : data);
    }

    public static void hide() { if (current != null) current.dismiss(true); }

    public static void error(String msg) { if (current != null) current.showError(msg); }

    // ------------------------------------------------------------------ build

    private void build(String data) {
        String[] p = data.split("\\|", -1);
        totalSeconds = secondsLeft = p.length > 0 ? clamp(parse(p[0], 45), 10, 120) : 45;

        ViewGroup content = a.findViewById(android.R.id.content);
        root = new FrameLayout(a);
        root.setClickable(true);                      // the game below gets no touches
        root.setBackgroundColor(C_BG);

        LinearLayout row = new LinearLayout(a);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        root.addView(row, new FrameLayout.LayoutParams(-1, -1));

        // ---------- map
        FrameLayout mapBox = new FrameLayout(a);
        mapBox.setBackground(round(C_PANEL, C_LINE, 10));
        mapBox.setClipToOutline(true);
        map = new BrevoMobileSpawnMapView(a);
        mapBox.addView(map, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout info = new LinearLayout(a);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), dp(8), dp(14), dp(9));
        info.setBackground(round(0xE60B0C11, C_LINE, 8));
        infoTitle = text("", 13, C_TEXT, R.font.montserrat_black);
        infoText = text("", 11, C_MUTED, R.font.roboto_regular);
        info.addView(infoTitle);
        info.addView(infoText);
        FrameLayout.LayoutParams il = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        il.setMargins(dp(12), dp(12), 0, 0);
        mapBox.addView(info, il);
        row.addView(mapBox, new LinearLayout.LayoutParams(0, -1, 1.6f));

        // ---------- side panel
        LinearLayout side = new LinearLayout(a);
        side.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, -1, 1f);
        sl.leftMargin = dp(14);
        row.addView(side, sl);

        side.addView(text("Choose spawn", 20, C_TEXT, R.font.montserrat_black));
        TextView sub = text("Where do you want to start?", 11, C_MUTED, R.font.roboto_regular);
        side.addView(sub);

        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        sc.addView(list);
        LinearLayout.LayoutParams scl = new LinearLayout.LayoutParams(-1, 0, 1f);
        scl.topMargin = dp(10);
        side.addView(sc, scl);

        error = text("", 11, 0xFFFF8A9C, R.font.roboto_medium);
        error.setVisibility(View.GONE);
        side.addView(error);

        timerText = text("", 10, C_MUTED, R.font.montserrat_bold);
        LinearLayout.LayoutParams ttl = new LinearLayout.LayoutParams(-1, -2);
        ttl.topMargin = dp(6);
        side.addView(timerText, ttl);
        timerBar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        timerBar.setMax(totalSeconds * 10);
        timerBar.setProgress(totalSeconds * 10);
        timerBar.setProgressTintList(ColorStateList.valueOf(C_ACCENT));
        timerBar.setProgressBackgroundTintList(ColorStateList.valueOf(0x22FFFFFF));
        LinearLayout.LayoutParams tbl = new LinearLayout.LayoutParams(-1, dp(3));
        tbl.topMargin = dp(4);
        side.addView(timerBar, tbl);

        FrameLayout btnBox = new FrameLayout(a);
        spawnBtn = text("SPAWN", 15, Color.WHITE, R.font.montserrat_black);
        spawnBtn.setGravity(Gravity.CENTER);
        spawnBtn.setLetterSpacing(0.08f);
        spawnBtn.setBackground(round(C_ACCENT, 0, 6));
        spawnBtn.setOnClickListener(v -> sendChoice());
        btnBox.addView(spawnBtn, new FrameLayout.LayoutParams(-1, -1));
        spin = new ProgressBar(a);
        spin.setIndeterminateTintList(ColorStateList.valueOf(Color.WHITE));
        spin.setVisibility(View.GONE);
        FrameLayout.LayoutParams spl = new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER_VERTICAL | Gravity.START);
        spl.leftMargin = dp(14);
        btnBox.addView(spin, spl);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, dp(46));
        bl.topMargin = dp(10);
        side.addView(btnBox, bl);

        // ---------- the 6 options
        for (int i = 0; i < DEFS.length; i++) addOption(DEFS[i], p.length > 2 + i ? p[2 + i].trim() : "0");
        map.setOnPinTap(pin -> { for (int k = 0; k < options.size(); k++) if (options.get(k).pin == pin) choose(k, true); });

        content.addView(root, new FrameLayout.LayoutParams(-1, -1));
        root.setAlpha(0f);
        root.animate().alpha(1f).setDuration(250).start();

        int first = -1;
        for (int i = 0; i < options.size() && first < 0; i++) if (options.get(i).open) first = i;
        choose(first < 0 ? 1 : first, false);
        ui.postDelayed(tick, 100);
    }

    private void addOption(String[] def, String field) {
        Option o = new Option();
        o.id = Integer.parseInt(def[0]);
        o.code = def[1];
        o.title = def[2];
        String[] f = field.split(",");
        o.open = f.length > 0 && "1".equals(f[0]);
        if (o.id == 2) o.open = true;                               // bus stand is always open
        o.note = o.open ? def[3] : ("2".equals(f[0]) ? "Your family has no house yet" : def[4]);
        if (o.open && f.length >= 3) o.pin = map.addPin(parse(f[1], 0), parse(f[2], 0), o.title.toUpperCase(), C_PIN);
        else if (o.id == 2) o.pin = map.addPin(1866f, 2263f, "BUS STAND", C_PIN);

        LinearLayout card = new LinearLayout(a);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(8), dp(7), dp(10), dp(7));

        o.icon = text(o.code, 11, C_TEXT, R.font.montserrat_black);
        o.icon.setGravity(Gravity.CENTER);
        card.addView(o.icon, new LinearLayout.LayoutParams(dp(32), dp(32)));

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(o.title, 13, C_TEXT, R.font.montserrat_bold));
        col.addView(text(o.note, 10, o.open ? C_MUTED : 0xFF6A6C78, R.font.roboto_regular));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
        cl.leftMargin = dp(10);
        card.addView(col, cl);

        o.check = text(o.open ? "" : "LOCKED", 8, 0xFF6A6C78, R.font.montserrat_black);
        o.check.setLetterSpacing(0.1f);
        card.addView(o.check);

        if (!o.open) card.setAlpha(0.45f);
        final int index = options.size();
        card.setOnClickListener(v -> choose(index, true));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(5);
        list.addView(card, lp);
        o.card = card;
        options.add(o);
    }

    private void choose(int index, boolean user) {
        if (index < 0 || index >= options.size() || sent) return;
        Option o = options.get(index);
        if (!o.open) {                                        // locked: show why, keep the old choice
            showError(o.note + ".");
            return;
        }
        chosen = index;
        for (int i = 0; i < options.size(); i++) {
            Option x = options.get(i);
            boolean on = i == index;
            x.card.setBackground(on ? round(0x14FF2D55, C_ACCENT, 6) : round(0x08FFFFFF, C_LINE, 6));
            x.icon.setBackground(round(on ? C_ACCENT : 0x14FFFFFF, 0, 5));
            if (x.open) x.check.setText(on ? "✓" : "");
            x.check.setTextColor(on ? C_ACCENT : 0xFF6A6C78);
            x.check.setTextSize(TypedValue.COMPLEX_UNIT_SP, on ? 14 : 8);
        }
        map.select(o.pin);
        infoTitle.setText(o.title.toUpperCase());
        infoText.setText(o.pin >= 0 ? o.note : o.note + " · indoor spawn");
        spawnBtn.setText("SPAWN · " + o.title.toUpperCase());
        error.setVisibility(View.GONE);
        if (user) secondsLeft = Math.max(secondsLeft, 15);     // give time to read after a change
    }

    private final Runnable tick = new Runnable() {
        private long last = System.currentTimeMillis();
        private float frac = 0;
        @Override public void run() {
            if (root == null || sent) return;
            long now = System.currentTimeMillis();
            frac += (now - last) / 1000f;
            last = now;
            while (frac >= 1f) { frac -= 1f; secondsLeft--; }
            if (secondsLeft <= 0) { sendChoice(); return; }
            timerText.setText("Auto spawn in " + secondsLeft + " s");
            timerBar.setProgress((int) ((secondsLeft - frac) * 10));
            ui.postDelayed(this, 100);
        }
    };

    private void sendChoice() {
        if (sent || chosen < 0) return;
        sent = true;
        Option o = options.get(chosen);
        spin.setVisibility(View.VISIBLE);
        spawnBtn.setText("SPAWNING...");
        timerText.setText("Taking you to " + o.title.toLowerCase() + "...");
        try { sender.send("/brevomobilespawn " + o.id); } catch (Throwable ignored) { }
        ui.postDelayed(() -> { if (current == this) dismiss(true); }, 7000);   // server did not answer: close anyway
    }

    private void showError(String msg) {
        boolean wasSent = sent;
        sent = false;
        spin.setVisibility(View.GONE);
        error.setText(msg);
        error.setVisibility(View.VISIBLE);
        if (chosen >= 0) spawnBtn.setText("SPAWN · " + options.get(chosen).title.toUpperCase());
        if (wasSent) {
            secondsLeft = Math.max(secondsLeft, 15);
            ui.removeCallbacksAndMessages(null);
            ui.postDelayed(tick, 100);
        }
        android.animation.ObjectAnimator.ofFloat(error, View.TRANSLATION_X, 0, -10, 10, -6, 6, 0).setDuration(320).start();
    }

    private void dismiss(boolean animate) {
        ui.removeCallbacksAndMessages(null);
        final FrameLayout r = root;
        root = null;
        if (current == this) current = null;
        if (r == null) return;
        Runnable remove = () -> { if (r.getParent() instanceof ViewGroup) ((ViewGroup) r.getParent()).removeView(r); };
        if (!animate) { remove.run(); return; }
        r.animate().alpha(0f).setDuration(250).withEndAction(remove).start();
    }

    // ------------------------------------------------------------------ helpers

    private TextView text(String s, int sp, int color, int font) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(ResourcesCompat.getFont(a, font));
        return t;
    }

    private GradientDrawable round(int fill, int strokeColor, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) d.setStroke(dp(1), strokeColor);
        return d;
    }

    private int dp(int v) { return (int) (v * a.getResources().getDisplayMetrics().density + 0.5f); }

    private static int parse(String s, int def) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; } }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
