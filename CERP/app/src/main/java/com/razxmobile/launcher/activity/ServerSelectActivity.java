package com.razxmobile.launcher.activity;

import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.razxmobile.Settings;
import com.razxmobile.game.R;
import com.razxmobile.game.ui.Damp;
import com.razxmobile.launcher.adapter.ServerCardAdapter;
import com.razxmobile.launcher.model.Servers;
import com.razxmobile.launcher.network.Lists;
import com.razxmobile.launcher.util.GameConfig;
import com.razxmobile.launcher.util.LauncherUi;

import java.util.ArrayList;
import java.util.List;

/** BrevoMobile RP - server selection: live online + ping, coming-soon cities, player reports. */
public class ServerSelectActivity extends AppCompatActivity {

    private final List<ServerCardAdapter.Item> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_server_select);
        LauncherUi.immersive(this);
        // BrevoMobile RP: the background is the animated BrevoMobileBackgroundView (no blur needed)

        findViewById(R.id.em_server_back).setOnClickListener(v -> finish());

        buildList();

        TextView subtitle = findViewById(R.id.em_server_subtitle);
        int openCount = 0;
        for (ServerCardAdapter.Item it : items) if (!it.comingSoon) openCount++;
        int soonCount = items.size() - openCount;
        subtitle.setText((openCount == 1 ? "1 city open" : openCount + " cities open") + (soonCount > 0 ? "  ·  " + soonCount + " coming soon" : ""));

        String savedHost = GameConfig.getString("client", "host", "");
        int savedPort = GameConfig.getInt("client", "port", 0);
        int selected = -1;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).host.equals(savedHost) && items.get(i).port == savedPort) selected = i;
        }

        RecyclerView list = findViewById(R.id.em_server_list);
        list.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));   // BrevoMobile RP: full-width rows
        ServerCardAdapter adapter = new ServerCardAdapter(items, selected, (pos, item) -> {
            if (item.comingSoon) { showComingSoon(item); return; }
            ((ServerCardAdapter) list.getAdapter()).setSelected(pos);
            choose(item);
        });
        list.setAdapter(adapter);
        serverList = list;

        findViewById(R.id.em_server_rules).setOnClickListener(v -> startActivity(new android.content.Intent(this, RulesActivity.class)));
        // BrevoMobile RP: player reports
        findViewById(R.id.em_server_reports).setOnClickListener(v -> {
            android.content.Intent i = new android.content.Intent(this, ReportsActivity.class);
            i.putExtra(ReportsActivity.EXTRA_SERVER, items.isEmpty() ? Settings.DEFAULT_SERVER_NAME : items.get(0).name);
            startActivity(i);
        });
    }

    // ---------------------------------------------------------------- BrevoMobile RP: live status, badge, coming soon

    private RecyclerView serverList;
    private final Runnable liveTick = new Runnable() {
        @Override public void run() {
            for (int i = 0; i < items.size(); i++) {
                final int idx = i;
                ServerCardAdapter.Item it = items.get(i);
                if (it.comingSoon || it.host.isEmpty() || it.port <= 0) continue;
                com.razxmobile.launcher.util.BrevoMobileServerQuery.query(it.host, it.port, r -> {
                    if (isFinishing() || isDestroyed() || idx >= items.size()) return;
                    it.ping = r.online ? Math.max(1, r.pingMs) : 0;
                    if (r.online) { it.online = r.players; it.maxOnline = r.maxPlayers; }
                    if (serverList != null && serverList.getAdapter() != null) serverList.getAdapter().notifyItemChanged(idx);
                });
            }
            if (serverList != null) serverList.postDelayed(this, 15_000L);
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        if (serverList != null) { serverList.removeCallbacks(liveTick); serverList.post(liveTick); }
        updateReportsBadge();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (serverList != null) serverList.removeCallbacks(liveTick);
    }

    private void updateReportsBadge() {
        TextView badge = findViewById(R.id.em_server_reports_badge);
        if (badge == null || !com.razxmobile.launcher.net.ApiClient.enabled()) return;
        com.razxmobile.launcher.net.ApiClient.call(this, "reports_mine", null, true, (ok, msg, data) -> {
            if (isFinishing()) return;
            int n = ok ? data.optInt("unread", 0) : 0;
            if (n > 0) {
                badge.setText(n > 9 ? "9+" : String.valueOf(n));
                if (badge.getVisibility() != View.VISIBLE) {
                    badge.setVisibility(View.VISIBLE);
                    badge.setScaleX(0f); badge.setScaleY(0f);
                    badge.animate().scaleX(1f).scaleY(1f).setDuration(300)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(3f)).start();
                }
            } else {
                badge.setVisibility(View.GONE);
            }
        });
    }

    private void showComingSoon(ServerCardAdapter.Item item) {
        android.app.Dialog d = new android.app.Dialog(this);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        d.setContentView(R.layout.dialog_coming_soon);
        android.view.Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.52f), android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            w.setWindowAnimations(R.style.BrevoMobile_DialogAnim);
            w.setDimAmount(0.7f);
        }
        ((TextView) d.findViewById(R.id.em_soon_name)).setText(item.name.toUpperCase());

        // lock wiggles, ring pulses
        View lock = d.findViewById(R.id.em_soon_lock);
        lock.postDelayed(() -> android.animation.ObjectAnimator.ofFloat(lock, View.ROTATION, 0, -14, 12, -8, 5, 0).setDuration(700).start(), 250);
        View ring = d.findViewById(R.id.em_soon_ring);
        android.animation.ObjectAnimator pulse = android.animation.ObjectAnimator.ofPropertyValuesHolder(ring,
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 0.75f, 1.15f),
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.75f, 1.15f),
                android.animation.PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0f));
        pulse.setDuration(1400);
        pulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        pulse.start();
        d.setOnDismissListener(x -> pulse.cancel());

        // notify me = Firebase topic for this server
        android.content.SharedPreferences prefs = getSharedPreferences("brevomobile_servers", MODE_PRIVATE);
        String topic = "server_" + item.name.toLowerCase(java.util.Locale.US).replaceAll("[^a-z0-9]", "");
        android.widget.Button notify = d.findViewById(R.id.em_soon_notify);
        Runnable paint = () -> {
            boolean on = prefs.getBoolean(topic, false);
            notify.setText(on ? "YOU WILL BE NOTIFIED" : "NOTIFY ME");
            notify.setCompoundDrawablesRelativeWithIntrinsicBounds(on ? R.drawable.brevomobile_ic_check : R.drawable.brevomobile_ic_bell, 0, 0, 0);
            notify.setTextColor(on ? 0xFF2EE59D : 0xFFF4F2F7);
        };
        paint.run();
        notify.setOnClickListener(v -> {
            boolean on = !prefs.getBoolean(topic, false);
            prefs.edit().putBoolean(topic, on).apply();
            try {
                if (on) com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic(topic);
                else com.google.firebase.messaging.FirebaseMessaging.getInstance().unsubscribeFromTopic(topic);
            } catch (Exception ignored) {
            }
            paint.run();
            LauncherUi.toast(this, on ? "We will tell you when " + item.name + " opens" : "Notification turned off");
        });

        ServerCardAdapter.Item open = null;
        for (ServerCardAdapter.Item it : items) if (!it.comingSoon) { open = it; break; }
        android.widget.Button play = d.findViewById(R.id.em_soon_play);
        final ServerCardAdapter.Item target = open;
        if (target == null) {
            play.setVisibility(View.GONE);
        } else {
            play.setText("PLAY ON " + target.name.toUpperCase());
            play.setOnClickListener(v -> { d.dismiss(); choose(target); });
        }
        com.razxmobile.launcher.util.BrevoMobileFx.press(notify);
        com.razxmobile.launcher.util.BrevoMobileFx.press(play);
        try { d.show(); } catch (Exception ignored) { }
    }

    @SuppressWarnings("unchecked")
    private void buildList() {
        items.clear();

        items.add(new ServerCardAdapter.Item(Settings.DEFAULT_SERVER_NAME, Settings.DEFAULT_SERVER_REGION,
                Settings.DEFAULT_SERVER_HOST, Settings.DEFAULT_SERVER_PORT, 0, 0, false));
        ServerCardAdapter.Item second = new ServerCardAdapter.Item(Settings.SERVER2_NAME, Settings.SERVER2_REGION,
                Settings.SERVER2_HOST, Settings.SERVER2_PORT, 0, 0, false);
        if (Settings.SERVER2_COMING_SOON || Settings.SERVER2_HOST.isEmpty()) second.soon();
        items.add(second);

        try {
            if (Settings.USE_REMOTE_SERVER_LIST) for (Object o : new ArrayList<Object>(Lists.slist)) {
                if (!(o instanceof Servers)) continue;
                Servers s = (Servers) o;
                if (s.getIP() == null || s.getIP().isEmpty()) continue;
                boolean alreadyAdded = false;
                for (ServerCardAdapter.Item item : items) {
                    if (item.host.equals(s.getIP()) && item.port == s.getPORT()) {
                        alreadyAdded = true;
                        break;
                    }
                }
                if (!alreadyAdded) {
                    items.add(new ServerCardAdapter.Item(s.getname(), "", s.getIP(), s.getPORT(),
                            s.getOnline(), s.getmaxOnline(), Boolean.TRUE.equals(s.getx2())));
                }
            }
        } catch (Exception e) {
            android.util.Log.w("ServerSelect", "Could not read the remote server list; keeping configured servers", e);
        }
        // BrevoMobile RP: second city (locked while it is "coming soon")
        boolean has3 = false;
        for (ServerCardAdapter.Item it : items) if (it.name.equalsIgnoreCase(Settings.SERVER3_NAME)) has3 = true;
        if (!has3) {
            items.add(new ServerCardAdapter.Item(Settings.SERVER3_NAME, Settings.SERVER3_REGION,
                    "", 0, 0, 0, false).soon());
        }
    }

    private void choose(ServerCardAdapter.Item item) {
        // The native client reads [client] host / port from settings.ini on start
        Damp.setIP(item.host);
        Damp.setPort(item.port);
        Damp.setX2(item.x2);
        if (!GameConfig.setServer(item.host, item.port)) {
            LauncherUi.toast(this, "Could not save the server - check the game files in Settings");
            return;
        }
        android.content.Intent i = new android.content.Intent(this, CharacterSelectActivity.class);
        i.putExtra(CharacterSelectActivity.EXTRA_SERVER_NAME, item.name);
        startActivity(i);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) LauncherUi.immersive(this);
    }
}
