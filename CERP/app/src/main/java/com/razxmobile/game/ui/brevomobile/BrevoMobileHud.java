package com.razxmobile.game.ui.brevomobile;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseIntArray;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.razxmobile.game.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * The BrevoMobile HUD drawn over the game:
 *   top-right   status strip (server, online, clock, cash, bank, wanted) + R button
 *   right       job card + notification cards (only important ones)
 *   top-left    frame around the GTA radar, vitals lanes and weapon under it
 *   right       JUMP button (on foot)
 * All touches outside the buttons go straight to the game.
 */
public class BrevoMobileHud {

    /** Native game actions used by the HUD buttons. */
    public interface Natives {
        void jump();
        void voice(boolean on);
        boolean voiceReady();
        void chatToggle();
        void graphics(int level);
        void screenshot();
    }

    /** The HUD of the running game (for the settings tab). */
    public static BrevoMobileHud current;

    private final Activity act;
    private final FrameLayout root;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat clockFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SparseIntArray weaponIcons = new SparseIntArray();

    private LinearLayout strip;
    private TextView stOnline, stClock, stCash, stBank, stDelta;
    private final TextView[] wantedPips = new TextView[5];

    private RadarFrame radarFrame;
    private LinearLayout vitals;
    private Lane laneHp, laneAr, laneFd;
    private LinearLayout weaponRow;
    private ImageView weaponIcon;
    private TextView weaponAmmo;

    private LinearLayout jobCard;
    private TextView jobTitle, jobLine;
    private Lane jobBar;

    private LinearLayout tickets;
    private JumpButton jump;
    private Natives natives;
    private LinearLayout leftCol, tools;
    private MicButton mic;
    private ChatButton chatBtn;
    private boolean micOn, serverBank, graphicsDone;
    private Vignette vignette;
    private HitView hits;
    private android.media.ToneGenerator tone;
    private final Runnable micAutoOff = () -> setMic(false);

    private int lastCash = Integer.MIN_VALUE, lastWanted = 0, lastBank = Integer.MIN_VALUE;
    private int lastWeapon = Integer.MIN_VALUE;
    private boolean inCar, shown, foodSeen;
    private float rL, rT, rR, rB, rSW, rSH;
    private boolean hasRadar;

    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            if (stClock != null) stClock.setText(clockFmt.format(new Date()));
            handler.postDelayed(this, 60_000L - (System.currentTimeMillis() % 60_000L) + 50L);
        }
    };

    public BrevoMobileHud(Activity a, ViewGroup parent, Natives natives) {
        this.natives = natives;
        act = a;
        BrevoMobileUi.init(a);
        root = new FrameLayout(a);
        root.setClipChildren(false);
        parent.addView(root, new ViewGroup.LayoutParams(-1, -1));
        vignette = new Vignette(a);
        root.addView(vignette, new FrameLayout.LayoutParams(-1, -1));
        hits = new HitView(a);
        root.addView(hits, new FrameLayout.LayoutParams(-1, -1));
        buildStrip();
        buildRadar();
        buildRight(natives);
        applySettings();
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if ((r - l) != (or - ol) || (b - t) != (ob - ot)) placeRadar();
        });
        handler.post(clockTick);
        current = this;
    }

    public View getRoot() { return root; }

    // ================================================================== build

    private void buildStrip() {
        Context c = act;
        LinearLayout panel = BrevoMobileUi.col(c);
        panel.setGravity(Gravity.END);

        LinearLayout actions = BrevoMobileUi.row(c);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actions.setBackground(new BrevoMobileUi.Cut(0xD90B0B12, 0x44FFFFFF, 5f));
        actions.setPadding(BrevoMobileUi.u(3), BrevoMobileUi.u(2),
                BrevoMobileUi.u(3), BrevoMobileUi.u(2));
        addAction(actions, new HudIconButton(c, HudIconButton.GRID, false, "Player menu",
            v -> BrevoMobileMenu.open(act, "home")));
        addAction(actions, new HudIconButton(c, HudIconButton.BAG, false, "Inventory",
            v -> BrevoMobileMenu.open(act, "inventory")));
        addAction(actions, new HudIconButton(c, HudIconButton.MENU, true, "Quick menu",
            v -> BrevoMobileWheel.open(act)));
        addAction(actions, new HudIconButton(c, HudIconButton.SCREENSHOT, false, "Take screenshot",
            v -> { if (natives != null) natives.screenshot(); }));
        panel.addView(actions, BrevoMobileUi.lp(-2, BrevoMobileUi.u(34)));

        LinearLayout cash = BrevoMobileUi.col(c);
        cash.setGravity(Gravity.END);
        stCash = BrevoMobileUi.text(c, "$0", 14f, BrevoMobileUi.INK, BrevoMobileUi.techBlack());
        stCash.setGravity(Gravity.END);
        stDelta = BrevoMobileUi.text(c, "", 7f, BrevoMobileUi.OK, BrevoMobileUi.tech());
        stDelta.setGravity(Gravity.END);
        stDelta.setAlpha(0f);
        cash.addView(stCash);
        cash.addView(stDelta);
        BrevoMobileUi.margins(cash, 0, 3, 1, 2);
        panel.addView(cash, BrevoMobileUi.lp(-2, -2));

        strip = BrevoMobileUi.row(c);
        strip.setBackground(new BrevoMobileUi.Cut(0xD9000000, 0x22FFFFFF, 5f));
        strip.setPadding(BrevoMobileUi.u(4), BrevoMobileUi.u(3), BrevoMobileUi.u(8), BrevoMobileUi.u(3));

        TextView mark = BrevoMobileUi.text(c, "B", 7.5f, 0xFF0B0B10, BrevoMobileUi.techBlack());
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.RED, 0, 2.5f).gradient(BrevoMobileUi.RED, BrevoMobileUi.EMBER));
        strip.addView(mark, BrevoMobileUi.lp(BrevoMobileUi.u(12), BrevoMobileUi.u(12)));

        TextView srv = BrevoMobileUi.text(c, "BREVO MOBILE", 5.2f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        srv.setLetterSpacing(0.1f);
        strip.addView(srv);
        BrevoMobileUi.margins(srv, 4, 0, 6, 0);

        View dot = new View(c);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(BrevoMobileUi.OK);
        dot.setBackground(g);
        strip.addView(dot, BrevoMobileUi.lp(BrevoMobileUi.u(3.4f), BrevoMobileUi.u(3.4f)));
        stOnline = BrevoMobileUi.text(c, "\u2014", 5.6f, BrevoMobileUi.MUTED, BrevoMobileUi.tech());
        strip.addView(stOnline);
        BrevoMobileUi.margins(stOnline, 2.5f, 0, 0, 0);

        strip.addView(divider(c));
        stClock = BrevoMobileUi.text(c, "00:00", 6.4f, BrevoMobileUi.INK, BrevoMobileUi.tech());
        strip.addView(stClock);

        strip.addView(divider(c));
        TextView bl = BrevoMobileUi.text(c, "BANK ", 4.6f, BrevoMobileUi.MUTED, BrevoMobileUi.bold());
        strip.addView(bl);
        stBank = BrevoMobileUi.text(c, "\u2014", 6f, BrevoMobileUi.INK, BrevoMobileUi.tech());
        strip.addView(stBank);

        strip.addView(divider(c));
        for (int i = 0; i < 5; i++) {
            TextView p = BrevoMobileUi.text(c, "\u25C6", 5.2f, 0x33FFFFFF, BrevoMobileUi.tech());
            wantedPips[i] = p;
            strip.addView(p);
            BrevoMobileUi.margins(p, i == 0 ? 0 : 1.2f, 0, 0, 0);
        }

        panel.addView(strip, BrevoMobileUi.lp(-2, BrevoMobileUi.u(18)));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
        lp.topMargin = BrevoMobileUi.u(10);
        lp.rightMargin = BrevoMobileUi.u(8);
        root.addView(panel, lp);
    }

    private void addAction(LinearLayout actions, View action) {
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(BrevoMobileUi.u(30), BrevoMobileUi.u(30));
        lp.leftMargin = BrevoMobileUi.u(3);
        actions.addView(action, lp);
    }

    private View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(0x22FFFFFF);
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(Math.max(1, BrevoMobileUi.u(0.5f)), BrevoMobileUi.u(9));
        lp.leftMargin = BrevoMobileUi.u(6);
        lp.rightMargin = BrevoMobileUi.u(6);
        v.setLayoutParams(lp);
        return v;
    }

    private void buildRadar() {
        Context c = act;
        radarFrame = new RadarFrame(c);
        radarFrame.setVisibility(View.GONE);
        root.addView(radarFrame, new FrameLayout.LayoutParams(BrevoMobileUi.u(80), BrevoMobileUi.u(80)));

        vitals = BrevoMobileUi.col(c);
        vitals.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.PANEL, 0x1AFFFFFF, 4f));
        vitals.setPadding(BrevoMobileUi.u(5), BrevoMobileUi.u(4), BrevoMobileUi.u(5), BrevoMobileUi.u(4));
        laneHp = new Lane(c, "HP", 0xFFFF3B5C);
        laneAr = new Lane(c, "AR", BrevoMobileUi.BLUE);
        laneFd = new Lane(c, "FD", BrevoMobileUi.GOLD);
        vitals.addView(laneHp, BrevoMobileUi.lp(-1, BrevoMobileUi.u(8)));
        vitals.addView(laneAr, BrevoMobileUi.lp(-1, BrevoMobileUi.u(8)));
        vitals.addView(laneFd, BrevoMobileUi.lp(-1, BrevoMobileUi.u(8)));
        BrevoMobileUi.margins(laneAr, 0, 2, 0, 0);
        BrevoMobileUi.margins(laneFd, 0, 2, 0, 0);

        // under the vitals: weapon button (tap = next weapon) and MIC
        leftCol = BrevoMobileUi.col(c);
        leftCol.addView(vitals, BrevoMobileUi.lp(-1, -2));
        tools = BrevoMobileUi.row(c);
        weaponRow = BrevoMobileUi.row(c);
        weaponRow.setGravity(Gravity.CENTER);
        weaponRow.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.PANEL, 0x1AFFFFFF, 4f));
        weaponRow.setPadding(BrevoMobileUi.u(5), BrevoMobileUi.u(2), BrevoMobileUi.u(6), BrevoMobileUi.u(2));
        weaponIcon = new ImageView(c);
        weaponIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        weaponIcon.setImageResource(weaponIcon(0));
        weaponRow.addView(weaponIcon, BrevoMobileUi.lp(BrevoMobileUi.u(20), BrevoMobileUi.u(16)));
        weaponAmmo = BrevoMobileUi.text(c, "", 6.2f, BrevoMobileUi.INK, BrevoMobileUi.tech());
        weaponRow.addView(weaponAmmo);
        BrevoMobileUi.margins(weaponAmmo, 3, 0, 0, 0);
        weaponRow.setClickable(true);
        weaponRow.setContentDescription("Next weapon");
        weaponRow.setOnClickListener(v -> BrevoMobileUi.send(act, "/brevomobileweap"));
        BrevoMobileUi.pressFx(weaponRow);
        tools.addView(weaponRow, new LinearLayout.LayoutParams(0, BrevoMobileUi.u(22), 1f));
        mic = new MicButton(c);
        mic.setOnClickListener(v -> onMicTap());
        LinearLayout.LayoutParams ml = BrevoMobileUi.lp(BrevoMobileUi.u(22), BrevoMobileUi.u(22));
        ml.leftMargin = BrevoMobileUi.u(4);
        tools.addView(mic, ml);
        leftCol.addView(tools, BrevoMobileUi.lp(-1, -2));
        BrevoMobileUi.margins(tools, 0, 3, 0, 0);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(BrevoMobileUi.u(84), -2);
        lp.leftMargin = BrevoMobileUi.u(10);
        lp.topMargin = BrevoMobileUi.u(92);
        root.addView(leftCol, lp);

        // chat button (hide / show the chat), right of the radar
        chatBtn = new ChatButton(c);
        chatBtn.setOnClickListener(v -> {
            if (natives != null) natives.chatToggle();
            chatBtn.off = !chatBtn.off;
            chatBtn.invalidate();
        });
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(BrevoMobileUi.u(17), BrevoMobileUi.u(17));
        cl.leftMargin = BrevoMobileUi.u(122);
        cl.topMargin = BrevoMobileUi.u(4);
        root.addView(chatBtn, cl);

        // voice state is checked every second
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                boolean ready = false;
                try { ready = natives != null && natives.voiceReady(); } catch (Throwable ignored) { }
                if (mic.ready != ready) { mic.ready = ready; mic.invalidate(); if (!ready && micOn) setMic(false); }
                handler.postDelayed(this, 1000);
            }
        }, 1500);
    }

    private void onMicTap() {
        if (!mic.ready) {
            ticket("err", "Voice chat is not connected", "The server voice plugin is off, or the microphone is not allowed");
            return;
        }
        setMic(!micOn);
    }

    private void setMic(boolean on) {
        micOn = on;
        try { if (natives != null) natives.voice(on); } catch (Throwable ignored) { }
        mic.on = on;
        mic.invalidate();
        handler.removeCallbacks(micAutoOff);
        if (on) handler.postDelayed(micAutoOff, 120_000);   // safety: off after 2 minutes
    }

    private void buildRight(Natives jumpHandler) {
        Context c = act;
        // job card
        jobCard = BrevoMobileUi.col(c);
        jobCard.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.PANEL, 0x1AFFFFFF, 4f));
        jobCard.setPadding(BrevoMobileUi.u(6), BrevoMobileUi.u(5), BrevoMobileUi.u(6), BrevoMobileUi.u(6));
        jobTitle = BrevoMobileUi.text(c, "", 4.8f, BrevoMobileUi.EMBER, BrevoMobileUi.bold());
        jobTitle.setLetterSpacing(0.12f);
        jobLine = BrevoMobileUi.text(c, "", 6f, BrevoMobileUi.INK, BrevoMobileUi.semi());
        jobBar = new Lane(c, null, BrevoMobileUi.EMBER);
        jobCard.addView(jobTitle);
        jobCard.addView(jobLine);
        BrevoMobileUi.margins(jobLine, 0, 2, 0, 0);
        jobCard.addView(jobBar, BrevoMobileUi.lp(-1, BrevoMobileUi.u(4)));
        BrevoMobileUi.margins(jobBar, 0, 4, 0, 0);
        jobCard.setVisibility(View.GONE);
        FrameLayout.LayoutParams jl = new FrameLayout.LayoutParams(BrevoMobileUi.u(118), -2, Gravity.TOP | Gravity.END);
        jl.topMargin = BrevoMobileUi.u(34);
        jl.rightMargin = BrevoMobileUi.u(8);
        root.addView(jobCard, jl);

        // notification cards
        tickets = BrevoMobileUi.col(c);
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(BrevoMobileUi.u(132), -2, Gravity.TOP | Gravity.END);
        tl.topMargin = BrevoMobileUi.u(34);
        tl.rightMargin = BrevoMobileUi.u(8);
        root.addView(tickets, tl);

        // JUMP
        jump = new JumpButton(c, jumpHandler);
        FrameLayout.LayoutParams jp = new FrameLayout.LayoutParams(BrevoMobileUi.u(46), BrevoMobileUi.u(46), Gravity.BOTTOM | Gravity.END);
        // Screenshot: two stacked circular actions on the lower-right edge.
        jp.rightMargin = BrevoMobileUi.u(12);
        jp.bottomMargin = BrevoMobileUi.u(14);
        root.addView(jump, jp);

        // ALT (action key): enter / buy / lift / doors - same as the server's ALT key
        AltButton alt = new AltButton(c);
        alt.setOnClickListener(v -> BrevoMobileUi.send(act, "/endlessact 1"));
        FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(BrevoMobileUi.u(42), BrevoMobileUi.u(42), Gravity.BOTTOM | Gravity.END);
        ap.rightMargin = BrevoMobileUi.u(14);
        ap.bottomMargin = BrevoMobileUi.u(66);
        root.addView(alt, ap);
    }

    // ================================================================== settings

    public void applySettings() {
        SharedPreferences p = BrevoMobileUi.prefs(act);
        boolean showJump = p.getBoolean("jump", true);
        jump.setVisibility(showJump && !inCar ? View.VISIBLE : View.GONE);
        stBank.setVisibility(p.getBoolean("bank", true) ? View.VISIBLE : View.GONE);
        radarFrame.enabled = p.getBoolean("radar_frame", false);
        placeRadar();
        if (!p.getBoolean("tickets", true)) tickets.removeAllViews();
        vignette.setVisibility(p.getBoolean("cinematic", true) ? View.VISIBLE : View.GONE);
    }

    // ================================================================== data from the game

    public void update(int health, int armour, int weapon, int ammo, int clip, int cash, int wanted, int eat, int bank) {
        laneHp.set(health);
        laneAr.set(armour);
        laneFd.set(eat);
        if (eat > 0) foodSeen = true;
        laneFd.setVisibility(foodSeen ? View.VISIBLE : View.GONE);   // hidden until the server uses hunger
        laneAr.setVisibility(armour > 0 ? View.VISIBLE : View.GONE);

        if (cash != lastCash) {
            if (lastCash != Integer.MIN_VALUE && cash != lastCash) showDelta(cash - lastCash);
            lastCash = cash;
            stCash.setText(BrevoMobileUi.money(cash));
            BrevoMobileData.cash = cash;
        }
        if (!serverBank && bank != lastBank && bank >= 0) {
            lastBank = bank;
            stBank.setText(BrevoMobileUi.money(bank));
        }
        if (wanted != lastWanted) {
            if (wanted > lastWanted && wanted > 0) ticket("want", "Wanted level " + wanted, "The police are looking for you");
            lastWanted = wanted;
            for (int i = 0; i < 5; i++) wantedPips[i].setTextColor(i < wanted ? BrevoMobileUi.RED : 0x33FFFFFF);
        }
        if (weapon != lastWeapon) {
            lastWeapon = weapon;
            weaponIcon.setImageResource(weaponIcon(weapon));
        }
        String am = weapon > 0 && ((weapon >= 16 && weapon <= 18) || (weapon >= 22 && weapon != 46)) ? clip + " / " + ammo : (weapon == 0 ? "FIST" : "");
        if (!am.contentEquals(weaponAmmo.getText())) weaponAmmo.setText(am);
    }

    private void showDelta(int d) {
        if (Math.abs(d) < 1) return;
        stDelta.setText((d > 0 ? "+" : "-") + BrevoMobileUi.money(Math.abs(d)).replace("-", ""));
        stDelta.setTextColor(d > 0 ? BrevoMobileUi.OK : 0xFFFF8AA0);
        stDelta.animate().cancel();
        stDelta.setAlpha(1f);
        stDelta.animate().alpha(0f).setStartDelay(1800).setDuration(500).start();
    }

    private int weaponIcon(int id) {
        int cached = weaponIcons.get(id, -1);
        if (cached != -1) return cached;
        int res = 0;
        try {
            res = act.getResources().getIdentifier("weapon_" + id, "drawable", act.getPackageName());
        } catch (Exception ignored) { }
        if (res == 0) res = R.drawable.weapon_0;
        weaponIcons.put(id, res);
        return res;
    }

    public void setRadarRect(float l, float t, float r, float b, float sw, float sh) {
        rL = l; rT = t; rR = r; rB = b; rSW = sw; rSH = sh;
        hasRadar = true;
        placeRadar();
    }

    private void placeRadar() {
        int w = root.getWidth(), h = root.getHeight();
        FrameLayout.LayoutParams vl = (FrameLayout.LayoutParams) leftCol.getLayoutParams();
        if (!hasRadar || w <= 0 || h <= 0) {
            radarFrame.setVisibility(View.GONE);
            return;
        }
        float sx = w / rSW, sy = h / rSH;
        float size = Math.min((rR - rL) * sx, (rB - rT) * sy);
        if (size < 20) return;
        int pad = BrevoMobileUi.u(3);
        int box = Math.round(size) + pad * 2;
        int left = Math.max(0, Math.round(rL * sx) - pad);
        int top = Math.max(0, Math.round(rT * sy) - pad);
        FrameLayout.LayoutParams fl = (FrameLayout.LayoutParams) radarFrame.getLayoutParams();
        fl.width = box;
        fl.height = box;
        fl.leftMargin = left;
        fl.topMargin = top;
        radarFrame.setLayoutParams(fl);
        radarFrame.setVisibility(radarFrame.enabled ? View.VISIBLE : View.GONE);
        vl.width = Math.max(box, BrevoMobileUi.u(84));
        vl.leftMargin = left;
        vl.topMargin = top + box + BrevoMobileUi.u(3);
        leftCol.setLayoutParams(vl);
        FrameLayout.LayoutParams cl = (FrameLayout.LayoutParams) chatBtn.getLayoutParams();
        cl.leftMargin = Math.round(rR * sx) + BrevoMobileUi.u(4);
        cl.topMargin = Math.max(BrevoMobileUi.u(2), top);
        chatBtn.setLayoutParams(cl);
    }

    public void setInCar(boolean car) {
        inCar = car;
        jump.setVisibility(!car && BrevoMobileUi.prefs(act).getBoolean("jump", true) ? View.VISIBLE : View.GONE);
    }

    /** GTA graphics preset from Settings (0 low .. 3 ultra). Applied when the game is loaded. */
    public void applyGraphics() {
        int level = BrevoMobileUi.prefs(act).getInt("graphics", 2);
        try { if (natives != null) natives.graphics(level); } catch (Throwable ignored) { }
    }

    public void setShown(boolean s) {
        shown = s;
        root.setVisibility(s ? View.VISIBLE : View.INVISIBLE);
    }

    // ================================================================== ~em~ui lines

    /** "on|12|100", "tk|pay|PayDay|text", "job|title|line|50", "jobx", "open|family" */
    public void onLine(String line) {
        String[] p = line.split("\\|", -1);
        switch (BrevoMobileUi.at(p, 0)) {
            case "on":
                // the server sends this after the player spawned: the world is loaded now
                if (!graphicsDone) {
                    graphicsDone = true;
                    handler.postDelayed(this::applyGraphics, 3000);
                }
                BrevoMobileData.online = BrevoMobileUi.parse(BrevoMobileUi.at(p, 1), -1);
                BrevoMobileData.maxPlayers = BrevoMobileUi.parse(BrevoMobileUi.at(p, 2), 0);
                stOnline.setText(BrevoMobileData.online >= 0 ? String.valueOf(BrevoMobileData.online) : "\u2014");
                break;
            case "bk": {
                int b = BrevoMobileUi.parse(BrevoMobileUi.at(p, 1), 0);
                BrevoMobileData.bank = b;
                lastBank = b;
                serverBank = true;
                stBank.setText(BrevoMobileUi.money(b));
                break;
            }
            case "tk":
                ticket(BrevoMobileUi.at(p, 1), BrevoMobileUi.at(p, 2), BrevoMobileUi.at(p, 3));
                break;
            case "job":
                jobTitle.setText(BrevoMobileUi.at(p, 1).toUpperCase(Locale.US));
                jobLine.setText(BrevoMobileUi.at(p, 2));
                jobBar.set(BrevoMobileUi.parse(BrevoMobileUi.at(p, 3), 0));
                jobCard.setVisibility(View.VISIBLE);
                ((FrameLayout.LayoutParams) tickets.getLayoutParams()).topMargin = BrevoMobileUi.u(78);
                tickets.requestLayout();
                break;
            case "jobx":
                jobCard.setVisibility(View.GONE);
                ((FrameLayout.LayoutParams) tickets.getLayoutParams()).topMargin = BrevoMobileUi.u(34);
                tickets.requestLayout();
                break;
            case "open":
                BrevoMobileMenu.open(act, BrevoMobileUi.at(p, 1));
                break;
            case "hit": {
                // hit|damage|bodypart|killed  (server: OnPlayerGiveDamage)
                int dmg = BrevoMobileUi.parse(BrevoMobileUi.at(p, 1), 0);
                boolean head = "9".equals(BrevoMobileUi.at(p, 2));
                boolean kill = "1".equals(BrevoMobileUi.at(p, 3));
                android.content.SharedPreferences sp = BrevoMobileUi.prefs(act);
                if (hits != null) hits.hit(dmg, head, kill, sp);
                if ((head && sp.getBoolean("c_hs", true)) || (kill && sp.getBoolean("c_kill", true))) {
                    try {
                        if (tone == null) tone = new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 70);
                        tone.startTone(kill ? android.media.ToneGenerator.TONE_PROP_ACK : android.media.ToneGenerator.TONE_PROP_BEEP, kill ? 120 : 50);
                    } catch (Throwable ignored) { }
                }
                break;
            }
        }
    }

    /** Notification card. Only the important ones reach this (PayDay, reports, wanted, money). */
    public void ticket(String type, String title, String text) {
        if (!BrevoMobileUi.prefs(act).getBoolean("tickets", true)) return;
        int color;
        switch (type) {
            case "pay": color = BrevoMobileUi.OK; break;
            case "rep": color = BrevoMobileUi.VIOLET; break;
            case "want": color = BrevoMobileUi.RED; break;
            case "money": color = BrevoMobileUi.GOLD; break;
            case "ok": color = BrevoMobileUi.OK; break;
            case "err": color = 0xFFFF3B5C; break;
            default: color = BrevoMobileUi.BLUE; break;
        }
        Context c = act;
        LinearLayout card = BrevoMobileUi.row(c);
        card.setBackground(new BrevoMobileUi.Cut(BrevoMobileUi.PANEL, 0x1AFFFFFF, 4f));
        View bar = new View(c);
        bar.setBackgroundColor(color);
        card.addView(bar, BrevoMobileUi.lp(BrevoMobileUi.u(1.5f), -1));
        LinearLayout body = BrevoMobileUi.col(c);
        body.setPadding(BrevoMobileUi.u(6), BrevoMobileUi.u(4), BrevoMobileUi.u(6), BrevoMobileUi.u(5));
        TextView t = BrevoMobileUi.text(c, title, 6f, BrevoMobileUi.INK, BrevoMobileUi.bold());
        body.addView(t);
        if (text != null && !text.isEmpty()) {
            TextView x = BrevoMobileUi.text(c, text, 5.2f, BrevoMobileUi.MUTED, BrevoMobileUi.medium());
            body.addView(x);
            BrevoMobileUi.margins(x, 0, 1.5f, 0, 0);
        }
        card.addView(body, BrevoMobileUi.lpw(1));
        LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-1, -2);
        lp.bottomMargin = BrevoMobileUi.u(3);
        while (tickets.getChildCount() >= 3) tickets.removeViewAt(tickets.getChildCount() - 1);
        tickets.addView(card, 0, lp);
        card.setAlpha(0f);
        card.setTranslationX(BrevoMobileUi.u(30));
        card.animate().alpha(1f).translationX(0).setDuration(220).start();
        handler.postDelayed(() -> card.animate().alpha(0f).translationX(BrevoMobileUi.u(30)).setDuration(220)
                .withEndAction(() -> tickets.removeView(card)).start(), 5200);
    }

    public void destroy() {
        handler.removeCallbacksAndMessages(null);
        if (current == this) current = null;
    }

    // ================================================================== small views

    /** Label + segmented bar + value. */
    static class Lane extends View {
        private final String label;
        private final int color;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private int value = 100;

        Lane(Context c, String label, int color) {
            super(c);
            this.label = label;
            this.color = color;
        }

        void set(int v) {
            v = Math.max(0, Math.min(100, v));
            if (v != value) { value = v; invalidate(); }
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            float x0 = 0, x1 = w;
            if (label != null) {
                p.setTypeface(BrevoMobileUi.bold());
                p.setTextSize(BrevoMobileUi.uf(4.4f));
                p.setColor(BrevoMobileUi.MUTED);
                p.setTextAlign(Paint.Align.LEFT);
                cv.drawText(label, 0, h / 2 + BrevoMobileUi.uf(1.6f), p);
                p.setTypeface(BrevoMobileUi.tech());
                p.setTextSize(BrevoMobileUi.uf(5.6f));
                p.setColor(value <= 20 ? 0xFFFF8AA0 : BrevoMobileUi.INK);
                p.setTextAlign(Paint.Align.RIGHT);
                cv.drawText(String.valueOf(value), w, h / 2 + BrevoMobileUi.uf(2f), p);
                x0 = BrevoMobileUi.uf(10);
                x1 = w - BrevoMobileUi.uf(12);
            }
            float bh = label != null ? BrevoMobileUi.uf(3f) : h;
            float top = (h - bh) / 2;
            int segs = 10;
            float gap = BrevoMobileUi.uf(0.8f);
            float sw = (x1 - x0 - gap * (segs - 1)) / segs;
            for (int i = 0; i < segs; i++) {
                float sx = x0 + i * (sw + gap);
                r.set(sx, top, sx + sw, top + bh);
                p.setColor(0x1FFFFFFF);
                cv.drawRect(r, p);
                float fillTo = value / 100f * segs - i;
                if (fillTo > 0) {
                    r.right = sx + sw * Math.min(1f, fillTo);
                    p.setColor(value <= 20 && label != null ? 0xFFFF3B5C : color);
                    cv.drawRect(r, p);
                }
            }
        }
    }

    /** Compact icon tile used by the top-right in-game action row. */
    static class HudIconButton extends View {
        static final int GRID = 0, BAG = 1, MENU = 2, SCREENSHOT = 3;

        private final int icon;
        private final boolean selected;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        HudIconButton(Context c, int icon, boolean selected, String description, OnClickListener listener) {
            super(c);
            this.icon = icon;
            this.selected = selected;
            setContentDescription(description);
            setClickable(true);
            setOnClickListener(listener);
            BrevoMobileUi.pressFx(this);
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), unit = BrevoMobileUi.uf(1);
            rect.set(unit, unit, w - unit, h - unit);
            p.setStyle(Paint.Style.FILL);
            p.setColor(selected ? BrevoMobileUi.GOLD : 0xE6101017);
            cv.drawRoundRect(rect, BrevoMobileUi.uf(4), BrevoMobileUi.uf(4), p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, BrevoMobileUi.uf(0.55f)));
            p.setColor(selected ? BrevoMobileUi.GOLD : 0x44FFFFFF);
            cv.drawRoundRect(rect, BrevoMobileUi.uf(4), BrevoMobileUi.uf(4), p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(selected ? 0xFF17130B : BrevoMobileUi.INK);

            float cx = w / 2f, cy = h / 2f, size = BrevoMobileUi.uf(2.8f);
            if (icon == GRID) {
                float gap = BrevoMobileUi.uf(1.4f), step = size + gap;
                for (int row = -1; row <= 1; row++) {
                    for (int col = -1; col <= 1; col++) {
                        float x = cx + col * step, y = cy + row * step;
                        rect.set(x - size / 2f, y - size / 2f, x + size / 2f, y + size / 2f);
                        cv.drawRoundRect(rect, unit * 0.35f, unit * 0.35f, p);
                    }
                }
            } else if (icon == BAG) {
                float halfW = BrevoMobileUi.uf(4.8f), halfH = BrevoMobileUi.uf(4.3f);
                rect.set(cx - halfW, cy - halfH + unit, cx + halfW, cy + halfH + unit);
                cv.drawRoundRect(rect, unit, unit, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1f, BrevoMobileUi.uf(1.2f)));
                rect.set(cx - BrevoMobileUi.uf(2f), cy - halfH - unit, cx + BrevoMobileUi.uf(2f), cy + unit);
                cv.drawRoundRect(rect, BrevoMobileUi.uf(2f), BrevoMobileUi.uf(2f), p);
            } else if (icon == MENU) {
                p.setStrokeWidth(Math.max(1f, BrevoMobileUi.uf(1.3f)));
                p.setStrokeCap(Paint.Cap.ROUND);
                float halfW = BrevoMobileUi.uf(5f);
                for (int i = -1; i <= 1; i++) {
                    float y = cy + i * BrevoMobileUi.uf(3f);
                    cv.drawLine(cx - halfW, y, cx + halfW, y, p);
                }
            } else {
                float halfW = BrevoMobileUi.uf(5.5f), halfH = BrevoMobileUi.uf(4.2f);
                rect.set(cx - halfW, cy - halfH, cx + halfW, cy + halfH + unit);
                cv.drawRoundRect(rect, unit, unit, p);
                rect.set(cx - BrevoMobileUi.uf(2.6f), cy - halfH - BrevoMobileUi.uf(1.4f),
                        cx + BrevoMobileUi.uf(2.6f), cy - halfH + BrevoMobileUi.uf(0.8f));
                cv.drawRoundRect(rect, unit, unit, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1f, BrevoMobileUi.uf(1f)));
                cv.drawCircle(cx, cy, BrevoMobileUi.uf(2.1f), p);
            }
        }
    }

    /** Square cut-steel frame with corner ticks around the GTA radar. */
    static class RadarFrame extends View {
        boolean enabled = true;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        RadarFrame(Context c) { super(c); }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), c = BrevoMobileUi.uf(6), t = BrevoMobileUi.uf(0.7f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(t);
            p.setColor(0x40FFFFFF);
            path.reset();
            path.moveTo(c, t); path.lineTo(w - t, t); path.lineTo(w - t, h - c);
            path.lineTo(w - c, h - t); path.lineTo(t, h - t); path.lineTo(t, c); path.close();
            cv.drawPath(path, p);
            // red corner accents
            p.setColor(BrevoMobileUi.RED);
            p.setStrokeWidth(BrevoMobileUi.uf(1.4f));
            float k = BrevoMobileUi.uf(9);
            cv.drawLine(c, t, c + k, t, p);
            cv.drawLine(t, c, t, c + k, p);
            cv.drawLine(w - c - k, h - t, w - c, h - t, p);
            cv.drawLine(w - t, h - c - k, w - t, h - c, p);
            // north marker
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(BrevoMobileUi.techBlack());
            p.setTextSize(BrevoMobileUi.uf(5.5f));
            float cx = w / 2;
            p.setColor(0xE60B0B12);
            cv.drawRect(cx - BrevoMobileUi.uf(4), 0, cx + BrevoMobileUi.uf(4), BrevoMobileUi.uf(6.5f), p);
            p.setColor(BrevoMobileUi.RED);
            cv.drawText("N", cx, BrevoMobileUi.uf(5.4f), p);
        }
    }

    /** Soft dark edges + a light colour grade over the game (Settings: Cinematic filter). */
    static class Vignette extends View {
        private final Paint p = new Paint();
        private int lw, lh;

        Vignette(Context c) { super(c); }

        @Override
        protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            if (w != lw || h != lh) {
                lw = w; lh = h;
                p.setShader(new android.graphics.RadialGradient(w / 2f, h / 2f, (float) Math.hypot(w, h) / 2f,
                        new int[]{0x00000000, 0x00000000, 0x2A06040A, 0x6606040A}, new float[]{0f, 0.55f, 0.8f, 1f}, android.graphics.Shader.TileMode.CLAMP));
            }
            cv.drawRect(0, 0, w, h, p);
        }
    }

    /** Round button background like the GTA buttons: dark glass + white ring. */
    static void drawRound(Canvas cv, Paint p, float w, float h, int fill, int ring) {
        float r = Math.min(w, h) / 2f - BrevoMobileUi.uf(1);
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        cv.drawCircle(w / 2, h / 2, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(BrevoMobileUi.uf(1.6f));
        p.setColor(ring);
        cv.drawCircle(w / 2, h / 2, r, p);
    }

    /** Round JUMP button (same look as the GTA buttons next to it). */
    static class JumpButton extends View {
        private final Natives handler;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean down;

        JumpButton(Context c, Natives h) {
            super(c);
            handler = h;
            setContentDescription("Jump");
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() - getWidth() / 2f, y = e.getY() - getHeight() / 2f;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (x * x + y * y > (getWidth() / 2f) * (getWidth() / 2f)) return false;   // outside the circle
                    down = true;
                    invalidate();
                    if (handler != null) handler.jump();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    down = false;
                    invalidate();
                    return true;
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            drawRound(cv, p, w, h, down ? 0xB3FF2D55 : 0x80000000, down ? 0xFFFFFFFF : 0xE6FFFFFF);
            // person jumping: two chevrons up
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(BrevoMobileUi.uf(2.4f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFFFFFFFF);
            float cx = w / 2, cy = h / 2 - BrevoMobileUi.uf(2.5f), s = BrevoMobileUi.uf(6.5f);
            cv.drawLine(cx - s, cy, cx, cy - s * 0.85f, p);
            cv.drawLine(cx, cy - s * 0.85f, cx + s, cy, p);
            cv.drawLine(cx - s, cy + s * 0.9f, cx, cy + s * 0.05f, p);
            cv.drawLine(cx, cy + s * 0.05f, cx + s, cy + s * 0.9f, p);
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(BrevoMobileUi.bold());
            p.setTextSize(BrevoMobileUi.uf(4.6f));
            cv.drawText("JUMP", cx, h / 2 + BrevoMobileUi.uf(15f), p);
        }
    }

    /** Combat feedback: hit marker at the crosshair, damage numbers (settings: Combat). */
    static class HitView extends View {
        static final int[] COLORS = {0xFF19E3C4, 0xFFFF2D55, 0xFFFFD23D, 0xFFFFFFFF, 0xFFB14CFF};
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private long markUntil;
        private boolean markHead, markKill;
        private final java.util.ArrayList<float[]> nums = new java.util.ArrayList<>();   // dmg, startTime, offsetX, head
        private int color = COLORS[0];
        private float size = 1f;
        private boolean showMark = true, showNums = true;

        HitView(Context c) { super(c); setClickable(false); setFocusable(false); }

        void hit(int dmg, boolean head, boolean kill, android.content.SharedPreferences sp) {
            showMark = sp.getBoolean("c_hit", true);
            showNums = sp.getBoolean("c_dmg", true);
            color = COLORS[Math.max(0, Math.min(COLORS.length - 1, sp.getInt("c_color", 0)))];
            size = sp.getFloat("c_size", 1f);
            long now = android.os.SystemClock.uptimeMillis();
            if (showMark) { markUntil = now + (kill ? 420 : 200); markHead = head; markKill = kill; }
            if (showNums && dmg > 0) {
                if (nums.size() > 8) nums.remove(0);
                nums.add(new float[]{dmg, now, (float) (Math.random() * 2 - 1), head ? 1 : 0});
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            long now = android.os.SystemClock.uptimeMillis();
            // the GTA crosshair sits a bit right of and above the screen centre
            float cx = getWidth() * 0.53f, cy = getHeight() * 0.41f;
            boolean more = false;
            if (now < markUntil) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(BrevoMobileUi.uf(1.1f) * size);
                p.setColor(markKill ? 0xFFFF2D55 : (markHead ? 0xFFFFD23D : color));
                float a = BrevoMobileUi.uf(3f) * size, b = BrevoMobileUi.uf(7f) * size;
                cv.drawLine(cx - b, cy - b, cx - a, cy - a, p);
                cv.drawLine(cx + b, cy - b, cx + a, cy - a, p);
                cv.drawLine(cx - b, cy + b, cx - a, cy + a, p);
                cv.drawLine(cx + b, cy + b, cx + a, cy + a, p);
                more = true;
            }
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(BrevoMobileUi.bold());
            for (int i = nums.size() - 1; i >= 0; i--) {
                float[] n = nums.get(i);
                float t = (now - n[1]) / 700f;
                if (t >= 1f) { nums.remove(i); continue; }
                more = true;
                int alpha = (int) (255 * (1f - t));
                p.setTextSize(BrevoMobileUi.uf(n[3] > 0 ? 9f : 7f) * size);
                p.setColor(((n[3] > 0 ? 0xFFD23D : (color & 0xFFFFFF))) | (alpha << 24));
                p.setShadowLayer(BrevoMobileUi.uf(1f), 0, 0, 0xAA000000);
                cv.drawText(String.valueOf((int) n[0]), cx + BrevoMobileUi.uf(16f) + n[2] * BrevoMobileUi.uf(8f), cy - BrevoMobileUi.uf(8f) - t * BrevoMobileUi.uf(18f), p);
                p.clearShadowLayer();
            }
            if (more) postInvalidateOnAnimation();
        }
    }

    /** ALT button: round, "ALT" text; tap = ALT key on the server. */
    static class AltButton extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean down;

        AltButton(Context c) {
            super(c);
            setContentDescription("ALT");
            setClickable(true);
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: down = true; invalidate(); return true;
                case MotionEvent.ACTION_UP:
                    down = false; invalidate();
                    performClick();
                    return true;
                case MotionEvent.ACTION_CANCEL: down = false; invalidate(); return true;
            }
            return true;
        }

        @Override
        public boolean performClick() { return super.performClick(); }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            drawRound(cv, p, w, h, down ? 0xB3FF2D55 : 0x80000000, down ? 0xFFFFFFFF : 0xE6FFFFFF);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(BrevoMobileUi.bold());
            p.setTextSize(BrevoMobileUi.uf(8.5f));
            cv.drawText("ALT", w / 2, h / 2 + BrevoMobileUi.uf(3f), p);
        }
    }

    /** MIC button: grey = voice not connected, white = ready, green = you are talking. */
    static class MicButton extends View {
        boolean on, ready;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        MicButton(Context c) {
            super(c);
            setClickable(true);
            setContentDescription("Microphone");
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            int col = on ? 0xFF3DDC84 : (ready ? 0xFFFFFFFF : 0x80FFFFFF);
            drawRound(cv, p, w, h, on ? 0xCC0E3B24 : 0xA6000000, col);
            float cx = w / 2, cy = h / 2, mw = BrevoMobileUi.uf(3.2f), mh = BrevoMobileUi.uf(5.6f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(col);
            r.set(cx - mw, cy - mh - BrevoMobileUi.uf(1.5f), cx + mw, cy + mh * 0.35f);
            cv.drawRoundRect(r, mw, mw, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(BrevoMobileUi.uf(1.2f));
            r.set(cx - mw * 1.7f, cy - mh * 0.8f, cx + mw * 1.7f, cy + mh * 0.75f);
            cv.drawArc(r, 0, 180, false, p);
            cv.drawLine(cx, cy + mh * 0.75f, cx, cy + mh * 1.15f, p);
            if (!ready) {
                p.setColor(0xFFFF3B5C);
                cv.drawLine(cx - mh, cy - mh, cx + mh, cy + mh, p);
            }
        }
    }

    /** Chat button: hides / shows the chat lines. */
    static class ChatButton extends View {
        boolean off;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final Path path = new Path();

        ChatButton(Context c) {
            super(c);
            setClickable(true);
            setContentDescription("Show or hide the chat");
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            drawRound(cv, p, w, h, 0xA6000000, off ? 0x80FFFFFF : 0xE6FFFFFF);
            float cx = w / 2, cy = h / 2, bw = w * 0.26f, bh = h * 0.18f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(off ? 0x80FFFFFF : 0xFFFFFFFF);
            r.set(cx - bw, cy - bh - BrevoMobileUi.uf(0.6f), cx + bw, cy + bh - BrevoMobileUi.uf(0.6f));
            cv.drawRoundRect(r, bh * 0.6f, bh * 0.6f, p);
            path.reset();
            path.moveTo(cx - bw * 0.5f, cy + bh - BrevoMobileUi.uf(1));
            path.lineTo(cx - bw * 0.7f, cy + bh + BrevoMobileUi.uf(2.6f));
            path.lineTo(cx - bw * 0.05f, cy + bh - BrevoMobileUi.uf(1));
            path.close();
            cv.drawPath(path, p);
            p.setColor(0xFF000000);
            for (int i = -1; i <= 1; i++) cv.drawCircle(cx + i * bw * 0.45f, cy - BrevoMobileUi.uf(0.6f), BrevoMobileUi.uf(0.8f), p);
            if (off) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(BrevoMobileUi.uf(1.2f));
                p.setColor(0xFFFF3B5C);
                cv.drawLine(cx - bw, cy - bw, cx + bw, cy + bw, p);
            }
        }
    }
}
