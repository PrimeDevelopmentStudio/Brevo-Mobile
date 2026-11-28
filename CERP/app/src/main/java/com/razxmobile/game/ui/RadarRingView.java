package com.razxmobile.game.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

/**
 * Health / armour ring drawn around the GTA radar (Grand-Mobile style).
 * Red arc  = health (starts at 12 o'clock, clockwise).
 * Blue arc = armour (thin outer ring, hidden when armour is 0).
 * Only redraws when a value actually changes.
 */
public class RadarRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint healthPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint armourTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint armourPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF healthRect = new RectF();
    private final RectF armourRect = new RectF();

    private int health = 0;
    private int armour = 0;

    private float healthStroke;
    private float armourStroke;
    private float gap;

    public RadarRingView(Context context) { this(context, null); }

    public RadarRingView(Context context, AttributeSet attrs) { this(context, attrs, 0); }

    public RadarRingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        healthStroke = dp(3.5f);
        armourStroke = dp(2f);
        gap = dp(1.5f);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(healthStroke);
        trackPaint.setColor(0x59000000);

        healthPaint.setStyle(Paint.Style.STROKE);
        healthPaint.setStrokeWidth(healthStroke);
        healthPaint.setStrokeCap(Paint.Cap.ROUND);
        healthPaint.setColor(0xFFFF4141);

        armourTrackPaint.setStyle(Paint.Style.STROKE);
        armourTrackPaint.setStrokeWidth(armourStroke);
        armourTrackPaint.setColor(0x40000000);

        armourPaint.setStyle(Paint.Style.STROKE);
        armourPaint.setStrokeWidth(armourStroke);
        armourPaint.setStrokeCap(Paint.Cap.ROUND);
        armourPaint.setColor(0xFF5096FF);

        // pure overlay: never steal touches from the game
        setClickable(false);
        setFocusable(false);
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    /** Space (px) the ring needs outside the radar circle on each side. */
    public int getRingPadding() {
        return (int) Math.ceil(armourStroke + gap + healthStroke + gap);
    }

    public void setValues(int newHealth, int newArmour) {
        newHealth = clamp(newHealth);
        newArmour = clamp(newArmour);
        if (newHealth == health && newArmour == armour) return;
        health = newHealth;
        armour = newArmour;
        invalidate();
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 100 ? 100 : v);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float size = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;

        float armourRadius = size / 2f - armourStroke / 2f;
        float healthRadius = armourRadius - armourStroke / 2f - gap - healthStroke / 2f;

        healthRect.set(cx - healthRadius, cy - healthRadius, cx + healthRadius, cy + healthRadius);
        armourRect.set(cx - armourRadius, cy - armourRadius, cx + armourRadius, cy + armourRadius);

        canvas.drawOval(healthRect, trackPaint);
        if (health > 0) {
            canvas.drawArc(healthRect, -90f, 360f * health / 100f, false, healthPaint);
        }

        if (armour > 0) {
            canvas.drawOval(armourRect, armourTrackPaint);
            canvas.drawArc(armourRect, -90f, 360f * armour / 100f, false, armourPaint);
        }
    }
}
