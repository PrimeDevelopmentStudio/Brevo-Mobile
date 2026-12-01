package com.razxmobile.launcher.util;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.AbsListView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.razxmobile.game.R;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * BrevoMobile RP - motion for every launcher screen, applied automatically (no code in the activities):
 *  - the screen's blocks slide up and fade in one after another
 *  - every button shrinks a little and gives a light vibration when pressed
 *  - views tagged in XML get extra motion:
 *      android:tag="fx_logo"  pops in, then floats slowly
 *      android:tag="fx_pulse" breathes (main PLAY button)
 *      android:tag="fx_tips"  TextView that cycles through the tips in R.array.brevomobile_tips
 *      android:tag="fx_skip"  is left alone
 */
public final class BrevoMobileFx implements Application.ActivityLifecycleCallbacks {

    private static final String LAUNCHER_PKG = "com.razxmobile.launcher.activity.";
    private final Set<Activity> done = Collections.newSetFromMap(new WeakHashMap<>());

    public static void install(Application app) {
        app.registerActivityLifecycleCallbacks(new BrevoMobileFx());
    }

    @Override public void onActivityStarted(Activity a) {
        if (!a.getClass().getName().startsWith(LAUNCHER_PKG) || done.contains(a)) return;
        done.add(a);
        View content = a.findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup) || ((ViewGroup) content).getChildCount() == 0) return;
        View root = ((ViewGroup) content).getChildAt(0);
        enter(root);
        decorate(root);
    }

    /** Staggered entrance of the root's direct children (the animated background stays put). */
    public static void enter(View root) {
        if (!(root instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) root;
        float dy = 18 * root.getResources().getDisplayMetrics().density;
        int n = 0;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c instanceof BrevoMobileBackgroundView || "fx_skip".equals(c.getTag()) || c.getVisibility() != View.VISIBLE) continue;
            if (c.getBackground() != null && c.getBackground().getClass().getSimpleName().contains("Gradient")
                    && !(c instanceof ViewGroup) && !(c instanceof TextView)) continue;          // scrims
            c.setAlpha(0f);
            c.setTranslationY(dy);
            c.animate().alpha(1f).translationY(0f).setStartDelay(80L + 70L * n++).setDuration(420)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        }
    }

    /** Walks the tree: press feedback on buttons + tag based motion. */
    public static void decorate(View v) {
        Object tag = v.getTag();
        if ("fx_logo".equals(tag)) logo(v);
        else if ("fx_pulse".equals(tag)) pulse(v);
        else if ("fx_tips".equals(tag) && v instanceof TextView) tips((TextView) v);

        if (v.isClickable() && !(v instanceof EditText) && !(v instanceof CompoundButton) && !(v instanceof SeekBar)
                && !(v instanceof ViewGroup && ((ViewGroup) v).getChildCount() > 4)) {
            press(v);
        }
        if (v instanceof ViewGroup && !(v instanceof RecyclerView) && !(v instanceof AbsListView)) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) decorate(g.getChildAt(i));
        }
    }

    /** Shrink on touch, spring back on release, light haptic tick. Click listeners keep working. */
    public static void press(View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start();
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(260)
                            .setInterpolator(new OvershootInterpolator(3f)).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    public static void logo(View v) {
        v.setScaleX(0.7f);
        v.setScaleY(0.7f);
        v.setAlpha(0f);
        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(120).setDuration(700)
                .setInterpolator(new OvershootInterpolator(1.4f))
                .withEndAction(() -> {
                    float d = 5 * v.getResources().getDisplayMetrics().density;
                    ObjectAnimator f = ObjectAnimator.ofFloat(v, View.TRANSLATION_Y, 0f, -d);
                    f.setDuration(2600);
                    f.setRepeatMode(ValueAnimator.REVERSE);
                    f.setRepeatCount(ValueAnimator.INFINITE);
                    f.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
                    f.start();
                    v.setTag(R.id.brevomobile_fx_anim, f);
                }).start();
    }

    public static void pulse(View v) {
        ObjectAnimator p = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.035f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.035f));
        p.setDuration(1100);
        p.setStartDelay(900);
        p.setRepeatMode(ValueAnimator.REVERSE);
        p.setRepeatCount(ValueAnimator.INFINITE);
        p.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        p.start();
        v.setTag(R.id.brevomobile_fx_anim, p);
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) { }
            @Override public void onViewDetachedFromWindow(View view) { p.cancel(); }
        });
    }

    /** Fades through the launcher tips every 4.5 seconds while the view is on screen. */
    public static void tips(TextView t) {
        final String[] items = t.getResources().getStringArray(R.array.brevomobile_tips);
        if (items.length == 0) return;
        final int[] i = {(int) (System.currentTimeMillis() / 1000 % items.length)};
        t.setText(items[i[0]]);
        Runnable next = new Runnable() {
            @Override public void run() {
                if (!t.isAttachedToWindow()) return;
                t.animate().alpha(0f).setDuration(250).withEndAction(() -> {
                    i[0] = (i[0] + 1) % items.length;
                    t.setText(items[i[0]]);
                    t.animate().alpha(1f).setDuration(350).start();
                }).start();
                t.postDelayed(this, 4500);
            }
        };
        t.postDelayed(next, 4500);
    }

    /** Short horizontal shake, used for wrong input. */
    public static void shake(View v) {
        float d = 8 * v.getResources().getDisplayMetrics().density;
        ObjectAnimator s = ObjectAnimator.ofFloat(v, View.TRANSLATION_X, 0, -d, d, -d * 0.7f, d * 0.7f, -d * 0.3f, 0);
        s.setDuration(420);
        s.start();
        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
    }

    @Override public void onActivityCreated(Activity a, Bundle b) { }
    @Override public void onActivityResumed(Activity a) { }
    @Override public void onActivityPaused(Activity a) { }
    @Override public void onActivityStopped(Activity a) { }
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
    @Override public void onActivityDestroyed(Activity a) { done.remove(a); }
}
