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
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.analytics.FirebaseAnalytics;

public class RazxApp extends Application {
    private FirebaseAnalytics mFirebaseAnalytics;

    @Override
    public void onCreate() {
        super.onCreate();
        com.razxmobile.launcher.util.LauncherMusic.install(this);   // Razx Mobile RP launcher theme
        com.razxmobile.launcher.util.RazxFx.install(this);          // Razx Mobile RP screen motion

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

    /** Saves Java crashes to /storage/emulated/0/RazxMobile/java_crash.txt (and the app folder as fallback). */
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
