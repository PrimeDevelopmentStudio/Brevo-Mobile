package com.razxmobile.game.ui.brevomobile;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/** Round quick menu opened by the R button. 8 sectors around a centre "close" button. */
public class BrevoMobileWheel extends View {

    private static final String[][] ITEMS = {
            {"MENU", "profile"}, {"PHONE", "phone"}, {"STATS", "stats"}, {"ORG", "org"},
            {"FAMILY", "family"}, {"ITEMS", "inventory"}, {"GPS", "gps"}, {"REPORT", "reports"}
    };

    private static FrameLayout overlay;

    private final Activity act;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF outer = new RectF(), inner = new RectF();
    private int hover = -1;
    private float appear = 0f;

    public static void open(Activity a) {
        if (overlay != null) { close(); return; }
        BrevoMobileMenu.close();
        BrevoMobilePhone.close();
        ViewGroup content = a.findViewById(android.R.id.content);
        if (content == null) return;
        overlay = new FrameLayout(a);
        overlay.setBackgroundColor(0x99000000);
        overlay.setClickable(true);
        BrevoMobileWheel w = new BrevoMobileWheel(a);
        overlay.addView(w, new FrameLayout.LayoutParams(-1, -1));
        content.addView(overlay, new ViewGroup.LayoutParams(-1, -1));
        overlay.setAlpha(0f);
        overlay.animate().alpha(1f).setDuration(140).start();
        w.animateIn();
    }

    public static void close() {
        if (overlay == null) return;
        View o = overlay;
        overlay = null;
        if (o.getParent() instanceof ViewGroup) ((ViewGroup) o.getParent()).removeView(o);
    }

    public static boolean isOpen() { return overlay != null; }

    private BrevoMobileWheel(Activity a) {
        super(a);
        act = a;
    }

    private void animateIn() {
        android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(200);
        va.addUpdateListener(an -> { appear = (float) an.getAnimatedValue(); invalidate(); });
        va.start();
    }

    private float radius() { return BrevoMobileUi.uf(78) * (0.85f + 0.15f * appear); }
    private float hole() { return BrevoMobileUi.uf(30); }

    private int hit(float x, float y) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float dx = x - cx, dy = y - cy;
        double d = Math.sqrt(dx * dx + dy * dy);
        if (d < hole()) return -2;          // centre: close
        if (d > radius() + BrevoMobileUi.uf(6)) return -3;   // outside: close
        double ang = Math.toDegrees(Math.atan2(dy, dx)) + 90 + 22.5;   // 0 = top
        while (ang < 0) ang += 360;
        return (int) (ang / 45) % 8;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int h = hit(e.getX(), e.getY());
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                if (h != hover) { hover = h; invalidate(); }
                return true;
            case MotionEvent.ACTION_UP:
                hover = -1;
                close();
                if (h >= 0) {
                    String target = ITEMS[h][1];
                    if ("phone".equals(target)) BrevoMobilePhone.open(act);
                    else BrevoMobileMenu.open(act, target);
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                hover = -1;
                invalidate();
                return true;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas cv) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, r = radius(), ri = hole() + BrevoMobileUi.uf(4);
        outer.set(cx - r, cy - r, cx + r, cy + r);
        inner.set(cx - ri, cy - ri, cx + ri, cy + ri);
        for (int i = 0; i < 8; i++) {
            float start = -90 - 22.5f + i * 45 + 1.2f, sweep = 45 - 2.4f;
            path.reset();
            path.arcTo(outer, start, sweep);
            path.arcTo(inner, start + sweep, -sweep);
            path.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(i == hover ? 0xE6FF2D55 : 0xE6101017);
            cv.drawPath(path, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(BrevoMobileUi.uf(0.5f));
            p.setColor(0x26FFFFFF);
            cv.drawPath(path, p);

            double mid = Math.toRadians(-90 + i * 45);
            float tr = (r + ri) / 2f;
            float tx = cx + (float) Math.cos(mid) * tr, ty = cy + (float) Math.sin(mid) * tr;
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(BrevoMobileUi.bold());
            p.setTextSize(BrevoMobileUi.uf(5.2f));
            p.setColor(i == hover ? 0xFFFFFFFF : BrevoMobileUi.INK);
            cv.drawText(ITEMS[i][0], tx, ty + BrevoMobileUi.uf(2f), p);
        }
        // centre
        p.setStyle(Paint.Style.FILL);
        p.setColor(hover == -2 ? 0xFF2A0F17 : 0xF20B0B12);
        cv.drawCircle(cx, cy, hole(), p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(BrevoMobileUi.RED);
        p.setStrokeWidth(BrevoMobileUi.uf(1f));
        cv.drawCircle(cx, cy, hole(), p);
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(BrevoMobileUi.techBlack());
        p.setTextSize(BrevoMobileUi.uf(11f));
        p.setColor(BrevoMobileUi.RED);
        cv.drawText("B", cx, cy + BrevoMobileUi.uf(1.5f), p);
        p.setTypeface(BrevoMobileUi.bold());
        p.setTextSize(BrevoMobileUi.uf(4f));
        p.setColor(BrevoMobileUi.MUTED);
        cv.drawText("CLOSE", cx, cy + BrevoMobileUi.uf(9f), p);
    }
}
