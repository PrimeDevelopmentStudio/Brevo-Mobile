package com.razxmobile.launcher.utils;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.util.Log;
import android.view.View;

import com.razxmobile.Settings;

import org.ini4j.Wini;

import java.io.IOException;
import java.text.DecimalFormat;
import java.io.File;
import java.util.LinkedList;
import java.util.List;

public class Utils {
	public static final long GB = 1073741824;
    public static final long KB = 1024;
    public static final long MB = 1048576;


    // ------------------------------------------------
    public static int DOWNLOAD_GAME = 0;
    public static  int DOWNLOAD_APK = 1;
    public static int DOWNLOAD_UPDATE = 2;
    static int DownloadType = -1;

    public static int getDownloadType() {
        return DownloadType;
    }
    public static int setDownloadType(int value)
    {
        return DownloadType = value;
    }
    public static Boolean getReverserFinal() {
        return true;
    }

    /** Files the game cannot start without (the game crashes in CText::Load if TEXT/AMERICAN.GXT is missing). */
    public static final String[] ESSENTIAL_FILES = { "TEXT/AMERICAN.GXT", "SAMP/settings.ini" };

    /**
     * If TEXT/AMERICAN.GXT is missing, puts a minimal placeholder (app assets/razx/AMERICAN.GXT) there so the
     * game does not crash in CText::Load. Game texts that come from that file stay empty until the real file is added.
     * @return true if the placeholder was installed now
     */
    public static boolean installFallbackTextIfMissing(android.content.Context ctx) {
        File found = findIgnoreCase(Settings.path_cache, "TEXT/AMERICAN.GXT");
        if (found != null && found.isFile() && found.length() > 0) return false;
        File target = new File(Settings.path_cache, "TEXT/AMERICAN.GXT");
        try {
            File dir = target.getParentFile();
            if (dir != null && !dir.exists() && !dir.mkdirs()) return false;
            try (java.io.InputStream in = ctx.getAssets().open("razx/AMERICAN.GXT");
                 java.io.OutputStream out = new java.io.FileOutputStream(target)) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            android.util.Log.w("Brevo Mobile", "TEXT/AMERICAN.GXT was missing - placeholder installed");
            return true;
        } catch (Exception e) {
            android.util.Log.e("Brevo Mobile", "Could not install the placeholder text file", e);
            return false;
        }
    }

    /** Returns the first essential game file that is missing, or null if all are there. */
    public static String missingEssentialFile() {
        for (String f : ESSENTIAL_FILES) {
            File file = findIgnoreCase(Settings.path_cache, f);
            if (file == null || !file.isFile() || file.length() == 0) return f;
        }
        return null;
    }

    /** Finds base/relPath with any upper/lower case ("TEXT/AMERICAN.GXT" also finds "Text/american.gxt"). */
    public static File findIgnoreCase(String base, String relPath) {
        File cur = new File(base);
        for (String part : relPath.split("/")) {
            if (part.isEmpty()) continue;
            File exact = new File(cur, part);
            if (exact.exists()) { cur = exact; continue; }
            String[] list = cur.list();
            if (list == null) return null;
            File match = null;
            for (String n : list) if (n.equalsIgnoreCase(part)) { match = new File(cur, n); break; }
            if (match == null) return null;
            cur = match;
        }
        return cur;
    }

    /** One-time move of the old game folder (/Brilliant) to /RazxMobile. Same storage, so it is instant. */
    public static void migrateOldGameFolder() {
        try {
            File oldDir = new File(android.os.Environment.getExternalStorageDirectory(), "RazxMobile");
            if (!oldDir.isDirectory()) oldDir = new File(android.os.Environment.getExternalStorageDirectory(), "Brilliant");
            File newDir = new File(Settings.path_cache);
            if (oldDir.isDirectory() && !newDir.exists() && !oldDir.renameTo(newDir))
                android.util.Log.w("Brevo Mobile", "Could not move the old game folder to " + newDir);
        } catch (Exception ignored) {
        }
    }

    public static boolean isGameInstalled() {
        migrateOldGameFolder();
        if (missingEssentialFile() != null) return false;
        File anim = new File(Settings.path_cache + "anim/");
        File audio = new File(Settings.path_cache + "audio/");
        File data = new File(Settings.path_cache + "data/");
        File models = new File(Settings.path_cache + "models/");
        File texdb = new File(Settings.path_cache + "texdb/");
        File samp = new File(Settings.path_cache + "SAMP/", "settings.ini");

        return anim.exists()
                && audio.exists()
                && data.exists()
                && models.exists()
                && texdb.exists()
                && samp.exists();
    }

    static String PlayerNameTemp;
    public static String getPlayerName() {
        try {
            Wini w = new Wini(new File(Settings.path_settings));
            PlayerNameTemp = w.get("client", "name");
            w.store();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return PlayerNameTemp;
    }

	public static void delete(File file) {
        if (file.exists()) {
            if (file.isDirectory()) {
                for (File f : file.listFiles()) {
                    delete(f);
                }
            }
            file.delete();
        }
    }

    public static void ShowView(View view, boolean isAnim) {
        if (view == null) {
            return;
        }
        view.setVisibility(View.VISIBLE);
        if (isAnim) {
            fadeIn(view);
        } else {
            view.setAlpha(1.0f);
        }
    }

    public static void HideView(View view, boolean isAnim) {
        if (view == null) {
            return;
        }
        if (!isAnim) {
            view.setAlpha(0.0f);
            view.setVisibility(View.GONE);
            return;
        }
        fadeOut(view);
    }

    private static void fadeIn(View view) {
        if (view == null) {
            return;
        }
        view.animate().setDuration(1000L).setListener(null).alpha(1.0f);
    }

    private static void fadeOut(final View view) {
        if (view == null) {
            return;
        }
        view.animate().setDuration(1000L).setListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                view.setVisibility(View.GONE);
                super.onAnimationEnd(animation);
            }
        }).alpha(0.0f);
    }

    public static long getFileSize(File file) {
        File[] listFiles;
        if (file == null || !file.exists()) {
            return 0L;
        }
        if (!file.isDirectory()) {
            return file.length();
        }
        List<File> dirs = new LinkedList<>();
        dirs.add(file);
        long result = 0;
        while (!dirs.isEmpty()) {
            File dir = dirs.remove(0);
            if (dir.exists() && (listFiles = dir.listFiles()) != null && listFiles.length != 0) {
                for (File child : listFiles) {
                    result += child.length();
                    if (child.isDirectory()) {
                        dirs.add(child);
                    }
                }
            }
        }
        return result;
    }

    public static String bytesIntoHumanReadable(long value) {
        long[] dividers = {1073741824, 1048576, 1024, 1};
        String[] units = {"GB", "MB", "KB", "B"};
        if (value < 1) {
            Log.i("BR-RP", "Invalid file size: " + value);
            value = 0;
        }
        for (int i = 0; i < dividers.length; i++) {
            long divider = dividers[i];
            if (value >= divider) {
                String result = format(value, divider, units[i]);
                return result;
            }
        }
        return null;
    }

    private static String format(long value, long divider, String unit) {
        double result = value;
        if (divider > 1) {
            result /= divider;
        }
        return new DecimalFormat("#,##0.#").format(result) + " " + unit;
    }
}