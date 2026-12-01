package com.razxmobile.launcher.activity;

import static com.razxmobile.Settings.GAME_PATH;
import static com.razxmobile.Settings.GAME_URL;
import static com.razxmobile.Settings.GAME_URL_2;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.HashMap;

import java.io.FileNotFoundException;
import java.net.MalformedURLException;
import java.net.SocketTimeoutException;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

import androidx.core.app.NotificationManagerCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.razxmobile.game.R;
import com.razxmobile.game.SAMP;
import com.razxmobile.launcher.network.FileCheckSumSHA;
import com.razxmobile.launcher.network.HTMLFileDownloader;
import com.razxmobile.launcher.network.Interface;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class LoaderActivity extends AppCompatActivity {
    private TextView loadingInfo;
    private ProgressBar progressLoading, progressLoadingCancel;
    private TextView percentsCommonInfo;
    private Handler handler;
    private TextView repeatButton;

    private static final int GAME_NOTIFICATION_ID = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_load);
        initialize(savedInstanceState);

        handler = new Handler();

        // чтобы экран не тух
        this.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (Build.VERSION.SDK_INT >= 23 &&
                (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_DENIED ||
                        checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_DENIED)) {

            requestPermissions(new String[] {
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1000);
        } else {
            InstallGame();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1000) {
            InstallGame();
        }
    }

    private final HashMap<String, String> controlHashesList = new HashMap<>();
    private final HashMap<String, Long> fileSizesList = new HashMap<>();

    private File checkFile;
    private InitControlHashesTask loadHashesTask = null;
    private DownloadFilesTask downloadTask = null;

    /** Starts the game (or returns to the launcher) - but never with essential files missing, the game would crash. */
    private void finishAndStartGame() {
        if (com.razxmobile.launcher.utils.Utils.installFallbackTextIfMissing(this))
            showMessage("TEXT/AMERICAN.GXT was missing - a placeholder was added so the game can start. Some game texts may be empty.");
        String missing = com.razxmobile.launcher.utils.Utils.missingEssentialFile();
        if (missing != null && !com.razxmobile.Settings.m_bCalledFromSplash) {
            progressLoading.setVisibility(View.INVISIBLE);
            progressLoadingCancel.setVisibility(View.VISIBLE);
            showMessage("Cannot start: game file missing (" + missing + "). Reinstall the game files in Settings > Files.");
            return;
        }
        startActivity(new Intent(getApplicationContext(), com.razxmobile.Settings.m_bCalledFromSplash ? SplashActivity.class : SAMP.class));
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        finish();
    }

    /** Log / crash / debug files: written on the phone by the game, never taken from the download. */
    private static boolean isLogFile(String key) {
        if (key == null) return false;
        String k = key.replace('\\', '/').toLowerCase(java.util.Locale.US);
        String name = k.substring(k.lastIndexOf('/') + 1);
        return name.endsWith(".log")
                || name.equals("logcat.txt") || name.equals("log.txt") || name.equals("crash.txt")
                || name.equals("java_crash.txt") || name.equals("brevomobile_debug_log.txt");
    }

    /** Old crash logs shipped inside the old game cache (from a different 2020 client) - deleted so they are not mistaken for ours. */
    private static void deleteOldCacheLogs(String dirPath) {
        String[] old = {"SAMP/crash.log", "SAMP/logcat.log", "crash_log.log", "SAMP/crash_log.log"};
        for (String f : old) {
            try {
                java.io.File file = new java.io.File(dirPath, f);
                if (file.exists() && !file.delete()) Log.w("Install Game", "Could not delete " + file);
            } catch (Exception ignored) {
            }
        }
    }

    private class InitControlHashesTask extends AsyncTask<String, Void, Integer> {
        @Override
        protected Integer doInBackground(String... params) {
            String dirPath = params[0];
            File dirFile = new File(dirPath);
            if (!dirFile.exists() || !dirFile.isDirectory())
                dirFile.mkdirs();

            deleteOldCacheLogs(dirPath);

            String checkFilePath = dirPath + "/api.json";
            checkFile = new File(checkFilePath);
            if (checkFile.exists()) {
                boolean isDeleted = checkFile.delete();
                if (!isDeleted) {
                    Log.e("Install Game", "Failed to delete existing hashes file");
                }
            }

            if (HTMLFileDownloader.startDownload(GAME_URL_2, checkFilePath)
                    == HttpURLConnection.HTTP_OK) {

                JSONParser parser = new JSONParser();
                try {
                    Object obj = parser.parse(new FileReader(dirPath + "/api.json"));

                    JSONObject jsonObject = (JSONObject) obj;

                    int allCount = jsonObject.keySet().size();
                    int counter = 0;

                    for (Object key : jsonObject.keySet()) {
                        if (isCancelled())
                            return 0;
                        counter++;

                        JSONArray jsonArray = (JSONArray) jsonObject.get(key);

                        controlHashesList.put((String) key, (String) jsonArray.get(0));
                        fileSizesList.put((String) key, (Long) jsonArray.get(1));

                        int progress = (int) ((float) counter / allCount * 100f);
                        runOnUiThread(() -> {
                            loadingInfo.setText("Подготовка...");
                            percentsCommonInfo.setText(progress + "%");
                            progressLoading.setProgress(progress);
                        });
                        System.out.println("BRP ADD CONTROL HASH " + key);
                    }
                    return 1;
                }
                catch (Exception e) {
                    Log.e("BRP", "Ошибка загрузки контрольных хешей: " + e.getMessage());
                }
            }
            return 2;   // FIX: the file list (GAME_URL_2) could not be downloaded or read
        }

        @Override
        protected void onPostExecute(Integer result) {
            super.onPostExecute(result);
            loadHashesTask = null;

            if (result == 0) {
                showMessage("Загрузка прервана");
                progressLoading.setVisibility(View.INVISIBLE);
                progressLoadingCancel.setVisibility(View.VISIBLE);
            } else if (result == 2) {
                // no file list: files cannot be verified or downloaded
                com.razxmobile.launcher.utils.Utils.installFallbackTextIfMissing(LoaderActivity.this);
                if (com.razxmobile.launcher.utils.Utils.missingEssentialFile() == null) {
                    finishAndStartGame();          // files are already on the phone -> play without the check
                } else {
                    progressLoading.setVisibility(View.INVISIBLE);
                    progressLoadingCancel.setVisibility(View.VISIBLE);
                    showMessage("Game files are missing (" + com.razxmobile.launcher.utils.Utils.missingEssentialFile() + ") and the file server is not set up or unreachable. "
                            + "Copy the game files to " + com.razxmobile.Settings.path_cache + " or set GAME_URL_2.");
                }
            } else {
                downloadTask = new DownloadFilesTask();
                downloadTask.execute(new File(GAME_PATH));
            }
        }

        @Override
        protected void onCancelled() {
            // if (checkFile.exists())
            //    checkFile.delete();

            // loadHashesTask = null;
            // progressLoading.setVisibility(View.INVISIBLE);
            // progressLoadingCancel.setVisibility(View.VISIBLE);
            // super.onCancelled();
        }
    }

    private class DownloadFilesTask extends AsyncTask<File, Void, Integer> {

        private int allCount = 0;
        private int loadingCount = 0;
        private int counter = 0;
        @Override
        protected Integer doInBackground(File... params) {
            File directory = params[0];
            String dirPath = directory.getPath();
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                int count_in_keyset = controlHashesList.keySet().size();
                long totalSizeOfFiles = 0L;

                Iterator<String> iterator = controlHashesList.keySet().iterator();
                while (iterator.hasNext()) {

                    if (isCancelled())
                        return 0;

                    ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                    NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
                    if (networkInfo == null || !networkInfo.isConnected())
                        return 0;

                    allCount++;
                    String key = iterator.next();
                    if (isLogFile(key)) {          // logs / crash reports are never downloaded from the cache
                        iterator.remove();
                        continue;
                    }
                    String absoluteFilePath = dirPath + "/" + key;
                    System.out.println("BRP CHECK " + absoluteFilePath);

                    String hash = null;
                    if (new File(absoluteFilePath).exists())
                        hash = FileCheckSumSHA.getCheckSum(absoluteFilePath, md);

                    if (hash == null || !hash.equals(controlHashesList.get(key))) {
                        totalSizeOfFiles += fileSizesList.get(key);
                        loadingCount++;
                        System.out.println("BRP NEED TO UPD " + absoluteFilePath);
                    }
                    else {
                        iterator.remove();
                    }

                    int progress = (int) ((float) allCount / count_in_keyset * 100);
                    runOnUiThread(() -> {
                        loadingInfo.setText("Проверка файлов игры... ");
                        percentsCommonInfo.setText(progress + "%");
                        progressLoading.setProgress(progress);
                    });
                }

                if (loadingCount == 0) {
                    return 1;
                }

                runOnUiThread(() -> {
                    percentsCommonInfo.setVisibility(View.VISIBLE);   // FIX: was called from the background thread
                    loadingInfo.setText("");
                    percentsCommonInfo.setText("0%");
                    progressLoading.setVisibility(View.VISIBLE);
                    progressLoadingCancel.setVisibility(View.INVISIBLE);
                    progressLoading.setProgress(0);
                });

                for (String key : controlHashesList.keySet()) {

                    if (isCancelled())
                        return 0;

                    ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                    NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
                    if (networkInfo == null || !networkInfo.isConnected())
                        return 0;

                    String absoluteFilePath = dirPath + "/" + key;

                    String fileURL = GAME_URL + "/" + key;
                    System.out.println("BRP " + absoluteFilePath);
                    System.out.println("BRP " + fileURL);

                    if (new File(absoluteFilePath).exists() && (
                            key.equals("gta_sa.set") || key.equals("SAMP/settings.ini") ||
                                    key.equals("SAMPtelem.set") ||
                                    key.equals("SAMP/logcat.log") ||
                                    key.equals("SAMP/crash.log") ||
                                    key.equals("Adjustable.cfg"))) {
                        System.out.println("BRP skipped");
                        continue;
                    }

                    int progress = (int) ((float) counter / loadingCount * 100);
                    if (downloadFileInThread(
                            fileURL,
                            absoluteFilePath,
                            totalSizeOfFiles) == HttpURLConnection.HTTP_OK) {

                        counter++;
                        runOnUiThread(() -> {
                            percentsCommonInfo.setText(progress + "%");
                            progressLoading.setProgress(progress);
                        });
                        System.out.println("BRP File downloaded");
                    }
                }
                return 1;
            }
            catch (MalformedURLException ex) {
                System.err.println("BRP Ошибка при создании URL: " + ex.getMessage());
                ex.printStackTrace();
                return 0;
            } catch (FileNotFoundException ex) {
                System.err.println("BRP Файл не найден: " + ex.getMessage());
                ex.printStackTrace();
                return 0;
            } catch (SocketTimeoutException ex) {
                System.err.println("BRP Соединение разорвано: " + ex.getMessage());
                ex.printStackTrace();
                return 0;
            } catch (Exception ex) {
                System.err.println("BRP Ошибка: " + ex.getMessage());
                ex.printStackTrace();
                return 0;
            }
        }

        @Override
        protected void onPostExecute(Integer result) {
            super.onPostExecute(result);
            if (checkFile.exists())
                checkFile.delete();

            downloadTask = null;
            progressLoading.setVisibility(View.INVISIBLE);
            progressLoadingCancel.setVisibility(View.VISIBLE);

            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());
            notificationManager.cancel(GAME_NOTIFICATION_ID);

            if (result == 0) {
                System.out.println("BRP Загрузчик файлов завершил работу NULL");
            } else {
                System.out.println("BRP Загрузчик файлов завершил работу");
                finishAndStartGame();
            }
        }

        @Override
        protected void onCancelled() {
            // if (checkFile.exists())
            //     checkFile.delete();

            // downloadTask = null;

            // NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());
            // notificationManager.cancel(GAME_NOTIFICATION_ID);

            // repeatButton.setVisibility(View.VISIBLE);
            // super.onCancelled();
        }
    }

    @Override
    public void onBackPressed() {
        // if (loadHashesTask != null) {
        //     loadHashesTask.cancel(true);
        // }
        // if (downloadTask != null) {
        //     downloadTask.cancel(true);
        // }
    }

    private final int windowSize = 25;
    private Queue<Float> speedQueue = new LinkedList<>();
    private float sumSpeed = 0;
    private long allBytesDownloaded = 0;

    private int downloadFileInThread(
            String urlFrom,
            String pathTo,
            long totalSizeOfFiles) {

        try {
            URL url = new URL(urlFrom);
            HttpURLConnection httpConn = (HttpURLConnection) url.openConnection();
            httpConn.connect();
            int responseCode = httpConn.getResponseCode();

            if (responseCode == HttpURLConnection.HTTP_OK) {
                File file = new File(pathTo);
                if (file.exists()) file.delete();
                File parentDir = file.getParentFile();
                if (!parentDir.exists()) {
                    parentDir.mkdirs();
                }
                file.createNewFile();

                InputStream inputStream = httpConn.getInputStream();
                FileOutputStream outputStream = new FileOutputStream(pathTo);

                byte[] buffer = new byte[4096];
                int bytesRead = -1;
                long bytesDownloaded = 0;
                long bytesAll = httpConn.getContentLength();
                long startTime = System.currentTimeMillis();

                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                    bytesDownloaded += bytesRead;
                    allBytesDownloaded += bytesRead;

                    int elapsedSeconds = (int) ((System.currentTimeMillis() - startTime) / 1000);
                    if (elapsedSeconds < 1)
                        elapsedSeconds = 1;

                    float currentDownloadSpeed = (float) bytesDownloaded / elapsedSeconds;


                    if(bytesAll > 10485760) {
                        speedQueue.add(currentDownloadSpeed);
                        sumSpeed += currentDownloadSpeed;
                        if (speedQueue.size() > windowSize) {
                            sumSpeed -= speedQueue.remove();
                        }
                    }

                    runOnUiThread(() -> {
                        String fileName = String.format(
                                "Загрузка %s...", file.getName());

                        loadingInfo.setText(fileName);
                    });
                }

                outputStream.close();
                inputStream.close();
            } else {
                System.out.println("Ошибка при загрузке файла. Код ответа: " + responseCode);
            }
            return responseCode;
        } catch (IOException ex) {
            System.out.println("Исключение при загрузке файла: " + ex.getMessage());
            ex.printStackTrace();
        }
        return -1;
    }

    // BrevoMobile RP: whole cache from one zip (Settings.CACHE_ZIP_URL)
    private com.razxmobile.launcher.network.ZipCacheInstaller zipInstaller = null;

    private void installFromZip() {
        if (zipInstaller != null) zipInstaller.cancel();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);   // screen stays on while downloading
        View root = findViewById(R.id.root);
        if (root != null) root.setOnClickListener(null);

        percentsCommonInfo.setVisibility(View.VISIBLE);
        percentsCommonInfo.setText("0%");
        progressLoading.setProgress(0);

        zipInstaller = new com.razxmobile.launcher.network.ZipCacheInstaller(
                new com.razxmobile.launcher.network.ZipCacheInstaller.Listener() {
            @Override
            public void onProgress(String stage, int percent, String text) {
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    loadingInfo.setText(text);
                    if (percent >= 0) {
                        progressLoading.setVisibility(View.VISIBLE);
                        progressLoadingCancel.setVisibility(View.INVISIBLE);
                        progressLoading.setProgress(percent);
                        percentsCommonInfo.setText(percent + "%");
                    } else {
                        progressLoading.setVisibility(View.INVISIBLE);
                        progressLoadingCancel.setVisibility(View.VISIBLE);
                    }
                });
            }

            @Override
            public void onDone(boolean downloadedNow) {
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    zipInstaller = null;
                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                    deleteOldCacheLogs(GAME_PATH);
                    NotificationManagerCompat.from(getApplicationContext()).cancel(GAME_NOTIFICATION_ID);
                    finishAndStartGame();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    zipInstaller = null;
                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                    progressLoading.setVisibility(View.INVISIBLE);
                    progressLoadingCancel.setVisibility(View.INVISIBLE);
                    percentsCommonInfo.setText("");
                    loadingInfo.setText(message + "\n\nTap anywhere to try again");
                    showMessage(message);
                    View r = findViewById(R.id.root);
                    if (r != null) r.setOnClickListener(v -> installFromZip());   // download continues where it stopped
                });
            }
        });
        zipInstaller.start();
    }

    @Override
    protected void onDestroy() {
        if (zipInstaller != null) zipInstaller.cancel();   // half download is kept and continues next time
        super.onDestroy();
    }

    private void InstallGame()
    {
        if (com.razxmobile.launcher.network.ZipCacheInstaller.isEnabled()) {
            progressLoading.setVisibility(View.VISIBLE);
            progressLoadingCancel.setVisibility(View.INVISIBLE);
            loadingInfo.setVisibility(View.VISIBLE);
            progressLoading.setMax(100);
            installFromZip();
            return;
        }
        if (loadHashesTask != null) {
            loadHashesTask.cancel(true);
        }
        if (downloadTask != null) {
            downloadTask.cancel(true);
        }
        progressLoading.setVisibility(View.VISIBLE);
        progressLoadingCancel.setVisibility(View.INVISIBLE);
        loadingInfo.setVisibility(View.VISIBLE);
        progressLoading.setMax(100);

        loadHashesTask = new InitControlHashesTask();
        loadHashesTask.execute(GAME_PATH);
    }

    private void initialize(Bundle savedInstanceState) {
        loadingInfo = findViewById(R.id.brp_launcher_load_progress_titile);
        progressLoading = findViewById(R.id.brp_launcher_load_progress_bar);
        percentsCommonInfo = findViewById(R.id.brp_launcher_load_progress_text);
        progressLoadingCancel = findViewById(R.id.brp_launcher_load_progress_bar_inter);
    }

    public void showMessage(String _s) {
        Toast.makeText(getApplicationContext(), _s, Toast.LENGTH_LONG).show();
    }
}
