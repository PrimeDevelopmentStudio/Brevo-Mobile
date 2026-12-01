package com.razxmobile.launcher.activity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;

import com.razxmobile.Settings;
import com.razxmobile.game.BuildConfig;
import com.razxmobile.game.R;
import com.razxmobile.launcher.auth.AuthManager;
import com.razxmobile.launcher.data.CharacterStore;
import com.razxmobile.launcher.net.ApiClient;
import com.razxmobile.launcher.util.BrevoMobileDialog;
import com.razxmobile.launcher.util.GameConfig;
import com.razxmobile.launcher.util.LauncherUi;
import com.razxmobile.launcher.utils.Utils;

/**
 * Settings. Every option here is either handled by the launcher itself or is a key in
 * SAMP/settings.ini that the native client really reads (see cpp/multiplayer/settings.cpp).
 */
public class SettingsActivity extends AppCompatActivity {

    private static final String[] TAB_NAMES = {"Account", "Game", "Interface", "Files", "Community"};

    private LinearLayout tabs, content;
    private final TextView[] tabViews = new TextView[TAB_NAMES.length];
    private int currentTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        LauncherUi.immersive(this);

        tabs = findViewById(R.id.em_settings_tabs);
        content = findViewById(R.id.em_settings_content);
        findViewById(R.id.em_settings_back).setOnClickListener(v -> finish());

        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int idx = i;
            TextView t = new TextView(this);
            t.setText(TAB_NAMES[i]);
            t.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            t.setTextColor(androidx.core.content.ContextCompat.getColorStateList(this, R.color.ce_tab_text));
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            t.setLetterSpacing(0.1f);
            t.setAllCaps(true);
            t.setTypeface(ResourcesCompat.getFont(this, R.font.montserrat_bold));
            t.setBackgroundResource(R.drawable.ce_rail_tab);
            t.setPadding(dp(22), 0, dp(12), 0);
            t.setOnClickListener(v -> selectTab(idx));
            tabs.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));
            tabViews[i] = t;
        }
        selectTab(0);
    }

    private void selectTab(int idx) {
        currentTab = idx;
        for (int i = 0; i < tabViews.length; i++) tabViews[i].setSelected(i == idx);
        content.removeAllViews();
        switch (idx) {
            case 0: buildAccount(); break;
            case 1: buildGame(); break;
            case 2: buildInterface(); break;
            case 3: buildFiles(); break;
            default: buildCommunity(); break;
        }
        findViewById(R.id.em_settings_scroll).scrollTo(0, 0);
    }

    // ---------------------------------------------------------------- tabs

    private void buildAccount() {
        String email = AuthManager.getCurrentEmail(this);
        section("Signed in as");
        infoRow(email == null ? "Guest" : email, ApiClient.enabled() ? "Synced with the Brevo Mobile database" : "Accounts are stored on this device");

        section("Security");
        buttonRow("Change password", "Update the password of this account", R.drawable.em_ic_lock, false, v -> changePassword());

        section("Session");
        buttonRow("Log out", "Return to the login screen", R.drawable.em_ic_logout, false, v ->
                BrevoMobileDialog.create(this, "Log out?", "You can log back in with your e-mail and password.")
                        .show("Log out", (a, b) -> {
                            if (ApiClient.enabled()) ApiClient.call(this, "logout", null, true, null);
                            AuthManager.logout(this);
                            Intent i = new Intent(this, AuthActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(i);
                            finish();
                            return null;
                        }));
        buttonRow("Delete account", "Removes the account and its characters from this device", R.drawable.em_ic_delete, true, v ->
                BrevoMobileDialog.create(this, "Delete account?", "This removes your e-mail account and all characters saved on this device. Enter your password to confirm.")
                        .input("Password", null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD)
                        .danger()
                        .show("Delete", (pw, b) -> {
                            if (ApiClient.enabled()) {
                                ApiClient.call(this, "delete_account", ApiClient.body("password", pw), true, (ok, msg, d) -> {
                                    if (!ok) { LauncherUi.toast(this, msg); return; }
                                    CharacterStore.deleteAllForCurrent(this);
                                    AuthManager.deleteCurrentAccount(this);
                                    Intent i = new Intent(this, AuthActivity.class);
                                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                                    startActivity(i);
                                    finish();
                                });
                                return null;
                            }
                            AuthManager.Result r = AuthManager.login(this, AuthManager.getCurrentEmail(this), pw);
                            if (!r.ok) return "Wrong password";
                            CharacterStore.deleteAllForCurrent(this);
                            AuthManager.deleteCurrentAccount(this);
                            Intent i = new Intent(this, AuthActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(i);
                            finish();
                            return null;
                        }));
    }

    private void buildGame() {
        if (!GameConfig.exists()) {
            infoRow("Game files not installed", "Install the game first (Files tab) to change game options");
            return;
        }
        section("Controls");
        switchRow("Auto-aim", "Lock on to nearby targets while aiming",
                GameConfig.getBool("client", "autoaim", false), on -> GameConfig.putBool("client", "autoaim", on));
        switchRow("System keyboard", "Use your phone keyboard (Gboard, Samsung keyboard...) in chat and dialogs",
                GameConfig.getBool("gui", "androidkeyboard", true), on -> GameConfig.putBool("gui", "androidkeyboard", on));

        section("Voice");
        switchRow("Voice chat", "Show the push-to-talk button in game",
                GameConfig.getBool("gui", "VoiceChatEnable", false), on -> GameConfig.putBool("gui", "VoiceChatEnable", on));

        section("Graphics");
        switchRow("New graphics", "Saved to settings.ini ([gui] newgraphics). The current game build does not read this key yet, so it has no visible effect until the client supports it.",
                GameConfig.getBool("gui", "newgraphics", false), on -> GameConfig.putBool("gui", "newgraphics", on));

        section("Performance overlay");
        switchRow("FPS counter", "Show frames per second on screen",
                GameConfig.getBool("gui", "fps", false), on -> GameConfig.putBool("gui", "fps", on));
        switchRow("Network info", "Show ping and connection details",
                GameConfig.getBool("gui", "FPSInfo", true), on -> GameConfig.putBool("gui", "FPSInfo", on));
    }

    private void buildInterface() {
        if (!GameConfig.exists()) {
            infoRow("Game files not installed", "Install the game first (Files tab) to change interface options");
            return;
        }
        section("Text");
        sliderRow("Interface text size", "gui", "FontSize", 20, 50, 30, "");
        section("Chat");
        sliderRow("Chat lines", "gui", "ChatMaxMessages", 4, 16, 8, "");
        infoRow("Changes apply the next time you start the game", null);
    }

    private void buildFiles() {
        section("Game files");
        infoRow(Utils.isGameInstalled() ? "Installed" : "Not installed", Settings.GAME_PATH);
        buttonRow(Utils.isGameInstalled() ? "Check / reinstall game files" : "Download game files",
                "Verifies every file and downloads anything that is missing",
                R.drawable.em_ic_check_files, false, v -> {
                    if (com.razxmobile.launcher.network.ZipCacheInstaller.isEnabled() && Utils.isGameInstalled()) {
                        // Zip mode: a reinstall means downloading the whole cache zip again
                        BrevoMobileDialog.create(this, "Reinstall game files?",
                                "The full game cache (about 570 MB) will be downloaded and unpacked again. Your settings and nickname are kept.")
                                .show("Reinstall", (a, b) -> {
                                    com.razxmobile.launcher.network.ZipCacheInstaller.forceReinstall();
                                    Settings.m_bCalledFromSplash = true;
                                    LauncherUi.go(this, PreLoadActivity.class, true);
                                    return null;
                                });
                        return;
                    }
                    Settings.m_bCalledFromSplash = true;
                    LauncherUi.go(this, PreLoadActivity.class, true);
                });

        section("Reset");
        buttonRow("Reset settings", "Restore all game options in Game and Interface to their defaults", R.drawable.em_ic_tune, false, v -> {
            if (!GameConfig.exists()) { LauncherUi.toast(this, "Install the game first"); return; }
            BrevoMobileDialog.create(this, "Reset settings?", "Game and Interface options go back to their defaults. Your nickname and server are kept.")
                    .show("Reset", (a, b) -> {
                        LauncherUi.toast(this, GameConfig.resetDefaults() ? "Settings reset" : "Could not write settings.ini");
                        selectTab(currentTab);
                        return null;
                    });
        });

        section("Debug");
        buttonRow("Save debug log", "Saves the last crash + app log to BrevoMobile/brevomobile_debug_log.txt - send this file when reporting a crash",
                R.drawable.em_ic_copy, false, v -> saveDebugLog());

        section("About");
        final String ver = "Client " + BuildConfig.VERSION_NAME + "\nPackage " + BuildConfig.APPLICATION_ID;
        buttonRow("App version", ver, R.drawable.em_ic_copy, false, v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("version", ver));
            LauncherUi.toast(this, "Copied");
        });
    }

    private void buildCommunity() {
        section("Community");
        buttonRow("Discord", Settings.URL_DS, R.drawable.em_ic_open, false, v -> open(Settings.URL_DS));

        section("Help");
        buttonRow("Tech Support", Settings.SUPPORT_EMAIL, R.drawable.em_ic_mail, false, v -> emailSupport());

        section("Legal");
        buttonRow("Privacy policy", Settings.privacyLink, R.drawable.em_ic_open, false, v -> open(Settings.privacyLink));
    }

    // ---------------------------------------------------------------- actions

    private void changePassword() {
        BrevoMobileDialog.create(this, "Change password", null)
                .input("Current password", null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD)
                .input2("New password (min " + AuthManager.MIN_PASSWORD + " characters)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD)
                .show("Save", (oldPw, newPw) -> {
                    if (ApiClient.enabled()) {
                        if (newPw.length() < AuthManager.MIN_PASSWORD) return "New password must be at least " + AuthManager.MIN_PASSWORD + " characters";
                        ApiClient.call(this, "change_password", ApiClient.body("old", oldPw, "new", newPw), true,
                                (ok, msg, d) -> LauncherUi.toast(this, ok ? "Password changed" : msg));
                        return null;
                    }
                    AuthManager.Result r = AuthManager.changePassword(this, oldPw, newPw);
                    if (!r.ok) return r.message;
                    LauncherUi.toast(this, "Password changed");
                    return null;
                });
    }

    /**
     * Android lets an app read its own log lines (including the "crash" buffer with native backtraces
     * of its earlier crashed runs) without any permission. Written in the background, max ~3 MB.
     */
    private void saveDebugLog() {
        LauncherUi.toast(this, "Saving log...");
        new Thread(() -> {
            String result;
            try {
                StringBuilder sb = new StringBuilder();
                sb.append("Brevo Mobile debug log\n")
                  .append("App: ").append(BuildConfig.APPLICATION_ID).append(' ').append(BuildConfig.VERSION_NAME).append('\n')
                  .append("Device: ").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
                  .append(" | Android ").append(android.os.Build.VERSION.RELEASE)
                  .append(" | ABI ").append(android.os.Build.SUPPORTED_ABIS[0]).append("\n\n");

                String[][] cmds = {
                        {"logcat", "-d", "-b", "crash", "-v", "time"},
                        {"logcat", "-d", "-b", "main", "-v", "time", "-t", "4000"}
                };
                for (String[] cmd : cmds) {
                    sb.append("===== ").append(String.join(" ", cmd)).append(" =====\n");
                    Process p = Runtime.getRuntime().exec(cmd);
                    try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream()))) {
                        String line;
                        while ((line = r.readLine()) != null && sb.length() < 3_000_000) sb.append(line).append('\n');
                    }
                    p.destroy();
                    sb.append('\n');
                }

                java.io.File out = new java.io.File(Settings.path_cache, "brevomobile_debug_log.txt");
                try {
                    out.getParentFile().mkdirs();
                    try (java.io.FileWriter w = new java.io.FileWriter(out, false)) { w.write(sb.toString()); }
                } catch (Exception noSharedStorage) {
                    out = new java.io.File(getExternalFilesDir(null), "brevomobile_debug_log.txt");
                    try (java.io.FileWriter w = new java.io.FileWriter(out, false)) { w.write(sb.toString()); }
                }
                result = "Saved: " + out.getAbsolutePath();
            } catch (Exception e) {
                result = "Could not save the log: " + e.getMessage();
            }
            final String msg = result;
            runOnUiThread(() -> LauncherUi.toast(this, msg));
        }).start();
    }

    /** Opens the mail app with the support address filled in. */
    private void emailSupport() {
        try {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Settings.SUPPORT_EMAIL));
            i.putExtra(Intent.EXTRA_SUBJECT, "Brevo Mobile support");
            startActivity(i);
        } catch (Exception e) {
            // no mail app: copy the address instead
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("support", Settings.SUPPORT_EMAIL));
            LauncherUi.toast(this, "No mail app found - address copied: " + Settings.SUPPORT_EMAIL);
        }
    }

    private void open(String url) {
        try {
            if (url == null || url.isEmpty()) { LauncherUi.toast(this, "Link not set yet"); return; }
            if (!url.startsWith("http")) url = "https://" + url;
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            LauncherUi.toast(this, "No browser found");
        }
    }

    // ---------------------------------------------------------------- row builders

    private interface OnBool { void on(boolean v); }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private TextView text(String s, float sp, int color, int font) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(ResourcesCompat.getFont(this, font));
        return t;
    }

    private void section(String title) {
        TextView t = text(title.toUpperCase(), 13, 0xFFFF2D55, R.font.montserrat_black);
        t.setLetterSpacing(0.18f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(content.getChildCount() == 0 ? 0 : 10);
        lp.bottomMargin = dp(8);
        content.addView(t, lp);
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackgroundResource(R.drawable.ce_row);
        r.setPadding(dp(6), dp(12), dp(6), dp(12));
        r.setMinimumHeight(dp(58));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(2);
        content.addView(r, lp);
        return r;
    }

    private LinearLayout labels(LinearLayout row, String title, String desc, int titleColor) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(title, 15, titleColor, R.font.montserrat_bold));
        if (desc != null && !desc.isEmpty()) {
            TextView d = text(desc, 11, 0x99FFFFFF, R.font.roboto_regular);
            d.setPadding(0, dp(2), 0, 0);
            col.addView(d);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        return col;
    }

    private void infoRow(String title, String desc) {
        labels(row(), title, desc, 0xFFFFFFFF);
    }

    private void switchRow(String title, String desc, boolean value, OnBool cb) {
        LinearLayout r = row();
        labels(r, title, desc, 0xFFFFFFFF);
        Switch sw = new Switch(this);
        sw.setChecked(value);
        sw.setOnCheckedChangeListener((b, on) -> {
            if (!cb_apply(cb, on)) {
                LauncherUi.toast(this, "Could not save the setting");
                b.setOnCheckedChangeListener(null);
                b.setChecked(!on);
                b.setOnCheckedChangeListener((b2, on2) -> cb_apply(cb, on2));
            }
        });
        r.addView(sw);
        r.setOnClickListener(v -> sw.toggle());
    }

    private boolean cb_apply(OnBool cb, boolean on) {
        try {
            cb.on(on);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void buttonRow(String title, String desc, int icon, boolean danger, View.OnClickListener click) {
        LinearLayout r = row();
        if (danger) {
            r.setBackgroundResource(R.drawable.ce_row_danger);
            r.setPadding(dp(14), dp(12), dp(6), dp(12));
        }
        labels(r, title, desc, danger ? 0xFFFF4D6D : 0xFFFFFFFF);
        android.widget.ImageView iv = new android.widget.ImageView(this);
        iv.setImageResource(icon);
        iv.setAlpha(0.8f);
        if (danger) iv.setColorFilter(0xFFFF4D6D);
        r.addView(iv, new LinearLayout.LayoutParams(dp(22), dp(22)));
        r.setClickable(true);
        r.setOnClickListener(click);
    }

    private void sliderRow(String title, String section, String key, int min, int max, int def, String unit) {
        LinearLayout r = row();
        r.setOrientation(LinearLayout.VERTICAL);
        r.setGravity(Gravity.CENTER_HORIZONTAL);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        TextView name = text(title, 15, 0xFFFFFFFF, R.font.montserrat_bold);
        final int cur = Math.max(min, Math.min(max, GameConfig.getInt(section, key, def)));
        TextView val = text(cur + unit, 14, 0xFFFF7A3D, R.font.montserrat_bold);
        head.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(val);
        r.addView(head, new LinearLayout.LayoutParams(-1, -2));

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(cur - min);
        sb.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFFFF2D55));
        sb.setThumbTintList(android.content.res.ColorStateList.valueOf(0xFFFF7A3D));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                val.setText((p + min) + unit);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                GameConfig.put(section, key, s.getProgress() + min);
            }
        });
        r.addView(sb, new LinearLayout.LayoutParams(-1, -2));
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) LauncherUi.immersive(this);
    }
}
