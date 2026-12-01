package com.razxmobile.game.ui.brevomobile;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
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
import java.util.Date;
import java.util.Locale;

/** The BrevoMobile phone: bank, messages, services, car and shortcuts into the main menu. */
public class BrevoMobilePhone {

    // id, label, short mark, colour
    private static final Object[][] APPS = {
            {"tablet", "Tablet", "TAB", 0xFF42D7E8},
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

    private static BrevoMobilePhone inst;
    private String app = "home";
    private int shownCash = Integer.MIN_VALUE, shownBank = Integer.MIN_VALUE;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable live = new Runnable() {
        @Override public void run() {
            if (inst != BrevoMobilePhone.this) return;
            // bank app: cash and bank change live
            if ("bank".equals(app) && (shownCash != BrevoMobileData.cash || shownBank != BrevoMobileData.bank) && !typing()) appBank();
            handler.postDelayed(this, 1000);
        }
    };
    private final Runnable adminRefresh = new Runnable() {
        @Override public void run() {
            if (inst != BrevoMobilePhone.this || !"admin".equals(app)) return;
            BrevoMobileUi.send(act, "/brevomobileui admins");
            handler.postDelayed(this, 10000);
        }
    };

    private final Runnable propRefresh = new Runnable() {
        @Override public void run() {
            if (inst != BrevoMobilePhone.this || !("property".equals(app) || "auction".equals(app))) return;
            if (!typing()) BrevoMobileUi.send(act, "/brevomobileprop data");
            handler.postDelayed(this, 5000);
        }
    };

    private final Runnable leaderRefresh = new Runnable() {
        @Override public void run() {
            if (inst != BrevoMobilePhone.this || !"leader".equals(app)) return;
            if (!typing()) BrevoMobileUi.send(act, "/emorg");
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
        BrevoMobileWheel.close();
        BrevoMobileMenu.close();
        inst = new BrevoMobilePhone(a);
    }

    public static void close() {
        if (inst == null) return;
        BrevoMobilePhone p = inst;
        inst = null;
        p.handler.removeCallbacksAndMessages(null);
        p.hideKeyboard();
        if (p.overlay.getParent() instanceof ViewGroup) ((ViewGroup) p.overlay.getParent()).removeView(p.overlay);
    }

    public static boolean isOpen() { return inst != null; }

    private BrevoMobilePhone(Activity a) {
        act = a;
        BrevoMobileUi.init(a);
        BrevoMobileUi.send(a, "/brevomobileui stats");
        overlay = new FrameLayout(a);
        overlay.setBackgroundColor(0x80000000);
        overlay.setClickable(true);
        overlay.setOnClickListener(v -> close());

        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        int sh = Math.min(dm.widthPixels, dm.heightPixels);
        int h = Math.min(sh - BrevoMobileUi.u(16), BrevoMobileUi.u(310));
        int w = Math.round(h * 0.5f);

        LinearLayout body = BrevoMobileUi.col(a);
        phoneBody = body;
        body.setClickable(true);
        body.setBackground(new BrevoMobileUi.Cut(0xFF07070B, 0x40FFFFFF, 12f));
        body.setPadding(BrevoMobileUi.u(5), BrevoMobileUi.u(5), BrevoMobileUi.u(5), BrevoMobileUi.u(5));
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(w, h, Gravity.CENTER_VERTICAL | Gravity.END);
        bl.rightMargin = BrevoMobileUi.u(60);
        overlay.addView(body, bl);

        LinearLayout inner = BrevoMobileUi.col(a);
        inner.setBackground(new BrevoMobileUi.Cut(0xFF12101A, 0, 9f));
        body.addView(inner, new LinearLayout.LayoutParams(-1, -1));

        // status bar
        LinearLayout status = BrevoMobileUi.row(a);
        status.setPadding(BrevoMobileUi.u(8), BrevoMobileUi.u(5), BrevoMobileUi.u(8), BrevoMobileUi.u(3));
        clock = BrevoMobileUi.text(a, new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()), 5.6f, BrevoMobileUi.INK, BrevoMobileUi.tech());
        status.addView(clock, BrevoMobileUi.lpw(1));
        status.addView(BrevoMobileUi.text(a, "BREVO  \u25AE\u25AE\u25AE", 4.6f, BrevoMobileUi.MUTED, BrevoMobileUi.bold()));
        inner.addView(status, BrevoMobileUi.lp(-1, -2));

        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        screen = BrevoMobileUi.col(a);
        screen.setPadding(BrevoMobileUi.u(8), BrevoMobileUi.u(4), BrevoMobileUi.u(8), BrevoMobileUi.u(6));
        sc.addView(screen, new FrameLayout.LayoutParams(-1, -2));
        inner.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));

        // home bar
        View home = new View(a);
        home.setBackground(new BrevoMobileUi.Cut(0x80FFFFFF, 0, 1f));
        home.setClickable(true);
        home.setContentDescription("Home");
        home.setOnClickListener(v -> showHome());
        FrameLayout hb = new FrameLayout(a);
        hb.setClickable(true);
        hb.setOnClickListener(v -> showHome());
        hb.addView(home, new FrameLayout.LayoutParams(BrevoMobileUi.u(40), BrevoMobileUi.u(2), Gravity.CENTER));
        inner.addView(hb, BrevoMobileUi.lp(-1, BrevoMobileUi.u(12)));

        ViewGroup content = a.findViewById(android.R.id.content);
        content.addView(overlay, new ViewGroup.LayoutParams(-1, -1));
        body.setTranslationY(BrevoMobileUi.u(40));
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
        TextView big = BrevoMobileUi.text(c(), clock.getText().toString(), 22f, BrevoMobileUi.INK, BrevoMobileUi.tech());
        big.setGravity(Gravity.CENTER);
        screen.addView(big, BrevoMobileUi.lp(-1, -2));
        TextView who = BrevoMobileUi.text(c(), BrevoMobileData.name.isEmpty() ? "Brevo Mobile" : BrevoMobileData.name, 5f, BrevoMobileUi.MUTED, BrevoMobileUi.semi());
        who.setGravity(Gravity.CENTER);
        screen.addView(who, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(who, 0, 0, 0, 10);

        java.util.List<Object[]> apps = new java.util.ArrayList<>(java.util.Arrays.asList(APPS));
        if (BrevoMobileData.leader) apps.add(0, LEADER_APP);         // only faction leaders
        if (BrevoMobileData.adminLevel > 0) apps.add(0, ADMIN_APP);   // only admins see the Admin Team app
        for (int i = 0; i < apps.size(); i += 3) {
            LinearLayout r = BrevoMobileUi.row(c());
            r.setGravity(Gravity.TOP);
            for (int j = i; j < i + 3; j++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                if (j >= apps.size()) { r.addView(new View(c()), lp); continue; }
                r.addView(appIcon(apps.get(j)), lp);
            }
            LinearLayout.LayoutParams rl = BrevoMobileUi.lp(-1, -2);
            rl.bottomMargin = BrevoMobileUi.u(7);
            screen.addView(r, rl);
        }
    }

    private void openReports() {
        close();
        Intent intent = new Intent(act, ReportsActivity.class);
        intent.putExtra(ReportsActivity.EXTRA_SERVER, Settings.DEFAULT_SERVER_NAME);
        act.startActivity(intent);
    }

    private View appIcon(Object[] app) {
        LinearLayout v = BrevoMobileUi.col(c());
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView ic = BrevoMobileUi.text(c(), (String) app[2], 5.4f, 0xFF0B0B10, BrevoMobileUi.techBlack());
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(new BrevoMobileUi.Cut((Integer) app[3], 0, 4f));
        v.addView(ic, BrevoMobileUi.lp(BrevoMobileUi.u(24), BrevoMobileUi.u(24)));
        TextView l = BrevoMobileUi.text(c(), (String) app[1], 4.4f, BrevoMobileUi.INK, BrevoMobileUi.semi());
        l.setGravity(Gravity.CENTER);
        v.addView(l);
        BrevoMobileUi.margins(l, 0, 2, 0, 0);
        v.setClickable(true);
        String id = (String) app[0];
        v.setOnClickListener(x -> openApp(id));
        BrevoMobileUi.pressFx(v);
        return v;
    }

    private void openApp(String id) {
        switch (id) {
            case "tablet":
                close();
                BrevoMobileMenu.open(act, "home");
                break;
            case "bank": appBank(); break;
            case "sms": appSms(); break;
            case "call": close(); BrevoMobileUi.send(act, "/call"); break;
            case "car": appCar(); break;
            case "reports": openReports(); break;
            case "leader":
                BrevoMobileUi.send(act, "/emorg");
                BrevoMobileUi.send(act, "/brevomobileui ranks");
                appLeader();
                handler.removeCallbacks(leaderRefresh);
                handler.postDelayed(leaderRefresh, 15000);
                break;
            case "auction":
                BrevoMobileUi.send(act, "/brevomobileprop data");
                aucKind = 3;
                appAuction();
                handler.removeCallbacks(propRefresh);
                handler.postDelayed(propRefresh, 5000);
                break;
            case "property":
                BrevoMobileUi.send(act, "/brevomobileprop data");
                appProperty();
                handler.removeCallbacks(propRefresh);
                handler.postDelayed(propRefresh, 5000);
                break;
            case "admin":
                BrevoMobileUi.send(act, "/brevomobileui admins");
                appAdmin();
                handler.removeCallbacks(adminRefresh);
                handler.postDelayed(adminRefresh, 10000);
                break;
            default: close(); BrevoMobileMenu.open(act, id); break;
        }
    }

    private TextView header(String s) {
        LinearLayout r = BrevoMobileUi.row(c());
        TextView back = BrevoMobileUi.text(c(), "\u2039", 10f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        back.setClickable(true);
        back.setPadding(0, 0, BrevoMobileUi.u(6), 0);
        back.setOnClickListener(v -> showHome());
        r.addView(back);
        TextView t = BrevoMobileUi.text(c(), s, 8f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        r.addView(t);
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
        lp.bottomMargin = BrevoMobileUi.u(6);
        screen.addView(r, lp);
        return t;
    }

    private EditText input(String hint, boolean number) {
        EditText e = new EditText(c());
        e.setHint(hint);
        e.setHintTextColor(BrevoMobileUi.DIM);
        e.setTextColor(BrevoMobileUi.INK);
        e.setTextSize(TypedValue.COMPLEX_UNIT_PX, BrevoMobileUi.uf(5.6f));
        e.setTypeface(BrevoMobileUi.semi());
        e.setSingleLine(true);
        e.setInputType(number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        e.setPadding(BrevoMobileUi.u(6), BrevoMobileUi.u(4), BrevoMobileUi.u(6), BrevoMobileUi.u(4));
        e.setBackground(new BrevoMobileUi.Cut(0x66000000, 0x26FFFFFF, 3f));
        BrevoMobileUi.liftOnFocus(e, phoneBody);
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
        lp.bottomMargin = BrevoMobileUi.u(4);
        e.setLayoutParams(lp);
        return e;
    }

    private TextView note(String s, int color) {
        TextView t = BrevoMobileUi.text(c(), s, 4.8f, color, BrevoMobileUi.medium());
        t.setLineSpacing(0, 1.2f);
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
        lp.topMargin = BrevoMobileUi.u(3);
        t.setLayoutParams(lp);
        return t;
    }

    private void card(String label, String value, int color) {
        LinearLayout b = BrevoMobileUi.box(c());
        b.addView(BrevoMobileUi.label(c(), label));
        b.addView(BrevoMobileUi.text(c(), value, 10f, color, BrevoMobileUi.tech()));
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
        lp.bottomMargin = BrevoMobileUi.u(4);
        screen.addView(b, lp);
    }

    // ------------------------------------------------------------------ apps

    private void appBank() {
        app = "bank";
        shownCash = BrevoMobileData.cash;
        shownBank = BrevoMobileData.bank;
        screen.removeAllViews();
        header("Bank");
        card("Cash", BrevoMobileUi.money(BrevoMobileData.cash), BrevoMobileUi.OK);
        card("Bank account", BrevoMobileData.hasStats ? BrevoMobileUi.money(BrevoMobileData.bank) : "\u2014", BrevoMobileUi.INK);
        card("Euro", BrevoMobileData.hasStats ? BrevoMobileUi.num(BrevoMobileData.euro) : "\u2014", BrevoMobileUi.GOLD);
        screen.addView(BrevoMobileUi.label(c(), "ATM services"));
        TextView atmNote = note("Find an ATM with GPS, then use its existing server menu for cash withdrawal and account services.", BrevoMobileUi.MUTED);
        screen.addView(atmNote);
        TextView gps = BrevoMobileUi.button(c(), "Find an ATM", 1, v -> {
            close();
            BrevoMobileUi.send(act, "/gps");
        });
        screen.addView(gps, BrevoMobileUi.lp(-1, -2));
        TextView atm = BrevoMobileUi.button(c(), "Use ATM here", 0, v -> {
            close();
            BrevoMobileUi.send(act, "/atm");
        });
        screen.addView(atm, BrevoMobileUi.lp(-1, -2));
        TextView l = BrevoMobileUi.label(c(), "Give cash to a player near you");
        screen.addView(l);
        BrevoMobileUi.margins(l, 0, 4, 0, 3);
        EditText id = input("Player ID", true);
        EditText sum = input("Amount ($)", true);
        screen.addView(id);
        screen.addView(sum);
        TextView msg = note("", 0xFFFF8AA0);
        screen.addView(BrevoMobileUi.button(c(), "Give", 0, v -> {
            int pid = BrevoMobileUi.parse(id.getText().toString(), -1), s = BrevoMobileUi.parse(sum.getText().toString(), 0);
            if (pid < 0 || s <= 0) { msg.setText("Write the player ID and the amount."); return; }
            if (s > BrevoMobileData.cash) { msg.setText("You only have " + BrevoMobileUi.money(BrevoMobileData.cash) + " in cash."); return; }
            hideKeyboard();
            BrevoMobileUi.send(act, "/pay " + pid + " " + s);
            msg.setTextColor(BrevoMobileUi.OK);
            msg.setText("Request sent. The server will confirm whether the transfer succeeds.");
            sum.setText("");
        }), BrevoMobileUi.lp(-1, -2));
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
        TextView msg = note("Needs a phone and money on its balance.", BrevoMobileUi.MUTED);
        screen.addView(BrevoMobileUi.button(c(), "Send", 0, v -> {
            int pid = BrevoMobileUi.parse(id.getText().toString(), -1);
            String t = text.getText().toString().trim();
            if (pid < 0 || t.isEmpty()) { msg.setTextColor(0xFFFF8AA0); msg.setText("Write the player ID and a message."); return; }
            hideKeyboard();
            BrevoMobileUi.send(act, "/sms " + pid + " " + t);
            text.setText("");
            msg.setTextColor(BrevoMobileUi.OK);
            msg.setText("Message sent.");
        }), BrevoMobileUi.lp(-1, -2));
        screen.addView(msg);
    }

    private void appCar() {
        app = "car";
        screen.removeAllViews();
        header("My car");
        String[][] b = {{"Engine on / off", "/en"}, {"Lights", "/light"}, {"Lock / unlock", "/lock"}, {"My cars", "/car"}};
        for (String[] x : b) {
            TextView t = BrevoMobileUi.button(c(), x[0], 1, v -> { close(); BrevoMobileUi.send(act, x[1]); });
            LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
            lp.bottomMargin = BrevoMobileUi.u(4);
            screen.addView(t, lp);
        }
        screen.addView(note("Engine and lights work when you sit in the driver seat.", BrevoMobileUi.MUTED));
    }

    // ------------------------------------------------------------------ Admin Team (admins only)

    private void appAdmin() {
        app = "admin";
        int y = 0;
        View sv = (View) screen.getParent();
        if (sv instanceof ScrollView) y = sv.getScrollY();
        screen.removeAllViews();
        header("Admin Team");
        if (BrevoMobileData.adminLevel < 1) {
            screen.addView(note("Only for the admin team.", BrevoMobileUi.MUTED));
            return;
        }
        String[] h = BrevoMobileData.adminHead;
        int lvl = h != null ? BrevoMobileUi.parse(BrevoMobileUi.at(h, 1), BrevoMobileData.adminLevel) : BrevoMobileData.adminLevel;
        boolean logged = h != null ? "1".equals(BrevoMobileUi.at(h, 2)) : BrevoMobileData.adminLogged;
        int open = h != null ? BrevoMobileUi.parse(BrevoMobileUi.at(h, 3), 0) : 0;

        LinearLayout me = BrevoMobileUi.box(c());
        me.addView(BrevoMobileUi.label(c(), "Your level"));
        me.addView(BrevoMobileUi.text(c(), lvl + " \u00B7 " + BrevoMobileAdminData.levelName(lvl), 7.6f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
        TextView st = BrevoMobileUi.text(c(), logged ? "\u25CF On duty (logged in)" : "\u25CF Not logged in: tap Admin login", 5f, logged ? BrevoMobileUi.OK : 0xFFFF8AA0, BrevoMobileUi.semi());
        me.addView(st);
        LinearLayout.LayoutParams ml = BrevoMobileUi.lp(-1, -2);
        ml.bottomMargin = BrevoMobileUi.u(4);
        screen.addView(me, ml);

        LinearLayout r1 = BrevoMobileUi.row(c());
        TextView b1 = BrevoMobileUi.button(c(), logged ? "Admin zone" : "Admin login", 0, v -> { close(); BrevoMobileUi.send(act, logged ? "/az" : "/alogin"); });
        r1.addView(b1, BrevoMobileUi.lpw(1));
        TextView b2 = BrevoMobileUi.button(c(), "Reports (" + open + ")", 1, v -> { close(); BrevoMobileUi.send(act, "/reports"); });
        r1.addView(b2, BrevoMobileUi.lpw(1));
        BrevoMobileUi.margins(b2, 3, 0, 0, 0);
        screen.addView(r1, BrevoMobileUi.lp(-1, -2));
        LinearLayout r2 = BrevoMobileUi.row(c());
        TextView b3 = BrevoMobileUi.button(c(), "Admin chat", 1, v -> { close(); BrevoMobileUi.send(act, "/admins"); });
        r2.addView(b3, BrevoMobileUi.lpw(1));
        TextView b4 = BrevoMobileUi.button(c(), "All commands", 1, v -> { close(); BrevoMobileUi.send(act, "/ahelp"); });
        r2.addView(b4, BrevoMobileUi.lpw(1));
        BrevoMobileUi.margins(b4, 3, 0, 0, 0);
        screen.addView(r2, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(r2, 0, 3, 0, 4);

        // online admins (live, every 10 s)
        LinearLayout on = BrevoMobileUi.box(c());
        on.addView(BrevoMobileUi.label(c(), "Admins online \u00B7 " + BrevoMobileData.admins.size()));
        if (BrevoMobileData.admins.isEmpty()) on.addView(note(h == null ? "Loading..." : "Nobody", BrevoMobileUi.DIM));
        for (String[] a : BrevoMobileData.admins) {
            boolean duty = "1".equals(BrevoMobileUi.at(a, 4));
            boolean az = "1".equals(BrevoMobileUi.at(a, 5));
            LinearLayout r = BrevoMobileUi.row(c());
            r.setPadding(0, BrevoMobileUi.u(2), 0, BrevoMobileUi.u(2));
            android.text.SpannableString sp = new android.text.SpannableString("\u25CF " + BrevoMobileUi.at(a, 1) + " [" + BrevoMobileUi.at(a, 2) + "]");
            sp.setSpan(new android.text.style.ForegroundColorSpan(duty ? BrevoMobileUi.OK : BrevoMobileUi.DIM), 0, 1, 0);
            TextView n = BrevoMobileUi.text(c(), "", 5f, BrevoMobileUi.INK, BrevoMobileUi.semi());
            n.setText(sp);
            n.setSingleLine(true);
            r.addView(n, BrevoMobileUi.lpw(1));
            r.addView(BrevoMobileUi.text(c(), "L" + BrevoMobileUi.at(a, 3) + (az ? " \u00B7 AZ" : ""), 4.8f, BrevoMobileUi.MUTED, BrevoMobileUi.tech()));
            on.addView(r, BrevoMobileUi.lp(-1, -2));
        }
        LinearLayout.LayoutParams ol = BrevoMobileUi.lp(-1, -2);
        ol.bottomMargin = BrevoMobileUi.u(4);
        screen.addView(on, ol);

        // levels
        LinearLayout lv = BrevoMobileUi.box(c());
        lv.addView(BrevoMobileUi.label(c(), "Admin levels"));
        for (int i = 0; i < BrevoMobileAdminData.LEVELS.length; i++) {
            boolean mine = i + 1 == lvl;
            TextView t = BrevoMobileUi.text(c(), (i + 1) + ". " + BrevoMobileAdminData.LEVELS[i] + (mine ? "  \u2190 you" : ""), 5f, mine ? BrevoMobileUi.RED : BrevoMobileUi.INK, mine ? BrevoMobileUi.bold() : BrevoMobileUi.medium());
            t.setPadding(0, BrevoMobileUi.u(1.2f), 0, BrevoMobileUi.u(1.2f));
            lv.addView(t);
        }
        screen.addView(lv, ol);

        // commands by level
        LinearLayout cm = BrevoMobileUi.box(c());
        cm.addView(BrevoMobileUi.label(c(), "Commands by level"));
        for (String[] row : BrevoMobileAdminData.COMMANDS) {
            int need = BrevoMobileUi.parse(row[0], 1);
            boolean has = lvl >= need;
            TextView t1 = BrevoMobileUi.text(c(), "Level " + need + (has ? "  \u2713" : "  \u00B7 locked"), 5.2f, has ? BrevoMobileUi.OK : BrevoMobileUi.DIM, BrevoMobileUi.bold());
            cm.addView(t1);
            BrevoMobileUi.margins(t1, 0, 4, 0, 1);
            TextView t2 = BrevoMobileUi.text(c(), row[1], 4.8f, has ? BrevoMobileUi.INK : BrevoMobileUi.DIM, BrevoMobileUi.tech());
            t2.setLineSpacing(0, 1.2f);
            cm.addView(t2);
        }
        screen.addView(cm, ol);

        // rules
        LinearLayout ru = BrevoMobileUi.box(c());
        ru.addView(BrevoMobileUi.label(c(), "Admin rules"));
        for (String[] r : BrevoMobileAdminData.RULES) {
            TextView t1 = BrevoMobileUi.text(c(), r[0], 5.4f, BrevoMobileUi.INK, BrevoMobileUi.bold());
            ru.addView(t1);
            BrevoMobileUi.margins(t1, 0, 4, 0, 1);
            TextView t2 = BrevoMobileUi.text(c(), r[1], 4.8f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
            t2.setLineSpacing(0, 1.2f);
            ru.addView(t2);
        }
        screen.addView(ru, BrevoMobileUi.lp(-1, -2));

        final int keepY = y;
        if (sv instanceof ScrollView) sv.post(() -> ((ScrollView) sv).scrollTo(0, keepY));
    }

    // ------------------------------------------------------------------ Property (business / house / apartment)

    private static final String[] CLASS_NAMES = {"Low", "Medium", "High"};

    private void kv(LinearLayout box, String k, String v, int color) {
        LinearLayout r = BrevoMobileUi.row(c());
        r.setPadding(0, BrevoMobileUi.u(1.2f), 0, BrevoMobileUi.u(1.2f));
        r.addView(BrevoMobileUi.text(c(), k, 5f, BrevoMobileUi.MUTED, BrevoMobileUi.medium()), BrevoMobileUi.lpw(1));
        r.addView(BrevoMobileUi.text(c(), v, 5.2f, color, BrevoMobileUi.bold()));
        box.addView(r, BrevoMobileUi.lp(-1, -2));
    }

    private LinearLayout pair(TextView a, TextView b) {
        LinearLayout r = BrevoMobileUi.row(c());
        r.addView(a, BrevoMobileUi.lpw(1));
        if (b != null) {
            r.addView(b, BrevoMobileUi.lpw(1));
            BrevoMobileUi.margins(b, 3, 0, 0, 0);
        }
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
        lp.topMargin = BrevoMobileUi.u(3);
        r.setLayoutParams(lp);
        return r;
    }

    /** server dialog actions: close the phone so the dialog is on top */
    private View.OnClickListener dlg(String cmd) {
        return v -> { close(); BrevoMobileUi.send(act, cmd); };
    }

    private View.OnClickListener now(String cmd) {
        return v -> {
            BrevoMobileUi.send(act, cmd);
            handler.postDelayed(() -> { if (inst == this && "property".equals(app)) BrevoMobileUi.send(act, "/brevomobileprop data"); }, 700);
        };
    }

    private void appProperty() {
        app = "property";
        int y = 0;
        View sv = (View) screen.getParent();
        if (sv instanceof ScrollView) y = sv.getScrollY();
        screen.removeAllViews();
        header("Property");
        LinearLayout.LayoutParams bl = BrevoMobileUi.lp(-1, -2);
        bl.bottomMargin = BrevoMobileUi.u(4);
        if (!BrevoMobileData.hasProp) { screen.addView(note("Loading...", BrevoMobileUi.DIM)); return; }

        String[] m = BrevoMobileData.propMoney;
        if (m != null) {
            TextView mt = BrevoMobileUi.text(c(), "Cash " + BrevoMobileUi.money(BrevoMobileUi.parse(BrevoMobileUi.at(m, 1), 0)) + "   \u00B7   Bank " + BrevoMobileUi.money(BrevoMobileUi.parse(BrevoMobileUi.at(m, 2), 0)), 5f, BrevoMobileUi.MUTED, BrevoMobileUi.semi());
            screen.addView(mt);
            BrevoMobileUi.margins(mt, 0, 0, 0, 4);
        }

        // ---------------- business
        String[] b = BrevoMobileData.propBiz;
        LinearLayout bz = BrevoMobileUi.box(c());
        bz.addView(BrevoMobileUi.label(c(), "Business"));
        if (b == null) {
            bz.addView(note("You don't own a business.\nFind a door with \"Business for sale\" and tap Buy (or /buybiz). Price is paid from bank + cash.", BrevoMobileUi.MUTED));
        } else {
            boolean locked = "1".equals(BrevoMobileUi.at(b, 9));
            boolean gas = "1".equals(BrevoMobileUi.at(b, 15));
            int prod = BrevoMobileUi.parse(BrevoMobileUi.at(b, 5), 0), max = Math.max(1, BrevoMobileUi.parse(BrevoMobileUi.at(b, 6), 20000));
            int order = BrevoMobileUi.parse(BrevoMobileUi.at(b, 10), 0), left = BrevoMobileUi.parse(BrevoMobileUi.at(b, 11), 0);
            bz.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(b, 2), 7.4f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
            bz.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(b, 3) + "  \u00B7  #" + BrevoMobileUi.at(b, 1) + "  \u00B7  " + (locked ? "\u25CF Closed" : "\u25CF Open"), 5f, locked ? 0xFFFF8AA0 : BrevoMobileUi.OK, BrevoMobileUi.semi()));
            kv(bz, "Business balance", BrevoMobileUi.money(BrevoMobileUi.parse(BrevoMobileUi.at(b, 4), 0)), BrevoMobileUi.OK);
            kv(bz, "Earned this hour", BrevoMobileUi.money(BrevoMobileUi.parse(BrevoMobileUi.at(b, 14), 0)), BrevoMobileUi.INK);
            kv(bz, gas ? "Fuel in stock" : "Products in stock", BrevoMobileUi.num(prod) + " / " + BrevoMobileUi.num(max), prod < 50 ? 0xFFFF8AA0 : BrevoMobileUi.INK);
            kv(bz, gas ? "Price per litre" : "Item price", gas ? BrevoMobileUi.money(BrevoMobileUi.parse(BrevoMobileUi.at(b, 7), 0) / 3) : BrevoMobileUi.at(b, 7) + " %", BrevoMobileUi.INK);
            if (!gas) kv(bz, "Entry fee", BrevoMobileUi.money(BrevoMobileUi.parse(BrevoMobileUi.at(b, 8), 0)), BrevoMobileUi.INK);
            kv(bz, "Rent paid for", BrevoMobileUi.at(b, 13) + " days", BrevoMobileUi.INK);
            kv(bz, "Current order", order > 0 ? (BrevoMobileUi.num(order) + " \u00B7 arrives in " + (left / 60) + ":" + String.format(java.util.Locale.US, "%02d", left % 60)) : "No order", order > 0 ? BrevoMobileUi.GOLD : BrevoMobileUi.DIM);

            bz.addView(pair(BrevoMobileUi.button(c(), locked ? "Open business" : "Close business", locked ? 2 : 1, now("/brevomobileprop open")),
                    BrevoMobileUi.button(c(), "Order products", 0, dlg("/brevomobileprop order"))));
            if (order == 0) {
                bz.addView(pair(BrevoMobileUi.button(c(), "+500  (" + BrevoMobileUi.money(500 * 4) + ")", 1, now("/brevomobileprop order 500")),
                        BrevoMobileUi.button(c(), "+2000  (" + BrevoMobileUi.money(2000 * 4) + ")", 1, now("/brevomobileprop order 2000"))));
            }
            bz.addView(pair(BrevoMobileUi.button(c(), "Withdraw", 1, dlg("/brevomobileprop withdraw")),
                    BrevoMobileUi.button(c(), "Deposit", 1, dlg("/brevomobileprop deposit"))));
            bz.addView(pair(BrevoMobileUi.button(c(), gas ? "Fuel price" : "Item price %", 1, dlg("/brevomobileprop price")),
                    gas ? null : BrevoMobileUi.button(c(), "Entry fee", 1, dlg("/brevomobileprop entry"))));
            bz.addView(pair(BrevoMobileUi.button(c(), "Advertise", 1, dlg("/brevomobileprop ad")),
                    BrevoMobileUi.button(c(), "Sell to state", 3, dlg("/brevomobileprop sell"))));
            bz.addView(note("Sell to state: half the buy price + business balance go to your bank.", BrevoMobileUi.DIM));
        }
        screen.addView(bz, bl);

        // ---------------- house
        String[] h = BrevoMobileData.propHouse;
        LinearLayout hs = BrevoMobileUi.box(c());
        hs.addView(BrevoMobileUi.label(c(), "House"));
        if (h == null) {
            hs.addView(note("You don't own a house. Buy one at its door.", BrevoMobileUi.MUTED));
        } else {
            int tier = Math.max(0, Math.min(2, BrevoMobileUi.parse(BrevoMobileUi.at(h, 2), 0)));
            int cost = BrevoMobileUi.parse(BrevoMobileUi.at(h, 4), 0);
            hs.addView(BrevoMobileUi.text(c(), "House #" + BrevoMobileUi.at(h, 1) + "  \u00B7  " + CLASS_NAMES[tier], 7f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
            kv(hs, "Value", BrevoMobileUi.money(BrevoMobileUi.parse(BrevoMobileUi.at(h, 3), 0)), BrevoMobileUi.INK);
            kv(hs, "Door", "1".equals(BrevoMobileUi.at(h, 5)) ? "Locked" : "Open", BrevoMobileUi.INK);
            kv(hs, "House account", BrevoMobileUi.money(BrevoMobileUi.parse(BrevoMobileUi.at(h, 6), 0)), BrevoMobileUi.INK);
            if (tier < 2) hs.addView(pair(BrevoMobileUi.button(c(), "Upgrade to " + CLASS_NAMES[tier + 1] + "  \u00B7  " + BrevoMobileUi.money(cost), 0, dlg("/brevomobileprop houseup")), null));
            else hs.addView(note("Highest class.", BrevoMobileUi.OK));
        }
        screen.addView(hs, bl);

        // ---------------- apartment
        String[] a = BrevoMobileData.propApt;
        LinearLayout ap = BrevoMobileUi.box(c());
        ap.addView(BrevoMobileUi.label(c(), "Apartment"));
        if (a == null) {
            ap.addView(note("You don't own an apartment. Buy one at an apartment door.", BrevoMobileUi.MUTED));
        } else {
            int tier = Math.max(1, Math.min(3, BrevoMobileUi.parse(BrevoMobileUi.at(a, 2), 1))) - 1;
            int cost = BrevoMobileUi.parse(BrevoMobileUi.at(a, 3), 0);
            ap.addView(BrevoMobileUi.text(c(), "Apartment #" + BrevoMobileUi.at(a, 1) + "  \u00B7  " + CLASS_NAMES[tier], 7f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
            kv(ap, "Door", "1".equals(BrevoMobileUi.at(a, 4)) ? "Locked" : "Open", BrevoMobileUi.INK);
            if (tier < 2) ap.addView(pair(BrevoMobileUi.button(c(), "Upgrade to " + CLASS_NAMES[tier + 1] + "  \u00B7  " + BrevoMobileUi.money(cost), 0, dlg("/brevomobileprop aptup")), null));
            else ap.addView(note("Highest class.", BrevoMobileUi.OK));
        }
        screen.addView(ap, BrevoMobileUi.lp(-1, -2));

        final int keepY = y;
        if (sv instanceof ScrollView) sv.post(() -> ((ScrollView) sv).scrollTo(0, keepY));
    }

    // ------------------------------------------------------------------ Auction (BrevoMobile Auction)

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
        LinearLayout.LayoutParams bl = BrevoMobileUi.lp(-1, -2);
        bl.bottomMargin = BrevoMobileUi.u(4);
        TextView bank = BrevoMobileUi.text(c(), "Bank " + BrevoMobileUi.money(BrevoMobileData.aucBank) + "  \u00B7  bids are held from the bank", 5f, BrevoMobileUi.MUTED, BrevoMobileUi.semi());
        screen.addView(bank);
        BrevoMobileUi.margins(bank, 0, 0, 0, 4);

        // kind tabs
        String[] kinds = {"Houses", "Apartments", "Business", "My bids"};
        LinearLayout tabs = BrevoMobileUi.row(c());
        for (int k = 0; k < kinds.length; k++) {
            final int kind = (k == 3) ? 0 : k + 1;
            int n = 0;
            for (String[] l : BrevoMobileData.aucLots) {
                if (kind == 0 ? "1".equals(BrevoMobileUi.at(l, 8)) : BrevoMobileUi.parse(BrevoMobileUi.at(l, 2), 0) == kind) n++;
            }
            boolean sel = aucKind == kind;
            TextView t = BrevoMobileUi.text(c(), kinds[k] + " " + n, 4.8f, sel ? 0xFF0B0B10 : BrevoMobileUi.INK, BrevoMobileUi.bold());
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, BrevoMobileUi.u(3), 0, BrevoMobileUi.u(3));
            t.setBackground(new BrevoMobileUi.Cut(sel ? BrevoMobileUi.GOLD : 0x14FFFFFF, 0, 3f));
            t.setClickable(true);
            t.setOnClickListener(v -> { aucKind = kind; aucOpen = -1; appAuction(); });
            LinearLayout.LayoutParams tl = BrevoMobileUi.lpw(1);
            tl.rightMargin = BrevoMobileUi.u(2);
            tabs.addView(t, tl);
        }
        screen.addView(tabs, bl);

        int shown = 0;
        for (String[] l : BrevoMobileData.aucLots) {
            int kind = BrevoMobileUi.parse(BrevoMobileUi.at(l, 2), 0);
            boolean mine = "1".equals(BrevoMobileUi.at(l, 8));
            if (aucKind == 0 ? !mine : kind != aucKind) continue;
            shown++;
            final int slot = BrevoMobileUi.parse(BrevoMobileUi.at(l, 1), -1);
            int bid = BrevoMobileUi.parse(BrevoMobileUi.at(l, 4), 0), left = BrevoMobileUi.parse(BrevoMobileUi.at(l, 6), 0), minb = BrevoMobileUi.parse(BrevoMobileUi.at(l, 7), 0);
            LinearLayout b = BrevoMobileUi.box(c());
            LinearLayout top = BrevoMobileUi.row(c());
            top.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(l, 3), 6.2f, BrevoMobileUi.INK, BrevoMobileUi.bold()), BrevoMobileUi.lpw(1));
            top.addView(BrevoMobileUi.text(c(), timeLeft(left), 5.2f, left < 300 ? BrevoMobileUi.RED : BrevoMobileUi.GOLD, BrevoMobileUi.tech()));
            b.addView(top, BrevoMobileUi.lp(-1, -2));
            kv(b, "Current bid", BrevoMobileUi.money(bid), BrevoMobileUi.OK);
            kv(b, "Leader", mine ? "You" : BrevoMobileUi.at(l, 5), mine ? BrevoMobileUi.OK : BrevoMobileUi.INK);
            kv(b, "Next bid from", BrevoMobileUi.money(minb), BrevoMobileUi.INK);
            if (aucOpen == slot) {
                EditText amt = input("Your bid ($)", true);
                amt.setText(String.valueOf(minb));
                b.addView(amt);
                TextView msg = note("", 0xFFFF8AA0);
                b.addView(pair(BrevoMobileUi.button(c(), "Place bid", 0, v -> {
                    int a = BrevoMobileUi.parse(amt.getText().toString(), 0);
                    if (a < minb) { msg.setText("Minimum is " + BrevoMobileUi.money(minb)); return; }
                    if (a > BrevoMobileData.aucBank) { msg.setText("Not enough money in the bank."); return; }
                    hideKeyboard();
                    BrevoMobileUi.send(act, "/brevomobileauc " + slot + " " + a);
                    aucOpen = -1;
                }), BrevoMobileUi.button(c(), "+5%", 1, v -> amt.setText(String.valueOf(Math.max(minb, (int) (BrevoMobileUi.parse(amt.getText().toString(), minb) * 1.05f)))))));
                b.addView(msg);
            } else if (!mine) {
                b.addView(pair(BrevoMobileUi.button(c(), "Bid", 1, v -> { aucOpen = slot; appAuction(); }), null));
            }
            screen.addView(b, bl);
        }
        if (shown == 0) screen.addView(note(aucKind == 0 ? "You are not leading any auction." : "No lots right now. New lots come every hour from state property.", BrevoMobileUi.DIM));
        screen.addView(note("Outbid? Your money comes back to the bank at once. A bid in the last 2 minutes adds 2 minutes. One property of each type per player.", BrevoMobileUi.DIM));

        final int keepY = y;
        if (sv instanceof ScrollView) sv.post(() -> ((ScrollView) sv).scrollTo(0, keepY));
    }

    // ------------------------------------------------------------------ Leader (faction leaders only)

    private void refreshLeaderSoon() {
        handler.postDelayed(() -> { if (inst == this && "leader".equals(app)) BrevoMobileUi.send(act, "/emorg"); }, 900);
    }

    private TextView mini(String s, View.OnClickListener l) {
        TextView t = BrevoMobileUi.text(c(), s, 6f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        t.setGravity(Gravity.CENTER);
        t.setBackground(new BrevoMobileUi.Cut(0x1AFFFFFF, 0, 2f));
        t.setClickable(true);
        t.setOnClickListener(l);
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(BrevoMobileUi.u(13), BrevoMobileUi.u(13));
        lp.leftMargin = BrevoMobileUi.u(2);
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
        if (!BrevoMobileData.leader) { screen.addView(note("Only for faction leaders.", BrevoMobileUi.MUTED)); return; }
        String[] h = BrevoMobileData.orgHead;
        String[] li = BrevoMobileData.leadInfo;
        int maxRank = li != null ? BrevoMobileUi.parse(BrevoMobileUi.at(li, 2), 9) : 9;

        LinearLayout top = BrevoMobileUi.box(c());
        top.addView(BrevoMobileUi.label(c(), "Your faction"));
        top.addView(BrevoMobileUi.text(c(), h != null ? BrevoMobileUi.at(h, 1) : (BrevoMobileData.org.isEmpty() ? "Loading..." : BrevoMobileData.org), 7.4f, BrevoMobileUi.INK, BrevoMobileUi.bold()));
        if (h != null) top.addView(BrevoMobileUi.text(c(), "Online " + BrevoMobileUi.at(h, 5) + " / " + BrevoMobileUi.at(h, 6) + "  \u00B7  you: " + BrevoMobileUi.at(h, 2), 5f, BrevoMobileUi.MUTED, BrevoMobileUi.semi()));
        LinearLayout.LayoutParams bl = BrevoMobileUi.lp(-1, -2);
        bl.bottomMargin = BrevoMobileUi.u(4);
        screen.addView(top, bl);

        // announcement
        LinearLayout an = BrevoMobileUi.box(c());
        an.addView(BrevoMobileUi.label(c(), "Announcement to all members"));
        EditText at = input("Text (max 100)", false);
        an.addView(at);
        TextView am = note("", BrevoMobileUi.OK);
        an.addView(BrevoMobileUi.button(c(), "Send", 0, v -> {
            String t = at.getText().toString().trim().replace("|", " ");
            if (t.isEmpty()) { at.requestFocus(); return; }
            if (t.length() > 100) t = t.substring(0, 100);
            hideKeyboard();
            BrevoMobileUi.send(act, "/brevomobilelead ann " + t);
            at.setText("");
            am.setText("Sent to the members who are online.");
        }), BrevoMobileUi.lp(-1, -2));
        an.addView(am);
        screen.addView(an, bl);

        // invite
        LinearLayout iv = BrevoMobileUi.box(c());
        iv.addView(BrevoMobileUi.label(c(), "Invite a player (near you)"));
        EditText iid = input("Player ID", true);
        iv.addView(iid);
        iv.addView(BrevoMobileUi.button(c(), "Invite", 0, v -> {
            int pid = BrevoMobileUi.parse(iid.getText().toString(), -1);
            if (pid < 0) { iid.requestFocus(); return; }
            hideKeyboard();
            BrevoMobileUi.send(act, "/invite " + pid);
            iid.setText("");
            refreshLeaderSoon();
        }), BrevoMobileUi.lp(-1, -2));
        screen.addView(iv, bl);

        // members: online and offline, rank + / - and remove
        LinearLayout mm = BrevoMobileUi.box(c());
        mm.addView(BrevoMobileUi.label(c(), "Members \u00B7 " + BrevoMobileData.orgMembers.size()));
        if (BrevoMobileData.orgMembers.isEmpty()) mm.addView(note(h == null ? "Loading..." : "Nobody", BrevoMobileUi.DIM));
        for (String[] m : BrevoMobileData.orgMembers) {
            String name = BrevoMobileUi.at(m, 1);
            int rank = BrevoMobileUi.parse(BrevoMobileUi.at(m, 3), 1);
            int pid = BrevoMobileUi.parse(BrevoMobileUi.at(m, 6), -1);
            boolean online = pid >= 0;
            boolean me = name.equalsIgnoreCase(BrevoMobileData.name);
            LinearLayout r = BrevoMobileUi.row(c());
            r.setPadding(0, BrevoMobileUi.u(2.5f), 0, BrevoMobileUi.u(2.5f));
            LinearLayout info = BrevoMobileUi.col(c());
            android.text.SpannableString sp = new android.text.SpannableString("\u25CF " + name);
            sp.setSpan(new android.text.style.ForegroundColorSpan(online ? BrevoMobileUi.OK : BrevoMobileUi.DIM), 0, 1, 0);
            TextView n = BrevoMobileUi.text(c(), "", 5.2f, BrevoMobileUi.INK, BrevoMobileUi.semi());
            n.setText(sp);
            n.setSingleLine(true);
            info.addView(n);
            info.addView(BrevoMobileUi.text(c(), rank + " \u00B7 " + BrevoMobileUi.at(m, 2) + "  \u00B7  " + (online ? "online" : BrevoMobileUi.at(m, 7)) + "  \u00B7  warns " + BrevoMobileUi.at(m, 5) + "/3", 4.4f, BrevoMobileUi.MUTED, BrevoMobileUi.medium()));
            r.addView(info, BrevoMobileUi.lpw(1));
            if (!me) {
                r.addView(mini("+", v -> {
                    if (rank >= maxRank) return;
                    BrevoMobileUi.send(act, online ? "/rang " + pid + " " + (rank + 1) : "/brevomobilelead offrank " + name + " " + (rank + 1));
                    refreshLeaderSoon();
                }));
                r.addView(mini("\u2212", v -> {
                    if (rank <= 1) return;
                    BrevoMobileUi.send(act, online ? "/rang " + pid + " " + (rank - 1) : "/brevomobilelead offrank " + name + " " + (rank - 1));
                    refreshLeaderSoon();
                }));
                final TextView[] k = new TextView[1];
                k[0] = mini("\u2715", v -> {
                    if ("?".contentEquals(k[0].getText())) {
                        BrevoMobileUi.send(act, online ? "/uninvite " + pid + " Removed by the leader" : "/brevomobilelead offkick " + name);
                        refreshLeaderSoon();
                    } else {
                        k[0].setText("?");
                        k[0].setTextColor(0xFFFF8AA0);
                        handler.postDelayed(() -> { k[0].setText("\u2715"); k[0].setTextColor(BrevoMobileUi.INK); }, 3000);
                    }
                });
                r.addView(k[0]);
            }
            mm.addView(r, BrevoMobileUi.lp(-1, -2));
        }
        screen.addView(mm, bl);

        // ranks and rights
        LinearLayout rk = BrevoMobileUi.box(c());
        rk.addView(BrevoMobileUi.label(c(), "Ranks"));
        if (BrevoMobileData.leadRanks.isEmpty()) rk.addView(note("Loading...", BrevoMobileUi.DIM));
        for (String[] r : BrevoMobileData.leadRanks) rk.addView(BrevoMobileUi.text(c(), BrevoMobileUi.at(r, 1) + ". " + BrevoMobileUi.at(r, 2), 5f, BrevoMobileUi.INK, BrevoMobileUi.medium()));
        if (li != null) {
            TextView rr = BrevoMobileUi.text(c(), "Hire from rank " + BrevoMobileUi.at(li, 3) + " \u00B7 fire from " + BrevoMobileUi.at(li, 4) + " \u00B7 promote from " + BrevoMobileUi.at(li, 5) + " \u00B7 warns from " + BrevoMobileUi.at(li, 6), 4.6f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
            rr.setLineSpacing(0, 1.2f);
            rk.addView(rr);
            BrevoMobileUi.margins(rr, 0, 4, 0, 0);
        }
        screen.addView(rk, bl);

        // ---------------- rights per rank (tap a chip to switch it, applies at once)
        LinearLayout rg = BrevoMobileUi.box(c());
        rg.addView(BrevoMobileUi.label(c(), "Rights per rank"));
        rg.addView(note("Green = allowed. Tap to switch. The members get it at once.", BrevoMobileUi.DIM));
        String[] shortNames = {"INV", "KICK", "RANK", "WARN", "WH", "OFF", "ANN", "CAR"};
        if (BrevoMobileData.leadRights.isEmpty()) rg.addView(note("Loading...", BrevoMobileUi.DIM));
        for (int[] pr : BrevoMobileData.leadRights) {
            final int rank = pr[0], mask = pr[1];
            String rn = "";
            for (String[] r : BrevoMobileData.leadRanks) if (BrevoMobileUi.parse(BrevoMobileUi.at(r, 1), 0) == rank) rn = BrevoMobileUi.at(r, 2);
            TextView t = BrevoMobileUi.text(c(), rank + ". " + rn, 5.2f, BrevoMobileUi.INK, BrevoMobileUi.bold());
            rg.addView(t);
            BrevoMobileUi.margins(t, 0, 4, 0, 1);
            LinearLayout chips = BrevoMobileUi.row(c());
            for (int b = 0; b < shortNames.length; b++) {
                final int bit = b;
                final boolean on = (mask & (1 << b)) != 0;
                TextView ch = BrevoMobileUi.text(c(), shortNames[b], 4.4f, on ? 0xFF0B0B10 : BrevoMobileUi.MUTED, BrevoMobileUi.bold());
                ch.setGravity(Gravity.CENTER);
                ch.setBackground(new BrevoMobileUi.Cut(on ? BrevoMobileUi.OK : 0x14FFFFFF, 0, 2f));
                ch.setPadding(0, BrevoMobileUi.u(2), 0, BrevoMobileUi.u(2));
                ch.setClickable(true);
                ch.setOnClickListener(v -> BrevoMobileUi.send(act, "/brevomobilelead right " + rank + " " + bit + " " + (on ? 0 : 1)));
                LinearLayout.LayoutParams cl = BrevoMobileUi.lpw(1);
                cl.rightMargin = BrevoMobileUi.u(1.5f);
                chips.addView(ch, cl);
            }
            rg.addView(chips, BrevoMobileUi.lp(-1, -2));
        }
        rg.addView(note("INV invite \u00B7 KICK \u00B7 RANK promote/demote \u00B7 WARN \u00B7 WH warehouse open/close \u00B7 OFF offline members \u00B7 ANN announcements \u00B7 CAR faction vehicles", BrevoMobileUi.DIM));
        screen.addView(rg, bl);

        // ---------------- warehouse
        LinearLayout wh = BrevoMobileUi.box(c());
        wh.addView(BrevoMobileUi.label(c(), "Warehouse"));
        wh.addView(BrevoMobileUi.button(c(), BrevoMobileData.whOpen ? "OPEN \u00B7 tap to close" : "CLOSED \u00B7 tap to open", BrevoMobileData.whOpen ? 2 : 3, v -> BrevoMobileUi.send(act, "/brevomobilelead wh")), BrevoMobileUi.lp(-1, -2));
        wh.addView(note("Closed: only ranks with the WH right can take weapons.", BrevoMobileUi.DIM));
        screen.addView(wh, bl);

        // ---------------- vehicles: minimum rank per model
        LinearLayout vh = BrevoMobileUi.box(c());
        vh.addView(BrevoMobileUi.label(c(), "Faction vehicles \u00B7 minimum rank"));
        if (BrevoMobileData.leadVeh.isEmpty()) vh.addView(note("No faction vehicles found.", BrevoMobileUi.DIM));
        for (int[] fv : BrevoMobileData.leadVeh) {
            final int model = fv[0], minr = fv[1];
            LinearLayout r = BrevoMobileUi.row(c());
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, BrevoMobileUi.u(1.5f), 0, BrevoMobileUi.u(1.5f));
            r.addView(BrevoMobileUi.text(c(), "Model " + model, 5.2f, BrevoMobileUi.INK, BrevoMobileUi.semi()), BrevoMobileUi.lpw(1));
            r.addView(BrevoMobileUi.text(c(), "rank " + minr + "+", 5f, BrevoMobileUi.GOLD, BrevoMobileUi.bold()));
            r.addView(mini("\u2212", v -> { if (minr > 1) BrevoMobileUi.send(act, "/brevomobilelead veh " + model + " " + (minr - 1)); }));
            r.addView(mini("+", v -> { if (minr < maxRank) BrevoMobileUi.send(act, "/brevomobilelead veh " + model + " " + (minr + 1)); }));
            vh.addView(r, BrevoMobileUi.lp(-1, -2));
        }
        screen.addView(vh, bl);

        // ---------------- rank names
        LinearLayout rn = BrevoMobileUi.box(c());
        rn.addView(BrevoMobileUi.label(c(), "Rename a rank (not the faction name)"));
        EditText rnum = input("Rank number (1-" + maxRank + ")", true);
        EditText rname = input("New rank name", false);
        rn.addView(rnum);
        rn.addView(rname);
        TextView rmsg = note("", BrevoMobileUi.OK);
        rn.addView(BrevoMobileUi.button(c(), "Save", 0, v -> {
            int r = BrevoMobileUi.parse(rnum.getText().toString(), 0);
            String n = rname.getText().toString().trim().replace("|", " ");
            if (r < 1 || r > maxRank) { rnum.requestFocus(); return; }
            if (n.isEmpty() || n.length() > 30) { rname.requestFocus(); return; }
            hideKeyboard();
            BrevoMobileUi.send(act, "/brevomobilelead rname " + r + " " + n);
            rname.setText("");
            rmsg.setText("Saved.");
        }), BrevoMobileUi.lp(-1, -2));
        rn.addView(rmsg);
        screen.addView(rn, bl);

        // more tools
        LinearLayout tl = BrevoMobileUi.box(c());
        tl.addView(BrevoMobileUi.label(c(), "Tools"));
        String[][] tools = {{"Offline members (leader panel)", "/lpanel"}, {"Find members on the map", "/find"}, {"All leaders online", "/leaders"}, {"War schedule", "/wars"}};
        for (String[] t : tools) {
            TextView b = BrevoMobileUi.button(c(), t[0], 1, v -> { close(); BrevoMobileUi.send(act, t[1]); });
            LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
            lp.topMargin = BrevoMobileUi.u(3);
            tl.addView(b, lp);
        }
        TextView rc = BrevoMobileUi.button(c(), "Use the RADIO chat channel", 1, v -> { BrevoMobileChat.setChannel(act, "RADIO"); close(); });
        LinearLayout.LayoutParams rl = BrevoMobileUi.lp(-1, -2);
        rl.topMargin = BrevoMobileUi.u(3);
        tl.addView(rc, rl);
        screen.addView(tl, BrevoMobileUi.lp(-1, -2));

        final int keepY = y;
        if (sv instanceof ScrollView) sv.post(() -> ((ScrollView) sv).scrollTo(0, keepY));
    }
}
