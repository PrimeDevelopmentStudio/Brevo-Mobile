package com.razxmobile.launcher.util;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * BrevoMobile RP - animated launcher background (drawn in code, no image assets).
 * Night city: sky + low sun, twinkling stars, aurora ribbons, three parallax skyline layers,
 * wet road with car light trails, floating bokeh and a "razor" light sweep every 8 seconds.
 * Everything is laid out on a 1280 x 576 design canvas and scaled to cover the view.
 */
public class BrevoMobileBackgroundView extends View {

    private static final float W = 1280f, H = 576f, HOR = 410f;
    private static final float SUN_X = W * 0.72f, SUN_Y = HOR - 40f, SUN_R = 92f;
    private static final long FRAME_INTERVAL_MS = 33L;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flat = new Paint();
    private final Paint bmpPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final PorterDuffXfermode add = new PorterDuffXfermode(PorterDuff.Mode.ADD);
    private final Matrix matrix = new Matrix();
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final long start = SystemClock.uptimeMillis();

    private Shader sky, sunGlow, sunDisc, road, trailRed, trailWhite, sweep;
    private float[][] stars, motes, cars;
    private Layer[] layers;
    private Bitmap glowEmber, glowIce;
    private float quality = 1f;
    private boolean running;

    private static class Building { float x, w, h, ph; boolean antenna; }

    private static class Layer {
        float speed, y, span, maxH;
        int color;
        List<Building> buildings = new ArrayList<>();
        Bitmap[] tiles;
        static final float TILE = 512f;
    }

    public BrevoMobileBackgroundView(Context c) { super(c); init(); }
    public BrevoMobileBackgroundView(Context c, AttributeSet a) { super(c, a); init(); }
    public BrevoMobileBackgroundView(Context c, AttributeSet a, int s) { super(c, a, s); init(); }

    private void init() {
        Random r = new Random(5);
        stars = new float[140][];
        for (int i = 0; i < stars.length; i++)
            stars[i] = new float[]{r.nextFloat() * W, r.nextFloat() * HOR * 0.8f, r.nextFloat() * 1.4f + 0.3f, r.nextFloat() * 6.28f};
        motes = new float[38][];
        for (int i = 0; i < motes.length; i++)
            motes[i] = new float[]{r.nextFloat() * W, r.nextFloat() * H, 2 + r.nextFloat() * 7, 6 + r.nextFloat() * 16, r.nextFloat() * 6.28f, r.nextFloat() < 0.6f ? 1 : 0};
        cars = new float[16][];
        for (int i = 0; i < cars.length; i++)
            cars[i] = new float[]{r.nextFloat() * W, r.nextFloat() < 0.5f ? 1 : -1, 90 + r.nextFloat() * 160, 20 + r.nextFloat() * 60, r.nextFloat()};

        sky = new LinearGradient(0, 0, 0, HOR + 40,
                new int[]{0xFF04050B, 0xFF0F0A1F, 0xFF2A0D27, 0xFF5A1530},
                new float[]{0f, 0.45f, 0.8f, 1f}, Shader.TileMode.CLAMP);
        sunGlow = new RadialGradient(SUN_X, SUN_Y, 420,
                new int[]{0x8CFF7A3D, 0x38FF2D55, 0x00FF2D55}, new float[]{0f, 0.25f, 1f}, Shader.TileMode.CLAMP);
        sunDisc = new LinearGradient(0, SUN_Y - SUN_R, 0, SUN_Y + SUN_R, 0xFFFFB067, 0xFFFF2D55, Shader.TileMode.CLAMP);
        road = new LinearGradient(0, HOR + 22, 0, H, 0xFF0B0812, 0xFF030305, Shader.TileMode.CLAMP);
        trailRed = new LinearGradient(0, 0, 1, 0, 0xE6FF3C50, 0x00000000, Shader.TileMode.CLAMP);
        trailWhite = new LinearGradient(0, 0, 1, 0, 0xE6DCF0FF, 0x00000000, Shader.TileMode.CLAMP);
        sweep = new LinearGradient(-120, 0, 120, 0,
                new int[]{0x00FF2D55, 0x29FF5A6E, 0x00FF2D55}, null, Shader.TileMode.CLAMP);

        layers = new Layer[]{
                makeLayer(11, 60, 190, 30, 70, 1800, 4, HOR, 0xFF1A1430),
                makeLayer(23, 50, 240, 40, 90, 2000, 9, HOR + 8, 0xFF100C1C),
                makeLayer(37, 30, 160, 50, 120, 2200, 16, HOR + 22, 0xFF07060D)
        };
        glowEmber = glow(0x59FF7A3D);
        glowIce = glow(0x4D3BE3FF);
    }

    private static Bitmap glow(int color) {
        Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(32, 32, 32, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(32, 32, 32, p);
        return b;
    }

    private Layer makeLayer(long seed, float minH, float maxH, float minW, float maxW, float span,
                            float speed, float y, int color) {
        Random r = new Random(seed);
        Layer l = new Layer();
        l.speed = speed; l.y = y; l.color = color; l.maxH = maxH + 24;
        float x = 0;
        while (x < span) {
            Building b = new Building();
            b.x = x;
            b.w = minW + r.nextFloat() * (maxW - minW);
            b.h = minH + (float) Math.pow(r.nextFloat(), 1.6) * (maxH - minH);
            b.antenna = r.nextFloat() < 0.22f;
            b.ph = r.nextFloat() * 6.28f;
            l.buildings.add(b);
            x += b.w + (r.nextFloat() < 0.25f ? 4 + r.nextFloat() * 10 : 1);
        }
        l.span = x;
        return l;
    }

    /** Pre-renders each skyline layer (buildings + lit windows) into bitmap tiles. */
    private void buildTiles() {
        float[] winAlpha = {0.10f, 0.35f, 0.75f};
        int[] winColors = {0xFFFFD08A, 0xFFFF8FA3, 0xFF7FF0FF};
        for (int li = 0; li < layers.length; li++) {
            Layer l = layers[li];
            if (l.tiles != null) for (Bitmap b : l.tiles) if (b != null) b.recycle();
            int count = (int) Math.ceil(l.span / Layer.TILE);
            l.tiles = new Bitmap[count];
            Random r = new Random(100 + li);
            Paint p = new Paint();
            for (int t = 0; t < count; t++) {
                int pw = Math.max(1, Math.round(Layer.TILE * quality));
                int ph = Math.max(1, Math.round(l.maxH * quality));
                Bitmap bmp = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bmp);
                c.scale(quality, quality);
                c.translate(-t * Layer.TILE, 0);
                for (Building b : l.buildings) {
                    if (b.x > (t + 1) * Layer.TILE || b.x + b.w < t * Layer.TILE) continue;
                    float top = l.maxH - b.h;
                    p.setColor(l.color);
                    c.drawRect(b.x, top, b.x + b.w, l.maxH, p);
                    if (li == 2) {
                        p.setColor(0x2EFF2D55);
                        c.drawRect(b.x, top, b.x + b.w, top + 1.5f, p);
                    }
                    if (b.antenna) {
                        p.setColor(l.color);
                        c.drawRect(b.x + b.w / 2 - 1, top - 18, b.x + b.w / 2 + 1, top, p);
                    }
                    Random wr = new Random((long) (b.x * 31 + li));
                    for (float wy = 10; wy < b.h - 8; wy += 9) {
                        for (float wx = 5; wx < b.w - 5; wx += 8) {
                            if (wr.nextFloat() >= 0.32f) continue;
                            float pick = wr.nextFloat();
                            int col = pick > 0.83f ? winColors[2] : (pick > 0.70f ? winColors[1] : winColors[0]);
                            p.setColor(col);
                            p.setAlpha((int) (255 * winAlpha[li] * (0.7f + 0.3f * r.nextFloat())));
                            c.drawRect(b.x + wx, top + wy, b.x + wx + 3, top + wy + 4, p);
                        }
                    }
                    p.setAlpha(255);
                }
                l.tiles[t] = bmp;
            }
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (w == 0 || h == 0) return;
        float s = Math.max(w / W, h / H);
        ActivityManager activityManager = (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
        float maxQuality = activityManager != null && activityManager.isLowRamDevice() ? 1.25f : 1.6f;
        quality = Math.min(s, maxQuality);
        buildTiles();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateRunning(getWindowVisibility() == VISIBLE);
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        super.onDetachedFromWindow();
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        updateRunning(isVisible);
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateRunning(visibility == VISIBLE);
    }

    private void updateRunning(boolean visible) {
        boolean wasRunning = running;
        running = visible && getWindowVisibility() == VISIBLE && isAttachedToWindow();
        if (running && !wasRunning) postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int vw = getWidth(), vh = getHeight();
        if (vw == 0 || vh == 0 || layers[0].tiles == null) return;
        float t = (SystemClock.uptimeMillis() - start) / 1000f;
        float s = Math.max(vw / W, vh / H);

        canvas.save();
        canvas.translate((vw - W * s) / 2f, (vh - H * s) / 2f);
        canvas.scale(s, s);

        // sky and low sun
        flat.setShader(sky);
        canvas.drawRect(0, 0, W, H, flat);
        flat.setShader(sunGlow);
        canvas.drawRect(0, 0, W, H, flat);
        flat.setShader(null);

        canvas.save();
        path.reset();
        path.addCircle(SUN_X, SUN_Y, SUN_R, Path.Direction.CW);
        canvas.clipPath(path);
        paint.setShader(sunDisc);
        canvas.drawRect(SUN_X - SUN_R, SUN_Y - SUN_R, SUN_X + SUN_R, SUN_Y + SUN_R, paint);
        paint.setShader(null);
        flat.setColor(0xFF2A0D27);
        for (int k = 0; k < 7; k++) {
            float by = SUN_Y + 6 + k * 12 + (t * 6f) % 12f;
            canvas.drawRect(SUN_X - 100, by, SUN_X + 100, by + 2 + k * 1.2f, flat);
        }
        canvas.restore();

        // stars
        flat.setColor(0xFFFFFFFF);
        for (float[] st : stars) {
            flat.setAlpha((int) (255 * (0.25f + 0.6f * (0.5f + 0.5f * (float) Math.sin(t * 1.6f + st[3])))));
            canvas.drawRect(st[0], st[1], st[0] + st[2], st[1] + st[2], flat);
        }
        flat.setAlpha(255);

        // aurora ribbons
        paint.setXfermode(add);
        for (int a = 0; a < 2; a++) {
            float base = 120 + a * 70;
            path.reset();
            path.moveTo(0, base);
            for (float x = 0; x <= W; x += 20) {
                path.lineTo(x, base + (float) Math.sin(x / 180f + t * 0.35f + a * 2) * 30
                        + (float) Math.sin(x / 70f + t * 0.6f) * 8);
            }
            path.lineTo(W, base + 120);
            path.lineTo(0, base + 120);
            path.close();
            paint.setColor(a == 1 ? 0x0F3BE3FF : 0x12FF2D55);
            canvas.drawPath(path, paint);
        }
        paint.setXfermode(null);

        // skyline layers
        for (Layer l : layers) {
            float off = (t * l.speed) % l.span;
            float top = l.y - l.maxH;
            for (int rep = -1; rep <= 1; rep++) {
                for (int i = 0; i < l.tiles.length; i++) {
                    float x = i * Layer.TILE - off + rep * l.span;
                    float w = Math.min(Layer.TILE, l.span - i * Layer.TILE);
                    if (x > W || x + w < 0) continue;
                    rect.set(x, top, x + Layer.TILE, l.y);
                    canvas.drawBitmap(l.tiles[i], null, rect, bmpPaint);
                }
                for (Building b : l.buildings) {
                    if (!b.antenna) continue;
                    float bx = b.x - off + rep * l.span + b.w / 2;
                    if (bx < -4 || bx > W + 4) continue;
                    if (Math.sin(t * 3 + b.ph) > 0.2) {
                        paint.setColor(0xFFFF2D55);
                        canvas.drawCircle(bx, l.y - b.h - 19, 2.2f, paint);
                    }
                }
            }
            flat.setColor(l.color);
            canvas.drawRect(0, l.y - 0.5f, W, l.y + 200, flat);
        }

        // wet road + sun reflection + lane dashes
        flat.setShader(road);
        canvas.drawRect(0, HOR + 22, W, H, flat);
        flat.setShader(null);
        for (int k = 0; k < 14; k++) {
            float ry = HOR + 30 + k * 10;
            float rw = 200 - k * 9 + (float) Math.sin(t * 2 + k) * 14;
            flat.setColor(0xFFFF5A50);
            flat.setAlpha((int) (255 * Math.max(0f, 0.22f - k * 0.014f)));
            canvas.drawRect(SUN_X - rw / 2, ry, SUN_X + rw / 2, ry + 2, flat);
        }
        flat.setColor(0x14FFFFFF);
        for (float x = -((t * 140) % 80); x < W; x += 80) canvas.drawRect(x, HOR + 74, x + 40, HOR + 76, flat);

        // car light trails, bokeh, razor sweep (additive)
        paint.setXfermode(add);
        for (float[] c : cars) {
            float cx = (c[0] + c[1] * c[2] * t) % (W + 200);
            if (cx < 0) cx += W + 200;
            cx -= 100;
            float y = c[1] > 0 ? HOR + 60 + c[4] * 8 : HOR + 92 + c[4] * 12;
            Shader sh = c[1] > 0 ? trailRed : trailWhite;
            matrix.setScale(-c[1] * c[3], 1);
            matrix.postTranslate(cx, 0);
            sh.setLocalMatrix(matrix);
            paint.setShader(sh);
            float x0 = Math.min(cx, cx - c[1] * c[3]);
            canvas.drawRect(x0, y, x0 + c[3], y + 2.4f, paint);
        }
        paint.setShader(null);
        for (float[] m : motes) {
            float my = m[1] - m[3] * t;
            my = ((my % (H + 20)) + (H + 20)) % (H + 20) - 10;
            float mx = m[0] + (float) Math.sin(t + m[4]) * 12;
            rect.set(mx - m[2], my - m[2], mx + m[2], my + m[2]);
            bmpPaint.setXfermode(add);
            canvas.drawBitmap(m[5] > 0 ? glowEmber : glowIce, null, rect, bmpPaint);
            bmpPaint.setXfermode(null);
        }
        float ph = (t % 8f) / 8f;
        if (ph < 0.18f) {
            float xx = -300 + (ph / 0.18f) * (W + 600);
            canvas.save();
            canvas.translate(xx, 0);
            canvas.skew(-0.45f, 0);
            paint.setShader(sweep);
            canvas.drawRect(-120, 0, 120, H, paint);
            paint.setShader(null);
            canvas.restore();
        }
        paint.setXfermode(null);

        // soft vignette
        canvas.restore();

        if (running) postInvalidateDelayed(FRAME_INTERVAL_MS);
    }
}
