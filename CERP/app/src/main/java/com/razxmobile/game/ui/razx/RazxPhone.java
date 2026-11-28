package com.razxmobile.game.ui.razx;

import android.app.Activity;
import android.content.Context;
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
import java.util.Date;
import java.util.Locale;

/** The Razx phone: bank, messages, services, car and shortcuts into the main menu. */
public class RazxPhone {

    // id, label, short mark, colour
    private static final Object[][] APPS = {
            {"bank", "Bank", "$", 0xFF3DDC84},
            {"sms", "Messages", "SMS", 0xFF4CC9FF},
            {"call", "Services", "911", 0xFFFFC23D},
            {"car", "My car", "CAR", 0xFFFF7A3D},
            {"gps", "GPS", "GPS", 0xFFFF2D55},
            {"profile", "Profile", "ME", 0xFFB18CFF},
            {"org", "Faction", "ORG", 0xFF6EA8FF},
            {"family", "Family", "FAM", 0xFFFF5C8A},
            {"reports", "Reports", "REP", 0xFF9AD0C2},
            {"property", "Property", "PRP", 0xFF3DDC84},
            {"auction", "Auction", "AUC", 0xFFFFC23D},
            {"settings", "Settings", "SET", 0xFFA3A1B0},
    };

    private static final Object[] ADMIN_APP = {"admin", "Admin Team", "ADM", 0xFFFF2D55};
    private static final Object[] LEADER_APP = {"leader", "Leader", "LDR", 0xFFFFC23D};

    private static RazxPhone inst;
    private String app = "home";
    private int shownCash = Integer.MIN_VALUE, shownBank = Integer.MIN_VALUE;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable live = new Runnable() {
        @Override public void run() {
            if (inst != RazxPhone.this) return;
            // bank app: cash and bank change live
            if ("bank".equals(app) && (shownCash != RazxData.cash || shownBank != RazxData.bank) && !typing()) appBank();
            handler.postDelayed(this, 1000);
        }
    };
    private final Runnable adminRefresh = new Runnable() {
        @Override public void run() {
            if (inst != RazxPhone.this || !"admin".equals(app)) return;
            RazxUi.send(act, "/razxui admins");
            handler.postDelayed(this, 10000);
        }
    };

    private final Runnable propRefresh = new Runnable() {
        @Override public void run() {
            if (inst != RazxPhone.this || !("property".equals(app) || "auction".equals(app))) return;
            if (!typing()) RazxUi.send(act, "/razxprop data");
            handler.postDelayed(this, 5000);
        }
    };

    private final Runnable leaderRefresh = new Runnable() {
        @Override public void run() {
            if (inst != RazxPhone.this || !"leader".equals(app)) return;
            if (!typing()) RazxUi.send(act, "/emorg");
            handler.postDelayed(this, 15000);
        }
    };

    /** New data from the server (stats / admin team). */
    static void onData(String what) {
        if (inst == null) return;
        if ("stats".equals(what) && "home".equals(inst.app)) inst.showHome();
        if ("admins".equals(what) && "admin".equals(inst.app) && !inst.typing()) inst.appAdmin();
        if ("stats".equals(what) && "bank".equals(inst.app) && !inst.typing()) inst.appBank();
        if (("org".equals(what) || "lead".equals(what)) && "leader".equals(inst.app) && !inst.typing()) inst.appLeader();
        if ("prop".equals(what) && "property".equals(inst.app) && !inst.typing()) inst.appProperty();
        if ("prop".equals(what) && "auction".equals(inst.app) && !inst.typing()) inst.appAuction();
    }

    private boolean typing() {
        View f = act.getCurrentFocus();
        return f instanceof EditText && f.isShown();
    }

    private final Activity act;
    private final FrameLayout overlay;
    private final LinearLayout screen;
    private final TextView clock;
    private final LinearLayout phoneBody;

    public static void open(Activity a) {
        if (inst != null) return;
        RazxWheel.close();
        RazxMenu.close();
        inst = new RazxPhone(a);
    }

    public static void close() {
        if (inst == null) return;
        RazxPhone p = inst;
        inst = null;
        p.handler.removeCallbacksAndMessages(null);
        p.hideKeyboard();
        if (p.overlay.getParent() instanceof ViewGroup) ((ViewGroup) p.overlay.getParent()).removeView(p.overlay);
    }

    public static boolean isOpen() { return inst != null; }

    private RazxPhone(Activity a) {
        act = a;
        RazxUi.init(a);
        RazxUi.send(a, "/razxui stats");
        overlay = new FrameLayout(a);
        overlay.setBackgroundColor(0x80000000);
        overlay.setClickable(true);
        overlay.setOnClickListener(v -> close());

        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int sh = Math.min(dm.widthPixels, dm.heightPixels);
        int h = Math.min(sh - RazxUi.u(16), RazxUi.u(310));
        int w = Math.round(h * 0.5f);

        LinearLayout body = RazxUi.col(a);
        phoneBody = body;
        body.setClickable(true);
        body.setBackground(new RazxUi.Cut(0xFF07070B, 0x40FFFFFF, 12f));
        body.setPadding(RazxUi.u(5), RazxUi.u(5), RazxUi.u(5), RazxUi.u(5));
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(w, h, Gravity.CENTER_VERTICAL | Gravity.END);
        bl.rightMargin = RazxUi.u(60);
        overlay.addView(body, bl);

        LinearLayout inner = RazxUi.col(a);
        inner.setBackground(new RazxUi.Cut(0xFF12101A, 0, 9f));
        body.addView(inner, new LinearLayout.LayoutParams(-1, -1));

        // status bar
        LinearLayout status = RazxUi.row(a);
        status.setPadding(RazxUi.u(8), RazxUi.u(5), RazxUi.u(8), RazxUi.u(3));
        clock = RazxUi.text(a, new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()), 5.6f, RazxUi.INK, RazxUi.tech());
        status.addView(clock, RazxUi.lpw(1));
        status.addView(RazxUi.text(a, "BREVO  \u25AE\u25AE\u25AE", 4.6f, RazxUi.MUTED, RazxUi.bold()));
        inner.addView(status, RazxUi.lp(-1, -2));

        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        screen = RazxUi.col(a);
        screen.setPadding(RazxUi.u(8), RazxUi.u(4), RazxUi.u(8), RazxUi.u(6));
        sc.addView(screen, new FrameLayout.LayoutParams(-1, -2));
        inner.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));

        // home bar
        View home = new View(a);
        home.setBackground(new RazxUi.Cut(0x80FFFFFF, 0, 1f));
        home.setClickable(true);
        home.setContentDescription("Home");
        home.setOnClickListener(v -> showHome());
        FrameLayout hb = new FrameLayout(a);
        hb.setClickable(true);
        hb.setOnClickListener(v -> showHome());
        hb.addView(home, new FrameLayout.LayoutParams(RazxUi.u(40), RazxUi.u(2), Gravity.CENTER));
        inner.addView(hb, RazxUi.lp(-1, RazxUi.u(12)));

        ViewGroup content = a.findViewById(android.R.id.content);
        content.addView(overlay, new ViewGroup.LayoutParams(-1, -1));
        body.setTranslationY(RazxUi.u(40));
        body.setAlpha(0f);
        body.animate().translationY(0).alpha(1f).setDuration(200).start();
        showHome();
        handler.postDelayed(live, 1000);
    }

    private Context c() { return act; }

    private void hideKeyboard() {
        try {
            View f = act.getCurrentFocus();
            if (f != null) { ((InputMethodManager) act.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(f.getWindowToken(), 0); f.clearFocus(); }
            if (phoneBody != null) phoneBody.animate().translationY(0).setDuration(150).start();
        } catch (Exception ignored) { }
    }

    // ------------------------------------------------------------------ home

    private void showHome() {
        app = "home";
        hideKeyboard();
        screen.removeAllViews();
        TextView big = RazxUi.text(c(), clock.getText().toString(), 22f, RazxUi.INK, RazxUi.tech());
        big.setGravity(Gravity.CENTER);
        screen.addView(big, RazxUi.lp(-1, -2));
        TextView who = RazxUi.text(c(), RazxData.name.isEmpty() ? "Brevo Mobile" : RazxData.name, 5f, RazxUi.MUTED, RazxUi.semi());
        who.setGravity(Gravity.CENTER);
        screen.addView(who, RazxUi.lp(-1, -2));
        RazxUi.margins(who, 0, 0, 0, 10);

        java.util.List<Object[]> apps = new java.util.ArrayList<>(java.util.Arrays.asList(APPS));
        if (RazxData.leader) apps.add(0, LEADER_APP);         // only faction leaders
        if (RazxData.adminLevel > 0) apps.add(0, ADMIN_APP);   // only admins see the Admin Team app
        for (int i = 0; i < apps.size(); i += 3) {
            LinearLayout r = RazxUi.row(c());
            r.setGravity(Gravity.TOP);
            for (int j = i; j < i + 3; j++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                if (j >= apps.size()) { r.addView(new View(c()), lp); continue; }
                r.addView(appIcon(apps.get(j)), lp);
            }
            LinearLayout.LayoutParams rl = RazxUi.lp(-1, -2);
            rl.bottomMargin = RazxUi.u(7);
            screen.addView(r, rl);
        }
    }

    private View appIcon(Object[] app) {
        LinearLayout v = RazxUi.col(c());
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView ic = RazxUi.text(c(), (String) app[2], 5.4f, 0xFF0B0B10, RazxUi.techBlack());
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(new RazxUi.Cut((Integer) app[3], 0, 4f));
        v.addView(ic, RazxUi.lp(RazxUi.u(24), RazxUi.u(24)));
        TextView l = RazxUi.text(c(), (String) app[1], 4.4f, RazxUi.INK, RazxUi.semi());
        l.setGravity(Gravity.CENTER);
        v.addView(l);
        RazxUi.margins(l, 0, 2, 0, 0);
        v.setClickable(true);
        String id = (String) app[0];
        v.setOnClickListener(x -> openApp(id));
        RazxUi.pressFx(v);
        return v;
    }

    private void openApp(String id) {
        switch (id) {
            case "bank": appBank(); break;
            case "sms": appSms(); break;
            case "call": close(); RazxUi.send(act, "/call"); break;
            case "car": appCar(); break;
            case "reports": close(); RazxUi.send(act, "/complaint"); break;
            case "leader":
                RazxUi.send(act, "/emorg");
                RazxUi.send(act, "/razxui ranks");
                appLeader();
                handler.removeCallbacks(leaderRefresh);
                handler.postDelayed(leaderRefresh, 15000);
                break;
            case "auction":
                RazxUi.send(act, "/razxprop data");
                aucKind = 3;
                appAuction();
                handler.removeCallbacks(propRefresh);
                handler.postDelayed(propRefresh, 5000);
                break;
            case "property":
                RazxUi.send(act, "/razxprop data");
                appProperty();
                handler.removeCallbacks(propRefresh);
                handler.postDelayed(propRefresh, 5000);
                break;
            case "admin":
                RazxUi.send(act, "/razxui admins");
                appAdmin();
                handler.removeCallbacks(adminRefresh);
                handler.postDelayed(adminRefresh, 10000);
                break;
            default: close(); RazxMenu.open(act, id); break;
        }
    }

    private TextView header(String s) {
        LinearLayout r = RazxUi.row(c());
        TextView back = RazxUi.text(c(), "\u2039", 10f, RazxUi.INK, RazxUi.bold());
        back.setClickable(true);
        back.setPadding(0, 0, RazxUi.u(6), 0);
        back.setOnClickListener(v -> showHome());
        r.addView(back);
        TextView t = RazxUi.text(c(), s, 8f, RazxUi.INK, RazxUi.bold());
        r.addView(t);
        LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
        lp.bottomMargin = RazxUi.u(6);
        screen.addView(r, lp);
        return t;
    }

    private EditText input(String hint, boolean number) {
        EditText e = new EditText(c());
        e.setHint(hint);
        e.setHintTextColor(RazxUi.DIM);
        e.setTextColor(RazxUi.INK);
        e.setTextSize(TypedValue.COMPLEX_UNIT_PX, RazxUi.uf(5.6f));
        e.setTypeface(RazxUi.semi());
        e.setSingleLine(true);
        e.setInputType(number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        e.setPadding(RazxUi.u(6), RazxUi.u(4), RazxUi.u(6), RazxUi.u(4));
        e.setBackground(new RazxUi.Cut(0x66000000, 0x26FFFFFF, 3f));
        RazxUi.liftOnFocus(e, phoneBody);
        LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
        lp.bottomMargin = RazxUi.u(4);
        e.setLayoutParams(lp);
        return e;
    }

    private TextView note(String s, int color) {
        TextView t = RazxUi.text(c(), s, 4.8f, color, RazxUi.medium());
        t.setLineSpacing(0, 1.2f);
        LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
        lp.topMargin = RazxUi.u(3);
        t.setLayoutParams(lp);
        return t;
    }

    private void card(String label, String value, int color) {
        LinearLayout b = RazxUi.box(c());
        b.addView(RazxUi.label(c(), label));
        b.addView(RazxUi.text(c(), value, 10f, color, RazxUi.tech()));
        LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
        lp.bottomMargin = RazxUi.u(4);
        screen.addView(b, lp);
    }

    // ------------------------------------------------------------------ apps

    private void appBank() {
        app = "bank";
        shownCash = RazxData.cash;
        shownBank = RazxData.bank;
        screen.removeAllViews();
        header("Bank");
        card("Cash", RazxUi.money(RazxData.cash), RazxUi.OK);
        card("Bank account", RazxData.hasStats ? RazxUi.money(RazxData.bank) : "\u2014", RazxUi.INK);
        card("Euro", RazxData.hasStats ? RazxUi.num(RazxData.euro) : "\u2014", RazxUi.GOLD);
        TextView l = RazxUi.label(c(), "Give cash to a player near you");
        screen.addView(l);
        RazxUi.margins(l, 0, 4, 0, 3);
        EditText id = input("Player ID", true);
        EditText sum = input("Amount ($)", true);
        screen.addView(id);
        screen.addView(sum);
        TextView msg = note("", 0xFFFF8AA0);
        screen.addView(RazxUi.button(c(), "Give", 0, v -> {
            int pid = RazxUi.parse(id.getText().toString(), -1), s = RazxUi.parse(sum.getText().toString(), 0);
            if (pid < 0 || s <= 0) { msg.setText("Write the player ID and the amount."); return; }
            if (s > RazxData.cash) { msg.setText("You only have " + RazxUi.money(RazxData.cash) + " in cash."); return; }
            hideKeyboard();
            RazxUi.send(act, "/pay " + pid + " " + s);
            msg.setTextColor(RazxUi.OK);
            msg.setText("Done. The player must stand next to you.");
            sum.setText("");
        }), RazxUi.lp(-1, -2));
        screen.addView(msg);
    }

    private void appSms() {
        app = "sms";
        screen.removeAllViews();
        header("Messages");
        EditText id = input("Player ID", true);
        EditText text = input("Message", false);
        screen.addView(id);
        screen.addView(text);
        TextView msg = note("Needs a phone and money on its balance.", RazxUi.MUTED);
        screen.addView(RazxUi.button(c(), "Send", 0, v -> {
            int pid = RazxUi.parse(id.getText().toString(), -1);
            String t = text.getText().toString().trim();
            if (pid < 0 || t.isEmpty()) { msg.setTextColor(0xFFFF8AA0); msg.setText("Write the player ID and a message."); return; }
            hideKeyboard();
            RazxUi.send(act, "/sms " + pid + " " + t);
            text.setText("");
            msg.setTextColor(RazxUi.OK);
            msg.setText("Message sent.");
        }), RazxUi.lp(-1, -2));
        screen.addView(msg);
    }

    private void appCar() {
        app = "car";
        screen.removeAllViews();
        header("My car");
        String[][] b = {{"Engine on / off", "/en"}, {"Lights", "/light"}, {"Lock / unlock", "/lock"}, {"My cars", "/car"}};
        for (String[] x : b) {
            TextView t = RazxUi.button(c(), x[0], 1, v -> { close(); RazxUi.send(act, x[1]); });
            LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
            lp.bottomMargin = RazxUi.u(4);
            screen.addView(t, lp);
        }
        screen.addView(note("Engine and lights work when you sit in the driver seat.", RazxUi.MUTED));
    }

    // ------------------------------------------------------------------ Admin Team (admins only)

    private void appAdmin() {
        app = "admin";
        int y = 0;
        View sv = (View) screen.getParent();
        if (sv instanceof ScrollView) y = sv.getScrollY();
        screen.removeAllViews();
        header("Admin Team");
        if (RazxData.adminLevel < 1) {
            screen.addView(note("Only for the admin team.", RazxUi.MUTED));
            return;
        }
        String[] h = RazxData.adminHead;
        int lvl = h != null ? RazxUi.parse(RazxUi.at(h, 1), RazxData.adminLevel) : RazxData.adminLevel;
        boolean logged = h != null ? "1".equals(RazxUi.at(h, 2)) : RazxData.adminLogged;
        int open = h != null ? RazxUi.parse(RazxUi.at(h, 3), 0) : 0;

        LinearLayout me = RazxUi.box(c());
        me.addView(RazxUi.label(c(), "Your level"));
        me.addView(RazxUi.text(c(), lvl + " \u00B7 " + RazxAdminData.levelName(lvl), 7.6f, RazxUi.INK, RazxUi.bold()));
        TextView st = RazxUi.text(c(), logged ? "\u25CF On duty (logged in)" : "\u25CF Not logged in: tap Admin login", 5f, logged ? RazxUi.OK : 0xFFFF8AA0, RazxUi.semi());
        me.addView(st);
        LinearLayout.LayoutParams ml = RazxUi.lp(-1, -2);
        ml.bottomMargin = RazxUi.u(4);
        screen.addView(me, ml);

        LinearLayout r1 = RazxUi.row(c());
        TextView b1 = RazxUi.button(c(), logged ? "Admin zone" : "Admin login", 0, v -> { close(); RazxUi.send(act, logged ? "/az" : "/alogin"); });
        r1.addView(b1, RazxUi.lpw(1));
        TextView b2 = RazxUi.button(c(), "Reports (" + open + ")", 1, v -> { close(); RazxUi.send(act, "/complaint"); });
        r1.addView(b2, RazxUi.lpw(1));
        RazxUi.margins(b2, 3, 0, 0, 0);
        screen.addView(r1, RazxUi.lp(-1, -2));
        LinearLayout r2 = RazxUi.row(c());
        TextView b3 = RazxUi.button(c(), "Admin chat", 1, v -> { close(); RazxUi.send(act, "/admins"); });
        r2.addView(b3, RazxUi.lpw(1));
        TextView b4 = RazxUi.button(c(), "All commands", 1, v -> { close(); RazxUi.send(act, "/ahelp"); });
        r2.addView(b4, RazxUi.lpw(1));
        RazxUi.margins(b4, 3, 0, 0, 0);
        screen.addView(r2, RazxUi.lp(-1, -2));
        RazxUi.margins(r2, 0, 3, 0, 4);

        // online admins (live, every 10 s)
        LinearLayout on = RazxUi.box(c());
        on.addView(RazxUi.label(c(), "Admins online \u00B7 " + RazxData.admins.size()));
        if (RazxData.admins.isEmpty()) on.addView(note(h == null ? "Loading..." : "Nobody", RazxUi.DIM));
        for (String[] a : RazxData.admins) {
            boolean duty = "1".equals(RazxUi.at(a, 4));
            boolean az = "1".equals(RazxUi.at(a, 5));
            LinearLayout r = RazxUi.row(c());
            r.setPadding(0, RazxUi.u(2), 0, RazxUi.u(2));
            android.text.SpannableString sp = new android.text.SpannableString("\u25CF " + RazxUi.at(a, 1) + " [" + RazxUi.at(a, 2) + "]");
            sp.setSpan(new android.text.style.ForegroundColorSpan(duty ? RazxUi.OK : RazxUi.DIM), 0, 1, 0);
            TextView n = RazxUi.text(c(), "", 5f, RazxUi.INK, RazxUi.semi());
            n.setText(sp);
            n.setSingleLine(true);
            r.addView(n, RazxUi.lpw(1));
            r.addView(RazxUi.text(c(), "L" + RazxUi.at(a, 3) + (az ? " \u00B7 AZ" : ""), 4.8f, RazxUi.MUTED, RazxUi.tech()));
            on.addView(r, RazxUi.lp(-1, -2));
        }
        LinearLayout.LayoutParams ol = RazxUi.lp(-1, -2);
        ol.bottomMargin = RazxUi.u(4);
        screen.addView(on, ol);

        // levels
        LinearLayout lv = RazxUi.box(c());
        lv.addView(RazxUi.label(c(), "Admin levels"));
        for (int i = 0; i < RazxAdminData.LEVELS.length; i++) {
            boolean mine = i + 1 == lvl;
            TextView t = RazxUi.text(c(), (i + 1) + ". " + RazxAdminData.LEVELS[i] + (mine ? "  \u2190 you" : ""), 5f, mine ? RazxUi.RED : RazxUi.INK, mine ? RazxUi.bold() : RazxUi.medium());
            t.setPadding(0, RazxUi.u(1.2f), 0, RazxUi.u(1.2f));
            lv.addView(t);
        }
        screen.addView(lv, ol);

        // commands by level
        LinearLayout cm = RazxUi.box(c());
        cm.addView(RazxUi.label(c(), "Commands by level"));
        for (String[] row : RazxAdminData.COMMANDS) {
            int need = RazxUi.parse(row[0], 1);
            boolean has = lvl >= need;
            TextView t1 = RazxUi.text(c(), "Level " + need + (has ? "  \u2713" : "  \u00B7 locked"), 5.2f, has ? RazxUi.OK : RazxUi.DIM, RazxUi.bold());
            cm.addView(t1);
            RazxUi.margins(t1, 0, 4, 0, 1);
            TextView t2 = RazxUi.text(c(), row[1], 4.8f, has ? RazxUi.INK : RazxUi.DIM, RazxUi.tech());
            t2.setLineSpacing(0, 1.2f);
            cm.addView(t2);
        }
        screen.addView(cm, ol);

        // rules
        LinearLayout ru = RazxUi.box(c());
        ru.addView(RazxUi.label(c(), "Admin rules"));
        for (String[] r : RazxAdminData.RULES) {
            TextView t1 = RazxUi.text(c(), r[0], 5.4f, RazxUi.INK, RazxUi.bold());
            ru.addView(t1);
            RazxUi.margins(t1, 0, 4, 0, 1);
            TextView t2 = RazxUi.text(c(), r[1], 4.8f, RazxUi.MUTED, RazxUi.medium());
            t2.setLineSpacing(0, 1.2f);
            ru.addView(t2);
        }
        screen.addView(ru, RazxUi.lp(-1, -2));

        final int keepY = y;
        if (sv instanceof ScrollView) sv.post(() -> ((ScrollView) sv).scrollTo(0, keepY));
    }

    // ------------------------------------------------------------------ Property (business / house / apartment)

    private static final String[] CLASS_NAMES = {"Low", "Medium", "High"};

    private void kv(LinearLayout box, String k, String v, int color) {
        LinearLayout r = RazxUi.row(c());
        r.setPadding(0, RazxUi.u(1.2f), 0, RazxUi.u(1.2f));
        r.addView(RazxUi.text(c(), k, 5f, RazxUi.MUTED, RazxUi.medium()), RazxUi.lpw(1));
        r.addView(RazxUi.text(c(), v, 5.2f, color, RazxUi.bold()));
        box.addView(r, RazxUi.lp(-1, -2));
    }

    private LinearLayout pair(TextView a, TextView b) {
        LinearLayout r = RazxUi.row(c());
        r.addView(a, RazxUi.lpw(1));
        if (b != null) {
            r.addView(b, RazxUi.lpw(1));
            RazxUi.margins(b, 3, 0, 0, 0);
        }
        LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
        lp.topMargin = RazxUi.u(3);
        r.setLayoutParams(lp);
        return r;
    }

    /** server dialog actions: close the phone so the dialog is on top */
    private View.OnClickListener dlg(String cmd) {
        return v -> { close(); RazxUi.send(act, cmd); };
    }

    private View.OnClickListener now(String cmd) {
        return v -> {
            RazxUi.send(act, cmd);
            handler.postDelayed(() -> { if (inst == this && "property".equals(app)) RazxUi.send(act, "/razxprop data"); }, 700);
        };
    }

    private void appProperty() {
        app = "property";
        int y = 0;
        View sv = (View) screen.getParent();
        if (sv instanceof ScrollView) y = sv.getScrollY();
        screen.removeAllViews();
        header("Property");
        LinearLayout.LayoutParams bl = RazxUi.lp(-1, -2);
        bl.bottomMargin = RazxUi.u(4);
        if (!RazxData.hasProp) { screen.addView(note("Loading...", RazxUi.DIM)); return; }

        String[] m = RazxData.propMoney;
        if (m != null) {
            TextView mt = RazxUi.text(c(), "Cash " + RazxUi.money(RazxUi.parse(RazxUi.at(m, 1), 0)) + "   \u00B7   Bank " + RazxUi.money(RazxUi.parse(RazxUi.at(m, 2), 0)), 5f, RazxUi.MUTED, RazxUi.semi());
            screen.addView(mt);
            RazxUi.margins(mt, 0, 0, 0, 4);
        }

        // ---------------- business
        String[] b = RazxData.propBiz;
        LinearLayout bz = RazxUi.box(c());
        bz.addView(RazxUi.label(c(), "Business"));
        if (b == null) {
            bz.addView(note("You don't own a business.\nFind a door with \"Business for sale\" and tap Buy (or /buybiz). Price is paid from bank + cash.", RazxUi.MUTED));
        } else {
            boolean locked = "1".equals(RazxUi.at(b, 9));
            boolean gas = "1".equals(RazxUi.at(b, 15));
            int prod = RazxUi.parse(RazxUi.at(b, 5), 0), max = Math.max(1, RazxUi.parse(RazxUi.at(b, 6), 20000));
            int order = RazxUi.parse(RazxUi.at(b, 10), 0), left = RazxUi.parse(RazxUi.at(b, 11), 0);
            bz.addView(RazxUi.text(c(), RazxUi.at(b, 2), 7.4f, RazxUi.INK, RazxUi.bold()));
            bz.addView(RazxUi.text(c(), RazxUi.at(b, 3) + "  \u00B7  #" + RazxUi.at(b, 1) + "  \u00B7  " + (locked ? "\u25CF Closed" : "\u25CF Open"), 5f, locked ? 0xFFFF8AA0 : RazxUi.OK, RazxUi.semi()));
            kv(bz, "Business balance", RazxUi.money(RazxUi.parse(RazxUi.at(b, 4), 0)), RazxUi.OK);
            kv(bz, "Earned this hour", RazxUi.money(RazxUi.parse(RazxUi.at(b, 14), 0)), RazxUi.INK);
            kv(bz, gas ? "Fuel in stock" : "Products in stock", RazxUi.num(prod) + " / " + RazxUi.num(max), prod < 50 ? 0xFFFF8AA0 : RazxUi.INK);
            kv(bz, gas ? "Price per litre" : "Item price", gas ? RazxUi.money(RazxUi.parse(RazxUi.at(b, 7), 0) / 3) : RazxUi.at(b, 7) + " %", RazxUi.INK);
            if (!gas) kv(bz, "Entry fee", RazxUi.money(RazxUi.parse(RazxUi.at(b, 8), 0)), RazxUi.INK);
            kv(bz, "Rent paid for", RazxUi.at(b, 13) + " days", RazxUi.INK);
            kv(bz, "Current order", order > 0 ? (RazxUi.num(order) + " \u00B7 arrives in " + (left / 60) + ":" + String.format(java.util.Locale.US, "%02d", left % 60)) : "No order", order > 0 ? RazxUi.GOLD : RazxUi.DIM);

            bz.addView(pair(RazxUi.button(c(), locked ? "Open business" : "Close business", locked ? 2 : 1, now("/razxprop open")),
                    RazxUi.button(c(), "Order products", 0, dlg("/razxprop order"))));
            if (order == 0) {
                bz.addView(pair(RazxUi.button(c(), "+500  (" + RazxUi.money(500 * 4) + ")", 1, now("/razxprop order 500")),
                        RazxUi.button(c(), "+2000  (" + RazxUi.money(2000 * 4) + ")", 1, now("/razxprop order 2000"))));
            }
            bz.addView(pair(RazxUi.button(c(), "Withdraw", 1, dlg("/razxprop withdraw")),
                    RazxUi.button(c(), "Deposit", 1, dlg("/razxprop deposit"))));
            bz.addView(pair(RazxUi.button(c(), gas ? "Fuel price" : "Item price %", 1, dlg("/razxprop price")),
                    gas ? null : RazxUi.button(c(), "Entry fee", 1, dlg("/razxprop entry"))));
            bz.addView(pair(RazxUi.button(c(), "Advertise", 1, dlg("/razxprop ad")),
                    RazxUi.button(c(), "Sell to state", 3, dlg("/razxprop sell"))));
            bz.addView(note("Sell to state: half the buy price + business balance go to your bank.", RazxUi.DIM));
        }
        screen.addView(bz, bl);

        // ---------------- house
        String[] h = RazxData.propHouse;
        LinearLayout hs = RazxUi.box(c());
        hs.addView(RazxUi.label(c(), "House"));
        if (h == null) {
            hs.addView(note("You don't own a house. Buy one at its door.", RazxUi.MUTED));
        } else {
            int tier = Math.max(0, Math.min(2, RazxUi.parse(RazxUi.at(h, 2), 0)));
            int cost = RazxUi.parse(RazxUi.at(h, 4), 0);
            hs.addView(RazxUi.text(c(), "House #" + RazxUi.at(h, 1) + "  \u00B7  " + CLASS_NAMES[tier], 7f, RazxUi.INK, RazxUi.bold()));
            kv(hs, "Value", RazxUi.money(RazxUi.parse(RazxUi.at(h, 3), 0)), RazxUi.INK);
            kv(hs, "Door", "1".equals(RazxUi.at(h, 5)) ? "Locked" : "Open", RazxUi.INK);
            kv(hs, "House account", RazxUi.money(RazxUi.parse(RazxUi.at(h, 6), 0)), RazxUi.INK);
            if (tier < 2) hs.addView(pair(RazxUi.button(c(), "Upgrade to " + CLASS_NAMES[tier + 1] + "  \u00B7  " + RazxUi.money(cost), 0, dlg("/razxprop houseup")), null));
            else hs.addView(note("Highest class.", RazxUi.OK));
        }
        screen.addView(hs, bl);

        // ---------------- apartment
        String[] a = RazxData.propApt;
        LinearLayout ap = RazxUi.box(c());
        ap.addView(RazxUi.label(c(), "Apartment"));
        if (a == null) {
            ap.addView(note("You don't own an apartment. Buy one at an apartment door.", RazxUi.MUTED));
        } else {
            int tier = Math.max(1, Math.min(3, RazxUi.parse(RazxUi.at(a, 2), 1))) - 1;
            int cost = RazxUi.parse(RazxUi.at(a, 3), 0);
            ap.addView(RazxUi.text(c(), "Apartment #" + RazxUi.at(a, 1) + "  \u00B7  " + CLASS_NAMES[tier], 7f, RazxUi.INK, RazxUi.bold()));
            kv(ap, "Door", "1".equals(RazxUi.at(a, 4)) ? "Locked" : "Open", RazxUi.INK);
            if (tier < 2) ap.addView(pair(RazxUi.button(c(), "Upgrade to " + CLASS_NAMES[tier + 1] + "  \u00B7  " + RazxUi.money(cost), 0, dlg("/razxprop aptup")), null));
            else ap.addView(note("Highest class.", RazxUi.OK));
        }
        screen.addView(ap, RazxUi.lp(-1, -2));

        final int keepY = y;
        if (sv instanceof ScrollView) sv.post(() -> ((ScrollView) sv).scrollTo(0, keepY));
    }

    // ------------------------------------------------------------------ Auction (Razx Auction)

    private int aucKind = 3;
    private int aucOpen = -1;

    private static String timeLeft(int s) {
        if (s < 0) s = 0;
        return String.format(java.util.Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }

    private void appAuction() {
        app = "auction";
        int y = 0;
        View sv = (View) screen.getParent();
        if (sv instanceof ScrollView) y = sv.getScrollY();
        screen.removeAllViews();
        header("Auction");
        LinearLayout.LayoutParams bl = RazxUi.lp(-1, -2);
        bl.bottomMargin = RazxUi.u(4);
        TextView bank = RazxUi.text(c(), "Bank " + RazxUi.money(RazxData.aucBank) + "  \u00B7  bids are held from the bank", 5f, RazxUi.MUTED, RazxUi.semi());
        screen.addView(bank);
        RazxUi.margins(bank, 0, 0, 0, 4);

        // kind tabs
        String[] kinds = {"Houses", "Apartments", "Business", "My bids"};
        LinearLayout tabs = RazxUi.row(c());
        for (int k = 0; k < kinds.length; k++) {
            final int kind = (k == 3) ? 0 : k + 1;
            int n = 0;
            for (String[] l : RazxData.aucLots) {
                if (kind == 0 ? "1".equals(RazxUi.at(l, 8)) : RazxUi.parse(RazxUi.at(l, 2), 0) == kind) n++;
            }
            boolean sel = aucKind == kind;
            TextView t = RazxUi.text(c(), kinds[k] + " " + n, 4.8f, sel ? 0xFF0B0B10 : RazxUi.INK, RazxUi.bold());
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, RazxUi.u(3), 0, RazxUi.u(3));
            t.setBackground(new RazxUi.Cut(sel ? RazxUi.GOLD : 0x14FFFFFF, 0, 3f));
            t.setClickable(true);
            t.setOnClickListener(v -> { aucKind = kind; aucOpen = -1; appAuction(); });
            LinearLayout.LayoutParams tl = RazxUi.lpw(1);
            tl.rightMargin = RazxUi.u(2);
            tabs.addView(t, tl);
        }
        screen.addView(tabs, bl);

        int shown = 0;
        for (String[] l : RazxData.aucLots) {
            int kind = RazxUi.parse(RazxUi.at(l, 2), 0);
            boolean mine = "1".equals(RazxUi.at(l, 8));
            if (aucKind == 0 ? !mine : kind != aucKind) continue;
            shown++;
            final int slot = RazxUi.parse(RazxUi.at(l, 1), -1);
            int bid = RazxUi.parse(RazxUi.at(l, 4), 0), left = RazxUi.parse(RazxUi.at(l, 6), 0), minb = RazxUi.parse(RazxUi.at(l, 7), 0);
            LinearLayout b = RazxUi.box(c());
            LinearLayout top = RazxUi.row(c());
            top.addView(RazxUi.text(c(), RazxUi.at(l, 3), 6.2f, RazxUi.INK, RazxUi.bold()), RazxUi.lpw(1));
            top.addView(RazxUi.text(c(), timeLeft(left), 5.2f, left < 300 ? RazxUi.RED : RazxUi.GOLD, RazxUi.tech()));
            b.addView(top, RazxUi.lp(-1, -2));
            kv(b, "Current bid", RazxUi.money(bid), RazxUi.OK);
            kv(b, "Leader", mine ? "You" : RazxUi.at(l, 5), mine ? RazxUi.OK : RazxUi.INK);
            kv(b, "Next bid from", RazxUi.money(minb), RazxUi.INK);
            if (aucOpen == slot) {
                EditText amt = input("Your bid ($)", true);
                amt.setText(String.valueOf(minb));
                b.addView(amt);
                TextView msg = note("", 0xFFFF8AA0);
                b.addView(pair(RazxUi.button(c(), "Place bid", 0, v -> {
                    int a = RazxUi.parse(amt.getText().toString(), 0);
                    if (a < minb) { msg.setText("Minimum is " + RazxUi.money(minb)); return; }
                    if (a > RazxData.aucBank) { msg.setText("Not enough money in the bank."); return; }
                    hideKeyboard();
                    RazxUi.send(act, "/razxauc " + slot + " " + a);
                    aucOpen = -1;
                }), RazxUi.button(c(), "+5%", 1, v -> amt.setText(String.valueOf(Math.max(minb, (int) (RazxUi.parse(amt.getText().toString(), minb) * 1.05f)))))));
                b.addView(msg);
            } else if (!mine) {
                b.addView(pair(RazxUi.button(c(), "Bid", 1, v -> { aucOpen = slot; appAuction(); }), null));
            }
            screen.addView(b, bl);
        }
        if (shown == 0) screen.addView(note(aucKind == 0 ? "You are not leading any auction." : "No lots right now. New lots come every hour from state property.", RazxUi.DIM));
        screen.addView(note("Outbid? Your money comes back to the bank at once. A bid in the last 2 minutes adds 2 minutes. One property of each type per player.", RazxUi.DIM));

        final int keepY = y;
        if (sv instanceof ScrollView) sv.post(() -> ((ScrollView) sv).scrollTo(0, keepY));
    }

    // ------------------------------------------------------------------ Leader (faction leaders only)

    private void refreshLeaderSoon() {
        handler.postDelayed(() -> { if (inst == this && "leader".equals(app)) RazxUi.send(act, "/emorg"); }, 900);
    }

    private TextView mini(String s, View.OnClickListener l) {
        TextView t = RazxUi.text(c(), s, 6f, RazxUi.INK, RazxUi.bold());
        t.setGravity(Gravity.CENTER);
        t.setBackground(new RazxUi.Cut(0x1AFFFFFF, 0, 2f));
        t.setClickable(true);
        t.setOnClickListener(l);
        LinearLayout.LayoutParams lp = RazxUi.lp(RazxUi.u(13), RazxUi.u(13));
        lp.leftMargin = RazxUi.u(2);
        t.setLayoutParams(lp);
        return t;
    }

    private void appLeader() {
        app = "leader";
        int y = 0;
        View sv = (View) screen.getParent();
        if (sv instanceof ScrollView) y = sv.getScrollY();
        screen.removeAllViews();
        header("Leader");
        if (!RazxData.leader) { screen.addView(note("Only for faction leaders.", RazxUi.MUTED)); return; }
        String[] h = RazxData.orgHead;
        String[] li = RazxData.leadInfo;
        int maxRank = li != null ? RazxUi.parse(RazxUi.at(li, 2), 9) : 9;

        LinearLayout top = RazxUi.box(c());
        top.addView(RazxUi.label(c(), "Your faction"));
        top.addView(RazxUi.text(c(), h != null ? RazxUi.at(h, 1) : (RazxData.org.isEmpty() ? "Loading..." : RazxData.org), 7.4f, RazxUi.INK, RazxUi.bold()));
        if (h != null) top.addView(RazxUi.text(c(), "Online " + RazxUi.at(h, 5) + " / " + RazxUi.at(h, 6) + "  \u00B7  you: " + RazxUi.at(h, 2), 5f, RazxUi.MUTED, RazxUi.semi()));
        LinearLayout.LayoutParams bl = RazxUi.lp(-1, -2);
        bl.bottomMargin = RazxUi.u(4);
        screen.addView(top, bl);

        // announcement
        LinearLayout an = RazxUi.box(c());
        an.addView(RazxUi.label(c(), "Announcement to all members"));
        EditText at = input("Text (max 100)", false);
        an.addView(at);
        TextView am = note("", RazxUi.OK);
        an.addView(RazxUi.button(c(), "Send", 0, v -> {
            String t = at.getText().toString().trim().replace("|", " ");
            if (t.isEmpty()) { at.requestFocus(); return; }
            if (t.length() > 100) t = t.substring(0, 100);
            hideKeyboard();
            RazxUi.send(act, "/razxlead ann " + t);
            at.setText("");
            am.setText("Sent to the members who are online.");
        }), RazxUi.lp(-1, -2));
        an.addView(am);
        screen.addView(an, bl);

        // invite
        LinearLayout iv = RazxUi.box(c());
        iv.addView(RazxUi.label(c(), "Invite a player (near you)"));
        EditText iid = input("Player ID", true);
        iv.addView(iid);
        iv.addView(RazxUi.button(c(), "Invite", 0, v -> {
            int pid = RazxUi.parse(iid.getText().toString(), -1);
            if (pid < 0) { iid.requestFocus(); return; }
            hideKeyboard();
            RazxUi.send(act, "/invite " + pid);
            iid.setText("");
            refreshLeaderSoon();
        }), RazxUi.lp(-1, -2));
        screen.addView(iv, bl);

        // members: online and offline, rank + / - and remove
        LinearLayout mm = RazxUi.box(c());
        mm.addView(RazxUi.label(c(), "Members \u00B7 " + RazxData.orgMembers.size()));
        if (RazxData.orgMembers.isEmpty()) mm.addView(note(h == null ? "Loading..." : "Nobody", RazxUi.DIM));
        for (String[] m : RazxData.orgMembers) {
            String name = RazxUi.at(m, 1);
            int rank = RazxUi.parse(RazxUi.at(m, 3), 1);
            int pid = RazxUi.parse(RazxUi.at(m, 6), -1);
            boolean online = pid >= 0;
            boolean me = name.equalsIgnoreCase(RazxData.name);
            LinearLayout r = RazxUi.row(c());
            r.setPadding(0, RazxUi.u(2.5f), 0, RazxUi.u(2.5f));
            LinearLayout info = RazxUi.col(c());
            android.text.SpannableString sp = new android.text.SpannableString("\u25CF " + name);
            sp.setSpan(new android.text.style.ForegroundColorSpan(online ? RazxUi.OK : RazxUi.DIM), 0, 1, 0);
            TextView n = RazxUi.text(c(), "", 5.2f, RazxUi.INK, RazxUi.semi());
            n.setText(sp);
            n.setSingleLine(true);
            info.addView(n);
            info.addView(RazxUi.text(c(), rank + " \u00B7 " + RazxUi.at(m, 2) + "  \u00B7  " + (online ? "online" : RazxUi.at(m, 7)) + "  \u00B7  warns " + RazxUi.at(m, 5) + "/3", 4.4f, RazxUi.MUTED, RazxUi.medium()));
            r.addView(info, RazxUi.lpw(1));
            if (!me) {
                r.addView(mini("+", v -> {
                    if (rank >= maxRank) return;
                    RazxUi.send(act, online ? "/rang " + pid + " " + (rank + 1) : "/razxlead offrank " + name + " " + (rank + 1));
                    refreshLeaderSoon();
                }));
                r.addView(mini("\u2212", v -> {
                    if (rank <= 1) return;
                    RazxUi.send(act, online ? "/rang " + pid + " " + (rank - 1) : "/razxlead offrank " + name + " " + (rank - 1));
                    refreshLeaderSoon();
                }));
                final TextView[] k = new TextView[1];
                k[0] = mini("\u2715", v -> {
                    if ("?".contentEquals(k[0].getText())) {
                        RazxUi.send(act, online ? "/uninvite " + pid + " Removed by the leader" : "/razxlead offkick " + name);
                        refreshLeaderSoon();
                    } else {
                        k[0].setText("?");
                        k[0].setTextColor(0xFFFF8AA0);
                        handler.postDelayed(() -> { k[0].setText("\u2715"); k[0].setTextColor(RazxUi.INK); }, 3000);
                    }
                });
                r.addView(k[0]);
            }
            mm.addView(r, RazxUi.lp(-1, -2));
        }
        screen.addView(mm, bl);

        // ranks and rights
        LinearLayout rk = RazxUi.box(c());
        rk.addView(RazxUi.label(c(), "Ranks"));
        if (RazxData.leadRanks.isEmpty()) rk.addView(note("Loading...", RazxUi.DIM));
        for (String[] r : RazxData.leadRanks) rk.addView(RazxUi.text(c(), RazxUi.at(r, 1) + ". " + RazxUi.at(r, 2), 5f, RazxUi.INK, RazxUi.medium()));
        if (li != null) {
            TextView rr = RazxUi.text(c(), "Hire from rank " + RazxUi.at(li, 3) + " \u00B7 fire from " + RazxUi.at(li, 4) + " \u00B7 promote from " + RazxUi.at(li, 5) + " \u00B7 warns from " + RazxUi.at(li, 6), 4.6f, RazxUi.MUTED, RazxUi.medium());
            rr.setLineSpacing(0, 1.2f);
            rk.addView(rr);
            RazxUi.margins(rr, 0, 4, 0, 0);
        }
        screen.addView(rk, bl);

        // ---------------- rights per rank (tap a chip to switch it, applies at once)
        LinearLayout rg = RazxUi.box(c());
        rg.addView(RazxUi.label(c(), "Rights per rank"));
        rg.addView(note("Green = allowed. Tap to switch. The members get it at once.", RazxUi.DIM));
        String[] shortNames = {"INV", "KICK", "RANK", "WARN", "WH", "OFF", "ANN", "CAR"};
        if (RazxData.leadRights.isEmpty()) rg.addView(note("Loading...", RazxUi.DIM));
        for (int[] pr : RazxData.leadRights) {
            final int rank = pr[0], mask = pr[1];
            String rn = "";
            for (String[] r : RazxData.leadRanks) if (RazxUi.parse(RazxUi.at(r, 1), 0) == rank) rn = RazxUi.at(r, 2);
            TextView t = RazxUi.text(c(), rank + ". " + rn, 5.2f, RazxUi.INK, RazxUi.bold());
            rg.addView(t);
            RazxUi.margins(t, 0, 4, 0, 1);
            LinearLayout chips = RazxUi.row(c());
            for (int b = 0; b < shortNames.length; b++) {
                final int bit = b;
                final boolean on = (mask & (1 << b)) != 0;
                TextView ch = RazxUi.text(c(), shortNames[b], 4.4f, on ? 0xFF0B0B10 : RazxUi.MUTED, RazxUi.bold());
                ch.setGravity(Gravity.CENTER);
                ch.setBackground(new RazxUi.Cut(on ? RazxUi.OK : 0x14FFFFFF, 0, 2f));
                ch.setPadding(0, RazxUi.u(2), 0, RazxUi.u(2));
                ch.setClickable(true);
                ch.setOnClickListener(v -> RazxUi.send(act, "/razxlead right " + rank + " " + bit + " " + (on ? 0 : 1)));
                LinearLayout.LayoutParams cl = RazxUi.lpw(1);
                cl.rightMargin = RazxUi.u(1.5f);
                chips.addView(ch, cl);
            }
            rg.addView(chips, RazxUi.lp(-1, -2));
        }
        rg.addView(note("INV invite \u00B7 KICK \u00B7 RANK promote/demote \u00B7 WARN \u00B7 WH warehouse open/close \u00B7 OFF offline members \u00B7 ANN announcements \u00B7 CAR faction vehicles", RazxUi.DIM));
        screen.addView(rg, bl);

        // ---------------- warehouse
        LinearLayout wh = RazxUi.box(c());
        wh.addView(RazxUi.label(c(), "Warehouse"));
        wh.addView(RazxUi.button(c(), RazxData.whOpen ? "OPEN \u00B7 tap to close" : "CLOSED \u00B7 tap to open", RazxData.whOpen ? 2 : 3, v -> RazxUi.send(act, "/razxlead wh")), RazxUi.lp(-1, -2));
        wh.addView(note("Closed: only ranks with the WH right can take weapons.", RazxUi.DIM));
        screen.addView(wh, bl);

        // ---------------- vehicles: minimum rank per model
        LinearLayout vh = RazxUi.box(c());
        vh.addView(RazxUi.label(c(), "Faction vehicles \u00B7 minimum rank"));
        if (RazxData.leadVeh.isEmpty()) vh.addView(note("No faction vehicles found.", RazxUi.DIM));
        for (int[] fv : RazxData.leadVeh) {
            final int model = fv[0], minr = fv[1];
            LinearLayout r = RazxUi.row(c());
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, RazxUi.u(1.5f), 0, RazxUi.u(1.5f));
            r.addView(RazxUi.text(c(), "Model " + model, 5.2f, RazxUi.INK, RazxUi.semi()), RazxUi.lpw(1));
            r.addView(RazxUi.text(c(), "rank " + minr + "+", 5f, RazxUi.GOLD, RazxUi.bold()));
            r.addView(mini("\u2212", v -> { if (minr > 1) RazxUi.send(act, "/razxlead veh " + model + " " + (minr - 1)); }));
            r.addView(mini("+", v -> { if (minr < maxRank) RazxUi.send(act, "/razxlead veh " + model + " " + (minr + 1)); }));
            vh.addView(r, RazxUi.lp(-1, -2));
        }
        screen.addView(vh, bl);

        // ---------------- rank names
        LinearLayout rn = RazxUi.box(c());
        rn.addView(RazxUi.label(c(), "Rename a rank (not the faction name)"));
        EditText rnum = input("Rank number (1-" + maxRank + ")", true);
        EditText rname = input("New rank name", false);
        rn.addView(rnum);
        rn.addView(rname);
        TextView rmsg = note("", RazxUi.OK);
        rn.addView(RazxUi.button(c(), "Save", 0, v -> {
            int r = RazxUi.parse(rnum.getText().toString(), 0);
            String n = rname.getText().toString().trim().replace("|", " ");
            if (r < 1 || r > maxRank) { rnum.requestFocus(); return; }
            if (n.isEmpty() || n.length() > 30) { rname.requestFocus(); return; }
            hideKeyboard();
            RazxUi.send(act, "/razxlead rname " + r + " " + n);
            rname.setText("");
            rmsg.setText("Saved.");
        }), RazxUi.lp(-1, -2));
        rn.addView(rmsg);
        screen.addView(rn, bl);

        // more tools
        LinearLayout tl = RazxUi.box(c());
        tl.addView(RazxUi.label(c(), "Tools"));
        String[][] tools = {{"Offline members (leader panel)", "/lpanel"}, {"Find members on the map", "/find"}, {"All leaders online", "/leaders"}, {"War schedule", "/wars"}};
        for (String[] t : tools) {
            TextView b = RazxUi.button(c(), t[0], 1, v -> { close(); RazxUi.send(act, t[1]); });
            LinearLayout.LayoutParams lp = RazxUi.lp(-1, -2);
            lp.topMargin = RazxUi.u(3);
            tl.addView(b, lp);
        }
        TextView rc = RazxUi.button(c(), "Use the RADIO chat channel", 1, v -> { RazxChat.setChannel(act, "RADIO"); close(); });
        LinearLayout.LayoutParams rl = RazxUi.lp(-1, -2);
        rl.topMargin = RazxUi.u(3);
        tl.addView(rc, rl);
        screen.addView(tl, RazxUi.lp(-1, -2));

        final int keepY = y;
        if (sv instanceof ScrollView) sv.post(() -> ((ScrollView) sv).scrollTo(0, keepY));
    }
}
