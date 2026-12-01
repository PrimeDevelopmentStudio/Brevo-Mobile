package com.razxmobile.game.ui.brevomobile;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.razxmobile.Settings;
import com.razxmobile.launcher.activity.ReportsActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * BrevoMobile main menu: one window with tabs - Profile, Statistics, Organization, Family,
 * Inventory, GPS, Reports, Rules, Settings. Data comes from the gamemode over the
 * dialog bridge (see BrevoMobileData); every action is a normal server command, so the
 * server checks all rights.
 */
public class BrevoMobileMenu {

    private static final String[][] TABS = {
            {"home", "Dashboard", "Player quick access"},
            {"profile", "Profile", "Your character, money and licences"},
            {"stats", "Statistics", "Your activity on the server"},
            {"org", "Organization", "Your faction and its members"},
            {"family", "Family", "Your family, bank and members"},
            {"inventory", "Inventory", "What your character carries"},
            {"gps", "GPS", "Routes and the navigator"},
            {"reports", "Reports", "Complaints and questions to admins"},
            {"rules", "Rules", "Short server rules"},
            {"settings", "Settings", "HUD settings on this phone"},
    };

    private static BrevoMobileMenu inst;

    private final Activity act;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout overlay;
    private LinearLayout panel;
    private LinearLayout nav, body;
    private ScrollView scroll;
    private TextView title, sub, who;
    private String tab = "home";
    private boolean orgAsked, famAsked;
    private int invSel = 0;
    private long lastStatsAsk;
    private int shownCash = Integer.MIN_VALUE, shownBank = Integer.MIN_VALUE;
    private int ticks;

    /** Live: money on the profile every second, server data every 12 seconds. */
    private final Runnable live = new Runnable() {
        @Override public void run() {
            if (inst != BrevoMobileMenu.this) return;
            ticks++;
            if (!typing()) {
                if ("profile".equals(tab) && BrevoMobileData.hasStats && (shownCash != BrevoMobileData.cash || shownBank != BrevoMobileData.bank)) render();
                if (ticks % 12 == 0) {
                    if ("org".equals(tab) && !BrevoMobileData.org.isEmpty()) BrevoMobileUi.send(act, "/emorg");
                    else if ("family".equals(tab)) BrevoMobileUi.send(act, "/emfamily");
                    else if ("profile".equals(tab) || "stats".equals(tab) || "inventory".equals(tab)) askStats();
                }
            }
            handler.postDelayed(this, 1000);
        }
    };

    private boolean typing() {
        View f = act.getCurrentFocus();
        return f instanceof EditText && f.isShown();
    }

    // ================================================================== public API

    public static void open(Activity a, String tab) {
        if (inst == null) {
            BrevoMobileWheel.close();
            BrevoMobilePhone.close();
            inst = new BrevoMobileMenu(a);
        }
        inst.select(tab == null || tab.isEmpty() ? "home" : tab);
    }

    public static void close() {
        if (inst == null) return;
        BrevoMobileMenu m = inst;
        inst = null;
        m.hideKeyboard();
        m.handler.removeCallbacksAndMessages(null);
        if (m.overlay.getParent() instanceof ViewGroup) ((ViewGroup) m.overlay.getParent()).removeView(m.overlay);
    }

    public static boolean isOpen() { return inst != null; }

    /** Dialog bridge data (caption "EM", ids 31000..31009). */
    public static void onData(Activity a, int dialogId, String content) {
        String t = BrevoMobileData.parse(dialogId, content);
        if (t == null) return;
        if ("admins".equals(t) || "stats".equals(t) || "org".equals(t) || "lead".equals(t)) BrevoMobilePhone.onData(t);
        if ("lead".equals(t)) {
            if (inst != null && "org".equals(inst.tab) && !inst.typing()) inst.render();   // my rights changed
            return;
        }
        if ("admins".equals(t)) return;
        if ("org".equals(t) && inst == null && BrevoMobilePhone.isOpen()) return;   // asked by the phone Leader app
        if (inst == null) {
            // the player typed /family or /emorg himself: show it in the menu
            if (dialogId >= 31001 && dialogId <= 31002) open(a, t);
            return;
        }
        if ("stats".equals(t)) {
            if ("org".equals(inst.tab) && !BrevoMobileData.org.isEmpty() && !inst.orgAsked) { inst.orgAsked = true; BrevoMobileUi.send(a, "/emorg"); }
            if ("family".equals(inst.tab) && !BrevoMobileData.family.isEmpty() && !inst.famAsked) { inst.famAsked = true; BrevoMobileUi.send(a, "/emfamily"); }
            if (!inst.typing()) inst.render();
            return;
        }
        if (t.equals(inst.tab) && !inst.typing()) inst.render();
    }

    // ================================================================== window

    private BrevoMobileMenu(Activity a) {
        act = a;
        BrevoMobileUi.init(a);
        ViewGroup content = a.findViewById(android.R.id.content);
        overlay = new FrameLayout(a);
        overlay.setBackgroundColor(0xB3000000);
        overlay.setClickable(true);
        overlay.setOnClickListener(v -> close());

        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int sw = Math.max(dm.widthPixels, dm.heightPixels), sh = Math.min(dm.widthPixels, dm.heightPixels);
        int w = Math.min(sw - BrevoMobileUi.u(24), BrevoMobileUi.u(580));
        int h = Math.min(sh - BrevoMobileUi.u(20), BrevoMobileUi.u(320));

        panel = BrevoMobileUi.row(a);
        panel.setGravity(Gravity.TOP);
        panel.setClickable(true);
        panel.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.PANEL_SOLID, 0x26FFFFFF, 8f));
        panel.setClipToPadding(true);
        overlay.addView(panel, new FrameLayout.LayoutParams(w, h, Gravity.CENTER));

        // ---- left navigation
        LinearLayout left = BrevoMobileUi.col(a);
        left.setBackgroundColor(0x66000000);
        left.setPadding(BrevoMobileUi.u(7), BrevoMobileUi.u(9), BrevoMobileUi.u(7), BrevoMobileUi.u(8));
        panel.addView(left, BrevoMobileUi.lp(BrevoMobileUi.u(118), -1));

        LinearLayout brand = BrevoMobileUi.row(a);
        TextView mark = BrevoMobileUi.text(a, "B", 8f, 0xFF0B0B10, BrevoMobileUi.techBlack());
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.RED, 0, 3f).gradient(BrevoMobileUi.RED, BrevoMobileUi.EMBER));
        brand.addView(mark, BrevoMobileUi.lp(BrevoMobileUi.u(15), BrevoMobileUi.u(15)));
        LinearLayout bt = BrevoMobileUi.col(a);
        bt.addView(BrevoMobileUi.text(a, "BREVO MENU", 6.6f, BrevoMobileUi.INK, BrevoMobileUi.techBlack()));
        who = BrevoMobileUi.text(a, "", 4.4f, BrevoMobileUi.MUTED, BrevoMobileUi.bold());
        who.setLetterSpacing(0.08f);
        bt.addView(who);
        brand.addView(bt);
        BrevoMobileUi.margins(bt, 5, 0, 0, 0);
        left.addView(brand);

        ScrollView navScroll = new ScrollView(a);
        navScroll.setVerticalScrollBarEnabled(false);
        nav = BrevoMobileUi.col(a);
        navScroll.addView(nav);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-1, 0, 1f);
        nl.topMargin = BrevoMobileUi.u(8);
        left.addView(navScroll, nl);
        for (String[] t : TABS) nav.addView(navItem(t));

        TextView foot = BrevoMobileUi.text(a, "BREVO MOBILE \u00B7 178.130.53.99:1477", 4.2f, BrevoMobileUi.DIM, BrevoMobileUi.semi());
        left.addView(foot);
        BrevoMobileUi.margins(foot, 0, 6, 0, 0);

        // ---- right: header + body
        LinearLayout right = BrevoMobileUi.col(a);
        panel.addView(right, new LinearLayout.LayoutParams(0, -1, 1f));
        LinearLayout head = BrevoMobileUi.row(a);
        head.setPadding(BrevoMobileUi.u(11), BrevoMobileUi.u(9), BrevoMobileUi.u(8), BrevoMobileUi.u(7));
        LinearLayout ht = BrevoMobileUi.col(a);
        title = BrevoMobileUi.text(a, "", 9f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        sub = BrevoMobileUi.text(a, "", 5f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
        ht.addView(title);
        ht.addView(sub);
        BrevoMobileUi.margins(sub, 0, 1.5f, 0, 0);
        head.addView(ht, BrevoMobileUi.lpw(1));
        TextView x = BrevoMobileUi.text(a, "\u2715", 7f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        x.setGravity(Gravity.CENTER);
        x.setBackground(new BrevoMobileUi.Cut(0x14FFFFFF, 0, 3f));
        x.setClickable(true);
        x.setContentDescription("Close");
        x.setOnClickListener(v -> close());
        head.addView(x, BrevoMobileUi.lp(BrevoMobileUi.u(17), BrevoMobileUi.u(17)));
        right.addView(head);
        View line = new View(a);
        line.setBackgroundColor(BrevoMobileUi.LINE);
        right.addView(line, BrevoMobileUi.lp(-1, Math.max(1, BrevoMobileUi.u(0.5f))));

        scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        body = BrevoMobileUi.col(a);
        body.setPadding(BrevoMobileUi.u(11), BrevoMobileUi.u(9), BrevoMobileUi.u(11), BrevoMobileUi.u(11));
        scroll.addView(body, new FrameLayout.LayoutParams(-1, -2));
        right.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        content.addView(overlay, new ViewGroup.LayoutParams(-1, -1));
        overlay.setAlpha(0f);
        overlay.animate().alpha(1f).setDuration(150).start();
        panel.setScaleX(0.96f);
        panel.setScaleY(0.96f);
        panel.animate().scaleX(1f).scaleY(1f).setDuration(170).start();

        askStats();
        handler.postDelayed(live, 1000);
    }

    private void askStats() {
        long now = System.currentTimeMillis();
        if (now - lastStatsAsk < 1500) return;
        lastStatsAsk = now;
        BrevoMobileUi.send(act, "/brevomobileui stats");
    }

    private View navItem(String[] t) {
        TextView v = BrevoMobileUi.text(act, t[1], 6f, BrevoMobileUi.MUTED, BrevoMobileUi.semi());
        v.setTag(t[0]);
        v.setPadding(BrevoMobileUi.u(8), BrevoMobileUi.u(5.5f), BrevoMobileUi.u(6), BrevoMobileUi.u(5.5f));
        v.setClickable(true);
        v.setOnClickListener(view -> select(t[0]));
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
        lp.bottomMargin = BrevoMobileUi.u(1.5f);
        v.setLayoutParams(lp);
        return v;
    }

    private void select(String t) {
        boolean known = false;
        for (String[] x : TABS) if (x[0].equals(t)) known = true;
        if (!known) t = "profile";
        tab = t;
        for (int i = 0; i < nav.getChildCount(); i++) {
            TextView v = (TextView) nav.getChildAt(i);
            boolean on = t.equals(v.getTag());
            v.setTextColor(on ? 0xFFFFFFFF : BrevoMobileUi.MUTED);
            v.setBackground(on ? new NavBg() : null);
        }
        for (String[] x : TABS) if (x[0].equals(t)) { title.setText(x[1]); sub.setText(x[2]); }
        hideKeyboard();
        if ("org".equals(t)) { orgAsked = false; if (!BrevoMobileData.org.isEmpty()) { orgAsked = true; BrevoMobileUi.send(act, "/emorg"); BrevoMobileUi.send(act, "/brevomobilelead ranks"); } }
        if ("family".equals(t)) { famSection = 0; famAsked = true; BrevoMobileUi.send(act, "/emfamily"); }
        if ("stats".equals(t) || "profile".equals(t) || "inventory".equals(t)) askStats();
        render();
        scroll.post(() -> scroll.scrollTo(0, 0));
    }

    /** Selected tab: red fade from the left with a thin red bar. */
    static class NavBg extends android.graphics.drawable.Drawable {
        private final Paint p = new Paint();
        @Override public void draw(Canvas cv) {
            android.graphics.Rect b = getBounds();
            p.setShader(new android.graphics.LinearGradient(b.left, 0, b.right, 0, 0x66FF2D55, 0x00FF2D55, android.graphics.Shader.TileMode.CLAMP));
            cv.drawRect(b, p);
            p.setShader(null);
            p.setColor(BrevoMobileUi.RED);
            cv.drawRect(b.left, b.top, b.left + Math.max(2, BrevoMobileUi.u(1.4f)), b.bottom, p);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private void render() {
        if (inst != this) return;
        shownCash = BrevoMobileData.cash;
        shownBank = BrevoMobileData.bank;
        final int keepY = scroll.getScrollY();
        scroll.post(() -> scroll.scrollTo(0, keepY));
        body.removeAllViews();
        String n = BrevoMobileData.name.isEmpty() ? "" : BrevoMobileData.name.toUpperCase(Locale.US);
        who.setText(BrevoMobileData.hasStats ? n + " \u00B7 LVL " + BrevoMobileData.level : "");
        switch (tab) {
            case "home": viewDashboard(); break;
            case "profile": viewProfile(); break;
            case "stats": viewStats(); break;
            case "org": viewOrg(); break;
            case "family": viewFamily(); break;
            case "inventory": viewInventory(); break;
            case "gps": viewGps(); break;
            case "reports": viewReports(); break;
            case "rules": viewRules(); break;
            case "settings": viewSettings(); break;
        }
    }

    private void viewDashboard() {
        String[][] items = {
                {"01", "CHARACTER", "Profile & licences", "profile", "19E3C4"},
                {"02", "NAVIGATOR", "GPS & locations", "gps", "4CC9FF"},
                {"03", "FACTION", "Duties & roster", "org", "7B78FF"},
                {"04", "FAMILY", "Clan & alliance", "family", "28D89A"},
                {"05", "TABLET", "Apps & phone", "phone", "42D7E8"},
                {"06", "INVENTORY", "Gear & items", "inventory", "FFA34F"},
                {"07", "COMPLAINT", "Report a violation", "reports", "FF4D83"},
                {"08", "STATISTICS", "Server activity", "stats", "50B9FF"},
                {"09", "RULES", "Server guidelines", "rules", "A780FF"},
                {"10", "SETTINGS", "HUD & controls", "settings", "FF6CB3"},
                {"11", "PRIME STORE", "Donations & shop", "store", "FFC23D"},
        };
        final int columns = 6;
        for (int start = 0; start < items.length; start += columns) {
            LinearLayout row = BrevoMobileUi.row(c());
            row.setGravity(Gravity.TOP);
            int end = Math.min(start + columns, items.length);
            for (int i = start; i < end; i++) {
                String[] item = items[i];
                int accent = 0xFF000000 | Integer.parseInt(item[4], 16);
                View card = dashboardTile(item[0], item[1], item[2], accent, v -> {
                    if ("phone".equals(item[3])) {
                        close();
                        BrevoMobilePhone.open(act);
                    } else if ("store".equals(item[3])) {
                        cmd("/donate", true);
                    } else {
                        select(item[3]);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, BrevoMobileUi.u(69), 1f);
                if (i > start) lp.leftMargin = BrevoMobileUi.u(4);
                row.addView(card, lp);
            }
            LinearLayout.LayoutParams rowLp = BrevoMobileUi.lp(-1, -2);
            rowLp.bottomMargin = BrevoMobileUi.u(5);
            body.addView(row, rowLp);
        }
    }

    private View dashboardTile(String number, String name, String description, int accent,
                               View.OnClickListener action) {
        LinearLayout card = BrevoMobileUi.col(c());
        card.setGravity(Gravity.TOP);
        card.setPadding(BrevoMobileUi.u(5), BrevoMobileUi.u(5), BrevoMobileUi.u(4), BrevoMobileUi.u(4));
        card.setBackground(new BrevoMobileUi.Cut((accent & 0x00FFFFFF) | 0x1A000000,
                (accent & 0x00FFFFFF) | 0x66000000, 4f));
        card.setClickable(true);
        card.setContentDescription(name + ", " + description);
        card.setOnClickListener(action);
        BrevoMobileUi.pressFx(card);

        TextView index = BrevoMobileUi.text(c(), "[" + number + "]", 3.8f, accent, BrevoMobileUi.tech());
        card.addView(index);
        TextView title = BrevoMobileUi.text(c(), name, 5.3f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        title.setSingleLine(true);
        card.addView(title);
        TextView detail = BrevoMobileUi.text(c(), description, 4.1f, BrevoMobileUi.MUTED, BrevoMobileUi.semi());
        detail.setSingleLine(true);
        card.addView(detail);
        BrevoMobileUi.margins(detail, 0, 1, 0, 0);
        TextView marker = BrevoMobileUi.text(c(), "\u25C6", 7.5f, accent, BrevoMobileUi.techBlack());
        marker.setGravity(Gravity.END | Gravity.BOTTOM);
        card.addView(marker, new LinearLayout.LayoutParams(-1, 0, 1f));
        return card;
    }

    // ================================================================== building blocks

    private Context c() { return act; }

    private void loading() {
        TextView t = BrevoMobileUi.text(c(), "Loading...", 6f, BrevoMobileUi.MUTED, BrevoMobileUi.semi());
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, BrevoMobileUi.u(40), 0, 0);
        body.addView(t, BrevoMobileUi.lp(-1, -2));
    }

    private void empty(String head, String text, String btn, Runnable action) {
        LinearLayout e = BrevoMobileUi.col(c());
        e.setGravity(Gravity.CENTER_HORIZONTAL);
        e.setPadding(BrevoMobileUi.u(10), BrevoMobileUi.u(28), BrevoMobileUi.u(10), BrevoMobileUi.u(10));
        TextView h = BrevoMobileUi.text(c(), head, 8.5f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        h.setGravity(Gravity.CENTER);
        e.addView(h);
        TextView t = BrevoMobileUi.text(c(), text, 5.6f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.25f);
        e.addView(t, BrevoMobileUi.lp(BrevoMobileUi.u(240), -2));
        BrevoMobileUi.margins(t, 0, 4, 0, 0);
        if (btn != null) {
            TextView b = BrevoMobileUi.button(c(), btn, 0, v -> action.run());
            e.addView(b);
            BrevoMobileUi.margins(b, 0, 9, 0, 0);
        }
        body.addView(e, BrevoMobileUi.lp(-1, -2));
    }

    private LinearLayout tile(String label, String value, String small) {
        LinearLayout b = BrevoMobileUi.box(c());
        b.addView(BrevoMobileUi.label(c(), label));
        TextView v = BrevoMobileUi.text(c(), value, 10f, BrevoMobileUi.INK, BrevoMobileUi.tech());
        b.addView(v);
        BrevoMobileUi.margins(v, 0, 2, 0, 0);
        if (small != null) b.addView(BrevoMobileUi.text(c(), small, 4.8f, BrevoMobileUi.MUTED, BrevoMobileUi.semi()));
        return b;
    }

    private LinearLayout tiles(View... vs) {
        LinearLayout r = BrevoMobileUi.row(c());
        r.setGravity(Gravity.TOP);
        for (int i = 0; i < vs.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
            if (i > 0) lp.leftMargin = BrevoMobileUi.u(6);
            r.addView(vs[i], lp);
        }
        LinearLayout.LayoutParams rl = BrevoMobileUi.lp(-1, -2);
        rl.bottomMargin = BrevoMobileUi.u(7);
        r.setLayoutParams(rl);
        return r;
    }

    private void kv(LinearLayout parent, String k, String v, int color) {
        LinearLayout r = BrevoMobileUi.row(c());
        r.setPadding(0, BrevoMobileUi.u(2.2f), 0, BrevoMobileUi.u(2.2f));
        r.addView(BrevoMobileUi.text(c(), k, 5.6f, BrevoMobileUi.MUTED, BrevoMobileUi.semi()), BrevoMobileUi.lpw(1));
        TextView t = BrevoMobileUi.text(c(), v, 5.8f, color, BrevoMobileUi.tech());
        t.setGravity(Gravity.END);
        r.addView(t);
        parent.addView(r, BrevoMobileUi.lp(-1, -2));
    }

    private TextView boxTitle(LinearLayout box, String s) {
        TextView l = BrevoMobileUi.label(c(), s);
        box.addView(l);
        BrevoMobileUi.margins(l, 0, 0, 0, 4);
        return l;
    }

    private BrevoMobileHud.Lane lane(int value, int color) {
        BrevoMobileHud.Lane l = new BrevoMobileHud.Lane(c(), null, color);
        l.set(value);
        return l;
    }

    private EditText input(String hint, boolean number) {
        EditText e = new EditText(c());
        e.setHint(hint);
        e.setHintTextColor(BrevoMobileUi.DIM);
        e.setTextColor(BrevoMobileUi.INK);
        e.setTextSize(TypedValue.COMPLEX_UNIT_PX, BrevoMobileUi.uf(5.8f));
        e.setTypeface(BrevoMobileUi.semi());
        e.setSingleLine(true);
        e.setInputType(number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        e.setPadding(BrevoMobileUi.u(6), BrevoMobileUi.u(4.5f), BrevoMobileUi.u(6), BrevoMobileUi.u(4.5f));
        e.setBackground(new BrevoMobileUi.Cut(0x66000000, 0x26FFFFFF, 3f));
        BrevoMobileUi.liftOnFocus(e, panel);
        return e;
    }

    private LinearLayout twoCols(View a, View b, float leftWeight) {
        LinearLayout r = BrevoMobileUi.row(c());
        r.setGravity(Gravity.TOP);
        r.addView(a, new LinearLayout.LayoutParams(0, -2, leftWeight));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1f);
        bl.leftMargin = BrevoMobileUi.u(7);
        r.addView(b, bl);
        return r;
    }

    private void gap(LinearLayout parent, float units) {
        View v = new View(c());
        parent.addView(v, BrevoMobileUi.lp(1, BrevoMobileUi.u(units)));
    }

    private void cmd(String command, boolean closeMenu) {
        if (closeMenu) close();
        BrevoMobileUi.send(act, command);
    }

    private void refreshLater(String command) {
        handler.postDelayed(() -> { if (inst == this) BrevoMobileUi.send(act, command); }, 900);
    }

    private void hideKeyboard() {
        try {
            View f = act.getCurrentFocus();
            if (f != null) { ((InputMethodManager) act.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(f.getWindowToken(), 0); f.clearFocus(); }
            if (panel != null) panel.animate().translationY(0).setDuration(150).start();
        } catch (Exception ignored) { }
    }

    /** Two-tap button for actions that cannot be undone. */
    private TextView confirmButton(String text, String sure, int kind, Runnable action) {
        final TextView[] ref = new TextView[1];
        ref[0] = BrevoMobileUi.button(c(), text, kind, v -> {
            if (sure.equals(ref[0].getText().toString())) action.run();
            else {
                ref[0].setText(sure);
                handler.postDelayed(() -> ref[0].setText(text), 3000);
            }
        });
        return ref[0];
    }

    // ================================================================== Profile

    private void viewProfile() {
        if (!BrevoMobileData.hasStats) { loading(); return; }
        LinearLayout idBox = BrevoMobileUi.box(c());
        LinearLayout r = BrevoMobileUi.row(c());
        String initials = initials(BrevoMobileData.name);
        TextView av = BrevoMobileUi.text(c(), initials, 11f, 0xFFFFFFFF, BrevoMobileUi.techBlack());
        av.setGravity(Gravity.CENTER);
        av.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.RED, 0, 6f).gradient(BrevoMobileUi.RED, 0xFF7A1B3B));
        r.addView(av, BrevoMobileUi.lp(BrevoMobileUi.u(34), BrevoMobileUi.u(34)));
        LinearLayout nm = BrevoMobileUi.col(c());
        nm.addView(BrevoMobileUi.text(c(), BrevoMobileData.name, 9f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
        TextView idl = BrevoMobileUi.text(c(), "ID " + BrevoMobileData.id + "  \u00B7  Level " + BrevoMobileData.level + "  \u00B7  " + (BrevoMobileData.sex == 2 ? "Female" : "Male") + (BrevoMobileData.age > 0 ? ", " + BrevoMobileData.age : ""), 5.4f, BrevoMobileUi.MUTED, BrevoMobileUi.semi());
        nm.addView(idl);
        BrevoMobileUi.margins(idl, 0, 1.5f, 0, 3);
        LinearLayout ex = BrevoMobileUi.row(c());
        ex.addView(lane(Math.min(100, BrevoMobileData.exp * 100 / Math.max(1, BrevoMobileData.expNeed)), BrevoMobileUi.RED), new LinearLayout.LayoutParams(0, BrevoMobileUi.u(3.5f), 1f));
        TextView et = BrevoMobileUi.text(c(), BrevoMobileData.exp + " / " + BrevoMobileData.expNeed + " EXP", 4.8f, BrevoMobileUi.MUTED, BrevoMobileUi.tech());
        ex.addView(et);
        BrevoMobileUi.margins(et, 5, 0, 0, 0);
        nm.addView(ex, BrevoMobileUi.lp(-1, -2));
        r.addView(nm, BrevoMobileUi.lpw(1));
        BrevoMobileUi.margins(nm, 8, 0, 0, 0);
        LinearLayout ph = BrevoMobileUi.col(c());
        ph.setGravity(Gravity.END);
        ph.addView(BrevoMobileUi.label(c(), "Phone"));
        ph.addView(BrevoMobileUi.text(c(), BrevoMobileData.phone > 0 ? String.valueOf(BrevoMobileData.phone) : "\u2014", 8f, BrevoMobileUi.INK, BrevoMobileUi.tech()));
        r.addView(ph);
        BrevoMobileUi.margins(ph, 8, 0, 0, 0);
        idBox.addView(r);
        body.addView(idBox, BrevoMobileUi.lp(-1, -2));
        gap(body, 7);

        body.addView(tiles(tile("Cash", BrevoMobileUi.money(BrevoMobileData.cash), "in your pocket"),
                tile("Bank", BrevoMobileUi.money(BrevoMobileData.bank), "account"),
                tile("Euro", BrevoMobileUi.num(BrevoMobileData.euro), "currency"),
                tile("Played", BrevoMobileData.hours + " h", "PayDays")));

        LinearLayout ch = BrevoMobileUi.box(c());
        boxTitle(ch, "Character");
        kv(ch, "Job", BrevoMobileData.job.isEmpty() ? "Unemployed" : BrevoMobileData.job, BrevoMobileUi.INK);
        kv(ch, "Organization", BrevoMobileData.org.isEmpty() ? "\u2014" : BrevoMobileData.org + (BrevoMobileData.rank.isEmpty() ? "" : " \u00B7 " + BrevoMobileData.rank), BrevoMobileUi.INK);
        if (!BrevoMobileData.orgType.isEmpty()) kv(ch, "Faction type", BrevoMobileData.orgType, "Crime".equals(BrevoMobileData.orgType) ? 0xFFFF2D55 : ("Business".equals(BrevoMobileData.orgType) ? 0xFFFFD166 : 0xFF38BDF8));
        kv(ch, "Family", BrevoMobileData.family.isEmpty() ? "\u2014" : BrevoMobileData.family, BrevoMobileUi.INK);
        kv(ch, "House", BrevoMobileData.house >= 0 ? "#" + BrevoMobileData.house : "None", BrevoMobileUi.INK);
        kv(ch, "Apartment", BrevoMobileData.apartment > 0 ? "#" + BrevoMobileData.apartment : "None", BrevoMobileUi.INK);
        kv(ch, "VIP", BrevoMobileData.vip > 0 ? "Level " + BrevoMobileData.vip : "No", BrevoMobileData.vip > 0 ? BrevoMobileUi.GOLD : BrevoMobileUi.INK);
        kv(ch, "Warnings", BrevoMobileData.warns + " / 3", BrevoMobileData.warns > 0 ? 0xFFFF8AA0 : BrevoMobileUi.INK);

        LinearLayout li = BrevoMobileUi.box(c());
        boxTitle(li, "Licences");
        for (String[] l : BrevoMobileData.licences) {
            boolean has = "1".equals(BrevoMobileUi.at(l, 2));
            kv(li, BrevoMobileUi.at(l, 1), has ? "\u2713  Yes" : "\u2715  No", has ? BrevoMobileUi.OK : BrevoMobileUi.DIM);
        }
        LinearLayout acts = BrevoMobileUi.row(c());
        acts.addView(BrevoMobileUi.button(c(), "Animations", 1, v -> cmd("/animlist", true)), BrevoMobileUi.lpw(1));
        TextView ask = BrevoMobileUi.button(c(), "Ask an admin", 1, v -> select("reports"));
        acts.addView(ask, BrevoMobileUi.lpw(1));
        BrevoMobileUi.margins(ask, 5, 0, 0, 0);
        li.addView(acts, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(acts, 0, 6, 0, 0);
        body.addView(twoCols(ch, li, 1.2f), BrevoMobileUi.lp(-1, -2));
    }

    private static String initials(String n) {
        String[] p = n.split("_");
        StringBuilder b = new StringBuilder();
        for (String s : p) if (!s.isEmpty() && b.length() < 2) b.append(Character.toUpperCase(s.charAt(0)));
        return b.length() > 0 ? b.toString() : "R";
    }

    // ================================================================== Statistics

    private void viewStats() {
        if (!BrevoMobileData.hasStats) { loading(); return; }
        // last 7 days, oldest first; days without play are 0
        String[] labels = new String[7];
        float[] hours = new float[7];
        SimpleDateFormat key = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat dn = new SimpleDateFormat("EEE", Locale.US);
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -6);
        int week = 0, best = 0;
        for (int i = 0; i < 7; i++) {
            String k = key.format(cal.getTime());
            labels[i] = dn.format(cal.getTime()).toUpperCase(Locale.US);
            for (String[] d : BrevoMobileData.days) {
                if (k.equals(BrevoMobileUi.at(d, 1))) {
                    int m = BrevoMobileUi.parse(BrevoMobileUi.at(d, 2), 0);
                    hours[i] = m / 60f;
                    week += m;
                    best = Math.max(best, m);
                }
            }
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        body.addView(tiles(tile("Played", BrevoMobileData.hours + " h", "all time"),
                tile("This week", (week / 60) + "h " + (week % 60) + "m", "best day " + (best / 60) + "h " + (best % 60) + "m"),
                tile("Level", String.valueOf(BrevoMobileData.level), BrevoMobileData.exp + " / " + BrevoMobileData.expNeed + " exp"),
                tile("Kills", String.valueOf(BrevoMobileData.kills), "on the server")));

        LinearLayout chart = BrevoMobileUi.box(c());
        boxTitle(chart, "Time in game \u00B7 last 7 days");
        chart.addView(new Bars(c(), labels, hours), BrevoMobileUi.lp(-1, BrevoMobileUi.u(92)));

        LinearLayout sk = BrevoMobileUi.box(c());
        boxTitle(sk, "Weapon skills");
        for (String[] s : BrevoMobileData.skills) {
            int v = Math.max(0, Math.min(100, BrevoMobileUi.parse(BrevoMobileUi.at(s, 2), 0)));
            LinearLayout r = BrevoMobileUi.row(c());
            r.setPadding(0, BrevoMobileUi.u(2), 0, BrevoMobileUi.u(2));
            r.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(s, 1), 5.6f, BrevoMobileUi.INK, BrevoMobileUi.semi()), BrevoMobileUi.lp(BrevoMobileUi.u(48), -2));
            r.addView(lane(v, v >= 100 ? BrevoMobileUi.OK : BrevoMobileUi.EMBER), new LinearLayout.LayoutParams(0, BrevoMobileUi.u(3.5f), 1f));
            TextView t = BrevoMobileUi.text(c(), v + "%", 5f, BrevoMobileUi.MUTED, BrevoMobileUi.tech());
            t.setGravity(Gravity.END);
            r.addView(t, BrevoMobileUi.lp(BrevoMobileUi.u(18), -2));
            sk.addView(r, BrevoMobileUi.lp(-1, -2));
        }
        TextView rec = BrevoMobileUi.label(c(), "Records");
        sk.addView(rec);
        BrevoMobileUi.margins(rec, 0, 6, 0, 2);
        kv(sk, "Warnings", BrevoMobileData.warns + " / 3", BrevoMobileUi.INK);
        kv(sk, "Faction warnings", BrevoMobileData.orgWarns + " / 3", BrevoMobileUi.INK);
        body.addView(twoCols(chart, sk, 1.1f), BrevoMobileUi.lp(-1, -2));
    }

    /** 7-day bar chart. */
    static class Bars extends View {
        private final String[] labels;
        private final float[] values;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        Bars(Context c, String[] labels, float[] values) {
            super(c);
            this.labels = labels;
            this.values = values;
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            float max = 1f;
            for (float v : values) max = Math.max(max, v);
            float top = BrevoMobileUi.uf(9), bottom = h - BrevoMobileUi.uf(8);
            float col = w / values.length, bw = Math.min(col * 0.55f, BrevoMobileUi.uf(16));
            p.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < values.length; i++) {
                float cx = col * i + col / 2;
                float bh = (bottom - top) * values[i] / max;
                r.set(cx - bw / 2, bottom - bh, cx + bw / 2, bottom);
                p.setColor(0x14FFFFFF);
                cv.drawRect(cx - bw / 2, top, cx + bw / 2, bottom, p);
                p.setColor(i == values.length - 1 ? BrevoMobileUi.EMBER : BrevoMobileUi.RED);
                if (bh > 0) cv.drawRect(r, p);
                p.setTypeface(BrevoMobileUi.tech());
                p.setTextSize(BrevoMobileUi.uf(4.8f));
                p.setColor(BrevoMobileUi.INK);
                String v = values[i] >= 10 ? String.valueOf(Math.round(values[i])) + "h" : String.format(Locale.US, "%.1fh", values[i]);
                cv.drawText(v, cx, Math.max(BrevoMobileUi.uf(5), bottom - bh - BrevoMobileUi.uf(2)), p);
                p.setTypeface(BrevoMobileUi.bold());
                p.setTextSize(BrevoMobileUi.uf(4.2f));
                p.setColor(BrevoMobileUi.MUTED);
                cv.drawText(labels[i], cx, h - BrevoMobileUi.uf(1), p);
            }
        }
    }

    // ================================================================== Organization

    private void viewOrg() {
        if (!BrevoMobileData.hasStats) { loading(); return; }
        if (BrevoMobileData.org.isEmpty()) {
            empty("You are not in an organization", "Join a faction to see its members, ranks and radio here. Leaders invite players near them with /invite.", null, null);
            return;
        }
        if (!BrevoMobileData.hasOrg || BrevoMobileData.orgHead == null) { loading(); return; }
        String[] h = BrevoMobileData.orgHead;
        boolean leader = "1".equals(BrevoMobileUi.at(h, 4));
        // rights given by the leader (brevomobile_faction): rank change / kick buttons, invite, warn, warehouse
        boolean manager = leader || BrevoMobileData.can(2) || BrevoMobileData.can(1);

        LinearLayout head = BrevoMobileUi.row(c());
        TextView em = BrevoMobileUi.text(c(), abbr(BrevoMobileUi.at(h, 1)), 8f, 0xFFFFFFFF, BrevoMobileUi.techBlack());
        em.setGravity(Gravity.CENTER);
        em.setBackground(new BrevoMobileUi.Cut(0xFF2A6DF4, 0, 6f).gradient(0xFF2A6DF4, 0xFF0E2A66));
        head.addView(em, BrevoMobileUi.lp(BrevoMobileUi.u(30), BrevoMobileUi.u(30)));
        LinearLayout ht = BrevoMobileUi.col(c());
        ht.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(h, 1), 8.6f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
        ht.addView(BrevoMobileUi.text(c(), "Your rank: " + BrevoMobileUi.at(h, 3) + " \u00B7 " + BrevoMobileUi.at(h, 2) + (manager ? "  \u00B7  Leader tools on" : ""), 5.2f, BrevoMobileUi.MUTED, BrevoMobileUi.semi()));
        head.addView(ht, BrevoMobileUi.lpw(1));
        BrevoMobileUi.margins(ht, 7, 0, 0, 0);
        head.addView(stat(BrevoMobileUi.at(h, 5) + " / " + BrevoMobileUi.at(h, 6), "Online"));
        body.addView(head, BrevoMobileUi.lp(-1, -2));
        gap(body, 8);

        LinearLayout list = BrevoMobileUi.box(c());
        boxTitle(list, "Members");
        list.addView(memberRow(new String[]{"Name", "Rank", "Warns", "Last seen"}, null, true, false, -1, 0, null), BrevoMobileUi.lp(-1, -2));
        for (String[] m : BrevoMobileData.orgMembers) {
            int pid = BrevoMobileUi.parse(BrevoMobileUi.at(m, 6), -1);
            boolean online = pid >= 0;
            int rank = BrevoMobileUi.parse(BrevoMobileUi.at(m, 3), 0);
            String name = BrevoMobileUi.at(m, 1);
            boolean me = name.equalsIgnoreCase(BrevoMobileData.name);
            list.addView(memberRow(new String[]{name, rank + " \u00B7 " + BrevoMobileUi.at(m, 2), BrevoMobileUi.at(m, 5) + "/3", online ? "online" : BrevoMobileUi.at(m, 7)},
                    online, false, manager && online && !me, pid, rank, name), BrevoMobileUi.lp(-1, -2));
        }

        LinearLayout side = BrevoMobileUi.col(c());
        LinearLayout radio = BrevoMobileUi.box(c());
        boxTitle(radio, "Faction chat");
        TextView rt = BrevoMobileUi.text(c(), "Messages in the RADIO channel go to your faction (state: /r, gangs: /f).", 5.2f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
        rt.setLineSpacing(0, 1.2f);
        radio.addView(rt);
        TextView rb = BrevoMobileUi.button(c(), "Use the RADIO channel", 1, v -> { BrevoMobileChat.setChannel(act, "RADIO"); close(); });
        radio.addView(rb, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(rb, 0, 5, 0, 0);
        side.addView(radio, BrevoMobileUi.lp(-1, -2));
        // my rights (set by the leader, live)
        if (BrevoMobileData.myRights >= 0) {
            LinearLayout rg = BrevoMobileUi.box(c());
            boxTitle(rg, leader ? "Your rights \u00B7 all (leader)" : "Your rights");
            StringBuilder sb = new StringBuilder();
            for (int b = 0; b < BrevoMobileData.RIGHTS.length; b++) if (leader || BrevoMobileData.can(b)) sb.append(sb.length() > 0 ? "  \u00B7  " : "").append(BrevoMobileData.RIGHTS[b]);
            TextView rl = BrevoMobileUi.text(c(), sb.length() > 0 ? sb.toString() : "No extra rights yet. Your leader can give them.", 5f, sb.length() > 0 ? BrevoMobileUi.OK : BrevoMobileUi.DIM, BrevoMobileUi.semi());
            rl.setLineSpacing(0, 1.2f);
            rg.addView(rl);
            if (leader || BrevoMobileData.can(4)) {
                TextView wb = BrevoMobileUi.button(c(), BrevoMobileData.whOpen ? "Warehouse: OPEN \u00B7 tap to close" : "Warehouse: CLOSED \u00B7 tap to open", BrevoMobileData.whOpen ? 2 : 3, v -> { BrevoMobileUi.send(act, "/brevomobilelead wh"); });
                rg.addView(wb, BrevoMobileUi.lp(-1, -2));
                BrevoMobileUi.margins(wb, 0, 5, 0, 0);
            } else {
                TextView ws = BrevoMobileUi.text(c(), "Warehouse: " + (BrevoMobileData.whOpen ? "open" : "closed"), 5f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
                rg.addView(ws);
            }
            if (leader || BrevoMobileData.can(3)) {
                EditText wid = input("Player ID for a warning", true);
                rg.addView(wid, BrevoMobileUi.lp(-1, -2));
                BrevoMobileUi.margins(wid, 0, 5, 0, 0);
                TextView wbt = BrevoMobileUi.button(c(), "Give a warning (1/3)", 1, v -> {
                    int pid = BrevoMobileUi.parse(wid.getText().toString(), -1);
                    if (pid < 0) { wid.requestFocus(); return; }
                    hideKeyboard();
                    BrevoMobileUi.send(act, "/fvig " + pid + " Warning from the faction menu");
                    wid.setText("");
                    refreshLater("/emorg");
                });
                rg.addView(wbt, BrevoMobileUi.lp(-1, -2));
                BrevoMobileUi.margins(wbt, 0, 3, 0, 0);
            }
            side.addView(rg, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(rg, 0, 7, 0, 0);
        }
        if (leader || BrevoMobileData.can(0)) {
            LinearLayout inv = BrevoMobileUi.box(c());
            boxTitle(inv, "Invite a player");
            EditText id = input("Player ID (near you)", true);
            inv.addView(id, BrevoMobileUi.lp(-1, -2));
            TextView ib = BrevoMobileUi.button(c(), "Invite", 0, v -> {
                int pid = BrevoMobileUi.parse(id.getText().toString(), -1);
                if (pid < 0) { id.requestFocus(); return; }
                hideKeyboard();
                BrevoMobileUi.send(act, "/invite " + pid);
                id.setText("");
                refreshLater("/emorg");
            });
            inv.addView(ib, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(ib, 0, 5, 0, 0);
            TextView note = BrevoMobileUi.text(c(), "+ / \u2212 change the rank, \u2715 removes the member (tap twice). Only online members can be managed here.", 4.8f, BrevoMobileUi.DIM, BrevoMobileUi.medium());
            note.setLineSpacing(0, 1.2f);
            inv.addView(note);
            BrevoMobileUi.margins(note, 0, 5, 0, 0);
            side.addView(inv, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(inv, 0, 7, 0, 0);
        }
        body.addView(twoCols(list, side, 1.9f), BrevoMobileUi.lp(-1, -2));
    }

    private LinearLayout stat(String value, String label) {
        LinearLayout k = BrevoMobileUi.col(c());
        k.setGravity(Gravity.END);
        k.addView(BrevoMobileUi.text(c(), value, 9f, BrevoMobileUi.INK, BrevoMobileUi.tech()));
        k.addView(BrevoMobileUi.label(c(), label));
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-2, -2);
        lp.leftMargin = BrevoMobileUi.u(10);
        k.setLayoutParams(lp);
        return k;
    }

    private static String abbr(String s) {
        StringBuilder b = new StringBuilder();
        for (String w : s.split(" ")) if (!w.isEmpty() && b.length() < 3 && Character.isLetter(w.charAt(0))) b.append(Character.toUpperCase(w.charAt(0)));
        return b.length() > 0 ? b.toString() : "ORG";
    }

    private LinearLayout memberRow(String[] cols, Boolean online, boolean header, boolean manage, int pid, int rank, String name) {
        LinearLayout r = BrevoMobileUi.row(c());
        r.setPadding(0, BrevoMobileUi.u(header ? 0 : 3), 0, BrevoMobileUi.u(3));
        float[] w = {1.5f, 1.4f, 0.55f, 0.9f};
        for (int i = 0; i < cols.length; i++) {
            TextView t;
            if (header) t = BrevoMobileUi.label(c(), cols[i]);
            else {
                int color = i == 3 && Boolean.TRUE.equals(online) ? BrevoMobileUi.OK : (i == 0 ? BrevoMobileUi.INK : BrevoMobileUi.MUTED);
                t = BrevoMobileUi.text(c(), (i == 0 ? "\u25CF  " : "") + cols[i], 5.4f, color, i == 2 ? BrevoMobileUi.tech() : BrevoMobileUi.semi());
                if (i == 0) {
                    android.text.SpannableString sp = new android.text.SpannableString(t.getText());
                    sp.setSpan(new android.text.style.ForegroundColorSpan(Boolean.TRUE.equals(online) ? BrevoMobileUi.OK : BrevoMobileUi.DIM), 0, 1, 0);
                    t.setText(sp);
                }
                t.setSingleLine(true);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            }
            r.addView(t, BrevoMobileUi.lpw(w[i]));
        }
        if (manage) {
            LinearLayout b = BrevoMobileUi.row(c());
            b.addView(mini("+", v -> { BrevoMobileUi.send(act, "/rang " + pid + " " + (rank + 1)); refreshLater("/emorg"); }));
            b.addView(mini("\u2212", v -> { if (rank > 1) { BrevoMobileUi.send(act, "/rang " + pid + " " + (rank - 1)); refreshLater("/emorg"); } }));
            final TextView[] k = new TextView[1];
            k[0] = mini("\u2715", v -> {
                if ("?".contentEquals(k[0].getText())) { BrevoMobileUi.send(act, "/uninvite " + pid + " Removed by the leader"); refreshLater("/emorg"); }
                else { k[0].setText("?"); k[0].setTextColor(0xFFFF8AA0); handler.postDelayed(() -> { k[0].setText("\u2715"); k[0].setTextColor(BrevoMobileUi.INK); }, 3000); }
            });
            b.addView(k[0]);
            r.addView(b);
        } else if (!header && name != null) {
            r.addView(new View(c()), BrevoMobileUi.lp(0, 1));
        }
        if (!header) {
            r.setBackground(new android.graphics.drawable.ColorDrawable(0));
        }
        return r;
    }

    private TextView mini(String s, View.OnClickListener l) {
        TextView t = BrevoMobileUi.text(c(), s, 6.4f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        t.setGravity(Gravity.CENTER);
        t.setBackground(new BrevoMobileUi.Cut(0x14FFFFFF, 0, 2f));
        t.setClickable(true);
        t.setOnClickListener(l);
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(BrevoMobileUi.u(13), BrevoMobileUi.u(13));
        lp.leftMargin = BrevoMobileUi.u(2);
        t.setLayoutParams(lp);
        BrevoMobileUi.pressFx(t);
        return t;
    }

    // ================================================================== Family

    private void viewFamily() {
        if (!BrevoMobileData.hasStats) { loading(); return; }
        if (!famAsked) { loading(); return; }
        if (BrevoMobileData.family.isEmpty()) {
            empty("You are not in a family", "You can accept an invitation or create a family. The live server ranking is shown below.",
                    "Create a family", () -> cmd("/cfamily", true));
            LinearLayout rankings = familyRankings();
            if (rankings != null) {
                gap(body, 7);
                body.addView(rankings, BrevoMobileUi.lp(-1, -2));
            }
            return;
        }
        if (!BrevoMobileData.hasFamily || BrevoMobileData.famHead == null) { loading(); return; }
        String[] f = BrevoMobileData.famHead;
        boolean leader = "1".equals(BrevoMobileUi.at(f, 4));

        LinearLayout head = BrevoMobileUi.row(c());
        TextView em = BrevoMobileUi.text(c(), abbr(BrevoMobileUi.at(f, 1)), 8f, 0xFFFFFFFF, BrevoMobileUi.techBlack());
        em.setGravity(Gravity.CENTER);
        em.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.RED, 0, 6f).gradient(BrevoMobileUi.RED, 0xFF7A1B3B));
        head.addView(em, BrevoMobileUi.lp(BrevoMobileUi.u(30), BrevoMobileUi.u(30)));
        LinearLayout ht = BrevoMobileUi.col(c());
        ht.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(f, 1), 8.6f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
        ht.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(f, 2) + " \u00B7 Head: " + BrevoMobileUi.at(f, 3) + (leader ? "  \u00B7  You are the leader" : ""), 5.2f, BrevoMobileUi.MUTED, BrevoMobileUi.semi()));
        head.addView(ht, BrevoMobileUi.lpw(1));
        BrevoMobileUi.margins(ht, 7, 0, 0, 0);
        head.addView(stat(BrevoMobileUi.at(f, 5) + " / " + BrevoMobileUi.at(f, 6), "Online"));
        head.addView(stat(BrevoMobileData.famBank >= 0 ? BrevoMobileUi.money(BrevoMobileData.famBank) : "N/A", "Family bank"));
        head.addView(stat(BrevoMobileUi.at(f, 7), "Rating"));
        if (famSection != 0) {
            TextView back = BrevoMobileUi.button(c(), "\u2039  Family hub", 1, v -> { famSection = 0; render(); });
            head.addView(back);
            BrevoMobileUi.margins(back, 6, 0, 0, 0);
        }
        body.addView(head, BrevoMobileUi.lp(-1, -2));
        gap(body, 8);

        // ---- left: members, log, ads
        LinearLayout left = BrevoMobileUi.col(c());
        LinearLayout mem = BrevoMobileUi.box(c());
        boxTitle(mem, "Members");
        for (String[] m : BrevoMobileData.famOnline) famMember(mem, BrevoMobileUi.at(m, 1), "Lvl " + BrevoMobileUi.at(m, 3), "online", true, leader, BrevoMobileUi.parse(BrevoMobileUi.at(m, 2), -1));
        for (String[] m : BrevoMobileData.famOffline) famMember(mem, BrevoMobileUi.at(m, 1), "Lvl " + BrevoMobileUi.at(m, 2), BrevoMobileUi.at(m, 3), false, leader, -1);
        left.addView(mem, BrevoMobileUi.lp(-1, -2));

        LinearLayout log = BrevoMobileUi.box(c());
        boxTitle(log, "Family log");
        if (BrevoMobileData.famLogs.isEmpty()) log.addView(BrevoMobileUi.text(c(), "Nothing yet.", 5.2f, BrevoMobileUi.DIM, BrevoMobileUi.medium()));
        int n = 0;
        for (String[] l : BrevoMobileData.famLogs) {
            if (n++ >= 8) break;
            LinearLayout r = BrevoMobileUi.row(c());
            r.setGravity(Gravity.TOP);
            r.setPadding(0, BrevoMobileUi.u(1.5f), 0, BrevoMobileUi.u(1.5f));
            r.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(l, 1), 4.8f, BrevoMobileUi.DIM, BrevoMobileUi.tech()), BrevoMobileUi.lp(BrevoMobileUi.u(36), -2));
            r.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(l, 2) + ": " + BrevoMobileUi.at(l, 3), 5.2f, BrevoMobileUi.MUTED, BrevoMobileUi.medium()), BrevoMobileUi.lpw(1));
            log.addView(r, BrevoMobileUi.lp(-1, -2));
        }
        left.addView(log, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(log, 0, 7, 0, 0);

        LinearLayout ads = BrevoMobileUi.box(c());
        boxTitle(ads, "Announcements");
        if (BrevoMobileData.famAds.isEmpty()) ads.addView(BrevoMobileUi.text(c(), "No announcements.", 5.2f, BrevoMobileUi.DIM, BrevoMobileUi.medium()));
        for (String[] a : BrevoMobileData.famAds) {
            LinearLayout r = BrevoMobileUi.row(c());
            r.setPadding(0, BrevoMobileUi.u(1.5f), 0, BrevoMobileUi.u(1.5f));
            TextView t = BrevoMobileUi.text(c(), BrevoMobileUi.at(a, 4) + "\n" + BrevoMobileUi.at(a, 2) + " \u00B7 " + BrevoMobileUi.at(a, 3), 5.2f, BrevoMobileUi.INK, BrevoMobileUi.medium());
            t.setLineSpacing(0, 1.15f);
            r.addView(t, BrevoMobileUi.lpw(1));
            ads.addView(r, BrevoMobileUi.lp(-1, -2));
        }
        if (leader) {
            EditText ad = input("Family chat message", false);
            ads.addView(ad, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(ad, 0, 4, 0, 0);
            TextView post = BrevoMobileUi.button(c(), "Send to family chat", 0, v -> {
                String s = ad.getText().toString().trim().replace("|", " ");
                if (s.isEmpty()) { ad.requestFocus(); return; }
                hideKeyboard();
                BrevoMobileUi.send(act, "/fam " + s);
                ad.setText("");
            });
            ads.addView(post, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(post, 0, 4, 0, 0);
        }
        left.addView(ads, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(ads, 0, 7, 0, 0);

        // ---- right: bank, house, cars, chat
        LinearLayout side = BrevoMobileUi.col(c());
        LinearLayout bank = BrevoMobileUi.box(c());
        boxTitle(bank, "Family bank");
        if (BrevoMobileData.famBank >= 0) {
            kv(bank, "Balance", BrevoMobileUi.money(BrevoMobileData.famBank), BrevoMobileUi.INK);
        } else {
            bank.addView(BrevoMobileUi.text(c(), "A shared family bank is not configured on this server.", 5.2f, BrevoMobileUi.MUTED, BrevoMobileUi.medium()));
        }
        side.addView(bank, BrevoMobileUi.lp(-1, -2));

        LinearLayout house = BrevoMobileUi.box(c());
        boxTitle(house, "Family house");
        int hid = BrevoMobileUi.parse(BrevoMobileUi.at(f, 8), -1);
        kv(house, "House", hid >= 0 ? "#" + hid : "None", BrevoMobileUi.INK);
        kv(house, "Created", BrevoMobileUi.at(f, 10), BrevoMobileUi.INK);
        if (hid >= 0) {
            TextView rt = BrevoMobileUi.button(c(), "Set GPS route", 1, v -> cmd("/brevomobileroute fam", true));
            house.addView(rt, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(rt, 0, 4, 0, 0);
        }
        side.addView(house, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(house, 0, 7, 0, 0);

        LinearLayout carsBox = null, topBox = null;
        if (!BrevoMobileData.famCars.isEmpty()) {
            LinearLayout cars = BrevoMobileUi.box(c());
            carsBox = cars;
            boxTitle(cars, "Family cars");
            for (String[] v : BrevoMobileData.famCars) kv(cars, BrevoMobileUi.at(v, 1), "ID " + BrevoMobileUi.at(v, 3), BrevoMobileUi.MUTED);
            side.addView(cars, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(cars, 0, 7, 0, 0);
        }

        LinearLayout chat = BrevoMobileUi.box(c());
        boxTitle(chat, "Family");
        TextView fc = BrevoMobileUi.button(c(), "Use the FAMILY chat channel", 1, v -> { BrevoMobileChat.setChannel(act, "FAMILY"); close(); });
        chat.addView(fc, BrevoMobileUi.lp(-1, -2));
        if (leader) {
            TextView manage = BrevoMobileUi.button(c(), "Open family management", 1, v -> cmd("/family", true));
            chat.addView(manage, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(manage, 0, 4, 0, 0);
            EditText fid = input("Player ID to invite (near you)", true);
            chat.addView(fid, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(fid, 0, 5, 0, 0);
            TextView inv = BrevoMobileUi.button(c(), "Invite to the family", 0, v -> {
                int pid = BrevoMobileUi.parse(fid.getText().toString(), -1);
                if (pid < 0) { fid.requestFocus(); return; }
                hideKeyboard();
                BrevoMobileUi.send(act, "/faminvite " + pid);
                fid.setText("");
            });
            chat.addView(inv, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(inv, 0, 4, 0, 0);
        }
        TextView leave = BrevoMobileUi.button(c(), "Family options / leave", 3, v -> cmd("/family", true));
        chat.addView(leave, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(leave, 0, 5, 0, 0);
        side.addView(chat, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(chat, 0, 7, 0, 0);

        topBox = familyRankings();
        if (topBox != null) {
            side.addView(topBox, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(topBox, 0, 7, 0, 0);
        }
        // ---------------- BrevoMobile family hub: 6 sections
        LinearLayout wars = famRanking(f);
        LinearLayout[] all = {mem, log, ads, bank, house, chat, wars};
        for (LinearLayout b : all) detach(b);
        if (carsBox != null) detach(carsBox);
        if (topBox != null) detach(topBox);
        switch (famSection) {
            case 1: body.addView(mem, BrevoMobileUi.lp(-1, -2)); break;
            case 2: body.addView(twoCols(bank, topBox != null ? topBox : BrevoMobileUi.col(c()), 1f), BrevoMobileUi.lp(-1, -2)); break;
            case 3: body.addView(twoCols(wars, topBox != null ? topBox : BrevoMobileUi.col(c()), 1.3f), BrevoMobileUi.lp(-1, -2)); break;
            case 4: body.addView(twoCols(house, carsBox != null ? carsBox : BrevoMobileUi.col(c()), 1f), BrevoMobileUi.lp(-1, -2)); break;
            case 5: body.addView(twoCols(ads, log, 1f), BrevoMobileUi.lp(-1, -2)); break;
            case 6: body.addView(chat, BrevoMobileUi.lp(-1, -2)); break;
            default: famHub(f, leader); break;
        }
    }

    // ---------------------------------------------------------------- family hub
    private int famSection = 0;

    private static void detach(View v) {
        if (v != null && v.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) v.getParent()).removeView(v);
    }

    private LinearLayout familyRankings() {
        if (BrevoMobileData.famTop.isEmpty()) return null;
        LinearLayout top = BrevoMobileUi.box(c());
        boxTitle(top, "Top families");
        for (String[] t : BrevoMobileData.famTop) {
            boolean mine = "1".equals(BrevoMobileUi.at(t, 5));
            kv(top, BrevoMobileUi.at(t, 1) + ". " + BrevoMobileUi.at(t, 2), BrevoMobileUi.at(t, 3), mine ? BrevoMobileUi.RED : BrevoMobileUi.MUTED);
        }
        return top;
    }

    private int familyRank() {
        for (String[] t : BrevoMobileData.famTop) {
            if ("1".equals(BrevoMobileUi.at(t, 5))) return BrevoMobileUi.parse(BrevoMobileUi.at(t, 1), -1);
        }
        return -1;
    }

    private LinearLayout famRanking(String[] f) {
        LinearLayout w = BrevoMobileUi.box(c());
        boxTitle(w, "Family ranking");
        kv(w, "Rating", BrevoMobileUi.at(f, 7), BrevoMobileUi.GOLD);
        int place = familyRank();
        kv(w, "Top 10 position", place > 0 ? "#" + place : "Not currently in the top 10", place > 0 ? BrevoMobileUi.OK : BrevoMobileUi.DIM);
        return w;
    }

    private void famHub(String[] f, boolean leader) {
        int online = BrevoMobileUi.parse(BrevoMobileUi.at(f, 5), 0), total = BrevoMobileUi.parse(BrevoMobileUi.at(f, 6), 0);
        int hid = BrevoMobileUi.parse(BrevoMobileUi.at(f, 8), -1);
        Object[][] tiles = {
                {"MEMBERS", total + "", online + " online now", 0xFFFF8A3D, 1},
                {"FAMILY BANK", BrevoMobileData.famBank >= 0 ? BrevoMobileUi.money(BrevoMobileData.famBank) : "N/A", "Read-only server data", 0xFF3DDC84, 2},
                {"RANKING", familyRank() > 0 ? "#" + familyRank() : "Unranked", "Rating " + BrevoMobileUi.at(f, 7), 0xFFFF2D55, 3},
                {"BASE", hid >= 0 ? "House #" + hid : "No house", BrevoMobileData.famCars.size() + " family cars", 0xFF38BDF8, 4},
                {"BOARD", BrevoMobileData.famAds.size() + "", "Announcements \u00B7 log", 0xFFB14CFF, 5},
                {leader ? "MANAGE" : "FAMILY", leader ? "Leader tools" : "Chat \u00B7 leave", leader ? "Invite \u00B7 colour \u00B7 badge" : "Family chat channel", 0xFFFFC23D, 6}
        };
        for (int r = 0; r < 2; r++) {
            LinearLayout row = BrevoMobileUi.row(c());
            for (int k = 0; k < 3; k++) {
                Object[] t = tiles[r * 3 + k];
                row.addView(hubTile((String) t[0], (String) t[1], (String) t[2], (Integer) t[3], (Integer) t[4]), BrevoMobileUi.lpw(1));
                if (k < 2) { View g = new View(c()); row.addView(g, BrevoMobileUi.lp(BrevoMobileUi.u(5), 1)); }
            }
            body.addView(row, BrevoMobileUi.lp(-1, BrevoMobileUi.u(62)));
            if (r == 0) gap(body, 5);
        }
    }

    private View hubTile(String title, String value, String sub, int color, int section) {
        LinearLayout t = BrevoMobileUi.col(c());
        t.setPadding(BrevoMobileUi.u(8), BrevoMobileUi.u(7), BrevoMobileUi.u(8), BrevoMobileUi.u(7));
        t.setBackground(new BrevoMobileUi.Cut((color & 0x00FFFFFF) | 0x22000000, (color & 0x00FFFFFF) | 0x66000000, 7f).gradient((color & 0x00FFFFFF) | 0x33000000, 0x14FFFFFF));
        View bar = new View(c());
        bar.setBackground(new BrevoMobileUi.Cut(color, 0, 1f));
        t.addView(bar, BrevoMobileUi.lp(BrevoMobileUi.u(14), BrevoMobileUi.u(1.6f)));
        TextView tt = BrevoMobileUi.text(c(), title, 5f, color, BrevoMobileUi.techBlack());
        tt.setLetterSpacing(0.12f);
        t.addView(tt);
        BrevoMobileUi.margins(tt, 0, 4, 0, 0);
        t.addView(BrevoMobileUi.text(c(), value, 10f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
        View sp = new View(c());
        t.addView(sp, BrevoMobileUi.lpw(1));
        t.addView(BrevoMobileUi.text(c(), sub + "  \u203A", 5f, BrevoMobileUi.MUTED, BrevoMobileUi.semi()));
        t.setClickable(true);
        t.setOnClickListener(v -> { famSection = section; render(); });
        return t;
    }

    private void famMember(LinearLayout parent, String name, String lvl, String seen, boolean online, boolean leader, int playerId) {
        LinearLayout r = BrevoMobileUi.row(c());
        r.setPadding(0, BrevoMobileUi.u(2.5f), 0, BrevoMobileUi.u(2.5f));
        android.text.SpannableString sp = new android.text.SpannableString("\u25CF  " + name);
        sp.setSpan(new android.text.style.ForegroundColorSpan(online ? BrevoMobileUi.OK : BrevoMobileUi.DIM), 0, 1, 0);
        TextView n = BrevoMobileUi.text(c(), "", 5.4f, BrevoMobileUi.INK, BrevoMobileUi.semi());
        n.setText(sp);
        n.setSingleLine(true);
        r.addView(n, BrevoMobileUi.lpw(1.6f));
        r.addView(BrevoMobileUi.text(c(), lvl, 5.2f, BrevoMobileUi.MUTED, BrevoMobileUi.tech()), BrevoMobileUi.lpw(0.6f));
        TextView s = BrevoMobileUi.text(c(), seen, 5.2f, online ? BrevoMobileUi.OK : BrevoMobileUi.MUTED, BrevoMobileUi.semi());
        s.setSingleLine(true);
        r.addView(s, BrevoMobileUi.lpw(1f));
        if (leader && online && playerId >= 0 && !name.equalsIgnoreCase(BrevoMobileData.name)) {
            final TextView[] k = new TextView[1];
            k[0] = mini("\u2715", v -> {
                if ("?".contentEquals(k[0].getText())) { BrevoMobileUi.send(act, "/famuninvite " + playerId); refreshLater("/emfamily"); }
                else { k[0].setText("?"); k[0].setTextColor(0xFFFF8AA0); handler.postDelayed(() -> { k[0].setText("\u2715"); k[0].setTextColor(BrevoMobileUi.INK); }, 3000); }
            });
            r.addView(k[0]);
        }
        parent.addView(r, BrevoMobileUi.lp(-1, -2));
    }

    // ================================================================== Inventory

    private void viewInventory() {
        if (!BrevoMobileData.hasStats) { loading(); return; }
        List<String[]> items = BrevoMobileData.items;
        if (items.isEmpty()) {
            empty("Your pockets are empty", "Items carried by your character will appear here, grouped by type.", null, null);
            return;
        }
        if (invSel >= items.size()) invSel = 0;
        LinearLayout grid = BrevoMobileUi.col(c());
        for (int start = 0; start < items.size();) {
            String category = BrevoMobileUi.at(items.get(start), 1);
            TextView label = BrevoMobileUi.label(c(), category);
            grid.addView(label, BrevoMobileUi.lp(-1, -2));
            BrevoMobileUi.margins(label, 0, 0, 0, 4);

            int end = start;
            while (end < items.size() && category.equals(BrevoMobileUi.at(items.get(end), 1))) end++;
            for (int i = start; i < end; i += 3) {
                LinearLayout r = BrevoMobileUi.row(c());
                for (int j = i; j < i + 3; j++) {
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, BrevoMobileUi.u(40), 1f);
                    if (j > i) lp.leftMargin = BrevoMobileUi.u(5);
                    if (j >= end) { r.addView(new View(c()), lp); continue; }
                    String[] it = items.get(j);
                    LinearLayout cell = BrevoMobileUi.col(c());
                    cell.setGravity(Gravity.CENTER);
                    boolean on = j == invSel;
                    cell.setBackground(new BrevoMobileUi.Cut(on ? 0x33FF2D55 : BrevoMobileUi.TILE, on ? BrevoMobileUi.RED : 0, 4f));
                    cell.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(it, 2), 5.6f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
                    cell.addView(BrevoMobileUi.text(c(), "\u00D7 " + BrevoMobileUi.at(it, 3), 5.6f, BrevoMobileUi.MUTED, BrevoMobileUi.tech()));
                    final int idx = j;
                    cell.setClickable(true);
                    cell.setOnClickListener(v -> { invSel = idx; render(); });
                    r.addView(cell, lp);
                }
                grid.addView(r, BrevoMobileUi.lp(-1, -2));
                if (i + 3 < end) gap(grid, 5);
            }
            start = end;
            if (start < items.size()) gap(grid, 7);
        }
        String[] s = items.get(invSel);
        LinearLayout d = BrevoMobileUi.box(c());
        boxTitle(d, "Selected");
        d.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(s, 2), 9f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
        TextView q = BrevoMobileUi.text(c(), BrevoMobileUi.at(s, 1) + " \u00B7 Amount: " + BrevoMobileUi.at(s, 3), 5.6f, BrevoMobileUi.MUTED, BrevoMobileUi.semi());
        d.addView(q);
        BrevoMobileUi.margins(q, 0, 2, 0, 6);
        String command = BrevoMobileUi.at(s, 4).trim();
        if (!command.isEmpty()) d.addView(BrevoMobileUi.button(c(), "Use", 0, v -> cmd(command, true)), BrevoMobileUi.lp(-1, -2));
        else d.addView(BrevoMobileUi.text(c(), "This item is used automatically in the game.", 5f, BrevoMobileUi.DIM, BrevoMobileUi.medium()));
        body.addView(twoCols(grid, d, 1.8f), BrevoMobileUi.lp(-1, -2));
    }

    // ================================================================== GPS

    private void viewGps() {
        gpsRow("GPS navigator", "All places of the city: jobs, shops, factions", "/gps");
        gpsRow("My house", BrevoMobileData.house >= 0 ? "House #" + BrevoMobileData.house : "You have no house", "/brevomobileroute house");
        gpsRow("Family house", BrevoMobileData.family.isEmpty() ? "You are not in a family" : BrevoMobileData.family, "/brevomobileroute fam");
        gpsRow("Remove route", "Clears the red marker from the map", "/brevomobileroute off");
    }

    private void gpsRow(String name, String text, String command) {
        LinearLayout r = BrevoMobileUi.row(c());
        r.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.TILE, 0, 4f));
        r.setPadding(BrevoMobileUi.u(8), BrevoMobileUi.u(6), BrevoMobileUi.u(8), BrevoMobileUi.u(6));
        LinearLayout t = BrevoMobileUi.col(c());
        t.addView(BrevoMobileUi.text(c(), name, 6.6f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
        t.addView(BrevoMobileUi.text(c(), text, 5.2f, BrevoMobileUi.MUTED, BrevoMobileUi.medium()));
        r.addView(t, BrevoMobileUi.lpw(1));
        r.addView(BrevoMobileUi.button(c(), "Go", 0, v -> cmd(command, true)), BrevoMobileUi.lp(BrevoMobileUi.u(40), -2));
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
        lp.bottomMargin = BrevoMobileUi.u(5);
        body.addView(r, lp);
    }

    // ================================================================== Reports

    private void viewReports() {
        LinearLayout a = BrevoMobileUi.box(c());
        boxTitle(a, "Complaint about a player");
        TextView t = BrevoMobileUi.text(c(), "Write who broke the rules, which rule and what happened. Add a video or screenshot link if you have one. Admins answer inside the game and you get a card when they do.", 5.4f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
        t.setLineSpacing(0, 1.25f);
        a.addView(t);
        LinearLayout r = BrevoMobileUi.row(c());
        r.addView(BrevoMobileUi.button(c(), "Create complaint / my complaints", 0,
                v -> openReportCenter()), BrevoMobileUi.lpw(1));
        a.addView(r, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(r, 0, 6, 0, 0);

        LinearLayout q = BrevoMobileUi.box(c());
        boxTitle(q, "Ask an admin now");
        TextView qt = BrevoMobileUi.text(c(), "A short question goes to the admins who are online.", 5.4f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
        q.addView(qt);
        TextView b = BrevoMobileUi.button(c(), "Open the in-game contact form", 0, v -> {
            close();
            BrevoMobileUi.send(act, "/report");
        });
        q.addView(b, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(b, 0, 5, 0, 0);
        body.addView(twoCols(a, q, 1f), BrevoMobileUi.lp(-1, -2));
    }

    private void openReportCenter() {
        close();
        Intent intent = new Intent(act, ReportsActivity.class);
        intent.putExtra(ReportsActivity.EXTRA_SERVER, Settings.DEFAULT_SERVER_NAME);
        act.startActivity(intent);
    }

    // ================================================================== Rules

    private void viewRules() {
        String[][] rules = {
                {"1. Roleplay first", "Play your character like a real person. Do not mix things from real life (OOC) into the game (IC). Use the OOC channel for off-role talk."},
                {"2. No DM or DB", "Do not attack or kill without a roleplay reason. Do not use a car as a weapon."},
                {"3. No cheats or bugs", "Cheats, mods that give an advantage and abusing bugs are punished with a ban. Found a bug? Report it."},
                {"4. Respect", "No insults, threats or advertising. Talk to admins politely."},
                {"5. Factions and families", "Follow the rules of your faction. Leaders are responsible for their members."},
                {"6. Complaints", "Complaints need proof. Fake complaints are punished. Admin decisions can be questioned only through a complaint."},
        };
        for (String[] r : rules) {
            LinearLayout b = BrevoMobileUi.box(c());
            b.addView(BrevoMobileUi.text(c(), r[0], 6.8f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
            TextView t = BrevoMobileUi.text(c(), r[1], 5.4f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
            t.setLineSpacing(0, 1.25f);
            b.addView(t);
            BrevoMobileUi.margins(t, 0, 2, 0, 0);
            LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
            lp.bottomMargin = BrevoMobileUi.u(5);
            body.addView(b, lp);
        }
    }

    // ================================================================== Settings

    private void viewSettings() {
        SharedPreferences p = BrevoMobileUi.prefs(act);
        LinearLayout hud = BrevoMobileUi.box(c());
        boxTitle(hud, "HUD");
        toggle(hud, "jump", "JUMP button", "The diamond button on the right side", true);
        toggle(hud, "tickets", "Notification cards", "PayDay, report answers, wanted level, money", true);
        toggle(hud, "bank", "Bank in the top bar", "Shows your bank balance next to cash", true);
        toggle(hud, "radar_frame", "Radar frame", "The frame and N marker around the map", false);

        LinearLayout chat = BrevoMobileUi.box(c());
        boxTitle(chat, "Chat");
        toggle(chat, "chat_channels", "Channel bar", "LOCAL, OOC, ACTION, RADIO... above the chat input", true);
        TextView sz = BrevoMobileUi.label(c(), "HUD size (after restart)");
        chat.addView(sz);
        BrevoMobileUi.margins(sz, 0, 7, 0, 3);
        LinearLayout sr = BrevoMobileUi.row(c());
        float cur = p.getFloat("hud_scale", 1f);
        String[][] sizes = {{"Small", "0.88"}, {"Normal", "1"}, {"Large", "1.12"}};
        for (int i = 0; i < sizes.length; i++) {
            float v = Float.parseFloat(sizes[i][1]);
            TextView b = BrevoMobileUi.button(c(), sizes[i][0], Math.abs(cur - v) < 0.01f ? 0 : 1, view -> {
                p.edit().putFloat("hud_scale", v).apply();
                render();
            });
            sr.addView(b, BrevoMobileUi.lpw(1));
            if (i > 0) BrevoMobileUi.margins(b, 4, 0, 0, 0);
        }
        chat.addView(sr, BrevoMobileUi.lp(-1, -2));
        body.addView(twoCols(hud, chat, 1f), BrevoMobileUi.lp(-1, -2));

        // graphics
        LinearLayout gfx = BrevoMobileUi.box(c());
        boxTitle(gfx, "Graphics");
        TextView gt = BrevoMobileUi.text(c(), "Sets the GTA draw distance, shadows and car reflections together. Visual quality and resolution stay in the GTA settings menu. Ultra needs a strong phone.", 5f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
        gt.setLineSpacing(0, 1.2f);
        gfx.addView(gt);
        LinearLayout gr = BrevoMobileUi.row(c());
        int curG = p.getInt("graphics", 2);
        String[] gl = {"Low", "Medium", "High", "Ultra"};
        for (int i = 0; i < gl.length; i++) {
            final int lvl = i;
            TextView b = BrevoMobileUi.button(c(), gl[i], curG == i ? 0 : 1, view -> {
                p.edit().putInt("graphics", lvl).apply();
                if (BrevoMobileHud.current != null) BrevoMobileHud.current.applyGraphics();
                render();
            });
            gr.addView(b, BrevoMobileUi.lpw(1));
            if (i > 0) BrevoMobileUi.margins(b, 4, 0, 0, 0);
        }
        gfx.addView(gr, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(gr, 0, 6, 0, 4);
        toggle(gfx, "cinematic", "Cinematic filter", "Soft dark edges around the screen", true);

        // combat feedback
        LinearLayout cb = BrevoMobileUi.box(c());
        boxTitle(cb, "Combat");
        toggle(cb, "c_hit", "Hit marker", "Small cross at the crosshair when your shot lands", true);
        toggle(cb, "c_dmg", "Damage numbers", "Damage pops next to the crosshair (gold = headshot)", true);
        toggle(cb, "c_hs", "Headshot sound", "A short click on a headshot", true);
        toggle(cb, "c_kill", "Kill sound", "A sound when your hit kills", true);
        TextView ct = BrevoMobileUi.label(c(), "Colour");
        cb.addView(ct);
        BrevoMobileUi.margins(ct, 0, 6, 0, 3);
        LinearLayout crow = BrevoMobileUi.row(c());
        String[] cn = {"Teal", "Red", "Yellow", "White", "Purple"};
        int curC = p.getInt("c_color", 0);
        for (int i = 0; i < cn.length; i++) {
            final int ci = i;
            TextView b = BrevoMobileUi.button(c(), cn[i], curC == i ? 0 : 1, view -> { p.edit().putInt("c_color", ci).apply(); render(); });
            crow.addView(b, BrevoMobileUi.lpw(1));
            if (i > 0) BrevoMobileUi.margins(b, 3, 0, 0, 0);
        }
        cb.addView(crow, BrevoMobileUi.lp(-1, -2));
        TextView st = BrevoMobileUi.label(c(), "Size");
        cb.addView(st);
        BrevoMobileUi.margins(st, 0, 6, 0, 3);
        LinearLayout srow = BrevoMobileUi.row(c());
        String[][] cs = {{"Small", "0.8"}, {"Normal", "1"}, {"Large", "1.3"}};
        float curS = p.getFloat("c_size", 1f);
        for (int i = 0; i < cs.length; i++) {
            float v = Float.parseFloat(cs[i][1]);
            TextView b = BrevoMobileUi.button(c(), cs[i][0], Math.abs(curS - v) < 0.01f ? 0 : 1, view -> { p.edit().putFloat("c_size", v).apply(); render(); });
            srow.addView(b, BrevoMobileUi.lpw(1));
            if (i > 0) BrevoMobileUi.margins(b, 3, 0, 0, 0);
        }
        cb.addView(srow, BrevoMobileUi.lp(-1, -2));
        TextView gn = BrevoMobileUi.text(c(), "If the game feels slow, choose a lower level.", 4.8f, BrevoMobileUi.DIM, BrevoMobileUi.medium());
        gfx.addView(gn);
        LinearLayout.LayoutParams gp = BrevoMobileUi.lp(-1, -2);
        gp.topMargin = BrevoMobileUi.u(7);
        body.addView(twoCols(gfx, cb, 1f), gp);
    }

    private void toggle(LinearLayout parent, String key, String name, String text, boolean def) {
        SharedPreferences p = BrevoMobileUi.prefs(act);
        boolean on = p.getBoolean(key, def);
        LinearLayout r = BrevoMobileUi.row(c());
        r.setPadding(0, BrevoMobileUi.u(3), 0, BrevoMobileUi.u(3));
        LinearLayout t = BrevoMobileUi.col(c());
        t.addView(BrevoMobileUi.text(c(), name, 6f, BrevoMobileUi.INK, BrevoMobileUi.semi()));
        t.addView(BrevoMobileUi.text(c(), text, 4.8f, BrevoMobileUi.MUTED, BrevoMobileUi.medium()));
        r.addView(t, BrevoMobileUi.lpw(1));
        TextView sw = BrevoMobileUi.text(c(), on ? "ON" : "OFF", 5f, on ? 0xFFFFFFFF : BrevoMobileUi.MUTED, BrevoMobileUi.bold());
        sw.setGravity(Gravity.CENTER);
        sw.setBackground(new BrevoMobileUi.Cut(on ? BrevoMobileUi.RED : 0x1FFFFFFF, 0, 2.5f));
        r.addView(sw, BrevoMobileUi.lp(BrevoMobileUi.u(24), BrevoMobileUi.u(11)));
        r.setClickable(true);
        r.setOnClickListener(v -> {
            p.edit().putBoolean(key, !on).apply();
            if (BrevoMobileHud.current != null) BrevoMobileHud.current.applySettings();
            BrevoMobileChat.applySettings(act);
            render();
        });
        parent.addView(r, BrevoMobileUi.lp(-1, -2));
    }
}
