package com.razxmobile.game.ui;

import android.app.Activity;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;

import com.razxmobile.game.R;
import com.razxmobile.game.ui.brevomobile.BrevoMobileHud;
import com.razxmobile.game.ui.brevomobile.BrevoMobileSpeedTape;
import com.razxmobile.game.ui.brevomobile.BrevoMobileUi;

/**
 * BrevoMobile car panel (speed tape). Same API as the old speedometer, so the native side
 * does not change: UpdateSpeedInfo / ShowSpeed / HideSpeed.
 */
public class Speedometer {

    private final Activity activity;
    private static Speedometer instance;
    private final Handler handler = new Handler();
    private BrevoMobileSpeedTape tape;
    private boolean mKeyboardVisible = false;

    public Speedometer(Activity activity) {
        this.activity = activity;
        instance = this;
        // the old speedometer layout stays hidden
        View old = activity.findViewById(R.id.speedometer);
        if (old != null) old.setVisibility(View.GONE);

        ViewGroup parent = activity.findViewById(R.id.ui_layout);
        if (parent != null) {
            BrevoMobileUi.init(activity);
            tape = new BrevoMobileSpeedTape(activity);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(BrevoMobileUi.u(300), BrevoMobileUi.u(52), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            lp.bottomMargin = BrevoMobileUi.u(6);
            parent.addView(tape, lp);
            tape.setVisibility(View.GONE);
        }
        setupKeyboardListener();
    }

    private void setupKeyboardListener() {
        final View root = activity.getWindow().getDecorView().findViewById(android.R.id.content);
        if (root == null) return;
        root.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            private boolean wasOpen = false;
            private final int minDp = 100 + (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP ? 48 : 0);
            private final Rect rect = new Rect();

            @Override
            public void onGlobalLayout() {
                root.getWindowVisibleDisplayFrame(rect);
                int keypad = root.getRootView().getHeight() - rect.bottom;
                boolean open = keypad / activity.getResources().getDisplayMetrics().density >= minDp;
                if (open == wasOpen) return;
                wasOpen = open;
                mKeyboardVisible = open;
                if (open && tape != null) tape.setVisibility(View.GONE);   // the car stays a car: only the panel hides
            }
        });
    }

    public static void UpdateFromNative(int speed, int fuel, int hp, int mileage, int engine, int light, int belt, int lock) {
        if (instance != null) instance.UpdateSpeedInfo(speed, fuel, hp, mileage, engine, light, belt, lock);
    }

    public static void NativeUpdateSpeedometer(int speed, int fuel, int hp, int mileage, int engine, int light, int belt, int lock) {
        UpdateFromNative(speed, fuel, hp, mileage, engine, light, belt, lock);
    }

    public void UpdateSpeedInfo(int speed, int fuel, int hp, int mileage, int engine, int light, int belt, int lock) {
        if (tape == null) return;
        if (tape.getVisibility() != View.VISIBLE && !mKeyboardVisible) ShowSpeed();
        tape.set(Math.max(0, Math.min(speed, 300)), Math.max(0, Math.min(fuel, 100)), Math.max(0, Math.min(hp, 100)),
                mileage, engine, light, belt, lock);
    }

    public void ShowSpeed() {
        if (tape == null || mKeyboardVisible) return;
        if (tape.getVisibility() != View.VISIBLE) {
            tape.setVisibility(View.VISIBLE);
            tape.setAlpha(0f);
            tape.animate().alpha(1f).setDuration(200).start();
        }
        if (BrevoMobileHud.current != null) BrevoMobileHud.current.setInCar(true);
    }

    public void HideSpeed() {
        if (tape != null) tape.setVisibility(View.GONE);
        if (BrevoMobileHud.current != null) BrevoMobileHud.current.setInCar(false);
    }

    public boolean isVisible() {
        return tape != null && tape.getVisibility() == View.VISIBLE;
    }

    public void SetProbeg(float probeg) { }

    public static void cleanup() {
        if (instance != null) instance.handler.removeCallbacksAndMessages(null);
        instance = null;
    }
}
