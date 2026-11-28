package com.razxmobile.launcher.activity;

import android.animation.ValueAnimator;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.razxmobile.game.R;
import com.razxmobile.game.ui.Damp;
import com.razxmobile.launcher.auth.AuthManager;
import com.razxmobile.launcher.model.News;
import com.razxmobile.launcher.model.Servers;
import com.razxmobile.launcher.network.Interface;
import com.razxmobile.launcher.network.Lists;
import com.razxmobile.launcher.util.LauncherUi;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Splash: loads the server list in the background, then opens
 * registration (first start / logged out) or the main menu.
 */
public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "BrevoSplash";
    private static final long MIN_SPLASH_MS = 1800L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ProgressBar progress;
    private TextView status;
    private View loadingBox, offlineBox;
    private boolean routed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        LauncherUi.immersive(this);

        progress = findViewById(R.id.em_splash_progress);
        status = findViewById(R.id.em_splash_status);
        loadingBox = findViewById(R.id.em_splash_loading);
        offlineBox = findViewById(R.id.em_splash_offline);
        Button retry = findViewById(R.id.em_splash_retry);
        retry.setOnClickListener(v -> {
            LauncherUi.press(v);
            start();
        });

        start();
    }

    private void start() {
        if (!isOnline(this)) {
            loadingBox.setVisibility(View.GONE);
            offlineBox.setVisibility(View.VISIBLE);
            return;
        }
        offlineBox.setVisibility(View.GONE);
        loadingBox.setVisibility(View.VISIBLE);
        status.setText("LOADING THE CITY...");

        ValueAnimator anim = ValueAnimator.ofInt(0, 100);
        anim.setDuration(MIN_SPLASH_MS);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(a -> progress.setProgress((int) a.getAnimatedValue()));
        anim.start();

        fetchLists();
        handler.postDelayed(this::route, MIN_SPLASH_MS + 150L);
    }

    @SuppressWarnings("unchecked")
    private void fetchLists() {
        Lists.slist = new ArrayList<>();
        Lists.nlist = new ArrayList<>();
        try {
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl("https://wh3606.web3.maze-host.ru/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
            Interface api = retrofit.create(Interface.class);

            api.getServers().enqueue(new Callback<List<Servers>>() {
                @Override
                public void onResponse(Call<List<Servers>> call, Response<List<Servers>> response) {
                    List<Servers> body = response.body();     // FIX: may be null (404/500) -> crashed before
                    if (body == null) return;
                    for (Servers s : body) {
                        if (s == null || s.getIP() == null) continue;
                        Lists.slist.add(new Servers(s.getIP(), s.getPORT(), s.getx2(), s.getname(), s.getOnline(), s.getmaxOnline()));
                    }
                }

                @Override
                public void onFailure(Call<List<Servers>> call, Throwable t) {
                    Damp.isCorrupted = true;
                    Log.w(TAG, "servers.json unavailable, using the built-in server");
                }
            });

            api.getNews().enqueue(new Callback<List<News>>() {
                @Override
                public void onResponse(Call<List<News>> call, Response<List<News>> response) {
                    List<News> body = response.body();
                    if (body == null) return;
                    for (News n : body) {
                        if (n != null) Lists.nlist.add(new News(n.getImageUrl(), n.getTitle()));
                    }
                }

                @Override
                public void onFailure(Call<List<News>> call, Throwable t) {
                    Log.w(TAG, "news.json unavailable");
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "list request failed", e);
        }
    }

    private void route() {
        if (routed || isFinishing()) return;
        routed = true;
        if (AuthManager.isLoggedIn(this)) {
            LauncherUi.go(this, MainActivity.class, true);
        } else {
            LauncherUi.go(this, AuthActivity.class, true);
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    public static boolean isOnline(Context context) {
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Exception e) {
            return true; // never block the launcher because of a check failure
        }
    }
}
