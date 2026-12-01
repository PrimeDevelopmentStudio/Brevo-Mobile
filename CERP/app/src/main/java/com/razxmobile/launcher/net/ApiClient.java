package com.razxmobile.launcher.net;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.razxmobile.Settings;
import com.razxmobile.launcher.auth.AuthManager;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Talks to server/brevomobile-api (PHP). The database password is NEVER in the app -
 * only the API address (Settings.API_BASE_URL). If that address is empty the launcher
 * keeps working in local-only mode.
 */
public final class ApiClient {

    public interface Callback { void done(boolean ok, String message, JSONObject data); }

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ApiClient() {}

    public static boolean enabled() {
        String u = Settings.API_BASE_URL;
        return u != null && (u.startsWith("https://") || u.startsWith("http://"));
    }

    /** Builds {"k":"v",...} without checked exceptions. */
    public static JSONObject body(Object... kv) {
        JSONObject o = new JSONObject();
        try {
            for (int i = 0; i + 1 < kv.length; i += 2) o.put(String.valueOf(kv[i]), kv[i + 1]);
        } catch (Exception ignored) {
        }
        return o;
    }

    /** Callback always runs on the main thread. */
    public static void call(Context ctx, String action, JSONObject payload, boolean auth, Callback cb) {
        final Context app = ctx.getApplicationContext();
        final String token = auth ? AuthManager.getToken(app) : null;
        final JSONObject req = payload == null ? new JSONObject() : payload;

        IO.execute(() -> {
            boolean ok = false;
            String msg = "Cannot reach the server. Check your connection.";
            JSONObject data = null;
            HttpURLConnection con = null;
            try {
                req.put("action", action);
                if (token != null) req.put("token", token);

                con = (HttpURLConnection) new URL(Settings.API_BASE_URL).openConnection();
                con.setConnectTimeout(8000);
                con.setReadTimeout(12000);
                con.setRequestMethod("POST");
                con.setDoOutput(true);
                con.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                byte[] out = req.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = con.getOutputStream()) { os.write(out); }

                int code = con.getResponseCode();
                InputStream is = code >= 400 ? con.getErrorStream() : con.getInputStream();
                String text = is == null ? "" : read(is);
                try {
                    JSONObject json = new JSONObject(text);
                    ok = json.optBoolean("ok", false);
                    if (ok) { data = json.optJSONObject("data"); msg = null; }
                    else msg = json.optString("error", "Request failed (" + code + ")");
                    if (code == 401) msg = "Session expired, please log in again";
                } catch (Exception parse) {
                    msg = "Unexpected server answer (" + code + "). Is the API address correct?";
                }
            } catch (Exception e) {
                // keep the default "cannot reach" message
            } finally {
                if (con != null) con.disconnect();
            }
            final boolean fOk = ok;
            final String fMsg = msg;
            final JSONObject fData = data == null ? new JSONObject() : data;
            MAIN.post(() -> { if (cb != null) cb.done(fOk, fMsg, fData); });
        });
    }

    private static String read(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[2048];
        int n, total = 0;
        while ((n = is.read(buf)) > 0 && total < 65536) { bos.write(buf, 0, n); total += n; }
        return bos.toString("UTF-8");
    }
}
