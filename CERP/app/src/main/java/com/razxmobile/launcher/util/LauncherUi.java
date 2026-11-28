package com.razxmobile.launcher.util;

import android.app.Activity;
import android.view.View;
import android.view.Window;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.razxmobile.game.R;

/** Small UI helpers shared by the launcher screens. */
public final class LauncherUi {

    private LauncherUi() {}

    /** Edge-to-edge, system bars hidden (swipe to reveal). */
    public static void immersive(Activity a) {
        try {
            Window w = a.getWindow();
            WindowCompat.setDecorFitsSystemWindows(w, false);
            WindowInsetsControllerCompat c = WindowCompat.getInsetsController(w, w.getDecorView());
            c.hide(WindowInsetsCompat.Type.systemBars());
            c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        } catch (Exception ignored) {
        }
    }

    public static void toast(Activity a, String msg) {
        if (a == null || a.isFinishing() || msg == null) return;
        a.runOnUiThread(() -> Toast.makeText(a.getApplicationContext(), msg, Toast.LENGTH_SHORT).show());
    }

    public static void press(View v) {
        try {
            v.startAnimation(AnimationUtils.loadAnimation(v.getContext(), R.anim.button_click));
        } catch (Exception ignored) {
        }
    }

    public static void go(Activity from, Class<?> to, boolean finish) {
        from.startActivity(new android.content.Intent(from, to));
        from.overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        if (finish) from.finish();
    }
}
