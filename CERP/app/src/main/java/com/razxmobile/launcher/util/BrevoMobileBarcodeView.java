package com.razxmobile.launcher.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** BrevoMobile RP - decorative barcode for the citizen ID card; the bars follow the text it is given. */
public class BrevoMobileBarcodeView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String code = "BREVO";

    public BrevoMobileBarcodeView(Context c) { super(c); init(); }
    public BrevoMobileBarcodeView(Context c, AttributeSet a) { super(c, a); init(); }
    public BrevoMobileBarcodeView(Context c, AttributeSet a, int s) { super(c, a, s); init(); }

    private void init() { paint.setColor(0xD9F4F2F7); }

    public void setCode(String text) {
        code = text == null || text.isEmpty() ? "BREVO" : text;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight();
        if (w <= 0) return;
        float unit = Math.max(1.5f, w / 140f);
        long seed = code.hashCode() * 2654435761L;
        float x = 0;
        int i = 0;
        while (x < w) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int bits = (int) ((seed >>> 33) & 7);
            float bar = unit * (1 + (bits & 3));
            float gap = unit * (1 + ((bits >> 2) & 1));
            boolean tall = (i % 11 == 0);
            c.drawRect(x, tall ? 0 : h * 0.12f, Math.min(w, x + bar), h, paint);
            x += bar + gap;
            i++;
        }
    }
}
