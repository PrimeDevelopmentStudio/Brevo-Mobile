package com.razxmobile.launcher.util;

import android.content.Context;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatImageButton;

import com.razxmobile.game.R;

/** Razx Mobile RP - speaker button that turns the launcher music on / off. Drop it into any launcher layout. */
public class RazxMusicButton extends AppCompatImageButton {

    private final Runnable refresh = new Runnable() {
        @Override public void run() { paint(); }
    };

    public RazxMusicButton(Context c) { super(c); init(); }
    public RazxMusicButton(Context c, AttributeSet a) { super(c, a); init(); }
    public RazxMusicButton(Context c, AttributeSet a, int s) { super(c, a, s); init(); }

    private void init() {
        setScaleType(ScaleType.FIT_CENTER);
        setOnClickListener(v -> {
            LauncherMusic m = LauncherMusic.get();
            if (m != null) m.toggle();
            paint();
        });
        paint();
    }

    private void paint() {
        LauncherMusic m = LauncherMusic.get();
        boolean on = m == null || m.isEnabled();
        setImageResource(on ? R.drawable.razx_ic_music_on : R.drawable.razx_ic_music_off);
        setAlpha(on ? 1f : 0.6f);
        setContentDescription(on ? "Turn music off" : "Turn music on");
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        LauncherMusic m = LauncherMusic.get();
        if (m != null) m.addListener(refresh);
        paint();
    }

    @Override protected void onDetachedFromWindow() {
        LauncherMusic m = LauncherMusic.get();
        if (m != null) m.removeListener(refresh);
        super.onDetachedFromWindow();
    }
}
