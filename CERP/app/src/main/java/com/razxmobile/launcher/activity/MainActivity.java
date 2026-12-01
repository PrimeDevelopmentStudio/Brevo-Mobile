package com.razxmobile.launcher.activity;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.razxmobile.game.BuildConfig;
import com.razxmobile.game.R;
import com.razxmobile.launcher.auth.AuthManager;
import com.razxmobile.launcher.data.CharacterStore;
import com.razxmobile.launcher.util.LauncherUi;
import com.razxmobile.launcher.utils.GetStoragePermission;
import com.razxmobile.launcher.utils.Utils;
import com.google.firebase.messaging.FirebaseMessaging;

/** Main menu: new banner, PLAY + SETTINGS. */
public class MainActivity extends AppCompatActivity {

    private TextView accountText, hint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!AuthManager.isLoggedIn(this)) {           // safety: never show the menu without an account
            LauncherUi.go(this, AuthActivity.class, true);
            return;
        }

        setContentView(R.layout.activity_main);
        LauncherUi.immersive(this);

        accountText = findViewById(R.id.em_main_account_text);
        hint = findViewById(R.id.em_main_hint);
        TextView version = findViewById(R.id.em_main_version);
        Button play = findViewById(R.id.em_main_play);
        Button settings = findViewById(R.id.em_main_settings);

        version.setText("v" + BuildConfig.VERSION_NAME + "  ·  Brevo Mobile");
        com.razxmobile.launcher.util.BrevoMobileHome.attach(this);   // live server card, quick buttons

        play.setOnClickListener(v -> {
            LauncherUi.press(v);
            onPlay();
        });
        settings.setOnClickListener(v -> {
            LauncherUi.press(v);
            LauncherUi.go(this, SettingsActivity.class, false);
        });
        findViewById(R.id.em_main_account).setOnClickListener(v ->
                LauncherUi.go(this, SettingsActivity.class, false));

        try {
            FirebaseMessaging.getInstance().subscribeToTopic("all");
        } catch (Exception ignored) {
        }

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 77);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (accountText == null) return;
        String email = AuthManager.getCurrentEmail(this);
        int chars = CharacterStore.count(this);
        accountText.setText((email == null ? "Guest" : email) + "  •  " + chars + "/" + CharacterStore.SLOTS + " characters");
        Utils.installFallbackTextIfMissing(this);
        hint.setVisibility(Utils.isGameInstalled() ? View.GONE : View.VISIBLE);
    }

    private void onPlay() {
        // Game files live in shared storage -> needs the storage / "all files" permission
        if (!GetStoragePermission.ISPermission(this)) {
            LauncherUi.toast(this, "Allow file access so the game can be installed, then tap Play again");
            GetStoragePermission.requestPermission(this, 101);
            return;
        }
        if (!Utils.isGameInstalled()) {
            com.razxmobile.Settings.m_bCalledFromSplash = true; // come back to the launcher after downloading
            LauncherUi.go(this, PreLoadActivity.class, false);
            return;
        }
        LauncherUi.go(this, ServerSelectActivity.class, false);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) LauncherUi.immersive(this);
    }
}
