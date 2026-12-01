package com.razxmobile.launcher;
//      by t.me/bkuzn
//      ⣿⣿⡟⠄⠄⠄⠄⠄⠄⠄⠄⠄⠄⠄⣿
//      ⣿⣿⡇⠄⠄⠄⠐⠄⠄⠄⠄⠄⠄⠄⠠⣿
//      ⣿⣿⡇⠄⢀⡀⠠⠃⡐⡀⠠⣶⠄⠄⢀⣿
//      ⣿⣿⣶⠄⠰⣤⣕⣿⣾⡇⠄⢛⠃⠄⢈⣿
//      ⣿⣿⣿⡇⢀⣻⠟⣻⣿⡇⠄⠧⠄⢀⣾
//      ⣿⣿⣿⣟⢸⣻⣭⡙⢄⢀⠄⠄⠄⠈⢹⣯
//      ⣿⣿⣿⣭⣿⣿⣿⣧⢸⠄⠄⠄⠄⠄⠈⢸
//      ⣿⣿⣿⣼⣿⣿⣿⣽⠘⡄⠄⠄⠄⠄⢀⠸
//      ⡿⣿⣳⣿⣿⣿⣿⣿⠄⠓⠦⠤⠤⠤⠼⢸
//      ⡹⣧⣿⣿⣿⠿⣿⣿⣿⣿⣿⣿⣿⢇⣓⣾
//      ⡞⣸⣿⣿⢏⣼⣶⣶⣶⣶⣤⣶⡤⠐⣿
//      ⣯⣽⣛⠅⣾⣿⣿⣿⣿⣿⡽⣿⣧⡸⢿
//      ⣿⣿⣿⡷⠹⠛⠉⠁⠄⠄⠄⠄⠄⠄⠐⠛⠻
//      ⣿⣿⣿⠃⠄⠄⠄⠄⠄⣠⣤⣤⣤⡄⢤⣤⣤⣤⡘
//      ⣿⣿⡟⠄⠄⣀⣤⣶⣿⣿⣿⣿⣿⣿⣆⢻⣿⣿⣿⡎
//      ⣿⡏⠄⢀⣼⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⡎⣿⣿⣿⣿
//      ⣿⡏⣲⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⢇⣿⣿⣿⡟
//      ⣿⡠⠜⣿⣿⣿⣿⣟⡛⠿⠿⠿⠿⠟⠃⠾⠿⢟⡋
//      ⣿⣧⣄⠙⢿⣿⣿⣿⣿⣿⣷⣦⡀⢰⣾⣿⣿⡿
import android.app.Application;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.analytics.FirebaseAnalytics;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class BrevoMobileApp extends Application {
    private FirebaseAnalytics mFirebaseAnalytics;

    @Override
    public void onCreate() {
        super.onCreate();
        migrateLegacyPreferences();
        com.razxmobile.launcher.util.LauncherMusic.install(this);   // BrevoMobile RP launcher theme
        com.razxmobile.launcher.util.BrevoMobileFx.install(this);          // BrevoMobile RP screen motion

        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread thread, Throwable throwable) {
                Log.e("CRASH", "Uncaught exception in thread " + thread.getName(), throwable);
                throwable.printStackTrace();
                writeCrashFile(thread, throwable);
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(1);
            }
        });

        try {
            FirebaseApp.initializeApp(this);

            mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);

            Log.d("GoldParaha", "Firebase initialized successfully");
			
            if (mFirebaseAnalytics != null) {
                setUserProperties();
            } else {
                Log.w("GoldParaha", "FirebaseAnalytics instance is null");
            }

        } catch (Exception e) {
            Log.e("GoldParaha", "Error initializing Firebase: " + e.getMessage(), e);
        }
    }

    private void migrateLegacyPreferences() {
        migratePreferenceFile("razx_hud", "brevomobile_hud");
        migratePreferenceFile("razx_servers", "brevomobile_servers");
        migratePreferenceFile("razx_characters", "brevomobile_characters");
        migratePreferenceFile("razx_auth", "brevomobile_auth");
        migratePreferenceFile("razx_auth_ui", "brevomobile_auth_ui");
        migratePreferenceFile("razx_launcher_music", "brevomobile_launcher_music");

        SharedPreferences welcome = getSharedPreferences("endless_launcher", MODE_PRIVATE);
        migrateBooleanKey(welcome, "razx_welcome_done", "brevomobile_welcome_done");
        migrateBooleanKey(welcome, "razx_welcome_hi", "brevomobile_welcome_hi");
    }

    private void migratePreferenceFile(String oldName, String newName) {
        SharedPreferences oldPrefs = getSharedPreferences(oldName, MODE_PRIVATE);
        SharedPreferences newPrefs = getSharedPreferences(newName, MODE_PRIVATE);
        if (oldPrefs.getAll().isEmpty() || !newPrefs.getAll().isEmpty()) return;

        SharedPreferences.Editor editor = newPrefs.edit();
        for (Map.Entry<String, ?> entry : oldPrefs.getAll().entrySet()) {
            Object value = entry.getValue();
            String key = entry.getKey();
            if (value instanceof String) editor.putString(key, (String) value);
            else if (value instanceof Boolean) editor.putBoolean(key, (Boolean) value);
            else if (value instanceof Integer) editor.putInt(key, (Integer) value);
            else if (value instanceof Long) editor.putLong(key, (Long) value);
            else if (value instanceof Float) editor.putFloat(key, (Float) value);
            else if (value instanceof Set<?>) {
                Set<String> strings = new HashSet<>();
                for (Object item : (Set<?>) value) if (item instanceof String) strings.add((String) item);
                editor.putStringSet(key, strings);
            }
        }
        editor.apply();
    }

    private void migrateBooleanKey(SharedPreferences prefs, String oldKey, String newKey) {
        if (prefs.contains(oldKey) && !prefs.contains(newKey)) {
            prefs.edit().putBoolean(newKey, prefs.getBoolean(oldKey, false)).remove(oldKey).apply();
        }
    }

    /** Saves Java crashes to /storage/emulated/0/BrevoMobile/java_crash.txt (and the app folder as fallback). */
    private void writeCrashFile(Thread thread, Throwable throwable) {
        java.io.StringWriter sw = new java.io.StringWriter();
        throwable.printStackTrace(new java.io.PrintWriter(sw));
        String text = "==== " + new java.util.Date() + " | thread " + thread.getName() + "\n" + sw + "\n";
        java.io.File[] targets = {
                new java.io.File(com.razxmobile.Settings.path_cache, "java_crash.txt"),
                new java.io.File(getExternalFilesDir(null), "java_crash.txt")
        };
        for (java.io.File f : targets) {
            try {
                if (f.getParentFile() != null) f.getParentFile().mkdirs();
                try (java.io.FileWriter w = new java.io.FileWriter(f, true)) { w.write(text); }
            } catch (Throwable ignored) {
            }
        }
    }

    private void setUserProperties() {
        try {
            mFirebaseAnalytics.setUserProperty("app_version", "0.8.2.1");
            mFirebaseAnalytics.setUserProperty("device_architecture", "ARMx64");
            mFirebaseAnalytics.setUserProperty("build_type", "release");
            Log.d("GoldParaha", "User properties set successfully");
        } catch (Exception e) {
            Log.e("GoldParaha", "Error setting user properties: " + e.getMessage(), e);
        }
    }

    public FirebaseAnalytics getFirebaseAnalytics() {
        return mFirebaseAnalytics;
    }
}
