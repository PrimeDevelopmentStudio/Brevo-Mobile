package com.razxmobile.launcher.auth;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Patterns;

import java.security.SecureRandom;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * E-mail account handling for the launcher.
 *
 * IMPORTANT: accounts are stored ON THIS DEVICE only (passwords are salted + hashed with
 * PBKDF2, never stored in plain text). There is no server-side account API in this
 * project, so the same account does not exist on another phone. To use a real backend,
 * replace the bodies of {@link #register} / {@link #login} with your HTTP calls - the
 * activities only use this class' public methods.
 */
public final class AuthManager {

    public static final int MIN_PASSWORD = 6;

    private static final String PREFS = "brevomobile_auth";
    private static final String KEY_SESSION = "session_email";
    private static final String KEY_ACC = "acc_";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_REMOTE_SEEN = "remote_seen";
    private static final int ITERATIONS = 12000;
    private static final int KEY_BITS = 256;

    public static final class Result {
        public final boolean ok;
        public final String message;
        Result(boolean ok, String message) { this.ok = ok; this.message = message; }
        static Result ok() { return new Result(true, null); }
        static Result fail(String m) { return new Result(false, m); }
    }

    private AuthManager() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.US);
    }

    public static boolean isValidEmail(String email) {
        String e = normalize(email);
        return !e.isEmpty() && e.length() <= 120 && Patterns.EMAIL_ADDRESS.matcher(e).matches();
    }

    public static boolean isLoggedIn(Context c) {
        String email = getCurrentEmail(c);
        return email != null && (prefs(c).contains(KEY_ACC + email) || getToken(c) != null);
    }

    public static void setGuestSession(Context c) {
        prefs(c).edit()
                .putString(KEY_SESSION, "guest@brevomobile.local")
                .remove(KEY_TOKEN)
                .apply();
    }

    public static String getToken(Context c) {
        return prefs(c).getString(KEY_TOKEN, null);
    }

    /** Called after the server accepted register/login. */
    public static void setRemoteSession(Context c, String email, String token) {
        prefs(c).edit().putString(KEY_SESSION, normalize(email)).putString(KEY_TOKEN, token)
                .putBoolean(KEY_REMOTE_SEEN, true).apply();
    }

    public static String getCurrentEmail(Context c) {
        return prefs(c).getString(KEY_SESSION, null);
    }

    public static boolean hasAnyAccount(Context c) {
        if (prefs(c).getBoolean(KEY_REMOTE_SEEN, false)) return true;
        for (String k : prefs(c).getAll().keySet()) {
            if (k.startsWith(KEY_ACC)) return true;
        }
        return false;
    }

    public static Result register(Context c, String emailRaw, String password, String confirm) {
        String email = normalize(emailRaw);
        if (!isValidEmail(email)) return Result.fail("Enter a valid e-mail address");
        if (password == null || password.length() < MIN_PASSWORD)
            return Result.fail("Password must be at least " + MIN_PASSWORD + " characters");
        if (!password.equals(confirm)) return Result.fail("Passwords do not match");
        if (prefs(c).contains(KEY_ACC + email)) return Result.fail("An account with this e-mail already exists");

        String record = makeRecord(password);
        if (record == null) return Result.fail("Could not create the account, try again");

        prefs(c).edit()
                .putString(KEY_ACC + email, record)
                .putString(KEY_SESSION, email)
                .apply();
        return Result.ok();
    }

    public static Result login(Context c, String emailRaw, String password) {
        String email = normalize(emailRaw);
        if (!isValidEmail(email)) return Result.fail("Enter a valid e-mail address");
        if (password == null || password.isEmpty()) return Result.fail("Enter your password");

        String record = prefs(c).getString(KEY_ACC + email, null);
        if (record == null) return Result.fail("No account found for this e-mail");
        if (!verify(record, password)) return Result.fail("Wrong password");

        prefs(c).edit().putString(KEY_SESSION, email).apply();
        return Result.ok();
    }

    public static Result changePassword(Context c, String oldPassword, String newPassword) {
        String email = getCurrentEmail(c);
        if (email == null) return Result.fail("Not logged in");
        String record = prefs(c).getString(KEY_ACC + email, null);
        if (record == null || !verify(record, oldPassword)) return Result.fail("Current password is wrong");
        if (newPassword == null || newPassword.length() < MIN_PASSWORD)
            return Result.fail("New password must be at least " + MIN_PASSWORD + " characters");
        String newRecord = makeRecord(newPassword);
        if (newRecord == null) return Result.fail("Could not change the password");
        prefs(c).edit().putString(KEY_ACC + email, newRecord).apply();
        return Result.ok();
    }

    public static void logout(Context c) {
        prefs(c).edit().remove(KEY_SESSION).remove(KEY_TOKEN).apply();
    }

    public static void deleteCurrentAccount(Context c) {
        String email = getCurrentEmail(c);
        if (email == null) return;
        prefs(c).edit().remove(KEY_ACC + email).remove(KEY_SESSION).remove(KEY_TOKEN).apply();
    }

    // ---------------------------------------------------------------------------------

    private static String makeRecord(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            byte[] hash = pbkdf2(password, salt);
            return Base64.encodeToString(salt, Base64.NO_WRAP) + ":" + Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean verify(String record, String password) {
        try {
            String[] parts = record.split(":");
            if (parts.length != 2) return false;
            byte[] salt = Base64.decode(parts[0], Base64.NO_WRAP);
            byte[] expected = Base64.decode(parts[1], Base64.NO_WRAP);
            byte[] actual = pbkdf2(password, salt);
            if (actual.length != expected.length) return false;
            int diff = 0;
            for (int i = 0; i < actual.length; i++) diff |= actual[i] ^ expected[i];
            return diff == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] pbkdf2(String password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
