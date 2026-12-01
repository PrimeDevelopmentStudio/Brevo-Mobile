package com.razxmobile.launcher.activity;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.core.content.res.ResourcesCompat;

import com.razxmobile.game.R;
import com.razxmobile.launcher.util.LauncherUi;

import java.util.Locale;

/**
 * BrevoMobile RP - before the game loads:
 *   1) "First time here" / "I play here already"  (regular players go straight to the loading screen,
 *      the choice is remembered)
 *   2) first time: the BrevoMobile guide (animated host) explains the server, speaking with the phone's
 *      text-to-speech, with lip sync, blinking, breathing and hand gestures.
 *      Top: language switch English / Hindi. Bottom: the subtitle in the other language.
 *   Real-person version: put res/raw/guide_en.mp4 and res/raw/guide_hi.mp4 into the app (your own,
 *   licensed video of a presenter); then the video is played instead of the drawn host.
 */
public class WelcomeActivity extends Activity {

    public static final String PREFS = "endless_launcher";
    public static final String KEY_DONE = "brevomobile_welcome_done";

    /** true when the welcome screen still has to be shown before the game */
    public static boolean needed(Context c) {
        return !c.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_DONE, false);
    }

    // ------------------------------------------------------------------ script (English / Hindi)
    private static final String[][] SCRIPT = {
            {"Hello, and welcome to Brevo Mobile! I'm Riya, your guide. Let me show you how life works in our city.",
             "नमस्ते, Brevo Mobile में आपका स्वागत है! मैं रिया हूँ, आपकी गाइड। चलिए, आपको दिखाती हूँ कि हमारे शहर में ज़िंदगी कैसे चलती है।"},
            {"This is a role play server. You are a real person here: you work, earn money, buy a house and make friends.",
             "यह एक रोलप्ले सर्वर है। यहाँ आप एक असली इंसान हैं: काम करते हैं, पैसे कमाते हैं, घर खरीदते हैं और दोस्त बनाते हैं।"},
            {"After you spawn, open the menu with the R button. Your phone has the bank, the GPS, your property and much more.",
             "स्पॉन होने के बाद R बटन से मेन्यू खोलिए। आपके फ़ोन में बैंक, GPS, आपकी प्रॉपर्टी और बहुत कुछ है।"},
            {"Start with a job from the GPS. Save money, then buy a business, a house or an apartment, even at the auction.",
             "GPS से कोई जॉब शुरू कीजिए। पैसे बचाइए, फिर बिज़नेस, घर या अपार्टमेंट खरीदिए, ऑक्शन में भी।"},
            {"Join a faction or a family. Every day there are Family Wars, State versus Crime and the Van War.",
             "किसी फ़ैक्शन या फ़ैमिली में शामिल होइए। हर दिन फ़ैमिली वॉर, स्टेट बनाम क्राइम और वैन वॉर होते हैं।"},
            {"Respect the rules and other players. If someone breaks them, send a report and our admins will help you.",
             "नियमों और दूसरे खिलाड़ियों का सम्मान कीजिए। अगर कोई नियम तोड़े, तो रिपोर्ट भेजिए, हमारे एडमिन मदद करेंगे।"},
            {"That's all! Your new life starts now. Have fun, and see you in the city!",
             "बस इतना ही! आपकी नई ज़िंदगी अब शुरू होती है। मज़े कीजिए, और शहर में मिलते हैं!"}
    };

    private static final int RED = 0xFFFF2D55, INK = 0xFFFFFFFF, MUTED = 0xFFA3A1B0, PANEL = 0xE60E0E14;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private TextToSpeech tts;
    private boolean ttsReady, hindi;
    private int line = -1;
    private GuideView guide;
    private VideoView video;
    private TextView subtitle, spoken, langEn, langHi, counter;
    private LinearLayout progress;
    private WaveView wave;
    private boolean leaving;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        hindi = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("brevomobile_welcome_hi", false);
        FrameLayout stage = new FrameLayout(this);
        stage.addView(new Backdrop(this), new FrameLayout.LayoutParams(-1, -1));
        root = new FrameLayout(this);
        stage.addView(root, new FrameLayout.LayoutParams(-1, -1));
        setContentView(stage);
        showChoice();
    }

    // ================================================================== 1) choice
    private void showChoice() {
        root.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);

        TextView logo = text("BREVO MOBILE", 30, RED, true);
        logo.setLetterSpacing(0.12f);
        col.addView(logo);
        TextView q = text("Are you new here?  ·  क्या आप यहाँ नए हैं?", 15, MUTED, false);
        q.setPadding(0, dp(6), 0, dp(22));
        col.addView(q);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(card("FIRST TIME", "I'm new - show me around", "पहली बार - मुझे सब समझाइए", RED, v -> startIntro()), cardLp());
        View gap = new View(this);
        row.addView(gap, new LinearLayout.LayoutParams(dp(16), 1));
        row.addView(card("REGULAR PLAYER", "I play here already", "मैं पहले से खेलता हूँ", 0xFF3DDC84, v -> finishWelcome()), cardLp());
        col.addView(row);

        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        col.setAlpha(0f);
        col.setTranslationY(dp(14));
        col.animate().alpha(1f).translationY(0).setDuration(450).setInterpolator(new DecelerateInterpolator()).start();
    }

    private LinearLayout.LayoutParams cardLp() { return new LinearLayout.LayoutParams(dp(250), dp(150)); }

    private View card(String title, String en, String hi, int color, View.OnClickListener l) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(18), dp(14), dp(18), dp(14));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF181822, 0xFF101018});
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(2), color);
        c.setBackground(bg);
        View bar = new View(this);
        GradientDrawable bd = new GradientDrawable();
        bd.setColor(color);
        bd.setCornerRadius(dp(2));
        bar.setBackground(bd);
        c.addView(bar, new LinearLayout.LayoutParams(dp(36), dp(4)));
        TextView t = text(title, 20, INK, true);
        t.setPadding(0, dp(10), 0, dp(4));
        c.addView(t);
        c.addView(text(en, 13, MUTED, false));
        c.addView(text(hi, 13, MUTED, false));
        c.setClickable(true);
        c.setOnClickListener(v -> { v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(80).start()).start(); l.onClick(v); });
        return c;
    }

    // ================================================================== 2) intro
    private void startIntro() {
        root.removeAllViews();
        int vid = getResources().getIdentifier(hindi ? "guide_hi" : "guide_en", "raw", getPackageName());
        if (vid != 0) {
            // own presenter video (real person)
            video = new VideoView(this);
            root.addView(video, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
            video.setVideoURI(Uri.parse("android.resource://" + getPackageName() + "/" + vid));
            video.setOnCompletionListener(mp -> finishWelcome());
            video.start();
        } else {
            guide = new GuideView(this);
            FrameLayout.LayoutParams gl = new FrameLayout.LayoutParams(dp(330), -1, Gravity.START | Gravity.BOTTOM);
            gl.leftMargin = dp(30);
            root.addView(guide, gl);
            guide.setTranslationX(-dp(260));
            guide.setAlpha(0f);
            guide.animate().translationX(0).alpha(1f).setDuration(900).setInterpolator(new DecelerateInterpolator(2f)).start();
        }

        // speech bubble (spoken language) on the right
        LinearLayout bubble = new LinearLayout(this);
        bubble.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bb = new GradientDrawable();
        bb.setColor(PANEL);
        bb.setCornerRadius(dp(16));
        bb.setStroke(dp(1), 0x33FFFFFF);
        bubble.setBackground(bb);
        bubble.setPadding(dp(20), dp(16), dp(20), dp(16));
        LinearLayout whoRow = new LinearLayout(this);
        whoRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView who = text("RIYA  ·  BREVOMOBILE GUIDE", 12, RED, true);
        who.setLetterSpacing(0.1f);
        whoRow.addView(who, new LinearLayout.LayoutParams(0, -2, 1));
        wave = new WaveView(this);
        whoRow.addView(wave, new LinearLayout.LayoutParams(dp(70), dp(18)));
        bubble.addView(whoRow);
        spoken = text("", 18, INK, false);
        spoken.setPadding(0, dp(8), 0, 0);
        spoken.setLineSpacing(0, 1.15f);
        bubble.addView(spoken);
        // back / replay / next
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.END);
        nav.setPadding(0, dp(12), 0, 0);
        nav.addView(navPill("‹  BACK", v -> { if (line > 0) { line--; speak(line); } }));
        nav.addView(navPill("REPLAY", v -> { if (line >= 0) speak(line); }));
        TextView nx = navPill("NEXT  ›", v -> next());
        GradientDrawable nb = new GradientDrawable();
        nb.setColor(RED);
        nb.setCornerRadius(dp(18));
        nx.setBackground(nb);
        nx.setTextColor(INK);
        nav.addView(nx);
        bubble.addView(nav);
        // progress segments
        progress = new LinearLayout(this);
        progress.setPadding(0, dp(12), 0, 0);
        for (int i = 0; i < SCRIPT.length; i++) {
            View seg = new View(this);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(3), 1);
            sp.rightMargin = dp(4);
            progress.addView(seg, sp);
        }
        bubble.addView(progress);
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL | Gravity.END);
        bl.leftMargin = dp(video != null ? 40 : 380);
        bl.rightMargin = dp(40);
        bl.bottomMargin = dp(40);
        if (video == null) root.addView(bubble, bl);

        // subtitle (the other language) at the bottom
        subtitle = text("", 15, 0xFFFFE08A, false);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(dp(16), dp(8), dp(16), dp(8));
        GradientDrawable sb = new GradientDrawable();
        sb.setColor(0xB3000000);
        sb.setCornerRadius(dp(10));
        subtitle.setBackground(sb);
        FrameLayout.LayoutParams sl = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        sl.bottomMargin = dp(18);
        sl.leftMargin = dp(60);
        sl.rightMargin = dp(60);
        root.addView(subtitle, sl);

        // top bar: language + counter + skip
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("BREVO MOBILE", 15, RED, true);
        brand.setLetterSpacing(0.1f);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout seg = new LinearLayout(this);
        GradientDrawable sg = new GradientDrawable();
        sg.setColor(0xFF15151E);
        sg.setCornerRadius(dp(20));
        seg.setBackground(sg);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        langEn = pill("ENGLISH", v -> setLang(false));
        langHi = pill("हिंदी", v -> setLang(true));
        seg.addView(langEn);
        seg.addView(langHi);
        top.addView(seg);
        counter = text("", 13, MUTED, true);
        counter.setPadding(dp(16), 0, dp(16), 0);
        top.addView(counter);
        TextView skip = pill("SKIP  ›", v -> finishWelcome());
        GradientDrawable kb = new GradientDrawable();
        kb.setColor(RED);
        kb.setCornerRadius(dp(20));
        skip.setBackground(kb);
        skip.setTextColor(INK);
        top.addView(skip);
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        tl.leftMargin = dp(24); tl.rightMargin = dp(24); tl.topMargin = dp(14);
        root.addView(top, tl);
        paintLang();

        if (video != null) return;
        tts = new TextToSpeech(this, status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
            if (ttsReady) {
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) { ui.post(() -> { if (guide != null) guide.setTalking(true); }); }
                    @Override public void onDone(String id) { ui.post(() -> lineDone(id)); }
                    @Override public void onError(String id) { ui.post(() -> lineDone(id)); }
                    @Override public void onRangeStart(String id, int start, int end, int frame) {
                        ui.post(() -> { if (guide != null) guide.syllable(end - start); });
                    }
                });
                applyVoice();
            }
            ui.postDelayed(() -> next(), 600);
        });
    }

    private TextView pill(String s, View.OnClickListener l) {
        TextView t = text(s, 12, MUTED, true);
        t.setPadding(dp(14), dp(6), dp(14), dp(6));
        t.setClickable(true);
        t.setOnClickListener(l);
        return t;
    }

    private void setLang(boolean hi) {
        if (hindi == hi) return;
        hindi = hi;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("brevomobile_welcome_hi", hi).apply();
        paintLang();
        if (video != null) { startIntro(); return; }
        applyVoice();
        if (line < 0) line = 0;
        speak(line);   // say the current line again in the new language
    }

    private void paintLang() {
        for (TextView t : new TextView[]{langEn, langHi}) {
            boolean on = (t == langHi) == hindi;
            GradientDrawable d = new GradientDrawable();
            d.setColor(on ? 0xFFFFFFFF : 0x00000000);
            d.setCornerRadius(dp(20));
            t.setBackground(d);
            t.setTextColor(on ? 0xFF0B0B10 : MUTED);
        }
    }

    /** female voice of the chosen language if the phone has one */
    private void applyVoice() {
        if (!ttsReady) return;
        Locale loc = hindi ? new Locale("hi", "IN") : new Locale("en", "IN");
        int r = tts.setLanguage(loc);
        if (r < 0 && !hindi) tts.setLanguage(Locale.US);
        try {
            Voice best = null;
            for (Voice v : tts.getVoices()) {
                if (v.getLocale() == null || !v.getLocale().getLanguage().equals(loc.getLanguage())) continue;
                if (v.isNetworkConnectionRequired()) continue;
                String n = v.getName().toLowerCase(Locale.US);
                boolean female = n.contains("female") || n.contains("#f") || n.endsWith("-a-local") || n.contains("x-hia") || n.contains("x-ena") || n.contains("x-enc");
                if (best == null || female) best = v;
                if (female) break;
            }
            if (best != null) tts.setVoice(best);
        } catch (Exception ignored) { }
        tts.setPitch(1.08f);
        tts.setSpeechRate(hindi ? 0.95f : 0.98f);
    }

    private void next() {
        if (leaving) return;
        line++;
        if (line >= SCRIPT.length) { line = SCRIPT.length - 1; showReady(); return; }
        speak(line);
    }

    private void speak(int i) {
        String say = SCRIPT[i][hindi ? 1 : 0], other = SCRIPT[i][hindi ? 0 : 1];
        spoken.setText(say);
        spoken.setTypeface(hindi ? Typeface.DEFAULT : font(false));
        subtitle.setText(other);
        subtitle.setTypeface(hindi ? font(false) : Typeface.DEFAULT);
        counter.setText((i + 1) + " / " + SCRIPT.length);
        spoken.setAlpha(0f);
        spoken.animate().alpha(1f).setDuration(300).start();
        if (guide != null) guide.gesture(i);
        if (progress != null) for (int k = 0; k < progress.getChildCount(); k++) {
            GradientDrawable d = new GradientDrawable();
            d.setCornerRadius(dp(2));
            d.setColor(k < i ? 0xFFFFFFFF : (k == i ? RED : 0x33FFFFFF));
            progress.getChildAt(k).setBackground(d);
        }
        if (ttsReady) {
            Bundle p = new Bundle();
            tts.speak(say, TextToSpeech.QUEUE_FLUSH, p, "l" + i);
        } else {
            // no voice on this phone: animate the mouth by time and go on after reading time
            if (guide != null) guide.fakeTalk(say.length() * 55L);
            final int at = i;
            ui.postDelayed(() -> { if (line == at) next(); }, Math.max(3500, say.length() * 60L));
        }
    }

    private void lineDone(String id) {
        if (guide != null) guide.setTalking(false);
        if (!("l" + line).equals(id)) return;
        ui.postDelayed(() -> { if (("l" + line).equals(id)) next(); }, 900);
    }

    private TextView navPill(String s, View.OnClickListener l) {
        TextView t = text(s, 12, INK, true);
        t.setPadding(dp(14), dp(7), dp(14), dp(7));
        GradientDrawable d = new GradientDrawable();
        d.setColor(0x1FFFFFFF);
        d.setCornerRadius(dp(18));
        t.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(8);
        t.setLayoutParams(lp);
        t.setClickable(true);
        t.setOnClickListener(l);
        return t;
    }

    /** last screen: short tips and the big PLAY button */
    private boolean readyShown;
    private void showReady() {
        if (readyShown || leaving) return;
        readyShown = true;
        if (guide != null) { guide.setTalking(false); guide.gesture(6); }
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xF0181822, 0xF00E0E14});
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(2), RED);
        card.setBackground(bg);
        card.setPadding(dp(26), dp(20), dp(26), dp(20));
        card.addView(text(hindi ? "आप तैयार हैं!" : "YOU'RE READY!", 24, INK, true));
        String[][] tips = {{"R  ·  Menu & phone", "R  ·  मेन्यू और फ़ोन"}, {"GPS  ·  first job", "GPS  ·  पहली जॉब"}, {"/report  ·  help", "/report  ·  मदद"}};
        LinearLayout tr = new LinearLayout(this);
        tr.setPadding(0, dp(12), 0, dp(16));
        for (String[] tp : tips) {
            TextView c = text(tp[hindi ? 1 : 0], 13, MUTED, true);
            c.setPadding(dp(12), dp(7), dp(12), dp(7));
            GradientDrawable d = new GradientDrawable();
            d.setColor(0x14FFFFFF);
            d.setCornerRadius(dp(10));
            c.setBackground(d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(8);
            tr.addView(c, lp);
        }
        card.addView(tr);
        TextView play = text(hindi ? "खेलना शुरू करें  ›" : "START PLAYING  ›", 18, INK, true);
        play.setGravity(Gravity.CENTER);
        play.setPadding(dp(40), dp(12), dp(40), dp(12));
        GradientDrawable pb = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFFFF2D55, 0xFFFF7A3D});
        pb.setCornerRadius(dp(26));
        play.setBackground(pb);
        play.setClickable(true);
        play.setOnClickListener(v -> finishWelcome());
        card.addView(play);
        ValueAnimator pulse = ValueAnimator.ofFloat(1f, 1.06f);
        pulse.setDuration(700);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.addUpdateListener(a -> { float f = (float) a.getAnimatedValue(); play.setScaleX(f); play.setScaleY(f); });
        pulse.start();
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL | Gravity.END);
        cl.rightMargin = dp(60);
        root.addView(card, cl);
        card.setAlpha(0f);
        card.setScaleX(0.9f);
        card.setScaleY(0.9f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(400).start();
    }

    private void finishWelcome() {
        if (leaving) return;
        leaving = true;
        SharedPreferences.Editor e = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
        e.putBoolean(KEY_DONE, true).apply();
        if (tts != null) { try { tts.stop(); tts.shutdown(); } catch (Exception ignored) { } tts = null; }
        com.razxmobile.Settings.m_bCalledFromSplash = false;
        LauncherUi.go(this, LoaderActivity.class, true);
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        if (tts != null) { try { tts.stop(); tts.shutdown(); } catch (Exception ignored) { } }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() { finishWelcome(); }

    // ------------------------------------------------------------------ helpers
    private Typeface font(boolean bold) {
        try { return ResourcesCompat.getFont(this, bold ? R.font.akrobat_bold : R.font.akrobat_semibold); } catch (Exception e) { return Typeface.DEFAULT; }
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        boolean devanagari = false;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) >= 0x0900 && s.charAt(i) <= 0x097F) { devanagari = true; break; }
        t.setTypeface(devanagari ? Typeface.create(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL) : font(bold));
        return t;
    }

    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    /** voice bars next to the guide's name (follow her mouth) */
    class WaveView extends View {
        private final Paint wp = new Paint(Paint.ANTI_ALIAS_FLAG);
        WaveView(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float m = guide != null ? guide.mouth : 0f, t = SystemClock.uptimeMillis() / 1000f;
            int bars = 9;
            float bw = getWidth() / (bars * 1.6f);
            wp.setColor(RED);
            for (int i = 0; i < bars; i++) {
                float k = (float) Math.abs(Math.sin(t * 7 + i * 0.9f));
                float bh = getHeight() * (0.15f + 0.85f * m * (0.4f + 0.6f * k));
                float x = i * bw * 1.6f;
                cv.drawRoundRect(new RectF(x, (getHeight() - bh) / 2, x + bw, (getHeight() + bh) / 2), bw / 2, bw / 2, wp);
            }
            postInvalidateOnAnimation();
        }
    }

    /** night city: gradient sky, skyline with twinkling windows, slow drift, floating particles */
    static class Backdrop extends View {
        private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long t0 = SystemClock.uptimeMillis();
        private final java.util.Random rnd = new java.util.Random(7);
        private final float[][] towers = new float[34][3];   // x (0..1.4), width, height (0..1)
        private final float[][] dots = new float[46][3];      // x, y, speed
        Backdrop(Context c) {
            super(c);
            for (int i = 0; i < towers.length; i++) { towers[i][0] = i * 0.045f; towers[i][1] = 0.025f + rnd.nextFloat() * 0.03f; towers[i][2] = 0.15f + rnd.nextFloat() * 0.38f; }
            for (float[] d : dots) { d[0] = rnd.nextFloat(); d[1] = rnd.nextFloat(); d[2] = 0.01f + rnd.nextFloat() * 0.03f; }
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), t = (SystemClock.uptimeMillis() - t0) / 1000f;
            bp.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF06060C, 0xFF1A0B1A, 0xFF2A0F1E}, null, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, bp);
            bp.setShader(null);
            // moon glow
            bp.setShader(new RadialGradient(w * 0.82f, h * 0.2f, h * 0.35f, 0x33FF7A9A, 0x00000000, Shader.TileMode.CLAMP));
            cv.drawCircle(w * 0.82f, h * 0.2f, h * 0.35f, bp);
            bp.setShader(null);
            // skyline (two layers, slow drift)
            for (int layer = 0; layer < 2; layer++) {
                float drift = (t * (layer == 0 ? 4f : 9f)) % (w * 0.45f);
                int col = layer == 0 ? 0xFF120A16 : 0xFF0B0710;
                for (float[] tw : towers) {
                    float x = (tw[0] * w * 1.0f - drift + w * 1.4f) % (w * 1.45f) - w * 0.05f;
                    float bwid = tw[1] * w, bh = tw[2] * h * (layer == 0 ? 0.8f : 0.55f);
                    float top = h - bh;
                    bp.setColor(col);
                    cv.drawRect(x, top, x + bwid, h, bp);
                    if (layer == 1) {
                        for (float wy = top + 6; wy < h - 6; wy += 9) for (float wx = x + 4; wx < x + bwid - 4; wx += 7) {
                            int seed = (int) (wx * 13 + wy * 7);
                            if (((seed * 31) & 7) != 0) continue;
                            boolean on = Math.sin(t * 0.8f + seed) > -0.3f;
                            bp.setColor(on ? 0xAAFFC27A : 0x33FFC27A);
                            cv.drawRect(wx, wy, wx + 2.5f, wy + 3.5f, bp);
                        }
                    }
                }
            }
            // particles
            for (float[] d : dots) {
                float y = (d[1] - t * d[2]) % 1f; if (y < 0) y += 1f;
                bp.setColor(0x55FF2D55);
                cv.drawCircle(d[0] * w + (float) Math.sin(t + d[0] * 9) * 6, y * h, 1.6f + d[2] * 40, bp);
            }
            postInvalidateOnAnimation();
        }
    }

    // ================================================================== the animated host
    /**
     * Riya, drawn in code (original BrevoMobile character): breathing, swaying, blinking, eyes that move,
     * lip sync from the voice (every spoken word opens the mouth), and hand gestures per line
     * (wave, open palm, pointing, both hands).
     */
    static class GuideView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final long t0 = SystemClock.uptimeMillis();
        private boolean talking;
        float mouth;                                 // 0 closed .. 1 open (read by the voice bars)
        private float mouthTarget;
        private long fakeUntil, nextSyll;
        private int gestureType;                     // 0 wave, 1 open palm, 2 point, 3 both hands, 4 heart/close
        private long gestureStart;
        private long nextBlink = 2500, blinkAt = -1;

        GuideView(Context c) { super(c); }

        void setTalking(boolean t) { talking = t; if (!t) mouthTarget = 0f; }
        void syllable(int len) { mouthTarget = Math.min(1f, 0.45f + len * 0.06f); nextSyll = SystemClock.uptimeMillis() + 110; }
        void fakeTalk(long ms) { fakeUntil = SystemClock.uptimeMillis() + ms; talking = true; }
        void gesture(int lineNo) {
            int[] map = {0, 1, 2, 3, 1, 2, 4};
            gestureType = map[Math.max(0, Math.min(map.length - 1, lineNo))];
            gestureStart = SystemClock.uptimeMillis();
        }

        @Override
        protected void onDraw(Canvas cv) {
            long now = SystemClock.uptimeMillis();
            float t = (now - t0) / 1000f;
            float w = getWidth(), h = getHeight();
            float s = Math.min(w / 320f, h / 420f);              // scale of the drawing
            float cx = w * 0.5f, base = h;

            // ---- lip sync
            if (now < fakeUntil) { if (now > nextSyll) { mouthTarget = 0.3f + (float) Math.random() * 0.7f; nextSyll = now + 90 + (long) (Math.random() * 90); } }
            else if (talking && now > nextSyll) { mouthTarget *= 0.55f; nextSyll = now + 70; }
            if (!talking && now >= fakeUntil) mouthTarget = 0f;
            mouth += (mouthTarget - mouth) * 0.35f;

            // ---- breathing / sway
            float breath = (float) Math.sin(t * 1.6f) * 2.2f * s;
            float sway = (float) Math.sin(t * 0.7f) * 3f * s;
            float headTilt = (float) Math.sin(t * 0.9f) * 2.5f + (talking ? (float) Math.sin(t * 5f) * 1.2f : 0f);

            // soft light behind
            p.setShader(new RadialGradient(cx, base - 250 * s, 230 * s, 0x55FF2D55, 0x00FF2D55, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, base - 250 * s, 230 * s, p);
            p.setShader(null);

            cv.save();
            cv.translate(sway, 0);

            float shoulderY = base - 175 * s + breath;
            float neckTop = shoulderY - 30 * s;
            float headCy = neckTop - 62 * s;

            // ---- hair (back)
            p.setColor(0xFF1A0F0C);
            cv.save();
            cv.rotate(headTilt, cx, headCy + 40 * s);
            RectF hairBack = new RectF(cx - 70 * s, headCy - 72 * s, cx + 70 * s, headCy + 105 * s);
            cv.drawRoundRect(hairBack, 60 * s, 60 * s, p);
            cv.restore();

            // ---- body (jacket)
            path.reset();
            path.moveTo(cx - 105 * s, base);
            path.cubicTo(cx - 110 * s, shoulderY + 40 * s, cx - 95 * s, shoulderY, cx - 40 * s, shoulderY - 6 * s);
            path.lineTo(cx + 40 * s, shoulderY - 6 * s);
            path.cubicTo(cx + 95 * s, shoulderY, cx + 110 * s, shoulderY + 40 * s, cx + 105 * s, base);
            path.close();
            p.setShader(new LinearGradient(0, shoulderY, 0, base, 0xFF2A2A36, 0xFF15151C, Shader.TileMode.CLAMP));
            cv.drawPath(path, p);
            p.setShader(null);
            // top under the jacket
            path.reset();
            path.moveTo(cx - 30 * s, shoulderY - 4 * s);
            path.lineTo(cx + 30 * s, shoulderY - 4 * s);
            path.lineTo(cx + 18 * s, base);
            path.lineTo(cx - 18 * s, base);
            path.close();
            p.setColor(0xFFFF2D55);
            cv.drawPath(path, p);
            // brevomobile badge
            p.setColor(0xFFFFFFFF);
            p.setTextSize(9 * s);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextAlign(Paint.Align.CENTER);
            cv.drawText("BREVO", cx - 62 * s, shoulderY + 48 * s, p);

            // ---- neck
            p.setColor(0xFFC98E6B);
            cv.drawRoundRect(new RectF(cx - 16 * s, neckTop - 6 * s, cx + 16 * s, shoulderY + 4 * s), 8 * s, 8 * s, p);

            // ---- arms (behind the head line, in front of the body)
            drawArms(cv, now, cx, shoulderY, s, t);

            // ---- head
            cv.save();
            cv.rotate(headTilt, cx, headCy + 40 * s);
            p.setShader(new RadialGradient(cx - 10 * s, headCy - 10 * s, 80 * s, 0xFFE2A882, 0xFFC08562, Shader.TileMode.CLAMP));
            cv.drawOval(new RectF(cx - 50 * s, headCy - 62 * s, cx + 50 * s, headCy + 62 * s), p);
            p.setShader(null);
            // ears + earrings
            p.setColor(0xFFC08562);
            cv.drawOval(new RectF(cx - 57 * s, headCy - 8 * s, cx - 43 * s, headCy + 16 * s), p);
            cv.drawOval(new RectF(cx + 43 * s, headCy - 8 * s, cx + 57 * s, headCy + 16 * s), p);
            p.setColor(0xFFFFD23D);
            cv.drawCircle(cx - 50 * s, headCy + 22 * s, 3.2f * s, p);
            cv.drawCircle(cx + 50 * s, headCy + 22 * s, 3.2f * s, p);

            // eyes: blink + look around
            if (now - t0 > nextBlink) { blinkAt = now; nextBlink = now - t0 + 2200 + (long) (Math.random() * 2600); }
            float blink = 1f;
            if (blinkAt > 0 && now - blinkAt < 140) blink = Math.abs((now - blinkAt) / 70f - 1f);
            float look = (float) Math.sin(t * 0.5f) * 2.2f * s;
            for (int side = -1; side <= 1; side += 2) {
                float ex = cx + side * 19 * s, ey = headCy - 4 * s;
                p.setColor(0xFFFFFFFF);
                cv.drawOval(new RectF(ex - 10 * s, ey - 6.5f * s * blink, ex + 10 * s, ey + 6.5f * s * blink), p);
                if (blink > 0.3f) {
                    p.setColor(0xFF3B2416);
                    cv.drawCircle(ex + look, ey, 4.6f * s, p);
                    p.setColor(0xFF000000);
                    cv.drawCircle(ex + look, ey, 2.2f * s, p);
                    p.setColor(0xCCFFFFFF);
                    cv.drawCircle(ex + look + 1.4f * s, ey - 1.6f * s, 1.1f * s, p);
                }
                // lashes / lid line
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.2f * s);
                p.setColor(0xFF1A0F0C);
                cv.drawArc(new RectF(ex - 11 * s, ey - 8 * s * blink, ex + 11 * s, ey + 8 * s * blink), 200, 140, false, p);
                // brows (lift a bit while talking)
                float lift = talking ? (float) Math.abs(Math.sin(t * 3f)) * 2f * s : 0f;
                cv.drawArc(new RectF(ex - 12 * s, ey - 20 * s - lift, ex + 12 * s, ey - 8 * s - lift), 200, 140, false, p);
                p.setStyle(Paint.Style.FILL);
            }
            // nose
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f * s);
            p.setColor(0xFFA0684B);
            cv.drawArc(new RectF(cx - 6 * s, headCy + 8 * s, cx + 6 * s, headCy + 20 * s), 20, 140, false, p);
            p.setStyle(Paint.Style.FILL);
            // cheeks
            p.setColor(0x33FF6B8A);
            cv.drawCircle(cx - 28 * s, headCy + 18 * s, 9 * s, p);
            cv.drawCircle(cx + 28 * s, headCy + 18 * s, 9 * s, p);
            // mouth: lip sync
            float my = headCy + 34 * s, open = mouth * 11 * s;
            p.setColor(0xFF6B1F2A);
            cv.drawOval(new RectF(cx - 13 * s, my - 2 * s - open * 0.25f, cx + 13 * s, my + 2 * s + open), p);
            if (open > 3 * s) {
                p.setColor(0xFFFFFFFF);
                cv.drawRect(cx - 9 * s, my - 1.5f * s, cx + 9 * s, my + 1.2f * s, p);   // teeth
            }
            p.setColor(0xFFD2465E);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.4f * s);
            cv.drawArc(new RectF(cx - 14 * s, my - 6 * s - open * 0.25f, cx + 14 * s, my + 3 * s + open), 200, 140, false, p);   // upper lip
            cv.drawArc(new RectF(cx - 13 * s, my - 2 * s, cx + 13 * s, my + 5 * s + open), 20, 140, false, p);                  // lower lip
            p.setStyle(Paint.Style.FILL);
            // hair front (fringe)
            p.setColor(0xFF22140F);
            path.reset();
            path.moveTo(cx - 52 * s, headCy - 10 * s);
            path.cubicTo(cx - 55 * s, headCy - 75 * s, cx + 45 * s, headCy - 85 * s, cx + 54 * s, headCy - 6 * s);
            path.cubicTo(cx + 40 * s, headCy - 40 * s, cx + 5 * s, headCy - 52 * s, cx - 20 * s, headCy - 38 * s);
            path.cubicTo(cx - 35 * s, headCy - 30 * s, cx - 45 * s, headCy - 20 * s, cx - 52 * s, headCy - 10 * s);
            path.close();
            cv.drawPath(path, p);
            cv.restore();

            cv.restore();
            postInvalidateOnAnimation();
        }

        /** both arms: upper arm + forearm + hand, with the gesture of the current line */
        private void drawArms(Canvas cv, long now, float cx, float sy, float s, float t) {
            float g = Math.min(1f, (now - gestureStart) / 500f);           // ease into the gesture
            g = g * g * (3 - 2 * g);
            float wave = (float) Math.sin(t * 9f);
            float talkMove = talking ? (float) Math.sin(t * 4.2f) * 6f : 0f;
            // right arm (viewer's left): angles of upper arm and forearm (degrees, 0 = straight down)
            float rU = 10, rF = 10, lU = -10, lF = -10;
            switch (gestureType) {
                case 0: rU = 10 + 130 * g; rF = 10 + 40 * g + wave * 18 * g; break;                    // wave
                case 1: rU = 10 + 45 * g + talkMove * 0.5f; rF = 10 + 85 * g; lU = -10 - 20 * g; lF = -10 - 50 * g; break; // open palm
                case 2: rU = 10 + 80 * g; rF = 10 + 70 * g + talkMove * 0.3f; break;                    // pointing to the side
                case 3: rU = 10 + 50 * g + talkMove * 0.4f; rF = 10 + 90 * g; lU = -10 - 50 * g - talkMove * 0.4f; lF = -10 - 90 * g; break; // both hands
                case 4: rU = 10 + 35 * g; rF = 10 + 120 * g; lU = -10 - 35 * g; lF = -10 - 120 * g; break; // hands together
            }
            arm(cv, cx - 78 * s, sy + 10 * s, rU, rF, s, gestureType == 2 && g > 0.6f);
            arm(cv, cx + 78 * s, sy + 10 * s, lU, lF, s, false);
        }

        private void arm(Canvas cv, float x, float y, float upper, float fore, float s, boolean pointing) {
            float L1 = 62 * s, L2 = 55 * s;
            double a1 = Math.toRadians(upper), a2 = Math.toRadians(upper + fore);
            float ex = x - (float) Math.sin(a1) * L1, ey = y + (float) Math.cos(a1) * L1;
            float hx = ex - (float) Math.sin(a2) * L2, hy = ey + (float) Math.cos(a2) * L2;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(26 * s);
            p.setColor(0xFF22222C);
            cv.drawLine(x, y, ex, ey, p);              // sleeve
            p.setStrokeWidth(21 * s);
            p.setColor(0xFF1C1C25);
            cv.drawLine(ex, ey, hx, hy, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFD69A74);
            cv.drawCircle(hx, hy, 12 * s, p);          // hand
            // fingers
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4.2f * s);
            for (int f = -1; f <= 2; f++) {
                if (pointing && f != 0) continue;
                double fa = a2 + Math.toRadians(f * 14);
                float len = (pointing ? 20 : 13) * s;
                cv.drawLine(hx, hy, hx - (float) Math.sin(fa) * len, hy + (float) Math.cos(fa) * len, p);
            }
            p.setStyle(Paint.Style.FILL);
        }
    }
}
