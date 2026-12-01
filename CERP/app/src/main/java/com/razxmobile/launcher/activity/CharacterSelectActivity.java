package com.razxmobile.launcher.activity;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.razxmobile.game.R;
import com.razxmobile.game.ui.Damp;
import com.razxmobile.launcher.data.CharacterStore;
import com.razxmobile.launcher.net.ApiClient;
import com.razxmobile.launcher.util.BrevoMobileDialog;
import com.razxmobile.launcher.util.GameConfig;
import com.razxmobile.launcher.util.LauncherUi;
import com.razxmobile.launcher.utils.GetStoragePermission;
import com.razxmobile.launcher.utils.Utils;

/** Three character slots with player models on pedestals. */
public class CharacterSelectActivity extends AppCompatActivity {

    public static final String EXTRA_SERVER_NAME = "server_name";

    private static final int REQ_MIC = 1000;

    private final View[] slots = new View[CharacterStore.SLOTS];
    private final ObjectAnimator[] floats = new ObjectAnimator[CharacterStore.SLOTS];
    private Button play;
    private boolean launching = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_character_select);
        LauncherUi.immersive(this);

        TextView server = findViewById(R.id.em_char_server);
        String serverName = getIntent().getStringExtra(EXTRA_SERVER_NAME);
        server.setText(serverName == null ? "" : "Server: " + serverName.toUpperCase());

        findViewById(R.id.em_char_back).setOnClickListener(v -> finish());

        slots[0] = findViewById(R.id.em_slot_0);
        slots[1] = findViewById(R.id.em_slot_1);
        slots[2] = findViewById(R.id.em_slot_2);
        for (int i = 0; i < slots.length; i++) {
            final int slot = i;
            slots[i].setOnClickListener(v -> onSlotClick(slot));
            slots[i].setOnLongClickListener(v -> {
                onSlotLongClick(slot);
                return true;
            });
        }

        play = findViewById(R.id.em_char_play);
        play.setOnClickListener(v -> {
            LauncherUi.press(v);
            launch();
        });

        // first time: pre-select the only/first character
        if (CharacterStore.getSelected(this) < 0) {
            for (int i = 0; i < CharacterStore.SLOTS; i++) {
                if (CharacterStore.getName(this, i) != null) { CharacterStore.setSelected(this, i); break; }
            }
        }
        refresh();
        pullFromServer();
    }

    /** Replaces the local cache with the characters stored in the database. */
    private void pullFromServer() {
        if (!ApiClient.enabled()) return;
        ApiClient.call(this, "characters", null, true, (ok, msg, data) -> {
            if (isFinishing()) return;
            if (!ok) { LauncherUi.toast(this, msg); return; }   // keep showing the cached list
            applyServerList(data);
            refresh();
        });
    }

    private void applyServerList(org.json.JSONObject data) {
        int oldSelected = CharacterStore.getSelected(this);
        String oldName = oldSelected >= 0 ? CharacterStore.getName(this, oldSelected) : null;
        CharacterStore.deleteAllForCurrent(this);
        org.json.JSONArray arr = data.optJSONArray("characters");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject c = arr.optJSONObject(i);
                if (c == null) continue;
                int slot = c.optInt("slot", -1);
                String name = c.optString("name", "");
                if (slot < 0 || name.isEmpty()) continue;
                CharacterStore.setName(this, slot, name);
                CharacterStore.setProfile(this, slot, c.optInt("gender", 0), c.optInt("age", 0), c.optInt("region", 0));
                String key = c.optString("key", "");
                if (key.length() >= 16) CharacterStore.setKey(this, slot, key);
                if (name.equals(oldName)) CharacterStore.setSelected(this, slot);
            }
        }
        if (CharacterStore.getSelected(this) < 0) {
            for (int i = 0; i < CharacterStore.SLOTS; i++) {
                if (CharacterStore.getName(this, i) != null) { CharacterStore.setSelected(this, i); break; }
            }
        }
    }

    private void refresh() {
        int selected = CharacterStore.getSelected(this);
        for (int i = 0; i < slots.length; i++) {
            View s = slots[i];
            String name = CharacterStore.getName(this, i);
            boolean filled = name != null;
            boolean isSel = filled && i == selected;

            ImageView model = s.findViewById(R.id.em_slot_model);
            View empty = s.findViewById(R.id.em_slot_empty);
            View plate = s.findViewById(R.id.em_slot_plate);
            View pedestal = s.findViewById(R.id.em_slot_pedestal);
            View glow = s.findViewById(R.id.em_slot_glow);

            model.setAlpha(filled ? (isSel ? 1f : 0.75f) : 0.22f);
            model.setScaleX(isSel ? 1.0f : 0.92f);
            model.setScaleY(isSel ? 1.0f : 0.92f);
            empty.setVisibility(filled ? View.GONE : View.VISIBLE);
            plate.setVisibility(filled ? View.VISIBLE : View.GONE);
            pedestal.setBackgroundResource(isSel ? R.drawable.ce_card_selected : R.drawable.ce_card);   // gold frame on the selected card
            glow.setAlpha(isSel ? 1f : 0.35f);

            if (filled) {
                ((TextView) s.findViewById(R.id.em_slot_name)).setText(name);
                String profile = CharacterStore.describe(this, i);
                String hint = isSel ? "Selected" : "Tap to select";
                ((TextView) s.findViewById(R.id.em_slot_hint)).setText(profile.isEmpty() ? hint : profile + "  ·  " + hint);
            }

            // gentle idle "breathing" on the selected model
            if (floats[i] != null) { floats[i].cancel(); floats[i] = null; model.setTranslationY(0f); }
            if (isSel) {
                ObjectAnimator a = ObjectAnimator.ofFloat(model, "translationY", 0f, -6f);
                a.setDuration(1400);
                a.setRepeatCount(ValueAnimator.INFINITE);
                a.setRepeatMode(ValueAnimator.REVERSE);
                a.setInterpolator(new AccelerateDecelerateInterpolator());
                a.start();
                floats[i] = a;
            }
        }

        String selName = selected >= 0 ? CharacterStore.getName(this, selected) : null;
        play.setEnabled(selName != null);
        play.setAlpha(selName != null ? 1f : 0.5f);
        play.setText(selName != null ? "Play as " + selName : "Create or select a character");
    }

    private void onSlotClick(int slot) {
        String name = CharacterStore.getName(this, slot);
        if (name == null) {
            createCharacter(slot);
        } else if (CharacterStore.getSelected(this) == slot) {
            launch();            // tapping the selected character starts the game ("Tap to play")
        } else {
            CharacterStore.setSelected(this, slot);
            refresh();
        }
    }

    private void onSlotLongClick(int slot) {
        String name = CharacterStore.getName(this, slot);
        if (name == null) return;
        BrevoMobileDialog.create(this, "Delete character?",
                        name + " will be removed from this device. Your progress on the server is not affected.")
                .danger()
                .show("Delete", (a, b) -> {
                    if (ApiClient.enabled()) {
                        ApiClient.call(this, "delete_character", ApiClient.body("slot", slot), true, (ok, msg, data) -> {
                            if (isFinishing()) return;
                            if (!ok) { LauncherUi.toast(this, msg); return; }
                            applyServerList(data);
                            refresh();
                        });
                        return null;
                    }
                    CharacterStore.clear(this, slot);
                    refresh();
                    return null;
                });
    }

    private void createCharacter(int slot) {
        com.razxmobile.launcher.util.CreateCharacterDialog.show(this, (name, gender, age, region) -> {
            if (CharacterStore.nameUsed(this, name)) return "You already have a character with this name";
            if (ApiClient.enabled()) {
                ApiClient.call(this, "create_character",
                        ApiClient.body("slot", slot, "name", name, "gender", gender, "age", age, "region", region), true,
                        (ok, msg, data) -> {
                            if (isFinishing()) return;
                            if (!ok) { LauncherUi.toast(this, msg); return; }
                            applyServerList(data);
                            CharacterStore.setSelected(this, slot);
                            refresh();
                        });
                return null;
            }
            CharacterStore.setName(this, slot, name);
            CharacterStore.setProfile(this, slot, gender, age, region);
            CharacterStore.setKey(this, slot, CharacterStore.newKey());
            CharacterStore.setSelected(this, slot);
            refresh();
            return null;
        });
    }

    private void launch() {
        if (launching) return;
        int slot = CharacterStore.getSelected(this);
        String name = slot >= 0 ? CharacterStore.getName(this, slot) : null;
        if (name == null) {
            LauncherUi.toast(this, "Create or select a character first");
            return;
        }
        if (!GetStoragePermission.ISPermission(this)) {
            GetStoragePermission.requestPermission(this, 101);
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
                && !getSharedPreferences("endless_launcher", MODE_PRIVATE).getBoolean("mic_asked", false)) {
            // voice chat - ask once, the game also works without it
            getSharedPreferences("endless_launcher", MODE_PRIVATE).edit().putBoolean("mic_asked", true).apply();
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        if (!Utils.isGameInstalled()) {
            com.razxmobile.Settings.m_bCalledFromSplash = true;   // after the download come back here, not straight into the game
            LauncherUi.go(this, PreLoadActivity.class, false);
            return;
        }
        // system keyboard (Gboard / Samsung keyboard) on by default - applied once, can be changed in Settings
        android.content.SharedPreferences lp = getSharedPreferences("endless_launcher", MODE_PRIVATE);
        if (!lp.getBoolean("kb_default_v1", false) && GameConfig.putBool("gui", "androidkeyboard", true))
            lp.edit().putBoolean("kb_default_v1", true).apply();

        // character key + profile: the server logs in / registers this character without any dialogs
        int g = CharacterStore.getGender(this, slot), a = CharacterStore.getAge(this, slot), r = CharacterStore.getRegion(this, slot);
        if (!GameConfig.writeCharacter(name, CharacterStore.getOrCreateKey(this, slot), g, a, r,
                com.razxmobile.launcher.auth.AuthManager.getCurrentEmail(this))) {
            LauncherUi.toast(this, "Could not write settings.ini - check the game files in Settings");
            return;
        }
        // no developer overlay (FPS / MEM / POS lines): the cache zip had it on. Done once; the player can
        // still turn the FPS counter on in Settings.
        GameConfig.put("debug", "debug", "false");
        if (!lp.getBoolean("fps_default_v1", false) && GameConfig.put("gui", "fps", "0", "ShowDebugInfo", "false"))
            lp.edit().putBoolean("fps_default_v1", true).apply();
        if (!GameConfig.setNickname(name)) {
            LauncherUi.toast(this, "Could not write settings.ini - check the game files in Settings");
            return;
        }
        Damp.setNick(name);
        launching = true;

        if (ApiClient.enabled()) {
            // one-time ticket: proves to the game server that this phone owns this character
            play.setEnabled(false);
            play.setText("Connecting...");
            ApiClient.call(this, "join_ticket", ApiClient.body("slot", slot), true, (ok, msg, data) -> {
                if (isFinishing()) return;
                String ticket = data.optString("ticket", "");
                if (!ok || ticket.isEmpty()) {
                    launching = false;
                    refresh();
                    LauncherUi.toast(this, ok ? "Unexpected server answer" : msg);
                    return;
                }
                if (!GameConfig.put("client", "ticket", ticket)) {
                    launching = false;
                    refresh();
                    LauncherUi.toast(this, "Could not write settings.ini - check the game files in Settings");
                    return;
                }
                startLoader();
            });
            return;
        }

        GameConfig.put("client", "ticket", "");     // local mode: no ticket
        startLoader();
    }

    private void startLoader() {
        com.razxmobile.Settings.m_bCalledFromSplash = false;   // LoaderActivity -> game after checking files
        // first launch: "First time / Regular player" + the BrevoMobile guide, then the loading screen
        if (WelcomeActivity.needed(this)) { LauncherUi.go(this, WelcomeActivity.class, true); return; }
        LauncherUi.go(this, LoaderActivity.class, true);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_MIC) launch();
    }

    @Override
    protected void onDestroy() {
        for (ObjectAnimator a : floats) if (a != null) a.cancel();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) LauncherUi.immersive(this);
    }
}
