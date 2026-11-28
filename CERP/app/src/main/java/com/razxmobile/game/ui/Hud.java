package com.razxmobile.game.ui;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.razxmobile.game.R;
import com.razxmobile.game.ui.razx.RazxHud;
import com.razxmobile.game.ui.razx.RazxMenu;
import com.razxmobile.game.ui.razx.RazxPhone;
import com.razxmobile.game.ui.razx.RazxWheel;

import java.nio.charset.Charset;

/**
 * Android HUD bridge. Native code calls these methods (through NvEventQueueActivity,
 * already on the UI thread); the Razx HUD (ui/razx/RazxHud) draws everything.
 * Native only sends values when they change (max 10x/s).
 */
public class Hud {

    public Activity activity;
    public ConstraintLayout main_hud;
    private RazxHud razx;
    public ImageView hud_passenger_btn;
    private boolean isFirstShow = true;

    public Hud(Activity aactivity) {
        activity = aactivity;
        main_hud = aactivity.findViewById(R.id.bhud_main);
        if (main_hud == null) return;

        razx = new RazxHud(aactivity, main_hud, new RazxHud.Natives() {
            @Override public void jump() { try { nativeRazxJump(); } catch (UnsatisfiedLinkError ignored) { } }
            @Override public void voice(boolean on) { try { nativeVoice(on); } catch (UnsatisfiedLinkError ignored) { } }
            @Override public boolean voiceReady() { try { return nativeVoiceReady(); } catch (UnsatisfiedLinkError e) { return false; } }
            @Override public void chatToggle() { try { nativeChatToggle(); } catch (UnsatisfiedLinkError ignored) { } }
            @Override public void graphics(int level) { try { nativeGraphics(level); } catch (UnsatisfiedLinkError ignored) { } }
        });
        // keep the action pop-up and the passenger button above the HUD views
        View popup = main_hud.findViewById(R.id.hud_action_popup);
        if (popup != null) popup.bringToFront();
        hud_passenger_btn = main_hud.findViewById(R.id.hud_passenger_btn);
        if (hud_passenger_btn != null) {
            hud_passenger_btn.bringToFront();
            hud_passenger_btn.setOnClickListener(v -> {
                v.startAnimation(AnimationUtils.loadAnimation(activity, R.anim.button_click));
                try { nativePressPassengerSeat(); } catch (UnsatisfiedLinkError ignored) { }
            });
        }
        HideHud();
    }

    // ---------------------------------------------------------------------------------
    // Called from native (via NvEventQueueActivity, already on the UI thread)
    // ---------------------------------------------------------------------------------

    public void UpdateHudInfo(int health, int armor, int weaponid, int ammo, int ammoinclip,
                              int money, int wanted, int eat, int drink, int bankMoney, int playerid) {
        if (razx == null) return;
        razx.update(health, armor, weaponid, ammo, ammoinclip, money, wanted, eat < 0 ? 0 : Math.min(eat, 100), bankMoney);
    }

    public void setPlayerIdentity(String name, int id) { }

    /** Radar rectangle in GTA screen pixels + GTA screen size. */
    public void updateRadarRect(float l, float t, float r, float b, float screenW, float screenH) {
        if (razx == null) return;
        if (screenW <= 0 || screenH <= 0 || r <= l || b <= t) return;
        razx.setRadarRect(l, t, r, b, screenW, screenH);
    }

    /** "~em~ui|..." line from the gamemode (without the "~em~ui|" part). */
    public void onUiLine(String line) {
        if (razx != null && line != null) razx.onLine(line);
    }

    public void ShowHud() {
        if (main_hud == null) return;
        if (main_hud.getVisibility() != View.VISIBLE) main_hud.setVisibility(View.VISIBLE);
        if (razx != null) razx.setShown(true);
        if (isFirstShow) {
            isFirstShow = false;
            try {
                Intent i = new Intent("HUD_SHOWN");
                i.setPackage(activity.getPackageName());
                activity.sendBroadcast(i);
            } catch (Exception ignored) { }
        }
    }

    public void HideHud() {
        if (main_hud != null && main_hud.getVisibility() != View.INVISIBLE) main_hud.setVisibility(View.INVISIBLE);
        RazxWheel.close();
        RazxMenu.close();
        RazxPhone.close();
    }

    public void destroy() {
        if (razx != null) razx.destroy();
    }

    public void setWeaponVisibility(boolean visible) { }
    public void setHealthVisibility(boolean visible) { }
    public void setArmourVisibility(boolean visible) { }
    public void setEatVisibility(boolean visible) { }
    public void setMoneyVisibility(boolean visible) { }
    public void updateAmmoOnFire() { }
    public void updateAmmoOnReload(int newAmmoInClip, int totalAmmo) { }

    private native void nativePressPassengerSeat();
    private native void nativeRazxJump();
    private native void nativeVoice(boolean on);
    private native boolean nativeVoiceReady();
    private native void nativeChatToggle();
    private native void nativeGraphics(int level);

    // ---------------------------------------------------------------- action pop-up (replaces ALT / Y / N)

    private View actionPopup;
    private TextView actionTitle, actionBtn1, actionBtn2;
    private int action1, action2;

    private void initActionPopup() {
        if (main_hud == null || actionPopup != null) return;
        actionPopup = main_hud.findViewById(R.id.hud_action_popup);
        actionTitle = main_hud.findViewById(R.id.hud_action_title);
        actionBtn1 = main_hud.findViewById(R.id.hud_action_btn1);
        actionBtn2 = main_hud.findViewById(R.id.hud_action_btn2);
        if (actionBtn1 != null) actionBtn1.setOnClickListener(v -> runPopupAction(action1));
        if (actionBtn2 != null) actionBtn2.setOnClickListener(v -> runPopupAction(action2));
    }

    private void runPopupAction(int action) {
        if (action <= 0) return;
        sendServerCommand("/endlessact " + action);
        hideActionPopup();   // the server shows it again if the action is still available
    }

    /** title + up to two buttons; action codes: 1 = ALT, 2 = Y, 3 = N */
    public void showActionPopup(String title, String b1, int a1, String b2, int a2) {
        initActionPopup();
        if (actionPopup == null) return;
        action1 = a1;
        action2 = a2;
        setTextIfChanged(actionTitle, title == null ? "" : title);
        setTextIfChanged(actionBtn1, b1 == null || b1.isEmpty() ? "Use" : b1);
        boolean second = b2 != null && !b2.isEmpty() && a2 > 0;
        if (second) setTextIfChanged(actionBtn2, b2);
        setVisibilityIfChanged(actionBtn2, second ? View.VISIBLE : View.GONE);
        if (actionPopup.getVisibility() != View.VISIBLE) {
            actionPopup.setAlpha(0f);
            actionPopup.setScaleX(0.92f);
            actionPopup.setScaleY(0.92f);
            actionPopup.setVisibility(View.VISIBLE);
            actionPopup.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(140).start();
        }
    }

    public void hideActionPopup() {
        initActionPopup();
        if (actionPopup == null || actionPopup.getVisibility() != View.VISIBLE) return;
        actionPopup.animate().cancel();
        actionPopup.setVisibility(View.GONE);
    }

    private void sendServerCommand(String cmd) {
        try {
            if (activity instanceof com.nvidia.devtech.NvEventQueueActivity) {
                ((com.nvidia.devtech.NvEventQueueActivity) activity).sendCommand(cmd.getBytes("windows-1251"));
            }
        } catch (Throwable ignored) { }
    }

    public void ShowVehButtonG() {
        if (hud_passenger_btn == null) return;
        activity.runOnUiThread(() -> {
            if (hud_passenger_btn.getVisibility() == View.VISIBLE) return;
            hud_passenger_btn.setVisibility(View.VISIBLE);
            hud_passenger_btn.startAnimation(AnimationUtils.loadAnimation(activity, R.anim.button_show_alpha));
        });
    }

    public void HideVehButtonG() {
        if (hud_passenger_btn == null) return;
        activity.runOnUiThread(() -> setVisibilityIfChanged(hud_passenger_btn, View.GONE));
    }

    // ---------------------------------------------------------------------------------

    private static void setTextIfChanged(TextView tv, String text) {
        if (tv != null && !text.contentEquals(tv.getText())) tv.setText(text);
    }

    private static void setVisibilityIfChanged(View v, int visibility) {
        if (v != null && v.getVisibility() != visibility) v.setVisibility(visibility);
    }

    public static String decodeNameSafe(byte[] bytes) {
        if (bytes == null) return "";
        try {
            return new String(bytes, Charset.forName("windows-1251"));
        } catch (Exception e) {
            return new String(bytes);
        }
    }
}
