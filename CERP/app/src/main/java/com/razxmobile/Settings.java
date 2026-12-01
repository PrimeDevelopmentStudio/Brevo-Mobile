package com.razxmobile;

import android.os.Environment;

public class Settings {
    // fast bool
    public static Boolean m_bCalledFromSplash = false;

    public static String privacyLink = "t.me/fimozik";

    public static String PR_NAME = "BREVO MOBILE";

    // Built-in server (also the native default in cpp/multiplayer/connect.h).
    // Shown when servers.json cannot be downloaded.
    public static final String DEFAULT_SERVER_NAME = "BREVO MOBILE";
    public static final String DEFAULT_SERVER_REGION = "ASIA";
    public static final String DEFAULT_SERVER_HOST = "178.130.53.99";
    public static final int DEFAULT_SERVER_PORT = 1477;
    // Second city.
    public static final String SERVER2_NAME = "BREVO 02";
    public static final String SERVER2_REGION = "ASIA";
    public static final String SERVER2_HOST = "188.127.241.74";
    public static final int SERVER2_PORT = 2924;
    public static final boolean SERVER2_COMING_SOON = false;
    // Third city is listed but remains locked until its server is available.
    public static final String SERVER3_NAME = "BREVO 03";
    public static final String SERVER3_REGION = "ASIA";

    // Both configured Brevo servers are always listed; true also appends servers.json entries.
    public static final boolean USE_REMOTE_SERVER_LIST = false;

    // Address of server/brevomobile-api/index.php after you upload it, e.g. "https://yourdomain.com/brevomobile-api/index.php".
    // Leave EMPTY to keep accounts + characters on the phone only (no database).
    public static final String API_BASE_URL = "";

    public static final String path_cache = Environment.getExternalStorageDirectory() + "/BrevoMobile/";
    public static final String path_settings = path_cache + "SAMP/settings.ini";

    public static String URL_WEB = "";   // BrevoMobile RP: your link
    public static String URL_DONATE = "";   // BrevoMobile RP: your link
    public static String URL_VK = "";   // BrevoMobile RP: your link
    public static String URL_TG = "";   // BrevoMobile RP: your link
    public static String URL_DS = "https://discord.gg/VUJErFrkMb";   // BrevoMobile RP: your Discord invite
    // BrevoMobile RP: put your own support e-mail, Discord invite and privacy-policy link here before you publish
    public static final String SUPPORT_EMAIL = "YOUR-SUPPORT-EMAIL@gmail.com";

    public static final String GAME_PATH = Environment.getExternalStorageDirectory() + "/BrevoMobile"; // путь к игре
    public static final String GAME_URL = "https://wh3606.web3.maze-host.ru/brilliant-cdn/files";
    public static final String GAME_URL_2 = "";

    // ---------------- BrevoMobile RP: game cache as ONE zip file ----------------
    // The launcher downloads this zip, unpacks it into /BrevoMobile/ and deletes the zip.
    // A wrapper folder inside the zip (like "Brilliant/") is removed automatically.
    // Leave CACHE_ZIP_URL and CACHE_INFO_URL empty to use the old file-by-file download (GAME_URL / GAME_URL_2).
    public static final String CACHE_ZIP_URL =
            "https://github.com/anjukumari6581-boop/improving/releases/download/V.4/Brilliant.zip";
    // New cache uploaded? Put the new link above and raise this number by 1 -> every player downloads it once.
    public static final int CACHE_ZIP_VERSION = 2;
    // Optional SHA-256 of the zip (lower case). Empty = only the zip's own CRC check is used.
    public static final String CACHE_ZIP_SHA256 = "";
    // Optional "API": link to a cache.json ({"version":2,"url":"https://...zip","sha256":""}).
    // When set, version + link are read from it, so a new cache needs NO new APK. Empty = use the values above.
    public static final String CACHE_INFO_URL = "";
}
