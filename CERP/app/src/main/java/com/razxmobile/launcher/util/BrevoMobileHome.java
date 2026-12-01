package com.razxmobile.launcher.util;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.razxmobile.Settings;
import com.razxmobile.game.R;
import com.razxmobile.launcher.activity.ServerSelectActivity;

/**
 * BrevoMobile RP - extra home screen parts: live server card (online / ping, refreshed every 15 s),
 * quick buttons (Discord, rules, support). Call {@link #attach(Activity)} after setContentView.
 */
public final class BrevoMobileHome {

    private static final long REFRESH_MS = 15_000L;

    public static void attach(final Activity a) {
        final View card = a.findViewById(R.id.em_main_server);
        if (card == null) return;
        final TextView name = a.findViewById(R.id.em_main_server_name);
        final TextView info = a.findViewById(R.id.em_main_server_info);
        final View dot = a.findViewById(R.id.em_main_server_dot);
        final ProgressBar bar = a.findViewById(R.id.em_main_server_bar);

        name.setText(Settings.DEFAULT_SERVER_NAME + "  ·  " + Settings.DEFAULT_SERVER_REGION);
        card.setOnClickListener(v -> LauncherUi.go(a, ServerSelectActivity.class, false));

        Runnable refresh = new Runnable() {
            @Override public void run() {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (card.isShown()) BrevoMobileServerQuery.query(Settings.DEFAULT_SERVER_HOST, Settings.DEFAULT_SERVER_PORT, r -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    if (r.online) {
                        info.setText(r.players + " / " + r.maxPlayers + " online  ·  " + r.pingMs + " ms");
                        dot.setBackgroundResource(R.drawable.brevomobile_dot_on);
                        bar.setMax(Math.max(1, r.maxPlayers));
                        bar.setProgress(r.players);
                    } else {
                        info.setText("Server offline or unreachable");
                        dot.setBackgroundResource(R.drawable.brevomobile_dot_off);
                        bar.setProgress(0);
                    }
                });
                card.postDelayed(this, REFRESH_MS);
            }
        };
        info.setText("Checking server...");
        card.post(refresh);

        click(a, R.id.em_main_discord, v -> open(a, Settings.URL_DS));
        click(a, R.id.em_main_rules, v -> showRules(a));
        click(a, R.id.em_main_support, v -> {
            try {
                Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Settings.SUPPORT_EMAIL));
                i.putExtra(Intent.EXTRA_SUBJECT, "Brevo Mobile support");
                a.startActivity(i);
            } catch (Exception e) {
                LauncherUi.toast(a, "Support: " + Settings.SUPPORT_EMAIL);
            }
        });
    }

    /** Opens the official rulebook (RulesActivity). */
    public static void showRules(Activity a) {
        a.startActivity(new Intent(a, com.razxmobile.launcher.activity.RulesActivity.class));
    }

    private static void click(Activity a, int id, View.OnClickListener l) {
        View v = a.findViewById(id);
        if (v != null) v.setOnClickListener(l);
    }

    private static void open(Activity a, String url) {
        try {
            if (url == null || url.isEmpty()) { LauncherUi.toast(a, "Link not set yet"); return; }
            if (!url.startsWith("http")) url = "https://" + url;
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            LauncherUi.toast(a, "No browser found");
        }
    }
}
