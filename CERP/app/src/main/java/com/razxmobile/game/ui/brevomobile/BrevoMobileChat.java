package com.razxmobile.game.ui.brevomobile;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Chat channels for the chat input. The chosen channel turns a plain message into the
 * matching server command (OOC -> /b, ACTION -> /me, RADIO -> /fc ...). Messages that
 * already start with "/" are sent as they are.
 */
public final class BrevoMobileChat {

    // name, command, colour
    private static final Object[][] CHANNELS = {
            {"LOCAL", "", 0xFFF3F1F6},
            {"OOC", "/b", 0xFFA3A1B0},
            {"ACTION", "/me", 0xFFEA8DF7},
            {"SCENE", "/do", 0xFF4CC9FF},
            {"DICE", "/try", 0xFFFFC23D},
            {"SHOUT", "/shout", 0xFFFF7A3D},
            {"WHISPER", "/wisper", 0xFF9AD0C2},
            {"RADIO", "/fc", 0xFF3DDC84},
            {"GOV", "/government", 0xFF6EA8FF},
            {"FAMILY", "/fam", 0xFFFF2D55},
    };

    private static String channel = null;
    private static LinearLayout chips;
    private static View bar;
    private static boolean enabled = true;

    private BrevoMobileChat() { }

    public static void attach(Activity a, LinearLayout chipRow, View barView) {
        BrevoMobileUi.init(a);
        chips = chipRow;
        bar = barView;
        if (channel == null) channel = BrevoMobileUi.prefs(a).getString("chat_channel", "LOCAL");
        build(a);
        applySettings(a);
    }

    private static void build(Activity a) {
        if (chips == null) return;
        chips.removeAllViews();
        for (Object[] c : CHANNELS) {
            String name = (String) c[0];
            int color = (Integer) c[2];
            boolean on = name.equals(channel);
            TextView t = BrevoMobileUi.text(a, name, 5f, on ? 0xFF0B0B10 : color, BrevoMobileUi.bold());
            t.setLetterSpacing(0.08f);
            t.setGravity(Gravity.CENTER);
            t.setPadding(BrevoMobileUi.u(6), BrevoMobileUi.u(3), BrevoMobileUi.u(6), BrevoMobileUi.u(3));
            t.setBackground(new BrevoMobileUi.Cut(on ? color : 0x1AFFFFFF, 0, 2.5f));
            t.setClickable(true);
            t.setOnClickListener(v -> setChannel(a, name));
            LinearLayout.LayoutParams lp = BrevoMobileUi.lp(-2, -2);
            lp.rightMargin = BrevoMobileUi.u(3);
            chips.addView(t, lp);
        }
    }

    public static void setChannel(Activity a, String name) {
        channel = name;
        BrevoMobileUi.prefs(a).edit().putString("chat_channel", name).apply();
        build(a);
    }

    public static void applySettings(Activity a) {
        enabled = BrevoMobileUi.prefs(a).getBoolean("chat_channels", true);
        if (bar != null) bar.setVisibility(enabled ? View.VISIBLE : View.GONE);
    }

    /** Turns the typed text into what is sent to the server. */
    public static String apply(String text) {
        if (text == null) return "";
        String t = text.trim();
        if (!enabled || t.isEmpty() || t.startsWith("/") || channel == null) return text;
        for (Object[] c : CHANNELS) {
            if (c[0].equals(channel)) {
                String cmd = (String) c[1];
                return cmd.isEmpty() ? text : cmd + " " + t;
            }
        }
        return text;
    }
}
