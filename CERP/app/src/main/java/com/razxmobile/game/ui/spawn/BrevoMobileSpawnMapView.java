package com.razxmobile.game.ui.spawn;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.core.content.res.ResourcesCompat;

import com.razxmobile.game.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Brevo Mobile RP - clean, flat map of San Andreas for the spawn selector.
 * Drawn in code (no game map image): land, water, main roads, a light grid and
 * one pin per spawn option. The camera glides to the chosen pin; nothing else moves.
 * World coordinates are the normal SA-MP ones (-3000..3000).
 */
public class BrevoMobileSpawnMapView extends View {

    public interface OnPinTap { void onPin(int index); }

    private static final class Pin {
        final float x, y;
        final String label;
        final int color;
        Pin(float x, float y, String label, int color) { this.x = x; this.y = y; this.label = label; this.color = color; }
    }

    private static final float WORLD = 3000f;

    private static final int C_WATER = 0xFF0A1220;
    private static final int C_LAND = 0xFF1A1D27;
    private static final int C_COAST = 0xFF2A2F3D;
    private static final int C_ROAD = 0xFF30364A;
    private static final int C_GRID = 0x0AFFFFFF;
    private static final int C_TEXT = 0xFFE9E8EE;
    private static final int C_ACCENT = 0xFFFF2D55;

    private static final float[] LAND = {
            -2950, 2950, 2950, 2950, 2950, -2450, 2800, -2750, 2400, -2870, 1800, -2900, 1150, -2950, 700, -2650,
            450, -2350, 300, -2050, 120, -1880, -300, -1980, -650, -2450, -1000, -2850, -2000, -2950, -2700, -2820,
            -2950, -2600, -2950, -1000, -2880, -400, -2950, 200, -2950, 1450, -2950, 2950};
    private static final float[] CHANNEL = {
            -2950, 1480, -2200, 1500, -1500, 1450, -1050, 1350, -1100, 1520, -1500, 1660, -2000, 1660, -2500, 1720, -2950, 1920};
    private static final float[] BAY = {
            -1500, 1450, -1050, 1350, -950, 800, -1000, 200, -1000, -500, -1150, -720, -1320, -520, -1260, 0, -1450, 520, -1560, 1100};
    private static final float[][] ROADS = {
            {1600, -1700, 1700, -800, 1700, 0, 1720, 800, 1650, 1400, 1700, 2300},
            {1300, -1650, 600, -1550, 0, -1500, -700, -1300, -1250, -900, -1600, -400, -1900, 0},
            {-1600, 1300, -1250, 1850, -500, 1950, 300, 1850, 1000, 1750, 1650, 1600},
            {1000, 1250, 300, 1150, -300, 1100, -900, 1350, -1300, 1700},
            {1700, 0, 900, -200, 300, -100, -300, -400, -700, -1300},
            {-1900, 0, -2100, -800, -2300, -1700, -2200, -2400}};
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path land = new Path(), channel = new Path(), bay = new Path(), roads = new Path();
    private final RectF r = new RectF();
    private final List<Pin> pins = new ArrayList<>();
    private final Typeface bold, black;
    private final float dp;

    private int selected = -1;
    private float camX = 0, camY = 0, camZoom = 1f;
    private ValueAnimator camAnim;
    private OnPinTap listener;

    public BrevoMobileSpawnMapView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        bold = ResourcesCompat.getFont(c, R.font.montserrat_bold);
        black = ResourcesCompat.getFont(c, R.font.montserrat_black);
        poly(land, LAND);
        poly(channel, CHANNEL);
        poly(bay, BAY);
        for (float[] road : ROADS) {
            roads.moveTo(road[0], -road[1]);
            for (int i = 2; i < road.length; i += 2) roads.lineTo(road[i], -road[i + 1]);
        }
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
    }

    private static void poly(Path p, float[] pts) {
        p.moveTo(pts[0], -pts[1]);
        for (int i = 2; i < pts.length; i += 2) p.lineTo(pts[i], -pts[i + 1]);
        p.close();
    }

    public void setOnPinTap(OnPinTap l) { listener = l; }

    public int addPin(float x, float y, String label, int color) {
        pins.add(new Pin(x, y, label, color));
        invalidate();
        return pins.size() - 1;
    }

    /** Select a pin, or -1 for an option without a street position (camera shows the whole state). */
    public void select(int index) {
        selected = index;
        if (index >= 0 && index < pins.size()) flyTo(pins.get(index).x, pins.get(index).y, 1.9f);
        else flyTo(0, 0, 1f);
    }

    private void flyTo(float tx, float ty, float tz) {
        if (camAnim != null) camAnim.cancel();
        final float sx = camX, sy = camY, sz = camZoom;
        camAnim = ValueAnimator.ofFloat(0f, 1f);
        camAnim.setDuration(650);
        camAnim.setInterpolator(new DecelerateInterpolator(2f));
        camAnim.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            camX = sx + (tx - sx) * t;
            camY = sy + (ty - sy) * t;
            camZoom = sz + (tz - sz) * t;
            invalidate();
        });
        camAnim.start();
    }

    // ------------------------------------------------------------------ drawing

    private float scale() { return Math.min(getWidth(), getHeight()) / (2 * WORLD) * 0.94f * camZoom; }

    private float sx(float wx) { return getWidth() / 2f + (wx - camX) * scale(); }

    private float sy(float wy) { return getHeight() / 2f - (wy - camY) * scale(); }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w == 0) return;
        float s = scale();

        c.drawColor(C_WATER);

        c.save();
        c.translate(w / 2f - camX * s, h / 2f + camY * s);
        c.scale(s, s);
        fill.setColor(C_LAND);
        c.drawPath(land, fill);
        fill.setColor(C_WATER);
        c.drawPath(channel, fill);
        c.drawPath(bay, fill);

        stroke.setColor(C_GRID);
        stroke.setStrokeWidth(1f * dp / s);
        for (int g = -3000; g <= 3000; g += 500) {
            c.drawLine(g, -3000, g, 3000, stroke);
            c.drawLine(-3000, g, 3000, g, stroke);
        }
        stroke.setColor(C_COAST);
        stroke.setStrokeWidth(1.2f * dp / s);
        c.drawPath(land, stroke);
        c.drawPath(channel, stroke);
        c.drawPath(bay, stroke);
        stroke.setColor(C_ROAD);
        stroke.setStrokeWidth(2f * dp / s);
        c.drawPath(roads, stroke);
        c.restore();

        // pins: others first, selected on top
        for (int i = 0; i < pins.size(); i++) if (i != selected) drawPin(c, pins.get(i), false);
        if (selected >= 0 && selected < pins.size()) drawPin(c, pins.get(selected), true);

        // scale bar + north
        float bx = 16 * dp, by = h - 16 * dp, len = 1000 * s;
        stroke.setColor(0x99E9E8EE);
        stroke.setStrokeWidth(1.5f * dp);
        c.drawLine(bx, by, bx + len, by, stroke);
        c.drawLine(bx, by - 4 * dp, bx, by, stroke);
        c.drawLine(bx + len, by - 4 * dp, bx + len, by, stroke);
        text.setTypeface(bold);
        text.setTextSize(9 * dp);
        text.setColor(0x99E9E8EE);
        text.setTextAlign(Paint.Align.LEFT);
        c.drawText("1 km", bx + len + 6 * dp, by + 3 * dp, text);
        text.setTextAlign(Paint.Align.RIGHT);
        text.setTypeface(black);
        c.drawText("N ↑", w - 16 * dp, by + 3 * dp, text);
        text.setTextAlign(Paint.Align.CENTER);
    }

    private void drawPin(Canvas c, Pin p, boolean sel) {
        float px = sx(p.x), py = sy(p.y);
        if (sel) {
            fill.setColor(0x33FF2D55);
            c.drawCircle(px, py, 16 * dp, fill);
        }
        fill.setColor(0xFFFFFFFF);
        c.drawCircle(px, py, (sel ? 8 : 6) * dp, fill);
        fill.setColor(sel ? C_ACCENT : p.color);
        c.drawCircle(px, py, (sel ? 6 : 4.5f) * dp, fill);

        text.setTypeface(sel ? black : bold);
        text.setTextSize((sel ? 11 : 9) * dp);
        float tw = text.measureText(p.label) + 14 * dp;
        float top = py - (sel ? 40 : 30) * dp;
        r.set(px - tw / 2, top, px + tw / 2, top + 20 * dp);
        fill.setColor(sel ? C_ACCENT : 0xE6111319);
        c.drawRoundRect(r, 4 * dp, 4 * dp, fill);
        if (!sel) {
            stroke.setColor(0x26FFFFFF);
            stroke.setStrokeWidth(1f * dp);
            c.drawRoundRect(r, 4 * dp, 4 * dp, stroke);
        }
        text.setColor(sel ? 0xFFFFFFFF : C_TEXT);
        c.drawText(p.label, px, top + 14 * dp, text);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
        if (e.getAction() != MotionEvent.ACTION_UP) return super.onTouchEvent(e);
        int best = -1;
        float bestD = 32 * dp;
        for (int i = 0; i < pins.size(); i++) {
            float d = (float) Math.hypot(sx(pins.get(i).x) - e.getX(), sy(pins.get(i).y) - e.getY());
            if (d < bestD) { bestD = d; best = i; }
        }
        if (best >= 0 && listener != null) {
            performClick();
            listener.onPin(best);
        }
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }
}
