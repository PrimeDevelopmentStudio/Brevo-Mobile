package com.razxmobile.launcher.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.razxmobile.launcher.auth.AuthManager;

/** Three character slots per account (Name_Surname), stored on the device. */
public final class CharacterStore {

    public static final int SLOTS = 3;
    private static final String PREFS = "brevomobile_characters";

    private CharacterStore() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String owner(Context c) {
        String e = AuthManager.getCurrentEmail(c);
        return e == null ? "guest" : e;
    }

    public static String getName(Context c, int slot) {
        if (slot < 0 || slot >= SLOTS) return null;
        String v = prefs(c).getString(owner(c) + "|slot" + slot, null);
        return (v == null || v.isEmpty()) ? null : v;
    }

    public static void setName(Context c, int slot, String name) {
        if (slot < 0 || slot >= SLOTS) return;
        prefs(c).edit().putString(owner(c) + "|slot" + slot, name).apply();
    }

    public static void clear(Context c, int slot) {
        if (slot < 0 || slot >= SLOTS) return;
        SharedPreferences.Editor e = prefs(c).edit();
        removeSlotData(e, owner(c), slot);
        if (getSelected(c) == slot) e.remove(owner(c) + "|selected");
        e.apply();
    }

    // ---- profile (gender / age / region) + character key, set when the character is created ----

    public static final String[] REGIONS = {
            "America", "Italy", "Germany", "Spain", "France", "Russia", "China", "Japan", "India", "Africa"
    };

    public static void setProfile(Context c, int slot, int gender, int age, int region) {
        if (slot < 0 || slot >= SLOTS) return;
        String o = owner(c) + "|slot" + slot;
        prefs(c).edit().putInt(o + "|gender", gender).putInt(o + "|age", age).putInt(o + "|region", region).apply();
    }

    public static int getGender(Context c, int slot) { return prefs(c).getInt(owner(c) + "|slot" + slot + "|gender", 0); }
    public static int getAge(Context c, int slot) { return prefs(c).getInt(owner(c) + "|slot" + slot + "|age", 0); }
    public static int getRegion(Context c, int slot) { return prefs(c).getInt(owner(c) + "|slot" + slot + "|region", 0); }

    /** "Male · 21 · India" (empty if the character was created before profiles existed) */
    public static String describe(Context c, int slot) {
        int g = getGender(c, slot), a = getAge(c, slot), r = getRegion(c, slot);
        if (g == 0 || a == 0 || r < 1 || r > REGIONS.length) return "";
        return (g == 2 ? "Female" : "Male") + " · " + a + " · " + REGIONS[r - 1];
    }

    public static void setKey(Context c, int slot, String key) {
        if (slot < 0 || slot >= SLOTS) return;
        prefs(c).edit().putString(owner(c) + "|slot" + slot + "|key", key).apply();
    }

    /** Character key for automatic in-game login; created on first use if missing. */
    public static String getOrCreateKey(Context c, int slot) {
        String k = prefs(c).getString(owner(c) + "|slot" + slot + "|key", null);
        if (k == null || k.length() < 16) {
            k = newKey();
            setKey(c, slot, k);
        }
        return k;
    }

    public static String newKey() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
        java.security.SecureRandom r = new java.security.SecureRandom();
        StringBuilder sb = new StringBuilder(24);
        for (int i = 0; i < 24; i++) sb.append(alphabet.charAt(r.nextInt(alphabet.length())));
        return sb.toString();
    }

    private static void removeSlotData(SharedPreferences.Editor e, String o, int slot) {
        String p = o + "|slot" + slot;
        e.remove(p).remove(p + "|gender").remove(p + "|age").remove(p + "|region").remove(p + "|key");
    }

    public static int getSelected(Context c) {
        return prefs(c).getInt(owner(c) + "|selected", -1);
    }

    public static void setSelected(Context c, int slot) {
        prefs(c).edit().putInt(owner(c) + "|selected", slot).apply();
    }

    public static int count(Context c) {
        int n = 0;
        for (int i = 0; i < SLOTS; i++) if (getName(c, i) != null) n++;
        return n;
    }

    public static boolean nameUsed(Context c, String name) {
        for (int i = 0; i < SLOTS; i++) {
            String n = getName(c, i);
            if (n != null && n.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    public static void deleteAllForCurrent(Context c) {
        SharedPreferences.Editor e = prefs(c).edit();
        String o = owner(c);
        for (int i = 0; i < SLOTS; i++) removeSlotData(e, o, i);
        e.remove(o + "|selected").apply();
    }

    /** "vlad" -> "Vlad" (latin letters only) */
    public static String capitalizePart(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char ch : s.trim().toCharArray()) if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')) sb.append(ch);
        if (sb.length() == 0) return "";
        String t = sb.toString().toLowerCase(java.util.Locale.US);
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    /** SA-MP style nickname: Name_Surname, latin letters, each part capitalised, 3..24 chars. */
    public static String validate(String name) {
        if (name == null) return "Enter a name";
        name = name.trim();
        if (name.length() < 5 || name.length() > 24) return "Name must be 5-24 characters long";
        if (!name.matches("[A-Z][a-z]{1,15}_[A-Z][a-z]{1,15}"))
            return "Use the format Name_Surname (latin letters, both capitalised)";
        return null;
    }
}
