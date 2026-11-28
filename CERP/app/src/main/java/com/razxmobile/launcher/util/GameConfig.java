package com.razxmobile.launcher.util;

import com.razxmobile.Settings;

import org.ini4j.Wini;

import java.io.File;

/**
 * Safe read/write access to SAMP/settings.ini (read by the native client on start).
 * Never throws; returns defaults / false if the game files are not installed yet.
 */
public final class GameConfig {

    private GameConfig() {}

    private static File file() {
        return new File(Settings.path_settings);
    }

    public static boolean exists() {
        return file().exists();
    }

    public static String getString(String section, String key, String def) {
        if (!exists()) return def;
        try {
            Wini w = new Wini(file());
            String v = w.get(section, key);
            return v == null ? def : v.trim();
        } catch (Exception e) {
            return def;
        }
    }

    public static boolean getBool(String section, String key, boolean def) {
        String v = getString(section, key, null);
        if (v == null || v.isEmpty()) return def;
        return v.equals("1") || v.equalsIgnoreCase("true") || v.equalsIgnoreCase("yes") || v.equalsIgnoreCase("on");
    }

    public static int getInt(String section, String key, int def) {
        try {
            String v = getString(section, key, null);
            return v == null || v.isEmpty() ? def : Integer.parseInt(v);
        } catch (Exception e) {
            return def;
        }
    }

    /** Writes key/value pairs into one section. Pairs: key1, value1, key2, value2 ... */
    public static boolean put(String section, Object... pairs) {
        if (!exists() || pairs.length % 2 != 0) return false;
        try {
            Wini w = new Wini(file());
            for (int i = 0; i < pairs.length; i += 2) {
                w.put(section, String.valueOf(pairs[i]), String.valueOf(pairs[i + 1]));
            }
            w.store();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean putBool(String section, String key, boolean value) {
        return put(section, key, value ? "1" : "0");
    }

    /** Puts every launcher-editable option back to its default. Nickname, server and ticket are kept. */
    public static boolean resetDefaults() {
        if (!exists()) return false;
        boolean ok = put("gui",
                "fps", "0",
                "FPSInfo", "1",
                "androidkeyboard", "1",
                "VoiceChatEnable", "0",
                "FontSize", "30",
                "ChatMaxMessages", "8",
                "newgraphics", "0");
        return put("client", "autoaim", "0") && ok;
    }

    /** Everything the game client needs to log the character in automatically. */
    public static boolean writeCharacter(String name, String key, int sex, int age, int region, String email) {
        return put("client",
                "name", name,
                "charkey", key == null ? "" : key,
                "sex", sex,
                "age", age,
                "region", region,
                "email", email == null ? "" : email);
    }

    public static String getNickname() {
        return getString("client", "name", "");
    }

    public static boolean setNickname(String name) {
        return put("client", "name", name);
    }

    public static boolean setServer(String host, int port) {
        return put("client", "host", host, "port", port);
    }
}
