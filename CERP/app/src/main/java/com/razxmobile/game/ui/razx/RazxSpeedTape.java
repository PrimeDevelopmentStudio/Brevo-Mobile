package com.razxmobile.game.ui.razx;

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
public class RazxSpeedTape extends View {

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

    public RazxSpeedTape(Activity a) {
        super(a);
        act = a;
        RazxUi.init(a);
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
                    RazxUi.send(act, BADGE_CMD[i]);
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
        float c = RazxUi.uf(7);
        path.reset();
        path.moveTo(c, 0); path.lineTo(w, 0); path.lineTo(w, h - c); path.lineTo(w - c, h); path.lineTo(0, h); path.lineTo(0, c); path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(RazxUi.PANEL);
        cv.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, RazxUi.uf(0.5f)));
        p.setColor(0x26FFFFFF);
        cv.drawPath(path, p);

        float pad = RazxUi.uf(7);
        // ---- left: big speed
        float leftW = RazxUi.uf(58);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(RazxUi.techBlack());
        p.setTextSize(RazxUi.uf(22));
        p.setColor(RazxUi.INK);
        cv.drawText(String.valueOf(Math.round(shownSpeed)), pad, RazxUi.uf(23), p);
        p.setTypeface(RazxUi.bold());
        p.setTextSize(RazxUi.uf(4.4f));
        p.setColor(RazxUi.MUTED);
        cv.drawText("KM/H", pad, RazxUi.uf(30), p);
        p.setTypeface(RazxUi.tech());
        p.setTextSize(RazxUi.uf(4.8f));
        cv.drawText(String.format(Locale.US, "%06d km", Math.max(0, mileage)), pad, h - RazxUi.uf(6), p);

        // ---- middle: tape
        float tx0 = leftW, tx1 = w - RazxUi.uf(70), ty = RazxUi.uf(6), th = RazxUi.uf(20);
        cv.save();
        cv.clipRect(tx0, ty, tx1, ty + th);
        float mid = (tx0 + tx1) / 2f, pxPerKmh = RazxUi.uf(1.6f);
        int from = (int) (shownSpeed - (mid - tx0) / pxPerKmh) - 10;
        int to = (int) (shownSpeed + (tx1 - mid) / pxPerKmh) + 10;
        from = Math.max(0, from - from % 5);
        p.setStrokeWidth(Math.max(1f, RazxUi.uf(0.6f)));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(RazxUi.tech());
        p.setTextSize(RazxUi.uf(4.6f));
        for (int k = from; k <= to; k += 5) {
            float x = mid + (k - shownSpeed) * pxPerKmh;
            boolean major = k % 20 == 0;
            p.setColor(k > 160 ? 0xCCFF2D55 : (major ? 0xCCFFFFFF : 0x55FFFFFF));
            cv.drawLine(x, ty + th - (major ? RazxUi.uf(7) : RazxUi.uf(4)), x, ty + th, p);
            if (major) cv.drawText(String.valueOf(k), x, ty + RazxUi.uf(7), p);
        }
        // fade edges
        p.setShader(new LinearGradient(tx0, 0, tx0 + RazxUi.uf(18), 0, 0xFF0B0B12, 0x000B0B12, Shader.TileMode.CLAMP));
        cv.drawRect(tx0, ty, tx0 + RazxUi.uf(18), ty + th, p);
        p.setShader(new LinearGradient(tx1 - RazxUi.uf(18), 0, tx1, 0, 0x000B0B12, 0xFF0B0B12, Shader.TileMode.CLAMP));
        cv.drawRect(tx1 - RazxUi.uf(18), ty, tx1, ty + th, p);
        p.setShader(null);
        cv.restore();
        // centre marker
        p.setColor(RazxUi.RED);
        path.reset();
        path.moveTo(mid - RazxUi.uf(3), ty + th + RazxUi.uf(3.5f));
        path.lineTo(mid + RazxUi.uf(3), ty + th + RazxUi.uf(3.5f));
        path.lineTo(mid, ty + th - RazxUi.uf(1));
        path.close();
        cv.drawPath(path, p);

        // ---- badges under the tape
        float by = ty + th + RazxUi.uf(7), bh = RazxUi.uf(10);
        float bw = (tx1 - tx0 - RazxUi.uf(9)) / 4f;
        p.setTextSize(RazxUi.uf(4.2f));
        p.setTypeface(RazxUi.bold());
        for (int i = 0; i < 4; i++) {
            float bx = tx0 + i * (bw + RazxUi.uf(3));
            badgeRects[i].set(bx, by, bx + bw, by + bh);
            boolean on = state[i] == 1;
            int col = i == 3 ? (on ? RazxUi.RED : RazxUi.OK) : (on ? RazxUi.OK : 0x33FFFFFF);
            p.setColor(on || i == 3 ? (col & 0x00FFFFFF) | 0x33000000 : 0x14FFFFFF);
            cv.drawRect(badgeRects[i], p);
            p.setColor(i == 3 ? col : (on ? RazxUi.OK : RazxUi.MUTED));
            String label = i == 3 ? (on ? "LOCKED" : "OPEN") : BADGES[i];
            cv.drawText(label, bx + bw / 2, by + bh / 2 + RazxUi.uf(1.6f), p);
        }

        // ---- right: fuel + car health
        float rx = w - RazxUi.uf(64), rw = RazxUi.uf(56);
        drawMeter(cv, rx, RazxUi.uf(9), rw, "FUEL", fuel, fuel <= 15 ? RazxUi.RED : RazxUi.GOLD);
        drawMeter(cv, rx, RazxUi.uf(27), rw, "CAR", hp, hp <= 25 ? RazxUi.RED : RazxUi.BLUE);
    }

    private void drawMeter(Canvas cv, float x, float y, float w, String label, int value, int color) {
        value = Math.max(0, Math.min(100, value));
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(RazxUi.bold());
        p.setTextSize(RazxUi.uf(4.2f));
        p.setColor(RazxUi.MUTED);
        cv.drawText(label, x, y, p);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setTypeface(RazxUi.tech());
        p.setTextSize(RazxUi.uf(5.4f));
        p.setColor(RazxUi.INK);
        cv.drawText(value + "%", x + w, y + RazxUi.uf(0.5f), p);
        float by = y + RazxUi.uf(3);
        r.set(x, by, x + w, by + RazxUi.uf(3.4f));
        p.setColor(0x1FFFFFFF);
        cv.drawRect(r, p);
        r.right = x + w * value / 100f;
        p.setColor(color);
        cv.drawRect(r, p);
    }
}
