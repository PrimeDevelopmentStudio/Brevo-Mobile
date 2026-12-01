package com.razxmobile.launcher.network;

import android.os.StatFs;
import android.util.Log;

import com.razxmobile.Settings;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * BrevoMobile RP: installs the whole game cache from ONE zip file (e.g. a GitHub Release).
 *
 *  1. Reads the wanted cache version (Settings.CACHE_ZIP_VERSION, or cache.json if CACHE_INFO_URL is set).
 *  2. Same version already installed -> nothing to do, the game starts.
 *  3. Otherwise downloads the zip to BrevoMobile/cache.zip.part (resumes after a lost connection),
 *     checks it, extracts everything into BrevoMobile/, deletes the zip and saves the version.
 *
 * Runs on its own thread; every Listener call comes from that thread (use runOnUiThread).
 */
public class ZipCacheInstaller {

    private static final String TAG = "BrevoMobileCache";
    private static final String VERSION_FILE = "cache_version.txt";
    private static final String PART_FILE = "cache.zip.part";
    private static final String PART_INFO_FILE = "cache.zip.part.info";

    /** Player files that must survive a cache update (only written if they do not exist yet). */
    private static final String[] KEEP_IF_EXISTS = {
            "SAMP/settings.ini", "gta_sa.set", "SAMPtelem.set", "gtasatelem.set", "Adjustable.cfg"
    };

    public interface Listener {
        /** stage: "check", "download", "verify", "extract". percent 0-100. text = line to show. */
        void onProgress(String stage, int percent, String text);
        void onDone(boolean downloadedNow);
        void onError(String message);
    }

    /** True when a zip URL or cache.json is configured, i.e. zip mode is on. */
    public static boolean isEnabled() {
        return !Settings.CACHE_ZIP_URL.isEmpty() || !Settings.CACHE_INFO_URL.isEmpty();
    }

    /** Forget the installed version -> next start downloads the full cache again. */
    public static void forceReinstall() {
        //noinspection ResultOfMethodCallIgnored
        new File(Settings.GAME_PATH, VERSION_FILE).delete();
    }

    private final File gameDir = new File(Settings.GAME_PATH);
    private final Listener listener;
    private volatile boolean cancelled = false;
    private Thread thread;
    private int installedVersion = 0;
    private boolean freshSettings = false;   // settings.ini came from the zip now (not the player's own)

    public ZipCacheInstaller(Listener listener) {
        this.listener = listener;
    }

    public void start() {
        thread = new Thread(this::run, "BrevoMobileCacheInstaller");
        thread.start();
    }

    /** Stops the work. A half-downloaded zip is kept and continues next time. */
    public void cancel() {
        cancelled = true;
        if (thread != null) thread.interrupt();
    }

    // ------------------------------------------------------------------------------------------

    private static class CancelledException extends IOException {
        CancelledException() { super("cancelled"); }
    }

    /** Errors where trying again does not help (wrong link, no space). */
    private static class FatalException extends IOException {
        FatalException(String m) { super(m); }
    }

    private static class Target {
        int version;
        String url;
        String sha256;   // optional, lower case hex
    }

    private void run() {
        try {
            if (!gameDir.exists() && !gameDir.mkdirs())
                throw new IOException("Cannot create the game folder " + gameDir
                        + ". Allow storage access for the app and try again.");

            listener.onProgress("check", 0, "Checking game files...");
            Target target = readTarget();

            int installed = readInstalledVersion();
            installedVersion = installed;
            if (installed >= target.version && com.razxmobile.launcher.utils.Utils.missingEssentialFile() == null) {
                Log.i(TAG, "Cache v" + installed + " already installed");
                listener.onDone(false);
                return;
            }
            Log.i(TAG, "Installed cache v" + installed + ", need v" + target.version + " from " + target.url);

            File zip = download(target);
            checkCancelled();

            if (target.sha256 != null && !target.sha256.isEmpty()) {
                listener.onProgress("verify", 0, "Verifying download...");
                String hash = sha256(zip);
                if (!hash.equalsIgnoreCase(target.sha256)) {
                    deletePart();
                    throw new IOException("The downloaded file is damaged (hash does not match). Tap to download again.");
                }
            }

            extract(zip);
            checkCancelled();
            if (freshSettings) fixSettingsFromZip();

            deletePart();
            writeInstalledVersion(target);
            Log.i(TAG, "Cache v" + target.version + " installed");
            listener.onDone(true);
        } catch (CancelledException e) {
            Log.i(TAG, "Install cancelled");
        } catch (Exception e) {
            Log.e(TAG, "Install failed", e);
            if (!cancelled) {
                String msg = e.getMessage();
                listener.onError(msg == null || msg.isEmpty() ? e.toString() : msg);
            }
        }
    }

    private void checkCancelled() throws CancelledException {
        if (cancelled || Thread.currentThread().isInterrupted()) throw new CancelledException();
    }

    // ---------------------------------------------------------------- version / cache.json

    private Target readTarget() {
        Target t = new Target();
        t.version = Settings.CACHE_ZIP_VERSION;
        t.url = Settings.CACHE_ZIP_URL;
        t.sha256 = Settings.CACHE_ZIP_SHA256;

        if (!Settings.CACHE_INFO_URL.isEmpty()) {
            try {
                // ?t=... so a phone / CDN cache never serves an old cache.json
                String sep = Settings.CACHE_INFO_URL.contains("?") ? "&" : "?";
                JSONObject j = new JSONObject(httpGetText(Settings.CACHE_INFO_URL + sep + "t=" + System.currentTimeMillis()));
                if (j.has("version")) t.version = j.getInt("version");
                if (!j.optString("url").isEmpty()) t.url = j.optString("url");
                t.sha256 = j.optString("sha256", t.sha256);
            } catch (Exception e) {
                Log.w(TAG, "cache.json not available, using the values from Settings.java", e);
            }
        }
        return t;
    }

    private int readInstalledVersion() {
        File f = new File(gameDir, VERSION_FILE);
        if (!f.isFile()) return 0;
        try {
            String s = new String(readAll(new FileInputStream(f)), StandardCharsets.UTF_8).trim();
            return Integer.parseInt(s.split("\\s+")[0]);
        } catch (Exception e) {
            return 0;
        }
    }

    private void writeInstalledVersion(Target t) throws IOException {
        try (OutputStream out = new FileOutputStream(new File(gameDir, VERSION_FILE))) {
            out.write((t.version + "\n" + t.url + "\n").getBytes(StandardCharsets.UTF_8));
        }
    }

    // ---------------------------------------------------------------- download

    private File download(Target t) throws IOException {
        if (t.url == null || t.url.isEmpty())
            throw new IOException("Cache download link is not set (Settings.CACHE_ZIP_URL).");

        File part = new File(gameDir, PART_FILE);
        File info = new File(gameDir, PART_INFO_FILE);
        String wanted = t.version + "|" + t.url;

        // A half-download of another version/link is useless -> start over.
        String have = info.isFile() ? new String(readAll(new FileInputStream(info)), StandardCharsets.UTF_8).trim() : "";
        if (part.exists() && !wanted.equals(have)) {
            //noinspection ResultOfMethodCallIgnored
            part.delete();
        }
        try (OutputStream o = new FileOutputStream(info)) {
            o.write(wanted.getBytes(StandardCharsets.UTF_8));
        }

        IOException last = null;
        for (int attempt = 1; attempt <= 5; attempt++) {
            checkCancelled();
            try {
                if (downloadOnce(t.url, part)) return part;
            } catch (CancelledException | FatalException e) {
                throw e;
            } catch (IOException e) {
                last = e;
                Log.w(TAG, "Download attempt " + attempt + " failed", e);
                listener.onProgress("download", -1, "Connection lost, retrying (" + attempt + "/5)...");
                try {
                    Thread.sleep(3000L * attempt);
                } catch (InterruptedException ie) {
                    throw new CancelledException();
                }
            }
        }
        throw new IOException("Download failed. Check your internet and tap to try again."
                + (last != null ? " (" + last.getMessage() + ")" : ""));
    }

    /** @return true when the file is complete */
    private boolean downloadOnce(String urlStr, File part) throws IOException {
        long have = part.exists() ? part.length() : 0;

        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setInstanceFollowRedirects(true);   // GitHub sends a redirect to its file server
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "BrevoMobile-Launcher");
        c.setRequestProperty("Accept-Encoding", "identity");
        if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");

        try {
            int code = c.getResponseCode();
            if (code == 416 && have > 0) {
                // already have the whole file
                return true;
            }
            boolean resume;
            if (code == HttpURLConnection.HTTP_PARTIAL && have > 0) {
                resume = true;
            } else if (code == HttpURLConnection.HTTP_OK) {
                resume = false;          // server ignored Range -> from zero
                have = 0;
            } else if (code == 404) {
                throw new FatalException("Cache file not found on the server (404). Check Settings.CACHE_ZIP_URL.");
            } else if (code >= 400 && code < 500) {
                throw new FatalException("Server refused the cache download (" + code + ").");
            } else {
                throw new IOException("Server answered " + code);
            }

            long remaining = c.getContentLengthLong();
            long total = remaining > 0 ? have + remaining : -1;

            // Space: rest of the zip + the unpacked files (about 3x the zip) + a little extra.
            // On an update the old files get overwritten, so only the zip itself needs room.
            if (total > 0) {
                long need = (total - have) + (installedVersion > 0 ? 0 : total * 3) + 100L * 1024 * 1024;
                long free = freeBytes();
                if (free > 0 && free < need)
                    throw new FatalException("Not enough free space: need about " + mb(need) + " MB, phone has "
                            + mb(free) + " MB free. Free some space and tap to try again.");
            }

            byte[] buf = new byte[64 * 1024];
            long done = have;
            long startTime = System.currentTimeMillis();
            long startBytes = done;
            long lastUi = 0;

            try (InputStream in = new BufferedInputStream(c.getInputStream(), 64 * 1024);
                 OutputStream out = new BufferedOutputStream(new FileOutputStream(part, resume), 256 * 1024)) {
                int n;
                while ((n = in.read(buf)) != -1) {
                    checkCancelled();
                    out.write(buf, 0, n);
                    done += n;

                    long now = System.currentTimeMillis();
                    if (now - lastUi > 300) {
                        lastUi = now;
                        double secs = Math.max(1, (now - startTime) / 1000.0);
                        double speed = (done - startBytes) / secs;   // bytes/s
                        String text;
                        int pct;
                        if (total > 0) {
                            pct = (int) (done * 100 / total);
                            String eta = speed > 0 ? " - " + time((long) ((total - done) / speed)) + " left" : "";
                            text = String.format(Locale.US, "Downloading game files %d / %d MB (%.1f MB/s)%s",
                                    mb(done), mb(total), speed / (1024 * 1024), eta);
                        } else {
                            pct = -1;
                            text = String.format(Locale.US, "Downloading game files %d MB", mb(done));
                        }
                        listener.onProgress("download", pct, text);
                    }
                }
            }

            if (total > 0 && part.length() < total)
                throw new IOException("Download stopped early (" + mb(part.length()) + " of " + mb(total) + " MB)");
            listener.onProgress("download", 100, "Download complete");
            return true;
        } finally {
            c.disconnect();
        }
    }

    // ---------------------------------------------------------------- extract

    private void extract(File zipFile) throws IOException {
        listener.onProgress("extract", 0, "Preparing to unpack...");

        ZipFile zip;
        try {
            zip = new ZipFile(zipFile);
        } catch (IOException e) {
            deletePart();
            throw new IOException("The downloaded file is damaged. Tap to download again.");
        }

        try {
            List<ZipEntry> entries = new ArrayList<>();
            long totalBytes = 0;
            for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                entries.add(e);
                if (!e.isDirectory() && e.getSize() > 0) totalBytes += e.getSize();
            }

            // Space check with the real unpacked size.
            long free = freeBytes();
            if (installedVersion == 0 && free > 0 && free < totalBytes + 50L * 1024 * 1024)
                throw new FatalException("Not enough free space to unpack: need " + mb(totalBytes)
                        + " MB, phone has " + mb(free) + " MB free.");

            String strip = commonRootFolder(entries);   // e.g. "Brilliant/" -> files go straight into BrevoMobile/
            String canonicalRoot = gameDir.getCanonicalPath() + File.separator;

            byte[] buf = new byte[64 * 1024];
            long doneBytes = 0;
            long lastUi = 0;
            int fileNo = 0;

            for (ZipEntry e : entries) {
                checkCancelled();
                String name = e.getName().replace('\\', '/');
                if (strip != null && name.startsWith(strip)) name = name.substring(strip.length());
                while (name.startsWith("/")) name = name.substring(1);
                if (name.isEmpty()) continue;

                File out = new File(gameDir, name);
                // never write outside BrevoMobile/ ("../" in a bad zip)
                if (!(out.getCanonicalPath() + (e.isDirectory() ? File.separator : "")).startsWith(canonicalRoot)
                        && !out.getCanonicalPath().equals(gameDir.getCanonicalPath()))
                    throw new IOException("Bad file name in the zip: " + e.getName());

                if (e.isDirectory()) {
                    //noinspection ResultOfMethodCallIgnored
                    out.mkdirs();
                    continue;
                }
                fileNo++;

                if (isLogFile(name) || (keepIfExists(name) && out.isFile() && out.length() > 0)) {
                    doneBytes += Math.max(0, e.getSize());
                    continue;
                }

                if (name.equalsIgnoreCase("SAMP/settings.ini")) freshSettings = true;
                File parent = out.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs())
                    throw new IOException("Cannot create folder " + parent);

                CRC32 crc = new CRC32();
                try (InputStream in = zip.getInputStream(e);
                     OutputStream os = new BufferedOutputStream(new FileOutputStream(out), 256 * 1024)) {
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        checkCancelled();
                        os.write(buf, 0, n);
                        crc.update(buf, 0, n);
                        doneBytes += n;

                        long now = System.currentTimeMillis();
                        if (now - lastUi > 300) {
                            lastUi = now;
                            int pct = totalBytes > 0 ? (int) (doneBytes * 100 / totalBytes) : 0;
                            listener.onProgress("extract", pct, String.format(Locale.US,
                                    "Unpacking game files %d / %d (%d%%)", fileNo, entries.size(), pct));
                        }
                    }
                }
                if (e.getCrc() != -1 && crc.getValue() != e.getCrc()) {
                    zip.close();
                    deletePart();
                    throw new IOException("Damaged file in the download (" + name + "). Tap to download again.");
                }
            }
            listener.onProgress("extract", 100, "Unpacking complete");
        } finally {
            try {
                zip.close();
            } catch (IOException ignored) {
            }
        }
    }

    /** "Brilliant/" when every entry is inside that one folder, otherwise null. */
    private static String commonRootFolder(List<ZipEntry> entries) {
        String root = null;
        for (ZipEntry e : entries) {
            String n = e.getName().replace('\\', '/');
            int slash = n.indexOf('/');
            if (slash <= 0) return null;                  // a file at the top -> no wrapper folder
            String first = n.substring(0, slash + 1);
            if (root == null) root = first;
            else if (!root.equals(first)) return null;
        }
        if (root == null) return null;
        // A real game folder at the top (e.g. only "SAMP/") is not a wrapper.
        String r = root.toLowerCase(Locale.US);
        if (r.equals("samp/") || r.equals("models/") || r.equals("data/") || r.equals("texdb/")
                || r.equals("audio/") || r.equals("anim/") || r.equals("text/")) return null;
        return root;
    }

    private static boolean keepIfExists(String name) {
        for (String k : KEEP_IF_EXISTS) if (k.equalsIgnoreCase(name)) return true;
        return false;
    }

    /** Logs / crash reports are written by the game on the phone, never taken from the cache. */
    public static boolean isLogFile(String key) {
        if (key == null) return false;
        String k = key.replace('\\', '/').toLowerCase(Locale.US);
        String name = k.substring(k.lastIndexOf('/') + 1);
        return name.endsWith(".log")
                || name.equals("logcat.txt") || name.equals("log.txt") || name.equals("crash.txt")
                || name.equals("java_crash.txt") || name.equals("brevomobile_debug_log.txt")
                || name.equals("launcher_log.txt") || name.equals("svlog.txt");
    }

    /**
     * The settings.ini inside the cache zip belongs to another server (other IP/port, debug on, a test nickname).
     * Put our server in and switch the debug overlay off. Only done when the file was just unpacked.
     */
    private void fixSettingsFromZip() {
        boolean ok = com.razxmobile.launcher.util.GameConfig.put("client",
                "host", Settings.DEFAULT_SERVER_HOST, "port", Settings.DEFAULT_SERVER_PORT, "name", "");
        ok &= com.razxmobile.launcher.util.GameConfig.put("debug", "debug", "false");
        ok &= com.razxmobile.launcher.util.GameConfig.put("gui", "ShowDebugInfo", "false", "fps", "0");
        if (!ok) Log.w(TAG, "Could not update settings.ini after unpacking");
    }

    // ---------------------------------------------------------------- helpers

    private void deletePart() {
        //noinspection ResultOfMethodCallIgnored
        new File(gameDir, PART_FILE).delete();
        //noinspection ResultOfMethodCallIgnored
        new File(gameDir, PART_INFO_FILE).delete();
    }

    private long freeBytes() {
        try {
            return new StatFs(gameDir.getPath()).getAvailableBytes();
        } catch (Exception e) {
            return -1;
        }
    }

    private String sha256(File f) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            long total = f.length(), done = 0, lastUi = 0;
            byte[] buf = new byte[256 * 1024];
            try (InputStream in = new FileInputStream(f)) {
                int n;
                while ((n = in.read(buf)) != -1) {
                    checkCancelled();
                    md.update(buf, 0, n);
                    done += n;
                    long now = System.currentTimeMillis();
                    if (now - lastUi > 300) {
                        lastUi = now;
                        int pct = (int) (done * 100 / Math.max(1, total));
                        listener.onProgress("verify", pct, "Verifying download " + pct + "%");
                    }
                }
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    private static String httpGetText(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent", "BrevoMobile-Launcher");
        try {
            if (c.getResponseCode() != HttpURLConnection.HTTP_OK)
                throw new IOException("HTTP " + c.getResponseCode());
            return new String(readAll(c.getInputStream()), StandardCharsets.UTF_8);
        } finally {
            c.disconnect();
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        try (InputStream i = in; ByteArrayOutputStream bo = new ByteArrayOutputStream()) {
            byte[] b = new byte[8192];
            int n;
            while ((n = i.read(b)) != -1) bo.write(b, 0, n);
            return bo.toByteArray();
        }
    }

    private static long mb(long bytes) {
        return bytes / (1024 * 1024);
    }

    private static String time(long secs) {
        if (secs < 60) return secs + "s";
        if (secs < 3600) return (secs / 60) + "m " + (secs % 60) + "s";
        return (secs / 3600) + "h " + ((secs % 3600) / 60) + "m";
    }
}
