package com.razxmobile.game.ui.brevomobile;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import java.util.Locale;

/**
 * Car panel at the bottom centre: a moving speed tape, big speed number, fuel and
 * car health, and four badges (engine, lights, belt, lock). Engine, lights and lock
 * can be tapped.
 */
public class BrevoMobileSpeedTape extends View {

    private final Activity act;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private final RectF[] badgeRects = {new RectF(), new RectF(), new RectF(), new RectF()};
    private static final String[] BADGES = {"ENGINE", "LIGHTS", "BELT", "LOCK"};
    private static final String[] BADGE_CMD = {"/en", "/light", null, "/lock"};

    private int speed, fuel, hp, mileage;
    private final int[] state = new int[4];
    private float shownSpeed;

    public BrevoMobileSpeedTape(Activity a) {
        super(a);
        act = a;
        BrevoMobileUi.init(a);
    }

    public void set(int speed, int fuel, int hp, int mileage, int engine, int light, int belt, int lock) {
        boolean changed = speed != this.speed || fuel != this.fuel || hp != this.hp || mileage != this.mileage
                || engine != state[0] || light != state[1] || belt != state[2] || lock != state[3];
        this.speed = speed;
        this.fuel = fuel;
        this.hp = hp;
        this.mileage = mileage;
        state[0] = engine;
        state[1] = light;
        state[2] = belt;
        state[3] = lock;
        if (changed) invalidate();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            for (int i = 0; i < 4; i++) {
                if (BADGE_CMD[i] != null && badgeRects[i].contains(e.getX(), e.getY())) return true;
            }
            return false;   // the rest of the panel lets the touch through to the game
        }
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            for (int i = 0; i < 4; i++) {
                if (BADGE_CMD[i] != null && badgeRects[i].contains(e.getX(), e.getY())) {
                    BrevoMobileUi.send(act, BADGE_CMD[i]);
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        // smooth needle
        shownSpeed += (speed - shownSpeed) * 0.35f;
        if (Math.abs(speed - shownSpeed) > 0.5f) postInvalidateOnAnimation();
        else shownSpeed = speed;

        // panel
        float c = BrevoMobileUi.uf(7);
        path.reset();
        path.moveTo(c, 0); path.lineTo(w, 0); path.lineTo(w, h - c); path.lineTo(w - c, h); path.lineTo(0, h); path.lineTo(0, c); path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(BrevoMobileUi.PANEL);
        cv.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, BrevoMobileUi.uf(0.5f)));
        p.setColor(0x26FFFFFF);
        cv.drawPath(path, p);

        float pad = BrevoMobileUi.uf(7);
        // ---- left: big speed
        float leftW = BrevoMobileUi.uf(58);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(BrevoMobileUi.techBlack());
        p.setTextSize(BrevoMobileUi.uf(22));
        p.setColor(BrevoMobileUi.INK);
        cv.drawText(String.valueOf(Math.round(shownSpeed)), pad, BrevoMobileUi.uf(23), p);
        p.setTypeface(BrevoMobileUi.bold());
        p.setTextSize(BrevoMobileUi.uf(4.4f));
        p.setColor(BrevoMobileUi.MUTED);
        cv.drawText("KM/H", pad, BrevoMobileUi.uf(30), p);
        p.setTypeface(BrevoMobileUi.tech());
        p.setTextSize(BrevoMobileUi.uf(4.8f));
        cv.drawText(String.format(Locale.US, "%06d km", Math.max(0, mileage)), pad, h - BrevoMobileUi.uf(6), p);

        // ---- middle: tape
        float tx0 = leftW, tx1 = w - BrevoMobileUi.uf(70), ty = BrevoMobileUi.uf(6), th = BrevoMobileUi.uf(20);
        cv.save();
        cv.clipRect(tx0, ty, tx1, ty + th);
        float mid = (tx0 + tx1) / 2f, pxPerKmh = BrevoMobileUi.uf(1.6f);
        int from = (int) (shownSpeed - (mid - tx0) / pxPerKmh) - 10;
        int to = (int) (shownSpeed + (tx1 - mid) / pxPerKmh) + 10;
        from = Math.max(0, from - from % 5);
        p.setStrokeWidth(Math.max(1f, BrevoMobileUi.uf(0.6f)));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(BrevoMobileUi.tech());
        p.setTextSize(BrevoMobileUi.uf(4.6f));
        for (int k = from; k <= to; k += 5) {
            float x = mid + (k - shownSpeed) * pxPerKmh;
            boolean major = k % 20 == 0;
            p.setColor(k > 160 ? 0xCCFF2D55 : (major ? 0xCCFFFFFF : 0x55FFFFFF));
            cv.drawLine(x, ty + th - (major ? BrevoMobileUi.uf(7) : BrevoMobileUi.uf(4)), x, ty + th, p);
            if (major) cv.drawText(String.valueOf(k), x, ty + BrevoMobileUi.uf(7), p);
        }
        // fade edges
        p.setShader(new LinearGradient(tx0, 0, tx0 + BrevoMobileUi.uf(18), 0, 0xFF0B0B12, 0x000B0B12, Shader.TileMode.CLAMP));
        cv.drawRect(tx0, ty, tx0 + BrevoMobileUi.uf(18), ty + th, p);
        p.setShader(new LinearGradient(tx1 - BrevoMobileUi.uf(18), 0, tx1, 0, 0x000B0B12, 0xFF0B0B12, Shader.TileMode.CLAMP));
        cv.drawRect(tx1 - BrevoMobileUi.uf(18), ty, tx1, ty + th, p);
        p.setShader(null);
        cv.restore();
        // centre marker
        p.setColor(BrevoMobileUi.RED);
        path.reset();
        path.moveTo(mid - BrevoMobileUi.uf(3), ty + th + BrevoMobileUi.uf(3.5f));
        path.lineTo(mid + BrevoMobileUi.uf(3), ty + th + BrevoMobileUi.uf(3.5f));
        path.lineTo(mid, ty + th - BrevoMobileUi.uf(1));
        path.close();
        cv.drawPath(path, p);

        // ---- badges under the tape
        float by = ty + th + BrevoMobileUi.uf(7), bh = BrevoMobileUi.uf(10);
        float bw = (tx1 - tx0 - BrevoMobileUi.uf(9)) / 4f;
        p.setTextSize(BrevoMobileUi.uf(4.2f));
        p.setTypeface(BrevoMobileUi.bold());
        for (int i = 0; i < 4; i++) {
            float bx = tx0 + i * (bw + BrevoMobileUi.uf(3));
            badgeRects[i].set(bx, by, bx + bw, by + bh);
            boolean on = state[i] == 1;
            int col = i == 3 ? (on ? BrevoMobileUi.RED : BrevoMobileUi.OK) : (on ? BrevoMobileUi.OK : 0x33FFFFFF);
            p.setColor(on || i == 3 ? (col & 0x00FFFFFF) | 0x33000000 : 0x14FFFFFF);
            cv.drawRect(badgeRects[i], p);
            p.setColor(i == 3 ? col : (on ? BrevoMobileUi.OK : BrevoMobileUi.MUTED));
            String label = i == 3 ? (on ? "LOCKED" : "OPEN") : BADGES[i];
            cv.drawText(label, bx + bw / 2, by + bh / 2 + BrevoMobileUi.uf(1.6f), p);
        }

        // ---- right: fuel + car health
        float rx = w - BrevoMobileUi.uf(64), rw = BrevoMobileUi.uf(56);
        drawMeter(cv, rx, BrevoMobileUi.uf(9), rw, "FUEL", fuel, fuel <= 15 ? BrevoMobileUi.RED : BrevoMobileUi.GOLD);
        drawMeter(cv, rx, BrevoMobileUi.uf(27), rw, "CAR", hp, hp <= 25 ? BrevoMobileUi.RED : BrevoMobileUi.BLUE);
    }

    private void drawMeter(Canvas cv, float x, float y, float w, String label, int value, int color) {
        value = Math.max(0, Math.min(100, value));
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(BrevoMobileUi.bold());
        p.setTextSize(BrevoMobileUi.uf(4.2f));
        p.setColor(BrevoMobileUi.MUTED);
        cv.drawText(label, x, y, p);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setTypeface(BrevoMobileUi.tech());
        p.setTextSize(BrevoMobileUi.uf(5.4f));
        p.setColor(BrevoMobileUi.INK);
        cv.drawText(value + "%", x + w, y + BrevoMobileUi.uf(0.5f), p);
        float by = y + BrevoMobileUi.uf(3);
        r.set(x, by, x + w, by + BrevoMobileUi.uf(3.4f));
        p.setColor(0x1FFFFFFF);
        cv.drawRect(r, p);
        r.right = x + w * value / 100f;
        p.setColor(color);
        cv.drawRect(r, p);
    }
}
