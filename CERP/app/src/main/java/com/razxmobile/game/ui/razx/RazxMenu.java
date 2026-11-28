package com.razxmobile.game.ui.razx;

import android.app.Activity;
import android.content.Context;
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

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Razx main menu: one window with tabs - Profile, Statistics, Organization, Family,
 * Inventory, GPS, Reports, Rules, Settings. Data comes from the gamemode over the
 * dialog bridge (see RazxData); every action is a normal server command, so the
 * server checks all rights.
 */
public class RazxMenu {

    private static final String[][] TABS = {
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

    private static RazxMenu inst;

    private final Activity act;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout overlay;
    private LinearLayout panel;
    private LinearLayout nav, body;
    private ScrollView scroll;
    private TextView title, sub, who;
    private String tab = "profile";
    private boolean orgAsked, famAsked;
    private int invSel = 0;
    private long lastStatsAsk;
    private int shownCash = Integer.MIN_VALUE, shownBank = Integer.MIN_VALUE;
    private int ticks;

    /** Live: money on the profile every second, server data every 12 seconds. */
    private final Runnable live = new Runnable() {
        @Override public void run() {
            if (inst != RazxMenu.this) return;
            ticks++;
            if (!typing()) {
                if ("profile".equals(tab) && RazxData.hasStats && (shownCash != RazxData.cash || shownBank != RazxData.bank)) render();
                if (ticks % 12 == 0) {
                    if ("org".equals(tab) && !RazxData.org.isEmpty()) RazxUi.send(act, "/emorg");
                    else if ("family".equals(tab) && !RazxData.family.isEmpty()) RazxUi.send(act, "/emfamily");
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
            RazxWheel.close();
            RazxPhone.close();
            inst = new RazxMenu(a);
        }
        inst.select(tab == null || tab.isEmpty() ? "profile" : tab);
    }

    public static void close() {
        if (inst == null) return;
        RazxMenu m = inst;
        inst = null;
        m.hideKeyboard();
        m.handler.removeCallbacksAndMessages(null);
        if (m.overlay.getParent() instanceof ViewGroup) ((ViewGroup) m.overlay.getParent()).removeView(m.overlay);
    }

    public static boolean isOpen() { return inst != null; }

    /** Dialog bridge data (caption "EM", ids 31000..31009). */
    public static void onData(Activity a, int dialogId, String content) {
        String t = RazxData.parse(dialogId, content);
        if (t == null) return;
        if ("admins".equals(t) || "stats".equals(t) || "org".equals(t) || "lead".equals(t)) RazxPhone.onData(t);
        if ("lead".equals(t)) {
            if (inst != null && "org".equals(inst.tab) && !inst.typing()) inst.render();   // my rights changed
            return;
        }
        if ("admins".equals(t)) return;
        if ("org".equals(t) && inst == null && RazxPhone.isOpen()) return;   // asked by the phone Leader app
        if (inst == null) {
            // the player typed /family or /emorg himself: show it in the menu
            if (dialogId >= 31001 && dialogId <= 31002) open(a, t);
            return;
        }
        if ("stats".equals(t)) {
            if ("org".equals(inst.tab) && !RazxData.org.isEmpty() && !inst.orgAsked) { inst.orgAsked = true; RazxUi.send(a, "/emorg"); }
            if ("family".equals(inst.tab) && !RazxData.family.isEmpty() && !inst.famAsked) { inst.famAsked = true; RazxUi.send(a, "/emfamily"); }
            if (!inst.typing()) inst.render();
            return;
        }
        if (t.equals(inst.tab) && !inst.typing()) inst.render();
    }

    // ================================================================== window

    private RazxMenu(Activity a) {
        act = a;
        RazxUi.init(a);
        ViewGroup content = a.findViewById(android.R.id.content);
        overlay = new FrameLayout(a);
        overlay.setBackgroundColor(0xB3000000);
        overlay.setClickable(true);
        overlay.setOnClickListener(v -> close());

        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int sw = Math.max(dm.widthPixels, dm.heightPixels), sh = Math.min(dm.widthPixels, dm.heightPixels);
        int w = Math.min(sw - RazxUi.u(24), RazxUi.u(580));
        int h = Math.min(sh - RazxUi.u(20), RazxUi.u(320));

        panel = RazxUi.row(a);
        panel.setGravity(Gravity.TOP);
        panel.setClickable(true);
        panel.setBackground(new RazxUi.Cut(RazxUi.PANEL_SOLID, 0x26FFFFFF, 8f));
        panel.setClipToPadding(true);
        overlay.addView(panel, new FrameLayout.LayoutParams(w, h, Gravity.CENTER));

        // ---- left navigation
        LinearLayout left = RazxUi.col(a);
        left.setBackgroundColor(0x66000000);
        left.setPadding(RazxUi.u(7), RazxUi.u(9), RazxUi.u(7), RazxUi.u(8));
        panel.addView(left, RazxUi.lp(RazxUi.u(118), -1));

        LinearLayout brand = RazxUi.row(a);
        TextView mark = RazxUi.text(a, "B", 8f, 0xFF0B0B10, RazxUi.techBlack());
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(new RazxUi.Cut(RazxUi.RED, 0, 3f).gradient(RazxUi.RED, RazxUi.EMBER));
        brand.addView(mark, RazxUi.lp(RazxUi.u(15), RazxUi.u(15)));
        LinearLayout bt = RazxUi.col(a);
        bt.addView(RazxUi.text(a, "BREVO MENU", 6.6f, RazxUi.INK, RazxUi.techBlack()));
        who = RazxUi.text(a, "", 4.4f, RazxUi.MUTED, RazxUi.bold());
        who.setLetterSpacing(0.08f);
        bt.addView(who);
        brand.addView(bt);
        RazxUi.margins(bt, 5, 0, 0, 0);
        left.addView(brand);

        ScrollView navScroll = new ScrollView(a);
        navScroll.setVerticalScrollBarEnabled(false);
        nav = RazxUi.col(a);
        navScroll.addView(nav);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-1, 0, 1f);
        nl.topMargin = RazxUi.u(8);
        left.addView(navScroll, nl);
        for (String[] t : TABS) nav.addView(navItem(t));

        TextView foot = RazxUi.text(a, "BREVO MOBILE \u00B7 178.130.53.99:1477", 4.2f, RazxUi.DIM, RazxUi.semi());
        left.addView(foot);
        RazxUi.margins(foot, 0, 6, 0, 0);

        // ---- right: header + body
        LinearLayout right = RazxUi.col(a);
        panel.addView(right, new LinearLayout.LayoutParams(0, -1, 1f));
        LinearLayout head = RazxUi.row(a);
        head.setPadding(RazxUi.u(11), RazxUi.u(9), RazxUi.u(8), RazxUi.u(7));
        LinearLayout ht = RazxUi.col(a);
        title = RazxUi.text(a, "", 9f, RazxUi.INK, RazxUi.bold());
        sub = RazxUi.text(a, "", 5f, RazxUi.MUTED, RazxUi.medium());
        ht.addView(title);
        ht.addView(sub);
        RazxUi.margins(sub, 0, 1.5f, 0, 0);
        head.addView(ht, RazxUi.lpw(1));
        TextView x = RazxUi.text(a, "\u2715", 7f, RazxUi.INK, RazxUi.bold());
        x.setGravity(Gravity.CENTER);
        x.setBackground(new RazxUi.Cut(0x14FFFFFF, 0, 3f));
        x.setClickable(true);
        x.setContentDescription("Close");
        x.setOnClickListener(v -> close());
        head.addView(x, RazxUi.lp(RazxUi.u(17), RazxUi.u(17)));
        right.addView(head);
        View line = new View(a);
        line.setBackgroundColor(RazxUi.LINE);
        right.addView(line, RazxUi.lp(-1, Math.max(1, RazxUi.u(0.5f))));

        scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        body = RazxUi.col(a);
        body.setPadding(RazxUi.u(11), RazxUi.u(9), RazxUi.u(11), RazxUi.u(11));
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
        RazxUi.send(act, "/razxui stats");
    }

    private View navItem(String[] t) {
        TextView v = RazxUi.text(act, t[1], 6f, RazxUi.MUTED, RazxUi.semi());
        v.setTag(t[0]);
        v.setPadding(RazxUi.u(8), RazxUi.u(5.5f), RazxUi.u(6), RazxUi.u(5.5f));
        v.setClickable(true);
        v.setOnClickListener(view -> select(t[0]));
        LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
        lp.bottomMargin = RazxUi.u(1.5f);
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
            v.setTextColor(on ? 0xFFFFFFFF : RazxUi.MUTED);
            v.setBackground(on ? new NavBg() : null);
        }
        for (String[] x : TABS) if (x[0].equals(t)) { title.setText(x[1]); sub.setText(x[2]); }
        hideKeyboard();
        if ("org".equals(t)) { orgAsked = false; if (!RazxData.org.isEmpty()) { orgAsked = true; RazxUi.send(act, "/emorg"); RazxUi.send(act, "/razxlead ranks"); } }
        if ("family".equals(t)) { famSection = 0; famAsked = false; if (!RazxData.family.isEmpty()) { famAsked = true; RazxUi.send(act, "/emfamily"); } }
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
            p.setColor(RazxUi.RED);
            cv.drawRect(b.left, b.top, b.left + Math.max(2, RazxUi.u(1.4f)), b.bottom, p);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private void render() {
        if (inst != this) return;
        shownCash = RazxData.cash;
        shownBank = RazxData.bank;
        final int keepY = scroll.getScrollY();
        scroll.post(() -> scroll.scrollTo(0, keepY));
        body.removeAllViews();
        String n = RazxData.name.isEmpty() ? "" : RazxData.name.toUpperCase(Locale.US);
        who.setText(RazxData.hasStats ? n + " \u00B7 LVL " + RazxData.level : "");
        switch (tab) {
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

    // ================================================================== building blocks

    private Context c() { return act; }

    private void loading() {
        TextView t = RazxUi.text(c(), "Loading...", 6f, RazxUi.MUTED, RazxUi.semi());
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, RazxUi.u(40), 0, 0);
        body.addView(t, RazxUi.lp(-1, -2));
    }

    private void empty(String head, String text, String btn, Runnable action) {
        LinearLayout e = RazxUi.col(c());
        e.setGravity(Gravity.CENTER_HORIZONTAL);
        e.setPadding(RazxUi.u(10), RazxUi.u(28), RazxUi.u(10), RazxUi.u(10));
        TextView h = RazxUi.text(c(), head, 8.5f, RazxUi.INK, RazxUi.bold());
        h.setGravity(Gravity.CENTER);
        e.addView(h);
        TextView t = RazxUi.text(c(), text, 5.6f, RazxUi.MUTED, RazxUi.medium());
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.25f);
        e.addView(t, RazxUi.lp(RazxUi.u(240), -2));
        RazxUi.margins(t, 0, 4, 0, 0);
        if (btn != null) {
            TextView b = RazxUi.button(c(), btn, 0, v -> action.run());
            e.addView(b);
            RazxUi.margins(b, 0, 9, 0, 0);
        }
        body.addView(e, RazxUi.lp(-1, -2));
    }

    private LinearLayout tile(String label, String value, String small) {
        LinearLayout b = RazxUi.box(c());
        b.addView(RazxUi.label(c(), label));
        TextView v = RazxUi.text(c(), value, 10f, RazxUi.INK, RazxUi.tech());
        b.addView(v);
        RazxUi.margins(v, 0, 2, 0, 0);
        if (small != null) b.addView(RazxUi.text(c(), small, 4.8f, RazxUi.MUTED, RazxUi.semi()));
        return b;
    }

    private LinearLayout tiles(View... vs) {
        LinearLayout r = RazxUi.row(c());
        r.setGravity(Gravity.TOP);
        for (int i = 0; i < vs.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
            if (i > 0) lp.leftMargin = RazxUi.u(6);
            r.addView(vs[i], lp);
        }
        LinearLayout.LayoutParams rl = RazxUi.lp(-1, -2);
        rl.bottomMargin = RazxUi.u(7);
        r.setLayoutParams(rl);
        return r;
    }

    private void kv(LinearLayout parent, String k, String v, int color) {
        LinearLayout r = RazxUi.row(c());
        r.setPadding(0, RazxUi.u(2.2f), 0, RazxUi.u(2.2f));
        r.addView(RazxUi.text(c(), k, 5.6f, RazxUi.MUTED, RazxUi.semi()), RazxUi.lpw(1));
        TextView t = RazxUi.text(c(), v, 5.8f, color, RazxUi.tech());
        t.setGravity(Gravity.END);
        r.addView(t);
        parent.addView(r, RazxUi.lp(-1, -2));
    }

    private TextView boxTitle(LinearLayout box, String s) {
        TextView l = RazxUi.label(c(), s);
        box.addView(l);
        RazxUi.margins(l, 0, 0, 0, 4);
        return l;
    }

    private RazxHud.Lane lane(int value, int color) {
        RazxHud.Lane l = new RazxHud.Lane(c(), null, color);
        l.set(value);
        return l;
    }

    private EditText input(String hint, boolean number) {
        EditText e = new EditText(c());
        e.setHint(hint);
        e.setHintTextColor(RazxUi.DIM);
        e.setTextColor(RazxUi.INK);
        e.setTextSize(TypedValue.COMPLEX_UNIT_PX, RazxUi.uf(5.8f));
        e.setTypeface(RazxUi.semi());
        e.setSingleLine(true);
        e.setInputType(number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        e.setPadding(RazxUi.u(6), RazxUi.u(4.5f), RazxUi.u(6), RazxUi.u(4.5f));
        e.setBackground(new RazxUi.Cut(0x66000000, 0x26FFFFFF, 3f));
        RazxUi.liftOnFocus(e, panel);
        return e;
    }

    private LinearLayout twoCols(View a, View b, float leftWeight) {
        LinearLayout r = RazxUi.row(c());
        r.setGravity(Gravity.TOP);
        r.addView(a, new LinearLayout.LayoutParams(0, -2, leftWeight));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1f);
        bl.leftMargin = RazxUi.u(7);
        r.addView(b, bl);
        return r;
    }

    private void gap(LinearLayout parent, float units) {
        View v = new View(c());
        parent.addView(v, RazxUi.lp(1, RazxUi.u(units)));
    }

    private void cmd(String command, boolean closeMenu) {
        if (closeMenu) close();
        RazxUi.send(act, command);
    }

    private void refreshLater(String command) {
        handler.postDelayed(() -> { if (inst == this) RazxUi.send(act, command); }, 900);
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
        ref[0] = RazxUi.button(c(), text, kind, v -> {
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
        if (!RazxData.hasStats) { loading(); return; }
        LinearLayout idBox = RazxUi.box(c());
        LinearLayout r = RazxUi.row(c());
        String initials = initials(RazxData.name);
        TextView av = RazxUi.text(c(), initials, 11f, 0xFFFFFFFF, RazxUi.techBlack());
        av.setGravity(Gravity.CENTER);
        av.setBackground(new RazxUi.Cut(RazxUi.RED, 0, 6f).gradient(RazxUi.RED, 0xFF7A1B3B));
        r.addView(av, RazxUi.lp(RazxUi.u(34), RazxUi.u(34)));
        LinearLayout nm = RazxUi.col(c());
        nm.addView(RazxUi.text(c(), RazxData.name, 9f, RazxUi.INK, RazxUi.bold()));
        TextView idl = RazxUi.text(c(), "ID " + RazxData.id + "  \u00B7  Level " + RazxData.level + "  \u00B7  " + (RazxData.sex == 2 ? "Female" : "Male") + (RazxData.age > 0 ? ", " + RazxData.age : ""), 5.4f, RazxUi.MUTED, RazxUi.semi());
        nm.addView(idl);
        RazxUi.margins(idl, 0, 1.5f, 0, 3);
        LinearLayout ex = RazxUi.row(c());
        ex.addView(lane(Math.min(100, RazxData.exp * 100 / Math.max(1, RazxData.expNeed)), RazxUi.RED), new LinearLayout.LayoutParams(0, RazxUi.u(3.5f), 1f));
        TextView et = RazxUi.text(c(), RazxData.exp + " / " + RazxData.expNeed + " EXP", 4.8f, RazxUi.MUTED, RazxUi.tech());
        ex.addView(et);
        RazxUi.margins(et, 5, 0, 0, 0);
        nm.addView(ex, RazxUi.lp(-1, -2));
        r.addView(nm, RazxUi.lpw(1));
        RazxUi.margins(nm, 8, 0, 0, 0);
        LinearLayout ph = RazxUi.col(c());
        ph.setGravity(Gravity.END);
        ph.addView(RazxUi.label(c(), "Phone"));
        ph.addView(RazxUi.text(c(), RazxData.phone > 0 ? String.valueOf(RazxData.phone) : "\u2014", 8f, RazxUi.INK, RazxUi.tech()));
        r.addView(ph);
        RazxUi.margins(ph, 8, 0, 0, 0);
        idBox.addView(r);
        body.addView(idBox, RazxUi.lp(-1, -2));
        gap(body, 7);

        body.addView(tiles(tile("Cash", RazxUi.money(RazxData.cash), "in your pocket"),
                tile("Bank", RazxUi.money(RazxData.bank), "account"),
                tile("Euro", RazxUi.num(RazxData.euro), "currency"),
                tile("Played", RazxData.hours + " h", "PayDays")));

        LinearLayout ch = RazxUi.box(c());
        boxTitle(ch, "Character");
        kv(ch, "Job", RazxData.job.isEmpty() ? "Unemployed" : RazxData.job, RazxUi.INK);
        kv(ch, "Organization", RazxData.org.isEmpty() ? "\u2014" : RazxData.org + (RazxData.rank.isEmpty() ? "" : " \u00B7 " + RazxData.rank), RazxUi.INK);
        if (!RazxData.orgType.isEmpty()) kv(ch, "Faction type", RazxData.orgType, "Crime".equals(RazxData.orgType) ? 0xFFFF2D55 : ("Business".equals(RazxData.orgType) ? 0xFFFFD166 : 0xFF38BDF8));
        kv(ch, "Family", RazxData.family.isEmpty() ? "\u2014" : RazxData.family, RazxUi.INK);
        kv(ch, "House", RazxData.house >= 0 ? "#" + RazxData.house : "None", RazxUi.INK);
        kv(ch, "Apartment", RazxData.apartment > 0 ? "#" + RazxData.apartment : "None", RazxUi.INK);
        kv(ch, "VIP", RazxData.vip > 0 ? "Level " + RazxData.vip : "No", RazxData.vip > 0 ? RazxUi.GOLD : RazxUi.INK);
        kv(ch, "Warnings", RazxData.warns + " / 3", RazxData.warns > 0 ? 0xFFFF8AA0 : RazxUi.INK);

        LinearLayout li = RazxUi.box(c());
        boxTitle(li, "Licences");
        for (String[] l : RazxData.licences) {
            boolean has = "1".equals(RazxUi.at(l, 2));
            kv(li, RazxUi.at(l, 1), has ? "\u2713  Yes" : "\u2715  No", has ? RazxUi.OK : RazxUi.DIM);
        }
        LinearLayout acts = RazxUi.row(c());
        acts.addView(RazxUi.button(c(), "Animations", 1, v -> cmd("/animlist", true)), RazxUi.lpw(1));
        TextView ask = RazxUi.button(c(), "Ask an admin", 1, v -> select("reports"));
        acts.addView(ask, RazxUi.lpw(1));
        RazxUi.margins(ask, 5, 0, 0, 0);
        li.addView(acts, RazxUi.lp(-1, -2));
        RazxUi.margins(acts, 0, 6, 0, 0);
        body.addView(twoCols(ch, li, 1.2f), RazxUi.lp(-1, -2));
    }

    private static String initials(String n) {
        String[] p = n.split("_");
        StringBuilder b = new StringBuilder();
        for (String s : p) if (!s.isEmpty() && b.length() < 2) b.append(Character.toUpperCase(s.charAt(0)));
        return b.length() > 0 ? b.toString() : "R";
    }

    // ================================================================== Statistics

    private void viewStats() {
        if (!RazxData.hasStats) { loading(); return; }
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
            for (String[] d : RazxData.days) {
                if (k.equals(RazxUi.at(d, 1))) {
                    int m = RazxUi.parse(RazxUi.at(d, 2), 0);
                    hours[i] = m / 60f;
                    week += m;
                    best = Math.max(best, m);
                }
            }
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        body.addView(tiles(tile("Played", RazxData.hours + " h", "all time"),
                tile("This week", (week / 60) + "h " + (week % 60) + "m", "best day " + (best / 60) + "h " + (best % 60) + "m"),
                tile("Level", String.valueOf(RazxData.level), RazxData.exp + " / " + RazxData.expNeed + " exp"),
                tile("Kills", String.valueOf(RazxData.kills), "on the server")));

        LinearLayout chart = RazxUi.box(c());
        boxTitle(chart, "Time in game \u00B7 last 7 days");
        chart.addView(new Bars(c(), labels, hours), RazxUi.lp(-1, RazxUi.u(92)));

        LinearLayout sk = RazxUi.box(c());
        boxTitle(sk, "Weapon skills");
        for (String[] s : RazxData.skills) {
            int v = Math.max(0, Math.min(100, RazxUi.parse(RazxUi.at(s, 2), 0)));
            LinearLayout r = RazxUi.row(c());
            r.setPadding(0, RazxUi.u(2), 0, RazxUi.u(2));
            r.addView(RazxUi.text(c(), RazxUi.at(s, 1), 5.6f, RazxUi.INK, RazxUi.semi()), RazxUi.lp(RazxUi.u(48), -2));
            r.addView(lane(v, v >= 100 ? RazxUi.OK : RazxUi.EMBER), new LinearLayout.LayoutParams(0, RazxUi.u(3.5f), 1f));
            TextView t = RazxUi.text(c(), v + "%", 5f, RazxUi.MUTED, RazxUi.tech());
            t.setGravity(Gravity.END);
            r.addView(t, RazxUi.lp(RazxUi.u(18), -2));
            sk.addView(r, RazxUi.lp(-1, -2));
        }
        TextView rec = RazxUi.label(c(), "Records");
        sk.addView(rec);
        RazxUi.margins(rec, 0, 6, 0, 2);
        kv(sk, "Warnings", RazxData.warns + " / 3", RazxUi.INK);
        kv(sk, "Faction warnings", RazxData.orgWarns + " / 3", RazxUi.INK);
        body.addView(twoCols(chart, sk, 1.1f), RazxUi.lp(-1, -2));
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
            float top = RazxUi.uf(9), bottom = h - RazxUi.uf(8);
            float col = w / values.length, bw = Math.min(col * 0.55f, RazxUi.uf(16));
            p.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < values.length; i++) {
                float cx = col * i + col / 2;
                float bh = (bottom - top) * values[i] / max;
                r.set(cx - bw / 2, bottom - bh, cx + bw / 2, bottom);
                p.setColor(0x14FFFFFF);
                cv.drawRect(cx - bw / 2, top, cx + bw / 2, bottom, p);
                p.setColor(i == values.length - 1 ? RazxUi.EMBER : RazxUi.RED);
                if (bh > 0) cv.drawRect(r, p);
                p.setTypeface(RazxUi.tech());
                p.setTextSize(RazxUi.uf(4.8f));
                p.setColor(RazxUi.INK);
                String v = values[i] >= 10 ? String.valueOf(Math.round(values[i])) + "h" : String.format(Locale.US, "%.1fh", values[i]);
                cv.drawText(v, cx, Math.max(RazxUi.uf(5), bottom - bh - RazxUi.uf(2)), p);
                p.setTypeface(RazxUi.bold());
                p.setTextSize(RazxUi.uf(4.2f));
                p.setColor(RazxUi.MUTED);
                cv.drawText(labels[i], cx, h - RazxUi.uf(1), p);
            }
        }
    }

    // ================================================================== Organization

    private void viewOrg() {
        if (!RazxData.hasStats) { loading(); return; }
        if (RazxData.org.isEmpty()) {
            empty("You are not in an organization", "Join a faction to see its members, ranks and radio here. Leaders invite players near them with /invite.", null, null);
            return;
        }
        if (!RazxData.hasOrg || RazxData.orgHead == null) { loading(); return; }
        String[] h = RazxData.orgHead;
        boolean leader = "1".equals(RazxUi.at(h, 4));
        // rights given by the leader (razx_faction): rank change / kick buttons, invite, warn, warehouse
        boolean manager = leader || RazxData.can(2) || RazxData.can(1);

        LinearLayout head = RazxUi.row(c());
        TextView em = RazxUi.text(c(), abbr(RazxUi.at(h, 1)), 8f, 0xFFFFFFFF, RazxUi.techBlack());
        em.setGravity(Gravity.CENTER);
        em.setBackground(new RazxUi.Cut(0xFF2A6DF4, 0, 6f).gradient(0xFF2A6DF4, 0xFF0E2A66));
        head.addView(em, RazxUi.lp(RazxUi.u(30), RazxUi.u(30)));
        LinearLayout ht = RazxUi.col(c());
        ht.addView(RazxUi.text(c(), RazxUi.at(h, 1), 8.6f, RazxUi.INK, RazxUi.bold()));
        ht.addView(RazxUi.text(c(), "Your rank: " + RazxUi.at(h, 3) + " \u00B7 " + RazxUi.at(h, 2) + (manager ? "  \u00B7  Leader tools on" : ""), 5.2f, RazxUi.MUTED, RazxUi.semi()));
        head.addView(ht, RazxUi.lpw(1));
        RazxUi.margins(ht, 7, 0, 0, 0);
        head.addView(stat(RazxUi.at(h, 5) + " / " + RazxUi.at(h, 6), "Online"));
        body.addView(head, RazxUi.lp(-1, -2));
        gap(body, 8);

        LinearLayout list = RazxUi.box(c());
        boxTitle(list, "Members");
        list.addView(memberRow(new String[]{"Name", "Rank", "Warns", "Last seen"}, null, true, false, -1, 0, null), RazxUi.lp(-1, -2));
        for (String[] m : RazxData.orgMembers) {
            int pid = RazxUi.parse(RazxUi.at(m, 6), -1);
            boolean online = pid >= 0;
            int rank = RazxUi.parse(RazxUi.at(m, 3), 0);
            String name = RazxUi.at(m, 1);
            boolean me = name.equalsIgnoreCase(RazxData.name);
            list.addView(memberRow(new String[]{name, rank + " \u00B7 " + RazxUi.at(m, 2), RazxUi.at(m, 5) + "/3", online ? "online" : RazxUi.at(m, 7)},
                    online, false, manager && online && !me, pid, rank, name), RazxUi.lp(-1, -2));
        }

        LinearLayout side = RazxUi.col(c());
        LinearLayout radio = RazxUi.box(c());
        boxTitle(radio, "Faction chat");
        TextView rt = RazxUi.text(c(), "Messages in the RADIO channel go to your faction (state: /r, gangs: /f).", 5.2f, RazxUi.MUTED, RazxUi.medium());
        rt.setLineSpacing(0, 1.2f);
        radio.addView(rt);
        TextView rb = RazxUi.button(c(), "Use the RADIO channel", 1, v -> { RazxChat.setChannel(act, "RADIO"); close(); });
        radio.addView(rb, RazxUi.lp(-1, -2));
        RazxUi.margins(rb, 0, 5, 0, 0);
        side.addView(radio, RazxUi.lp(-1, -2));
        // my rights (set by the leader, live)
        if (RazxData.myRights >= 0) {
            LinearLayout rg = RazxUi.box(c());
            boxTitle(rg, leader ? "Your rights \u00B7 all (leader)" : "Your rights");
            StringBuilder sb = new StringBuilder();
            for (int b = 0; b < RazxData.RIGHTS.length; b++) if (leader || RazxData.can(b)) sb.append(sb.length() > 0 ? "  \u00B7  " : "").append(RazxData.RIGHTS[b]);
            TextView rl = RazxUi.text(c(), sb.length() > 0 ? sb.toString() : "No extra rights yet. Your leader can give them.", 5f, sb.length() > 0 ? RazxUi.OK : RazxUi.DIM, RazxUi.semi());
            rl.setLineSpacing(0, 1.2f);
            rg.addView(rl);
            if (leader || RazxData.can(4)) {
                TextView wb = RazxUi.button(c(), RazxData.whOpen ? "Warehouse: OPEN \u00B7 tap to close" : "Warehouse: CLOSED \u00B7 tap to open", RazxData.whOpen ? 2 : 3, v -> { RazxUi.send(act, "/razxlead wh"); });
                rg.addView(wb, RazxUi.lp(-1, -2));
                RazxUi.margins(wb, 0, 5, 0, 0);
            } else {
                TextView ws = RazxUi.text(c(), "Warehouse: " + (RazxData.whOpen ? "open" : "closed"), 5f, RazxUi.MUTED, RazxUi.medium());
                rg.addView(ws);
            }
            if (leader || RazxData.can(3)) {
                EditText wid = input("Player ID for a warning", true);
                rg.addView(wid, RazxUi.lp(-1, -2));
                RazxUi.margins(wid, 0, 5, 0, 0);
                TextView wbt = RazxUi.button(c(), "Give a warning (1/3)", 1, v -> {
                    int pid = RazxUi.parse(wid.getText().toString(), -1);
                    if (pid < 0) { wid.requestFocus(); return; }
                    hideKeyboard();
                    RazxUi.send(act, "/fvig " + pid + " Warning from the faction menu");
                    wid.setText("");
                    refreshLater("/emorg");
                });
                rg.addView(wbt, RazxUi.lp(-1, -2));
                RazxUi.margins(wbt, 0, 3, 0, 0);
            }
            side.addView(rg, RazxUi.lp(-1, -2));
            RazxUi.margins(rg, 0, 7, 0, 0);
        }
        if (leader || RazxData.can(0)) {
            LinearLayout inv = RazxUi.box(c());
            boxTitle(inv, "Invite a player");
            EditText id = input("Player ID (near you)", true);
            inv.addView(id, RazxUi.lp(-1, -2));
            TextView ib = RazxUi.button(c(), "Invite", 0, v -> {
                int pid = RazxUi.parse(id.getText().toString(), -1);
                if (pid < 0) { id.requestFocus(); return; }
                hideKeyboard();
                RazxUi.send(act, "/invite " + pid);
                id.setText("");
                refreshLater("/emorg");
            });
            inv.addView(ib, RazxUi.lp(-1, -2));
            RazxUi.margins(ib, 0, 5, 0, 0);
            TextView note = RazxUi.text(c(), "+ / \u2212 change the rank, \u2715 removes the member (tap twice). Only online members can be managed here.", 4.8f, RazxUi.DIM, RazxUi.medium());
            note.setLineSpacing(0, 1.2f);
            inv.addView(note);
            RazxUi.margins(note, 0, 5, 0, 0);
            side.addView(inv, RazxUi.lp(-1, -2));
            RazxUi.margins(inv, 0, 7, 0, 0);
        }
        body.addView(twoCols(list, side, 1.9f), RazxUi.lp(-1, -2));
    }

    private LinearLayout stat(String value, String label) {
        LinearLayout k = RazxUi.col(c());
        k.setGravity(Gravity.END);
        k.addView(RazxUi.text(c(), value, 9f, RazxUi.INK, RazxUi.tech()));
        k.addView(RazxUi.label(c(), label));
        LinearLayout.LayoutParams lp = RazxUi.lp(-2, -2);
        lp.leftMargin = RazxUi.u(10);
        k.setLayoutParams(lp);
        return k;
    }

    private static String abbr(String s) {
        StringBuilder b = new StringBuilder();
        for (String w : s.split(" ")) if (!w.isEmpty() && b.length() < 3 && Character.isLetter(w.charAt(0))) b.append(Character.toUpperCase(w.charAt(0)));
        return b.length() > 0 ? b.toString() : "ORG";
    }

    private LinearLayout memberRow(String[] cols, Boolean online, boolean header, boolean manage, int pid, int rank, String name) {
        LinearLayout r = RazxUi.row(c());
        r.setPadding(0, RazxUi.u(header ? 0 : 3), 0, RazxUi.u(3));
        float[] w = {1.5f, 1.4f, 0.55f, 0.9f};
        for (int i = 0; i < cols.length; i++) {
            TextView t;
            if (header) t = RazxUi.label(c(), cols[i]);
            else {
                int color = i == 3 && Boolean.TRUE.equals(online) ? RazxUi.OK : (i == 0 ? RazxUi.INK : RazxUi.MUTED);
                t = RazxUi.text(c(), (i == 0 ? "\u25CF  " : "") + cols[i], 5.4f, color, i == 2 ? RazxUi.tech() : RazxUi.semi());
                if (i == 0) {
                    android.text.SpannableString sp = new android.text.SpannableString(t.getText());
                    sp.setSpan(new android.text.style.ForegroundColorSpan(Boolean.TRUE.equals(online) ? RazxUi.OK : RazxUi.DIM), 0, 1, 0);
                    t.setText(sp);
                }
                t.setSingleLine(true);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            }
            r.addView(t, RazxUi.lpw(w[i]));
        }
        if (manage) {
            LinearLayout b = RazxUi.row(c());
            b.addView(mini("+", v -> { RazxUi.send(act, "/rang " + pid + " " + (rank + 1)); refreshLater("/emorg"); }));
            b.addView(mini("\u2212", v -> { if (rank > 1) { RazxUi.send(act, "/rang " + pid + " " + (rank - 1)); refreshLater("/emorg"); } }));
            final TextView[] k = new TextView[1];
            k[0] = mini("\u2715", v -> {
                if ("?".contentEquals(k[0].getText())) { RazxUi.send(act, "/uninvite " + pid + " Removed by the leader"); refreshLater("/emorg"); }
                else { k[0].setText("?"); k[0].setTextColor(0xFFFF8AA0); handler.postDelayed(() -> { k[0].setText("\u2715"); k[0].setTextColor(RazxUi.INK); }, 3000); }
            });
            b.addView(k[0]);
            r.addView(b);
        } else if (!header && name != null) {
            r.addView(new View(c()), RazxUi.lp(0, 1));
        }
        if (!header) {
            r.setBackground(new android.graphics.drawable.ColorDrawable(0));
        }
        return r;
    }

    private TextView mini(String s, View.OnClickListener l) {
        TextView t = RazxUi.text(c(), s, 6.4f, RazxUi.INK, RazxUi.bold());
        t.setGravity(Gravity.CENTER);
        t.setBackground(new RazxUi.Cut(0x14FFFFFF, 0, 2f));
        t.setClickable(true);
        t.setOnClickListener(l);
        LinearLayout.LayoutParams lp = RazxUi.lp(RazxUi.u(13), RazxUi.u(13));
        lp.leftMargin = RazxUi.u(2);
        t.setLayoutParams(lp);
        RazxUi.pressFx(t);
        return t;
    }

    // ================================================================== Family

    private void viewFamily() {
        if (!RazxData.hasStats) { loading(); return; }
        if (RazxData.family.isEmpty()) {
            empty("You are not in a family", "A family shares a house, a bank, cars and its own chat. Accept an invitation from a family leader, or create your own family.",
                    "Create a family", () -> cmd("/cfamily", true));
            return;
        }
        if (!RazxData.hasFamily || RazxData.famHead == null) { loading(); return; }
        String[] f = RazxData.famHead;
        boolean leader = "1".equals(RazxUi.at(f, 4));

        LinearLayout head = RazxUi.row(c());
        TextView em = RazxUi.text(c(), abbr(RazxUi.at(f, 1)), 8f, 0xFFFFFFFF, RazxUi.techBlack());
        em.setGravity(Gravity.CENTER);
        em.setBackground(new RazxUi.Cut(RazxUi.RED, 0, 6f).gradient(RazxUi.RED, 0xFF7A1B3B));
        head.addView(em, RazxUi.lp(RazxUi.u(30), RazxUi.u(30)));
        LinearLayout ht = RazxUi.col(c());
        ht.addView(RazxUi.text(c(), RazxUi.at(f, 1), 8.6f, RazxUi.INK, RazxUi.bold()));
        ht.addView(RazxUi.text(c(), RazxUi.at(f, 2) + " \u00B7 Head: " + RazxUi.at(f, 3) + (leader ? "  \u00B7  You are the leader" : ""), 5.2f, RazxUi.MUTED, RazxUi.semi()));
        head.addView(ht, RazxUi.lpw(1));
        RazxUi.margins(ht, 7, 0, 0, 0);
        head.addView(stat(RazxUi.at(f, 5) + " / " + RazxUi.at(f, 6), "Online"));
        head.addView(stat(RazxUi.money(RazxData.famBank), "Family bank"));
        head.addView(stat(RazxUi.at(f, 7), "Rating"));
        if (famSection != 0) {
            TextView back = RazxUi.button(c(), "\u2039  Family hub", 1, v -> { famSection = 0; render(); });
            head.addView(back);
            RazxUi.margins(back, 6, 0, 0, 0);
        }
        body.addView(head, RazxUi.lp(-1, -2));
        gap(body, 8);

        // ---- left: members, log, ads
        LinearLayout left = RazxUi.col(c());
        LinearLayout mem = RazxUi.box(c());
        boxTitle(mem, "Members");
        for (String[] m : RazxData.famOnline) famMember(mem, RazxUi.at(m, 1), "Lvl " + RazxUi.at(m, 3), "online", true, leader);
        for (String[] m : RazxData.famOffline) famMember(mem, RazxUi.at(m, 1), "Lvl " + RazxUi.at(m, 2), RazxUi.at(m, 3), false, leader);
        left.addView(mem, RazxUi.lp(-1, -2));

        LinearLayout log = RazxUi.box(c());
        boxTitle(log, "Family log");
        if (RazxData.famLogs.isEmpty()) log.addView(RazxUi.text(c(), "Nothing yet.", 5.2f, RazxUi.DIM, RazxUi.medium()));
        int n = 0;
        for (String[] l : RazxData.famLogs) {
            if (n++ >= 8) break;
            LinearLayout r = RazxUi.row(c());
            r.setGravity(Gravity.TOP);
            r.setPadding(0, RazxUi.u(1.5f), 0, RazxUi.u(1.5f));
            r.addView(RazxUi.text(c(), RazxUi.at(l, 1), 4.8f, RazxUi.DIM, RazxUi.tech()), RazxUi.lp(RazxUi.u(36), -2));
            r.addView(RazxUi.text(c(), RazxUi.at(l, 2) + ": " + RazxUi.at(l, 3), 5.2f, RazxUi.MUTED, RazxUi.medium()), RazxUi.lpw(1));
            log.addView(r, RazxUi.lp(-1, -2));
        }
        left.addView(log, RazxUi.lp(-1, -2));
        RazxUi.margins(log, 0, 7, 0, 0);

        LinearLayout ads = RazxUi.box(c());
        boxTitle(ads, "Announcements");
        if (RazxData.famAds.isEmpty()) ads.addView(RazxUi.text(c(), "No announcements.", 5.2f, RazxUi.DIM, RazxUi.medium()));
        for (String[] a : RazxData.famAds) {
            LinearLayout r = RazxUi.row(c());
            r.setPadding(0, RazxUi.u(1.5f), 0, RazxUi.u(1.5f));
            TextView t = RazxUi.text(c(), RazxUi.at(a, 4) + "\n" + RazxUi.at(a, 2) + " \u00B7 " + RazxUi.at(a, 3), 5.2f, RazxUi.INK, RazxUi.medium());
            t.setLineSpacing(0, 1.15f);
            r.addView(t, RazxUi.lpw(1));
            if (leader || RazxUi.at(a, 2).equalsIgnoreCase(RazxData.name)) {
                String aid = RazxUi.at(a, 1);
                r.addView(mini("\u2715", v -> { RazxUi.send(act, "/emfamaddel " + aid); refreshLater("/emfamily"); }));
            }
            ads.addView(r, RazxUi.lp(-1, -2));
        }
        if (leader) {
            EditText ad = input("New announcement", false);
            ads.addView(ad, RazxUi.lp(-1, -2));
            RazxUi.margins(ad, 0, 4, 0, 0);
            TextView post = RazxUi.button(c(), "Post", 0, v -> {
                String s = ad.getText().toString().trim().replace("|", " ");
                if (s.isEmpty()) { ad.requestFocus(); return; }
                hideKeyboard();
                RazxUi.send(act, "/emfamad " + s);
                refreshLater("/emfamily");
            });
            ads.addView(post, RazxUi.lp(-1, -2));
            RazxUi.margins(post, 0, 4, 0, 0);
        }
        left.addView(ads, RazxUi.lp(-1, -2));
        RazxUi.margins(ads, 0, 7, 0, 0);

        // ---- right: bank, house, cars, chat
        LinearLayout side = RazxUi.col(c());
        LinearLayout bank = RazxUi.box(c());
        boxTitle(bank, "Family bank");
        EditText amt = input("Amount ($)", true);
        bank.addView(amt, RazxUi.lp(-1, -2));
        TextView msg = RazxUi.text(c(), "", 4.8f, 0xFFFF8AA0, RazxUi.semi());
        LinearLayout br = RazxUi.row(c());
        br.addView(RazxUi.button(c(), "Put in", 0, v -> famMoney(amt, msg, true)), RazxUi.lpw(1));
        TextView take = RazxUi.button(c(), "Take out", 1, v -> famMoney(amt, msg, false));
        br.addView(take, RazxUi.lpw(1));
        RazxUi.margins(take, 4, 0, 0, 0);
        if (!leader) take.setAlpha(0.45f);
        bank.addView(br, RazxUi.lp(-1, -2));
        RazxUi.margins(br, 0, 4, 0, 0);
        bank.addView(msg);
        RazxUi.margins(msg, 0, 3, 0, 0);
        side.addView(bank, RazxUi.lp(-1, -2));

        LinearLayout house = RazxUi.box(c());
        boxTitle(house, "Family house");
        int hid = RazxUi.parse(RazxUi.at(f, 8), -1);
        kv(house, "House", hid >= 0 ? "#" + hid : "None", RazxUi.INK);
        kv(house, "Created", RazxUi.at(f, 10), RazxUi.INK);
        if (hid >= 0) {
            TextView rt = RazxUi.button(c(), "Set GPS route", 1, v -> cmd("/razxroute fam", true));
            house.addView(rt, RazxUi.lp(-1, -2));
            RazxUi.margins(rt, 0, 4, 0, 0);
        }
        side.addView(house, RazxUi.lp(-1, -2));
        RazxUi.margins(house, 0, 7, 0, 0);

        LinearLayout carsBox = null, topBox = null;
        if (!RazxData.famCars.isEmpty()) {
            LinearLayout cars = RazxUi.box(c());
            carsBox = cars;
            boxTitle(cars, "Family cars");
            for (String[] v : RazxData.famCars) kv(cars, RazxUi.at(v, 1), "ID " + RazxUi.at(v, 3), RazxUi.MUTED);
            side.addView(cars, RazxUi.lp(-1, -2));
            RazxUi.margins(cars, 0, 7, 0, 0);
        }

        LinearLayout chat = RazxUi.box(c());
        boxTitle(chat, "Family");
        TextView fc = RazxUi.button(c(), "Use the FAMILY chat channel", 1, v -> { RazxChat.setChannel(act, "FAMILY"); close(); });
        chat.addView(fc, RazxUi.lp(-1, -2));
        if (leader) {
            String[][] items = {{"Chat colour", "3"}, {"Nationality", "4"}, {"Family type", "5"}, {"Family house", "6"}, {"Family cars", "7"}, {"Badge", "8"}};
            for (int i = 0; i < items.length; i += 2) {
                LinearLayout r = RazxUi.row(c());
                for (int j = i; j < i + 2 && j < items.length; j++) {
                    String code = items[j][1];
                    TextView b = RazxUi.button(c(), items[j][0], 1, v -> cmd("/emfamact " + code, true));
                    r.addView(b, RazxUi.lpw(1));
                    if (j > i) RazxUi.margins(b, 4, 0, 0, 0);
                }
                chat.addView(r, RazxUi.lp(-1, -2));
                RazxUi.margins(r, 0, 4, 0, 0);
            }
            EditText fid = input("Player ID to invite (near you)", true);
            chat.addView(fid, RazxUi.lp(-1, -2));
            RazxUi.margins(fid, 0, 5, 0, 0);
            TextView inv = RazxUi.button(c(), "Invite to the family", 0, v -> {
                int pid = RazxUi.parse(fid.getText().toString(), -1);
                if (pid < 0) { fid.requestFocus(); return; }
                hideKeyboard();
                RazxUi.send(act, "/faminvite " + pid);
                fid.setText("");
            });
            chat.addView(inv, RazxUi.lp(-1, -2));
            RazxUi.margins(inv, 0, 4, 0, 0);
        }
        TextView leave = confirmButton("Leave the family", "Tap again to leave", 3, () -> { RazxUi.send(act, "/emfamact 9"); close(); });
        chat.addView(leave, RazxUi.lp(-1, -2));
        RazxUi.margins(leave, 0, 5, 0, 0);
        side.addView(chat, RazxUi.lp(-1, -2));
        RazxUi.margins(chat, 0, 7, 0, 0);

        if (!RazxData.famTop.isEmpty()) {
            LinearLayout top = RazxUi.box(c());
            topBox = top;
            boxTitle(top, "Top families");
            for (String[] t : RazxData.famTop) {
                boolean mine = "1".equals(RazxUi.at(t, 5));
                kv(top, RazxUi.at(t, 1) + ". " + RazxUi.at(t, 2), RazxUi.at(t, 3), mine ? RazxUi.RED : RazxUi.MUTED);
            }
            side.addView(top, RazxUi.lp(-1, -2));
            RazxUi.margins(top, 0, 7, 0, 0);
        }
        // ---------------- Razx family hub: 6 sections
        LinearLayout wars = famWars(f);
        LinearLayout[] all = {mem, log, ads, bank, house, chat, wars};
        for (LinearLayout b : all) detach(b);
        if (carsBox != null) detach(carsBox);
        if (topBox != null) detach(topBox);
        switch (famSection) {
            case 1: body.addView(mem, RazxUi.lp(-1, -2)); break;
            case 2: body.addView(twoCols(bank, topBox != null ? topBox : RazxUi.col(c()), 1f), RazxUi.lp(-1, -2)); break;
            case 3: body.addView(twoCols(wars, topBox != null ? topBox : RazxUi.col(c()), 1.3f), RazxUi.lp(-1, -2)); break;
            case 4: body.addView(twoCols(house, carsBox != null ? carsBox : RazxUi.col(c()), 1f), RazxUi.lp(-1, -2)); break;
            case 5: body.addView(twoCols(ads, log, 1f), RazxUi.lp(-1, -2)); break;
            case 6: body.addView(chat, RazxUi.lp(-1, -2)); break;
            default: famHub(f, leader); break;
        }
    }

    // ---------------------------------------------------------------- family hub
    private int famSection = 0;

    private static void detach(View v) {
        if (v != null && v.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) v.getParent()).removeView(v);
    }

    /** next family war (India time) as "HH:MM" and minutes until it */
    private static int[] nextFamWar() {
        java.util.Calendar cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata"));
        int now = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE);
        int[] times = {13 * 60, 16 * 60, 19 * 60, 23 * 60 + 30};
        for (int t : times) if (t + 15 > now) return new int[]{t, t - now};
        return new int[]{times[0], times[0] + 1440 - now};
    }

    private LinearLayout famWars(String[] f) {
        LinearLayout w = RazxUi.box(c());
        boxTitle(w, "Wars");
        int[] nx = nextFamWar();
        String when = String.format(java.util.Locale.US, "%02d:%02d", nx[0] / 60, nx[0] % 60);
        boolean live = nx[1] <= 0;
        TextView big = RazxUi.text(c(), live ? "FAMILY WAR IS LIVE" : "Next Family War  " + when, 8f, live ? RazxUi.RED : RazxUi.INK, RazxUi.bold());
        w.addView(big);
        w.addView(RazxUi.text(c(), live ? "Go into the red zone on the map. Every kill counts for your family." : "Starts in " + (nx[1] / 60) + " h " + (nx[1] % 60) + " min  \u00B7  India time", 5.2f, RazxUi.MUTED, RazxUi.semi()));
        kv(w, "Family War", "13:00 \u00B7 16:00 \u00B7 19:00 \u00B7 23:30", RazxUi.INK);
        kv(w, "Van War", "22:30  (families)", RazxUi.INK);
        kv(w, "State vs Crime", "20:30  (factions)", RazxUi.MUTED);
        kv(w, "Your family rating", RazxUi.at(f, 7) + "  (+30 per win, +40 Van War)", RazxUi.GOLD);
        int pos = 0, i = 0;
        for (String[] t : RazxData.famTop) { i++; if ("1".equals(RazxUi.at(t, 5))) pos = i; }
        kv(w, "Place in the top", pos > 0 ? "#" + pos : "not in the top yet", pos > 0 ? RazxUi.OK : RazxUi.DIM);
        TextView sch = RazxUi.button(c(), "Full schedule (/wars)", 1, v -> cmd("/wars", true));
        w.addView(sch, RazxUi.lp(-1, -2));
        RazxUi.margins(sch, 0, 5, 0, 0);
        return w;
    }

    private void famHub(String[] f, boolean leader) {
        int online = RazxUi.parse(RazxUi.at(f, 5), 0), total = RazxUi.parse(RazxUi.at(f, 6), 0);
        int[] nx = nextFamWar();
        String warLine = nx[1] <= 0 ? "LIVE NOW" : String.format(java.util.Locale.US, "%02d:%02d", nx[0] / 60, nx[0] % 60);
        int hid = RazxUi.parse(RazxUi.at(f, 8), -1);
        Object[][] tiles = {
                {"MEMBERS", total + "", online + " online now", 0xFFFF8A3D, 1},
                {"TREASURY", RazxUi.money(RazxData.famBank), leader ? "Put in \u00B7 take out" : "Put money in", 0xFF3DDC84, 2},
                {"WARS", warLine, "Rating " + RazxUi.at(f, 7), 0xFFFF2D55, 3},
                {"BASE", hid >= 0 ? "House #" + hid : "No house", RazxData.famCars.size() + " family cars", 0xFF38BDF8, 4},
                {"BOARD", RazxData.famAds.size() + "", "Announcements \u00B7 log", 0xFFB14CFF, 5},
                {leader ? "MANAGE" : "FAMILY", leader ? "Leader tools" : "Chat \u00B7 leave", leader ? "Invite \u00B7 colour \u00B7 badge" : "Family chat channel", 0xFFFFC23D, 6}
        };
        for (int r = 0; r < 2; r++) {
            LinearLayout row = RazxUi.row(c());
            for (int k = 0; k < 3; k++) {
                Object[] t = tiles[r * 3 + k];
                row.addView(hubTile((String) t[0], (String) t[1], (String) t[2], (Integer) t[3], (Integer) t[4]), RazxUi.lpw(1));
                if (k < 2) { View g = new View(c()); row.addView(g, RazxUi.lp(RazxUi.u(5), 1)); }
            }
            body.addView(row, RazxUi.lp(-1, RazxUi.u(62)));
            if (r == 0) gap(body, 5);
        }
    }

    private View hubTile(String title, String value, String sub, int color, int section) {
        LinearLayout t = RazxUi.col(c());
        t.setPadding(RazxUi.u(8), RazxUi.u(7), RazxUi.u(8), RazxUi.u(7));
        t.setBackground(new RazxUi.Cut((color & 0x00FFFFFF) | 0x22000000, (color & 0x00FFFFFF) | 0x66000000, 7f).gradient((color & 0x00FFFFFF) | 0x33000000, 0x14FFFFFF));
        View bar = new View(c());
        bar.setBackground(new RazxUi.Cut(color, 0, 1f));
        t.addView(bar, RazxUi.lp(RazxUi.u(14), RazxUi.u(1.6f)));
        TextView tt = RazxUi.text(c(), title, 5f, color, RazxUi.techBlack());
        tt.setLetterSpacing(0.12f);
        t.addView(tt);
        RazxUi.margins(tt, 0, 4, 0, 0);
        t.addView(RazxUi.text(c(), value, 10f, RazxUi.INK, RazxUi.bold()));
        View sp = new View(c());
        t.addView(sp, RazxUi.lpw(1));
        t.addView(RazxUi.text(c(), sub + "  \u203A", 5f, RazxUi.MUTED, RazxUi.semi()));
        t.setClickable(true);
        t.setOnClickListener(v -> { famSection = section; render(); });
        return t;
    }

    private void famMember(LinearLayout parent, String name, String lvl, String seen, boolean online, boolean leader) {
        LinearLayout r = RazxUi.row(c());
        r.setPadding(0, RazxUi.u(2.5f), 0, RazxUi.u(2.5f));
        android.text.SpannableString sp = new android.text.SpannableString("\u25CF  " + name);
        sp.setSpan(new android.text.style.ForegroundColorSpan(online ? RazxUi.OK : RazxUi.DIM), 0, 1, 0);
        TextView n = RazxUi.text(c(), "", 5.4f, RazxUi.INK, RazxUi.semi());
        n.setText(sp);
        n.setSingleLine(true);
        r.addView(n, RazxUi.lpw(1.6f));
        r.addView(RazxUi.text(c(), lvl, 5.2f, RazxUi.MUTED, RazxUi.tech()), RazxUi.lpw(0.6f));
        TextView s = RazxUi.text(c(), seen, 5.2f, online ? RazxUi.OK : RazxUi.MUTED, RazxUi.semi());
        s.setSingleLine(true);
        r.addView(s, RazxUi.lpw(1f));
        if (leader && !name.equalsIgnoreCase(RazxData.name)) {
            final TextView[] k = new TextView[1];
            k[0] = mini("\u2715", v -> {
                if ("?".contentEquals(k[0].getText())) { RazxUi.send(act, "/emfamkick " + name); refreshLater("/emfamily"); }
                else { k[0].setText("?"); k[0].setTextColor(0xFFFF8AA0); handler.postDelayed(() -> { k[0].setText("\u2715"); k[0].setTextColor(RazxUi.INK); }, 3000); }
            });
            r.addView(k[0]);
        }
        parent.addView(r, RazxUi.lp(-1, -2));
    }

    private void famMoney(EditText amt, TextView msg, boolean put) {
        int v = RazxUi.parse(amt.getText().toString(), 0);
        boolean leader = RazxData.famHead != null && "1".equals(RazxUi.at(RazxData.famHead, 4));
        if (v <= 0) { msg.setText("Write an amount first."); return; }
        if (put && v > RazxData.cash) { msg.setText("You only have " + RazxUi.money(RazxData.cash) + " in cash."); return; }
        if (!put && !leader) { msg.setText("Only the family leader can take money out."); return; }
        if (!put && v > RazxData.famBank) { msg.setText("The family bank has only " + RazxUi.money(RazxData.famBank) + "."); return; }
        msg.setText("");
        hideKeyboard();
        RazxUi.send(act, "/emfambank " + (put ? "put " : "take ") + v);
        amt.setText("");
        refreshLater("/emfamily");
    }

    // ================================================================== Inventory

    private void viewInventory() {
        if (!RazxData.hasStats) { loading(); return; }
        List<String[]> items = RazxData.items;
        if (items.isEmpty()) {
            empty("Your pockets are empty", "Items you buy or find (masks, drugs, materials, a phone...) are listed here.", null, null);
            return;
        }
        if (invSel >= items.size()) invSel = 0;
        LinearLayout grid = RazxUi.col(c());
        for (int i = 0; i < items.size(); i += 3) {
            LinearLayout r = RazxUi.row(c());
            for (int j = i; j < i + 3; j++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, RazxUi.u(40), 1f);
                if (j > i) lp.leftMargin = RazxUi.u(5);
                if (j >= items.size()) { r.addView(new View(c()), lp); continue; }
                String[] it = items.get(j);
                LinearLayout cell = RazxUi.col(c());
                cell.setGravity(Gravity.CENTER);
                boolean on = j == invSel;
                cell.setBackground(new RazxUi.Cut(on ? 0x33FF2D55 : RazxUi.TILE, on ? RazxUi.RED : 0, 4f));
                cell.addView(RazxUi.text(c(), RazxUi.at(it, 1), 5.6f, RazxUi.INK, RazxUi.bold()));
                cell.addView(RazxUi.text(c(), "\u00D7 " + RazxUi.at(it, 2), 5.6f, RazxUi.MUTED, RazxUi.tech()));
                final int idx = j;
                cell.setClickable(true);
                cell.setOnClickListener(v -> { invSel = idx; render(); });
                r.addView(cell, lp);
            }
            grid.addView(r, RazxUi.lp(-1, -2));
            if (i + 3 < items.size()) gap(grid, 5);
        }
        String[] s = items.get(invSel);
        LinearLayout d = RazxUi.box(c());
        boxTitle(d, "Selected");
        d.addView(RazxUi.text(c(), RazxUi.at(s, 1), 9f, RazxUi.INK, RazxUi.bold()));
        TextView q = RazxUi.text(c(), "Amount: " + RazxUi.at(s, 2), 5.6f, RazxUi.MUTED, RazxUi.semi());
        d.addView(q);
        RazxUi.margins(q, 0, 2, 0, 6);
        String command = RazxUi.at(s, 3).trim();
        if (!command.isEmpty()) d.addView(RazxUi.button(c(), "Use", 0, v -> cmd(command, true)), RazxUi.lp(-1, -2));
        else d.addView(RazxUi.text(c(), "This item is used automatically in the game.", 5f, RazxUi.DIM, RazxUi.medium()));
        body.addView(twoCols(grid, d, 1.8f), RazxUi.lp(-1, -2));
    }

    // ================================================================== GPS

    private void viewGps() {
        gpsRow("GPS navigator", "All places of the city: jobs, shops, factions", "/gps");
        gpsRow("My house", RazxData.house >= 0 ? "House #" + RazxData.house : "You have no house", "/razxroute house");
        gpsRow("Family house", RazxData.family.isEmpty() ? "You are not in a family" : RazxData.family, "/razxroute fam");
        gpsRow("Remove route", "Clears the red marker from the map", "/razxroute off");
    }

    private void gpsRow(String name, String text, String command) {
        LinearLayout r = RazxUi.row(c());
        r.setBackground(new RazxUi.Cut(RazxUi.TILE, 0, 4f));
        r.setPadding(RazxUi.u(8), RazxUi.u(6), RazxUi.u(8), RazxUi.u(6));
        LinearLayout t = RazxUi.col(c());
        t.addView(RazxUi.text(c(), name, 6.6f, RazxUi.INK, RazxUi.bold()));
        t.addView(RazxUi.text(c(), text, 5.2f, RazxUi.MUTED, RazxUi.medium()));
        r.addView(t, RazxUi.lpw(1));
        r.addView(RazxUi.button(c(), "Go", 0, v -> cmd(command, true)), RazxUi.lp(RazxUi.u(40), -2));
        LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
        lp.bottomMargin = RazxUi.u(5);
        body.addView(r, lp);
    }

    // ================================================================== Reports

    private void viewReports() {
        LinearLayout a = RazxUi.box(c());
        boxTitle(a, "Complaint about a player");
        TextView t = RazxUi.text(c(), "Write who broke the rules, which rule and what happened. Add a video or screenshot link if you have one. Admins answer inside the game and you get a card when they do.", 5.4f, RazxUi.MUTED, RazxUi.medium());
        t.setLineSpacing(0, 1.25f);
        a.addView(t);
        LinearLayout r = RazxUi.row(c());
        r.addView(RazxUi.button(c(), "New complaint / my complaints", 0, v -> cmd("/complaint", true)), RazxUi.lpw(1));
        a.addView(r, RazxUi.lp(-1, -2));
        RazxUi.margins(r, 0, 6, 0, 0);

        LinearLayout q = RazxUi.box(c());
        boxTitle(q, "Ask an admin now");
        TextView qt = RazxUi.text(c(), "A short question goes to the admins who are online.", 5.4f, RazxUi.MUTED, RazxUi.medium());
        q.addView(qt);
        EditText e = input("Your question", false);
        q.addView(e, RazxUi.lp(-1, -2));
        RazxUi.margins(e, 0, 5, 0, 0);
        TextView sent = RazxUi.text(c(), "", 5f, RazxUi.OK, RazxUi.semi());
        TextView b = RazxUi.button(c(), "Send", 0, v -> {
            String s = e.getText().toString().trim();
            if (s.isEmpty()) { e.requestFocus(); return; }
            hideKeyboard();
            RazxUi.send(act, "/emreport " + s);
            e.setText("");
            sent.setText("Sent. You can send one question per minute.");
        });
        q.addView(b, RazxUi.lp(-1, -2));
        RazxUi.margins(b, 0, 5, 0, 0);
        q.addView(sent);
        RazxUi.margins(sent, 0, 3, 0, 0);
        body.addView(twoCols(a, q, 1f), RazxUi.lp(-1, -2));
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
            LinearLayout b = RazxUi.box(c());
            b.addView(RazxUi.text(c(), r[0], 6.8f, RazxUi.INK, RazxUi.bold()));
            TextView t = RazxUi.text(c(), r[1], 5.4f, RazxUi.MUTED, RazxUi.medium());
            t.setLineSpacing(0, 1.25f);
            b.addView(t);
            RazxUi.margins(t, 0, 2, 0, 0);
            LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
            lp.bottomMargin = RazxUi.u(5);
            body.addView(b, lp);
        }
    }

    // ================================================================== Settings

    private void viewSettings() {
        SharedPreferences p = RazxUi.prefs(act);
        LinearLayout hud = RazxUi.box(c());
        boxTitle(hud, "HUD");
        toggle(hud, "jump", "JUMP button", "The diamond button on the right side", true);
        toggle(hud, "tickets", "Notification cards", "PayDay, report answers, wanted level, money", true);
        toggle(hud, "bank", "Bank in the top bar", "Shows your bank balance next to cash", true);
        toggle(hud, "radar_frame", "Radar frame", "The frame and N marker around the map", false);

        LinearLayout chat = RazxUi.box(c());
        boxTitle(chat, "Chat");
        toggle(chat, "chat_channels", "Channel bar", "LOCAL, OOC, ACTION, RADIO... above the chat input", true);
        TextView sz = RazxUi.label(c(), "HUD size (after restart)");
        chat.addView(sz);
        RazxUi.margins(sz, 0, 7, 0, 3);
        LinearLayout sr = RazxUi.row(c());
        float cur = p.getFloat("hud_scale", 1f);
        String[][] sizes = {{"Small", "0.88"}, {"Normal", "1"}, {"Large", "1.12"}};
        for (int i = 0; i < sizes.length; i++) {
            float v = Float.parseFloat(sizes[i][1]);
            TextView b = RazxUi.button(c(), sizes[i][0], Math.abs(cur - v) < 0.01f ? 0 : 1, view -> {
                p.edit().putFloat("hud_scale", v).apply();
                render();
            });
            sr.addView(b, RazxUi.lpw(1));
            if (i > 0) RazxUi.margins(b, 4, 0, 0, 0);
        }
        chat.addView(sr, RazxUi.lp(-1, -2));
        body.addView(twoCols(hud, chat, 1f), RazxUi.lp(-1, -2));

        // graphics
        LinearLayout gfx = RazxUi.box(c());
        boxTitle(gfx, "Graphics");
        TextView gt = RazxUi.text(c(), "Sets the GTA draw distance, shadows and car reflections together. Visual quality and resolution stay in the GTA settings menu. Ultra needs a strong phone.", 5f, RazxUi.MUTED, RazxUi.medium());
        gt.setLineSpacing(0, 1.2f);
        gfx.addView(gt);
        LinearLayout gr = RazxUi.row(c());
        int curG = p.getInt("graphics", 2);
        String[] gl = {"Low", "Medium", "High", "Ultra"};
        for (int i = 0; i < gl.length; i++) {
            final int lvl = i;
            TextView b = RazxUi.button(c(), gl[i], curG == i ? 0 : 1, view -> {
                p.edit().putInt("graphics", lvl).apply();
                if (RazxHud.current != null) RazxHud.current.applyGraphics();
                render();
            });
            gr.addView(b, RazxUi.lpw(1));
            if (i > 0) RazxUi.margins(b, 4, 0, 0, 0);
        }
        gfx.addView(gr, RazxUi.lp(-1, -2));
        RazxUi.margins(gr, 0, 6, 0, 4);
        toggle(gfx, "cinematic", "Cinematic filter", "Soft dark edges around the screen", true);

        // combat feedback
        LinearLayout cb = RazxUi.box(c());
        boxTitle(cb, "Combat");
        toggle(cb, "c_hit", "Hit marker", "Small cross at the crosshair when your shot lands", true);
        toggle(cb, "c_dmg", "Damage numbers", "Damage pops next to the crosshair (gold = headshot)", true);
        toggle(cb, "c_hs", "Headshot sound", "A short click on a headshot", true);
        toggle(cb, "c_kill", "Kill sound", "A sound when your hit kills", true);
        TextView ct = RazxUi.label(c(), "Colour");
        cb.addView(ct);
        RazxUi.margins(ct, 0, 6, 0, 3);
        LinearLayout crow = RazxUi.row(c());
        String[] cn = {"Teal", "Red", "Yellow", "White", "Purple"};
        int curC = p.getInt("c_color", 0);
        for (int i = 0; i < cn.length; i++) {
            final int ci = i;
            TextView b = RazxUi.button(c(), cn[i], curC == i ? 0 : 1, view -> { p.edit().putInt("c_color", ci).apply(); render(); });
            crow.addView(b, RazxUi.lpw(1));
            if (i > 0) RazxUi.margins(b, 3, 0, 0, 0);
        }
        cb.addView(crow, RazxUi.lp(-1, -2));
        TextView st = RazxUi.label(c(), "Size");
        cb.addView(st);
        RazxUi.margins(st, 0, 6, 0, 3);
        LinearLayout srow = RazxUi.row(c());
        String[][] cs = {{"Small", "0.8"}, {"Normal", "1"}, {"Large", "1.3"}};
        float curS = p.getFloat("c_size", 1f);
        for (int i = 0; i < cs.length; i++) {
            float v = Float.parseFloat(cs[i][1]);
            TextView b = RazxUi.button(c(), cs[i][0], Math.abs(curS - v) < 0.01f ? 0 : 1, view -> { p.edit().putFloat("c_size", v).apply(); render(); });
            srow.addView(b, RazxUi.lpw(1));
            if (i > 0) RazxUi.margins(b, 3, 0, 0, 0);
        }
        cb.addView(srow, RazxUi.lp(-1, -2));
        TextView gn = RazxUi.text(c(), "If the game feels slow, choose a lower level.", 4.8f, RazxUi.DIM, RazxUi.medium());
        gfx.addView(gn);
        LinearLayout.LayoutParams gp = RazxUi.lp(-1, -2);
        gp.topMargin = RazxUi.u(7);
        body.addView(twoCols(gfx, cb, 1f), gp);
    }

    private void toggle(LinearLayout parent, String key, String name, String text, boolean def) {
        SharedPreferences p = RazxUi.prefs(act);
        boolean on = p.getBoolean(key, def);
        LinearLayout r = RazxUi.row(c());
        r.setPadding(0, RazxUi.u(3), 0, RazxUi.u(3));
        LinearLayout t = RazxUi.col(c());
        t.addView(RazxUi.text(c(), name, 6f, RazxUi.INK, RazxUi.semi()));
        t.addView(RazxUi.text(c(), text, 4.8f, RazxUi.MUTED, RazxUi.medium()));
        r.addView(t, RazxUi.lpw(1));
        TextView sw = RazxUi.text(c(), on ? "ON" : "OFF", 5f, on ? 0xFFFFFFFF : RazxUi.MUTED, RazxUi.bold());
        sw.setGravity(Gravity.CENTER);
        sw.setBackground(new RazxUi.Cut(on ? RazxUi.RED : 0x1FFFFFFF, 0, 2.5f));
        r.addView(sw, RazxUi.lp(RazxUi.u(24), RazxUi.u(11)));
        r.setClickable(true);
        r.setOnClickListener(v -> {
            p.edit().putBoolean(key, !on).apply();
            if (RazxHud.current != null) RazxHud.current.applySettings();
            RazxChat.applySettings(act);
            render();
        });
        parent.addView(r, RazxUi.lp(-1, -2));
    }
}
