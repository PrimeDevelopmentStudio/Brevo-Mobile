package com.razxmobile.launcher.util;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.razxmobile.game.R;

import java.util.ArrayList;
import java.util.List;

/**
 * BrevoMobile RP - launcher theme music.
 * Plays res/raw/brevomobile_theme while any launcher screen (com.razxmobile.launcher.activity.*) is visible,
 * fades out when the game starts or the app goes to the background. The on/off choice is remembered.
 */
public final class LauncherMusic implements Application.ActivityLifecycleCallbacks {

    private static final String PREFS = "brevomobile_launcher_music";
    private static final String KEY_ON = "music_on";
    private static final float VOLUME = 0.55f;
    private static final String LAUNCHER_PKG = "com.razxmobile.launcher.activity.";

    private static LauncherMusic instance;

    private final Context app;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Runnable> listeners = new ArrayList<>();
    private MediaPlayer player;
    private int visibleLauncherScreens;
    private float volume;

    private LauncherMusic(Context app) { this.app = app; }

    /** Call once from Application.onCreate(). */
    public static void install(Application application) {
        if (instance != null) return;
        instance = new LauncherMusic(application.getApplicationContext());
        application.registerActivityLifecycleCallbacks(instance);
    }

    public static LauncherMusic get() { return instance; }

    public boolean isEnabled() {
        return prefs().getBoolean(KEY_ON, true);
    }

    public void setEnabled(boolean on) {
        prefs().edit().putBoolean(KEY_ON, on).apply();
        if (on && visibleLauncherScreens > 0) play(); else fadeOutAndPause();
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    public void toggle() { setEnabled(!isEnabled()); }

    public void addListener(Runnable r) { if (!listeners.contains(r)) listeners.add(r); }
    public void removeListener(Runnable r) { listeners.remove(r); }

    private SharedPreferences prefs() {
        return app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private void play() {
        if (!isEnabled()) return;
        handler.removeCallbacksAndMessages(null);
        try {
            if (player == null) {
                player = MediaPlayer.create(app, R.raw.brevomobile_theme);
                if (player == null) return;
                player.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build());
                player.setLooping(true);
                volume = 0f;
            }
            player.setVolume(volume, volume);
            if (!player.isPlaying()) player.start();
            fadeTo(VOLUME);
        } catch (Exception ignored) {
        }
    }

    private void fadeTo(final float target) {
        handler.post(new Runnable() {
            @Override
            public void run() {
                if (player == null) return;
                float step = 0.04f;
                if (Math.abs(volume - target) <= step) volume = target;
                else volume += volume < target ? step : -step;
                try {
                    player.setVolume(volume, volume);
                } catch (Exception ignored) {
                    return;
                }
                if (volume != target) handler.postDelayed(this, 40);
                else if (target == 0f) pauseNow();
            }
        });
    }

    private void fadeOutAndPause() {
        handler.removeCallbacksAndMessages(null);
        if (player == null) return;
        fadeTo(0f);
    }

    private void pauseNow() {
        try {
            if (player != null && player.isPlaying()) player.pause();
        } catch (Exception ignored) {
        }
    }

    /** Frees the player completely (the game is about to use the audio device). */
    private void release() {
        handler.removeCallbacksAndMessages(null);
        try {
            if (player != null) player.release();
        } catch (Exception ignored) {
        }
        player = null;
        volume = 0f;
    }

    private static boolean isLauncherScreen(Activity a) {
        return a.getClass().getName().startsWith(LAUNCHER_PKG);
    }

    @Override public void onActivityStarted(Activity a) {
        if (isLauncherScreen(a)) {
            visibleLauncherScreens++;
            play();
        } else {
            release();                                  // the game took over
        }
    }

    @Override public void onActivityStopped(Activity a) {
        if (!isLauncherScreen(a)) return;
        visibleLauncherScreens = Math.max(0, visibleLauncherScreens - 1);
        if (visibleLauncherScreens == 0) {
            // small delay: switching between two launcher screens must not cut the music
            handler.postDelayed(new Runnable() {
                @Override public void run() { if (visibleLauncherScreens == 0) fadeOutAndPause(); }
            }, 350);
        }
    }

    @Override public void onActivityCreated(Activity a, Bundle b) { }
    @Override public void onActivityResumed(Activity a) { }
    @Override public void onActivityPaused(Activity a) { }
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
    @Override public void onActivityDestroyed(Activity a) { }
}
