package com.razxmobile.game.ui.brevomobile;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.nvidia.devtech.NvEventQueueActivity;
import com.razxmobile.game.R;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * BrevoMobile HUD style kit: colours, sizes, fonts and the "cut steel" panel shape.
 * Every size is in design units: 1 unit = screen height / 360, so the HUD looks
 * the same on every phone (the HTML preview used a 1280x720 stage = 2 px per unit).
 */
public final class BrevoMobileUi {

    public static final int RED = 0xFFFF2D55;
    public static final int EMBER = 0xFFFF7A3D;
    public static final int INK = 0xFFF3F1F6;
    public static final int MUTED = 0xFFA3A1B0;
    public static final int DIM = 0xFF63616F;
    public static final int OK = 0xFF3DDC84;
    public static final int BLUE = 0xFF4CC9FF;
    public static final int GOLD = 0xFFFFC23D;
    public static final int VIOLET = 0xFFB18CFF;
    public static final int PANEL = 0xCC0B0B12;     // HUD glass
    public static final int PANEL_SOLID = 0xF5101017; // menus
    public static final int TILE = 0x0FFFFFFF;
    public static final int LINE = 0x1AFFFFFF;

    private static float unit = 3f;
    private static float userScale = 1f;
    private static Typeface tech, techBlack, bold, semi, medium;
    private static DecimalFormat money;

    private BrevoMobileUi() { }

    public static void init(Context c) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        int shortSide = Math.min(dm.widthPixels, dm.heightPixels);
        userScale = prefs(c).getFloat("hud_scale", 1f);
        SharedPreferences p = prefs(c);
        if (!p.contains("graphics")) p.edit().putInt("graphics", 2).apply();
        unit = Math.max(1.5f, shortSide / 360f) * userScale;
        DecimalFormatSymbols sy = new DecimalFormatSymbols(Locale.US);
        sy.setGroupingSeparator(',');
        money = new DecimalFormat("#,##0", sy);
        tech = font(c, R.font.akrobat_bold, Typeface.DEFAULT_BOLD);
        techBlack = font(c, R.font.akrobat_black, Typeface.DEFAULT_BOLD);
        bold = font(c, R.font.montserrat_bold, Typeface.DEFAULT_BOLD);
        semi = font(c, R.font.montserrat_semibold, Typeface.DEFAULT_BOLD);
        medium = font(c, R.font.montserrat_medium, Typeface.DEFAULT);
    }

    private static Typeface font(Context c, int id, Typeface fallback) {
        try {
            Typeface t = ResourcesCompat.getFont(c, id);
            return t != null ? t : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("brevomobile_hud", Context.MODE_PRIVATE);
    }

    public static int u(float v) { return Math.round(v * unit); }
    public static float uf(float v) { return v * unit; }

    public static Typeface tech() { return tech != null ? tech : Typeface.DEFAULT_BOLD; }
    public static Typeface techBlack() { return techBlack != null ? techBlack : Typeface.DEFAULT_BOLD; }
    public static Typeface bold() { return bold != null ? bold : Typeface.DEFAULT_BOLD; }
    public static Typeface semi() { return semi != null ? semi : Typeface.DEFAULT_BOLD; }
    public static Typeface medium() { return medium != null ? medium : Typeface.DEFAULT; }

    public static String money(long v) {
        if (money == null) return "$" + v;
        return (v < 0 ? "-$" : "$") + money.format(Math.abs(v));
    }

    public static String num(long v) {
        return money == null ? String.valueOf(v) : money.format(v);
    }

    public static TextView text(Context c, String s, float size, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, uf(size));
        t.setTypeface(tf);
        t.setIncludeFontPadding(false);
        t.setSingleLine(false);
        return t;
    }

    /** Small upper-case label ("TOTAL TIME"). */
    public static TextView label(Context c, String s) {
        TextView t = text(c, s.toUpperCase(Locale.US), 4.6f, MUTED, bold());
        t.setLetterSpacing(0.14f);
        return t;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpw(float weight) {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
    }

    public static void margins(View v, float l, float t, float r, float b) {
        if (v.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams) {
            android.view.ViewGroup.MarginLayoutParams m = (android.view.ViewGroup.MarginLayoutParams) v.getLayoutParams();
            m.setMargins(u(l), u(t), u(r), u(b));
            v.setLayoutParams(m);
        }
    }

    /** Panel box used in the menus. */
    public static LinearLayout box(Context c) {
        LinearLayout b = col(c);
        b.setBackground(new Cut(TILE, 0, 5f));
        b.setPadding(u(7), u(6), u(7), u(7));
        return b;
    }

    /**
     * Flat button. kind: 0 = red (main), 1 = ghost, 2 = green, 3 = danger.
     */
    public static TextView button(Context c, String s, int kind, View.OnClickListener l) {
        TextView b = text(c, s, 5.6f, kind == 1 ? INK : (kind == 3 ? 0xFFFF8AA0 : (kind == 2 ? 0xFF0B0B10 : 0xFFFFFFFF)), bold());
        b.setGravity(Gravity.CENTER);
        b.setPadding(u(8), u(5), u(8), u(5));
        int fill;
        switch (kind) {
            case 1: fill = 0x14FFFFFF; break;
            case 2: fill = OK; break;
            case 3: fill = 0xFF3A1620; break;
            default: fill = RED; break;
        }
        Cut bg = new Cut(fill, 0, 3.5f);
        if (kind == 0) bg.gradient(RED, EMBER);
        b.setBackground(bg);
        b.setClickable(true);
        b.setOnClickListener(l);
        pressFx(b);
        return b;
    }

    public static void pressFx(View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(70).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                    break;
            }
            return false;
        });
    }

    /**
     * The game window does not resize for the keyboard, so a text field in the lower half
     * would be hidden. When the field gets focus the panel slides up; it comes back when
     * the field loses focus.
     */
    public static void liftOnFocus(View field, View panel) {
        field.setOnFocusChangeListener((v, has) -> {
            if (!has) { panel.animate().translationY(0).setDuration(150).start(); return; }
            int[] loc = new int[2];
            v.getLocationOnScreen(loc);
            int screenH = v.getResources().getDisplayMetrics().heightPixels;
            float target = screenH * 0.28f;
            float shift = loc[1] - panel.getTranslationY() - target;
            panel.animate().translationY(shift > 0 ? -shift : 0).setDuration(180).start();
        });
    }

    /** Sends a command / chat line to the server as if the player typed it. */
    public static void send(Activity a, String cmd) {
        try {
            if (a instanceof NvEventQueueActivity) {
                ((NvEventQueueActivity) a).sendCommand(cmd.getBytes("windows-1251"));
            }
        } catch (Throwable ignored) {
        }
    }

    public static int parse(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    public static String at(String[] p, int i) {
        return p != null && i < p.length && p[i] != null ? p[i] : "";
    }

    // ------------------------------------------------------------------ "cut steel" panel

    /** Rectangle with the top-left and bottom-right corners cut off. */
    public static class Cut extends Drawable {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float cut;
        private int g1, g2;
        private boolean grad;

        public Cut(int fillColor, int strokeColor, float cutUnits) {
            fill.setColor(fillColor);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Math.max(1f, uf(0.5f)));
            stroke.setColor(strokeColor);
            cut = uf(cutUnits);
        }

        public Cut gradient(int a, int b) {
            g1 = a;
            g2 = b;
            grad = true;
            return this;
        }

        public void setFill(int color) {
            grad = false;
            fill.setShader(null);
            fill.setColor(color);
            invalidateSelf();
        }

        @Override
        protected void onBoundsChange(android.graphics.Rect b) {
            super.onBoundsChange(b);
            if (grad) fill.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom, g1, g2, Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(Canvas canvas) {
            android.graphics.Rect b = getBounds();
            float c = Math.min(cut, Math.min(b.width(), b.height()) / 3f);
            path.reset();
            path.moveTo(b.left + c, b.top);
            path.lineTo(b.right, b.top);
            path.lineTo(b.right, b.bottom - c);
            path.lineTo(b.right - c, b.bottom);
            path.lineTo(b.left, b.bottom);
            path.lineTo(b.left, b.top + c);
            path.close();
            canvas.drawPath(path, fill);
            if (stroke.getColor() != 0) canvas.drawPath(path, stroke);
        }

        @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); invalidateSelf(); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
