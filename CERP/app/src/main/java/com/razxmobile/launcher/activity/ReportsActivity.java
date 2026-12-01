package com.razxmobile.launcher.activity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;

import com.razxmobile.Settings;
import com.razxmobile.game.R;
import com.razxmobile.launcher.data.CharacterStore;
import com.razxmobile.launcher.net.ApiClient;
import com.razxmobile.launcher.util.LauncherUi;
import com.razxmobile.launcher.util.BrevoMobileFx;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * BrevoMobile RP - player reports.
 * Left: the player's own reports with status and a red dot when an admin answered.
 * Right: the 5-question report form, or one report with a Sent -> In review -> Answer timeline,
 * the admin's result, the proof link and a chat with the admins.
 * Admins answer in server/brevomobile-api/admin.php.
 */
public class ReportsActivity extends AppCompatActivity {

    public static final String EXTRA_SERVER = "server";
    public static final String EXTRA_RULE = "rule";
    private static final long LIST_REFRESH_MS = 30_000L, THREAD_REFRESH_MS = 12_000L;

    private LinearLayout list, thread, youChips, rulesBox;
    private TextView empty, error, count, dTitle, dStatus, dInfo, dVerdict, dDesc, dClosed, t1, t2, t3;
    private View form, detail, offline, l1, l2, youBox, violatorBox, linkBox, replyRow;
    private EditText you, violator, desc, link, reply;
    private ImageView youOk, violatorOk, linkOk;
    private CheckBox confirm;
    private Button send, dLink;
    private ProgressBar spin, loading;
    private ScrollView dScroll;

    private String rule = "";
    private String serverName = "";
    private int openId = 0;
    private String openEvidence = "";
    private boolean sending = false;
    private final Runnable listTick = new Runnable() {
        @Override public void run() { loadList(false); list.postDelayed(this, LIST_REFRESH_MS); }
    };
    private final Runnable threadTick = new Runnable() {
        @Override public void run() { if (openId > 0) openReport(openId, false); thread.postDelayed(this, THREAD_REFRESH_MS); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);
        LauncherUi.immersive(this);
        serverName = getIntent().getStringExtra(EXTRA_SERVER);
        if (serverName == null) serverName = Settings.DEFAULT_SERVER_NAME;

        list = findViewById(R.id.em_rep_list);
        empty = findViewById(R.id.em_rep_empty);
        loading = findViewById(R.id.em_rep_loading);
        form = findViewById(R.id.em_rep_form);
        detail = findViewById(R.id.em_rep_detail);
        offline = findViewById(R.id.em_rep_offline);
        you = findViewById(R.id.em_rep_you);
        violator = findViewById(R.id.em_rep_violator);
        desc = findViewById(R.id.em_rep_desc);
        link = findViewById(R.id.em_rep_link);
        youOk = findViewById(R.id.em_rep_you_ok);
        violatorOk = findViewById(R.id.em_rep_violator_ok);
        linkOk = findViewById(R.id.em_rep_link_ok);
        youBox = findViewById(R.id.em_rep_you_box);
        violatorBox = findViewById(R.id.em_rep_violator_box);
        linkBox = findViewById(R.id.em_rep_link_box);
        youChips = findViewById(R.id.em_rep_you_chips);
        rulesBox = findViewById(R.id.em_rep_rules);
        count = findViewById(R.id.em_rep_count);
        confirm = findViewById(R.id.em_rep_confirm);
        error = findViewById(R.id.em_rep_error);
        send = findViewById(R.id.em_rep_send);
        spin = findViewById(R.id.em_rep_spin);
        dTitle = findViewById(R.id.em_rep_d_title);
        dStatus = findViewById(R.id.em_rep_d_status);
        dInfo = findViewById(R.id.em_rep_d_info);
        dVerdict = findViewById(R.id.em_rep_d_verdict);
        dDesc = findViewById(R.id.em_rep_d_desc);
        dLink = findViewById(R.id.em_rep_d_link);
        dClosed = findViewById(R.id.em_rep_d_closed);
        dScroll = findViewById(R.id.em_rep_d_scroll);
        thread = findViewById(R.id.em_rep_d_thread);
        reply = findViewById(R.id.em_rep_d_reply);
        replyRow = findViewById(R.id.em_rep_d_reply_row);
        t1 = findViewById(R.id.em_rep_t1);
        t2 = findViewById(R.id.em_rep_t2);
        t3 = findViewById(R.id.em_rep_t3);
        l1 = findViewById(R.id.em_rep_l1);
        l2 = findViewById(R.id.em_rep_l2);

        ((TextView) findViewById(R.id.em_rep_subtitle)).setText("Report a rule breaker on " + serverName + ". Admins answer you here.");
        findViewById(R.id.em_rep_back).setOnClickListener(v -> finish());
        findViewById(R.id.em_rep_new).setOnClickListener(v -> showForm());
        findViewById(R.id.em_rep_refresh).setOnClickListener(v -> {
            v.animate().rotationBy(360f).setDuration(500).start();
            loadList(true);
            if (openId > 0) openReport(openId, false);
        });

        buildYouChips();
        buildRuleChips();
        wireForm();

        findViewById(R.id.em_rep_d_send).setOnClickListener(v -> sendReply());
        reply.setOnEditorActionListener((v, id, e) -> {
            if (id == EditorInfo.IME_ACTION_SEND) { sendReply(); return true; }
            return false;
        });
        dLink.setOnClickListener(v -> openUrl(openEvidence));
        findViewById(R.id.em_rep_rulebook).setOnClickListener(v -> startActivity(new Intent(this, RulesActivity.class)));

        if (!ApiClient.enabled()) {
            form.setVisibility(View.GONE);
            offline.setVisibility(View.VISIBLE);
            empty.setVisibility(View.VISIBLE);
            empty.setText("Online complaints are unavailable. You can still contact admins in game.");
            findViewById(R.id.em_rep_new).setOnClickListener(v -> {
                com.razxmobile.game.SAMP game = com.razxmobile.game.SAMP.getInstance();
                if (game == null || game.isFinishing()) {
                    android.widget.Toast.makeText(this, "In game, use /report to contact admins",
                            android.widget.Toast.LENGTH_LONG).show();
                    return;
                }
                try {
                    game.sendCommand("/report".getBytes("windows-1251"));
                    finish();
                } catch (java.io.UnsupportedEncodingException e) {
                    android.util.Log.e("ReportsActivity", "Could not open in-game report", e);
                    android.widget.Toast.makeText(this, "Could not open in-game report",
                            android.widget.Toast.LENGTH_LONG).show();
                }
            });
            return;
        }
        showForm();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!ApiClient.enabled()) return;
        list.removeCallbacks(listTick);
        list.post(listTick);
        thread.removeCallbacks(threadTick);
        thread.postDelayed(threadTick, THREAD_REFRESH_MS);
    }

    @Override protected void onPause() {
        super.onPause();
        list.removeCallbacks(listTick);
        thread.removeCallbacks(threadTick);
    }

    // ================================================================ form

    private void buildYouChips() {
        for (int s = 0; s < CharacterStore.SLOTS; s++) {
            String n = CharacterStore.getName(this, s);
            if (n == null || n.isEmpty()) continue;
            TextView c = chip(n, 12);
            c.setOnClickListener(v -> { you.setText(n); you.setSelection(n.length()); });
            youChips.addView(c, chipLp(youChips.getChildCount() > 0, LinearLayout.LayoutParams.MATCH_PARENT));
            if (you.getText().length() == 0) you.setText(n);
        }
        if (youChips.getChildCount() == 0) {
            TextView t = new TextView(this);
            t.setText("Your character name in game");
            t.setTextColor(0xFFABA7BA);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            t.setGravity(Gravity.CENTER_VERTICAL);
            youChips.addView(t, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT));
        }
    }

    private void buildRuleChips() {
        String[] base = getResources().getStringArray(R.array.brevomobile_report_rules);
        String pre = getIntent().getStringExtra(EXTRA_RULE);
        java.util.List<String> rules = new java.util.ArrayList<>();
        if (pre != null && !pre.trim().isEmpty()) rules.add(pre.trim().length() > 60 ? pre.trim().substring(0, 60) : pre.trim());
        for (String r : base) if (!rules.contains(r)) rules.add(r);
        for (String r : rules) {
            TextView c = chip(r, 13);
            c.setOnClickListener(v -> {
                rule = r;
                for (int i = 0; i < rulesBox.getChildCount(); i++) rulesBox.getChildAt(i).setSelected(rulesBox.getChildAt(i) == c);
                hideError();
            });
            rulesBox.addView(c, chipLp(rulesBox.getChildCount() > 0, LinearLayout.LayoutParams.MATCH_PARENT));
            if (r.equals(pre == null ? null : rules.get(0)) && rulesBox.getChildCount() == 1) { rule = r; c.setSelected(true); }
        }
    }

    private TextView chip(String text, int sp) {
        TextView c = new TextView(this);
        c.setText(text);
        c.setGravity(Gravity.CENTER);
        c.setTextColor(0xFFFFFFFF);
        c.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        c.setTypeface(ResourcesCompat.getFont(this, R.font.montserrat_bold));
        c.setBackgroundResource(R.drawable.brevomobile_toggle);
        int p = dp(12);
        c.setPadding(p, 0, p, 0);
        c.setClickable(true);
        c.setFocusable(true);
        BrevoMobileFx.press(c);
        return c;
    }

    private LinearLayout.LayoutParams chipLp(boolean gap, int height) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, height);
        if (gap) lp.leftMargin = dp(8);
        return lp;
    }

    private void wireForm() {
        you.addTextChangedListener(new Watch() {
            @Override public void afterTextChanged(Editable s) { mark(youOk, youBox, CharacterStore.validate(s.toString().trim()) == null); }
        });
        violator.addTextChangedListener(new Watch() {
            @Override public void afterTextChanged(Editable s) { mark(violatorOk, violatorBox, CharacterStore.validate(s.toString().trim()) == null); }
        });
        link.addTextChangedListener(new Watch() {
            @Override public void afterTextChanged(Editable s) { mark(linkOk, linkBox, validLink(s.toString().trim())); }
        });
        desc.addTextChangedListener(new Watch() {
            @Override public void afterTextChanged(Editable s) {
                int n = s.toString().trim().length();
                count.setText(n < 30 ? n + " / 1500 · at least 30" : n + " / 1500");
                count.setTextColor(n < 30 ? 0xFFABA7BA : 0xFF2EE59D);
                desc.setActivated(false);
                hideError();
            }
        });
        findViewById(R.id.em_rep_paste).setOnClickListener(v -> {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                ClipData clip = cm == null ? null : cm.getPrimaryClip();
                CharSequence t = clip != null && clip.getItemCount() > 0 ? clip.getItemAt(0).coerceToText(this) : null;
                if (t == null || t.toString().trim().isEmpty()) { LauncherUi.toast(this, "Clipboard is empty"); return; }
                link.setText(t.toString().trim());
                link.setSelection(link.getText().length());
            } catch (Exception e) {
                LauncherUi.toast(this, "Could not read the clipboard");
            }
        });
        send.setOnClickListener(v -> submit());
    }

    private void mark(ImageView ok, View box, boolean good) {
        box.setActivated(false);
        hideError();
        if (good && ok.getVisibility() != View.VISIBLE) {
            ok.setVisibility(View.VISIBLE);
            ok.setScaleX(0.4f); ok.setScaleY(0.4f);
            ok.animate().scaleX(1f).scaleY(1f).setDuration(220).start();
        } else if (!good) {
            ok.setVisibility(View.INVISIBLE);
        }
    }

    static boolean validLink(String u) {
        if (u.length() > 300 || !u.matches("(?i)https?://[^\\s<>\"]+")) return false;
        try {
            String host = Uri.parse(u).getHost();
            return host != null && host.contains(".");
        } catch (Exception e) {
            return false;
        }
    }

    private void showForm() {
        openId = 0;
        detail.setVisibility(View.GONE);
        offline.setVisibility(View.GONE);
        form.setVisibility(View.VISIBLE);
        form.setAlpha(0f);
        form.animate().alpha(1f).setDuration(250).start();
        highlightList();
    }

    private void submit() {
        if (sending) return;
        String y = you.getText().toString().trim();
        String v = violator.getText().toString().trim();
        String d = desc.getText().toString().trim();
        String u = link.getText().toString().trim();
        if (CharacterStore.validate(y) != null) { fail("Your name must be your character name, like Arjun_Rathore", youBox); return; }
        if (CharacterStore.validate(v) != null) { fail("Violator name must look like Name_Surname", violatorBox); return; }
        if (y.equalsIgnoreCase(v)) { fail("You cannot report yourself", violatorBox); return; }
        if (rule.isEmpty()) { fail("Choose the rule that was broken", null); return; }
        if (d.length() < 30) { fail("Describe what happened in at least 30 characters", desc); return; }
        if (!validLink(u)) { fail("Add a screenshot or video link that starts with https://", linkBox); return; }
        if (!confirm.isChecked()) { fail("Confirm that your report is true", null); return; }

        setSending(true);
        ApiClient.call(this, "report_create", ApiClient.body("reporter", y, "violator", v, "rule", rule,
                "description", d, "evidence", u, "server", serverName), true, (ok, msg, data) -> {
            if (isFinishing()) return;
            setSending(false);
            if (!ok) { fail(msg, null); return; }
            hideKeyboard();
            JSONObject r = data.optJSONObject("report");
            int id = r == null ? 0 : r.optInt("id");
            LauncherUi.toast(this, "Report #" + id + " sent. Admins will answer here.");
            violator.setText("");
            desc.setText("");
            link.setText("");
            confirm.setChecked(false);
            rule = "";
            for (int i = 0; i < rulesBox.getChildCount(); i++) rulesBox.getChildAt(i).setSelected(false);
            loadList(false);
            if (id > 0) showReport(data);
        });
    }

    private void setSending(boolean b) {
        sending = b;
        send.setEnabled(!b);
        spin.setVisibility(b ? View.VISIBLE : View.GONE);
        send.setText(b ? "SENDING..." : "SEND REPORT");
    }

    private void fail(String msg, View field) {
        error.setText(msg);
        error.setVisibility(View.VISIBLE);
        if (field != null) field.setActivated(true);
        BrevoMobileFx.shake(findViewById(R.id.em_rep_form_box));
    }

    private void hideError() { error.setVisibility(View.GONE); }

    // ================================================================ list

    private void loadList(boolean spinner) {
        if (!ApiClient.enabled()) return;
        if (spinner) loading.setVisibility(View.VISIBLE);
        ApiClient.call(this, "reports_mine", null, true, (ok, msg, data) -> {
            if (isFinishing()) return;
            loading.setVisibility(View.GONE);
            if (!ok) {
                if (list.getChildCount() == 0) { empty.setText(msg); empty.setVisibility(View.VISIBLE); }
                return;
            }
            JSONArray arr = data.optJSONArray("reports");
            boolean first = list.getChildCount() == 0;
            list.removeAllViews();
            int n = arr == null ? 0 : arr.length();
            empty.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
            if (n == 0) empty.setText("You have not sent any reports yet. Saw someone break the rules? Tap NEW REPORT.");
            for (int i = 0; i < n; i++) {
                JSONObject r = arr.optJSONObject(i);
                if (r != null) list.addView(row(r));
            }
            if (first && n > 0) list.scheduleLayoutAnimation();
            highlightList();
        });
    }

    private View row(JSONObject r) {
        int id = r.optInt("id");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.brevomobile_toggle);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setTag(id);
        box.setClickable(true);
        box.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        box.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        if (r.optBoolean("unread")) {
            View dot = new View(this);
            dot.setBackgroundResource(R.drawable.brevomobile_dot_off);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(9), dp(9));
            dl.rightMargin = dp(6);
            top.addView(dot, dl);
        }
        TextView name = text("#" + id + " · " + r.optString("violator"), 14, 0xFFF4F2F7, R.font.montserrat_black);
        name.setSingleLine(true);
        top.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(pill(r.optString("status"), r.optString("status_text")));
        box.addView(top);

        String sub = r.optString("rule") + (r.optString("verdict").isEmpty() ? "" : "  ·  " + r.optString("verdict"));
        TextView s = text(sub, 12, 0xFFABA7BA, R.font.roboto_regular);
        s.setSingleLine(true);
        box.addView(s);

        box.setOnClickListener(v -> openReport(id, true));
        BrevoMobileFx.press(box);
        return box;
    }

    private void highlightList() {
        for (int i = 0; i < list.getChildCount(); i++) {
            View c = list.getChildAt(i);
            c.setSelected(c.getTag() instanceof Integer && (Integer) c.getTag() == openId);
        }
    }

    // ================================================================ one report

    private void openReport(int id, boolean animate) {
        ApiClient.call(this, "report_get", ApiClient.body("id", id), true, (ok, msg, data) -> {
            if (isFinishing()) return;
            if (!ok) { LauncherUi.toast(this, msg); return; }
            boolean wasOpen = openId == id && detail.getVisibility() == View.VISIBLE;
            showReport(data);
            if (animate && !wasOpen) {
                detail.setAlpha(0f);
                detail.setTranslationX(dp(16));
                detail.animate().alpha(1f).translationX(0f).setDuration(260).start();
            }
            loadList(false);   // clears the red dot
        });
    }

    private void showReport(JSONObject data) {
        JSONObject r = data.optJSONObject("report");
        if (r == null) return;
        openId = r.optInt("id");
        openEvidence = r.optString("evidence");
        form.setVisibility(View.GONE);
        offline.setVisibility(View.GONE);
        detail.setVisibility(View.VISIBLE);

        String status = r.optString("status");
        dTitle.setText("#" + openId + " · " + r.optString("violator"));
        dStatus.setText(r.optString("status_text").toUpperCase());
        dStatus.setBackgroundTintList(ColorStateList.valueOf(statusColor(status)));
        dInfo.setText(r.optString("rule") + "  ·  " + r.optString("server") + "  ·  by " + r.optString("reporter")
                + "  ·  " + r.optString("created"));
        String verdict = r.optString("verdict");
        String handled = r.optString("handled_by");
        if (!verdict.isEmpty() || !handled.isEmpty()) {
            dVerdict.setVisibility(View.VISIBLE);
            dVerdict.setText((verdict.isEmpty() ? "Being handled" : "Result: " + verdict) + (handled.isEmpty() ? "" : "  ·  Admin " + handled));
        } else {
            dVerdict.setVisibility(View.GONE);
        }
        dDesc.setText(r.optString("description"));

        // timeline
        int step = "pending".equals(status) ? 1 : ("review".equals(status) ? 2 : 3);
        stepStyle(t1, true, false);
        stepStyle(t2, step >= 2, false);
        stepStyle(t3, step >= 3, "rejected".equals(status));
        t3.setText("rejected".equals(status) ? "Rejected" : ("accepted".equals(status) ? "Accepted" : "Answer"));
        l1.setBackgroundColor(step >= 2 ? 0xFFFF2D55 : 0x33FFFFFF);
        l2.setBackgroundColor(step >= 3 ? 0xFFFF2D55 : 0x33FFFFFF);

        boolean closed = "accepted".equals(status) || "rejected".equals(status);
        replyRow.setVisibility(closed ? View.GONE : View.VISIBLE);
        dClosed.setVisibility(closed ? View.VISIBLE : View.GONE);

        JSONArray msgs = data.optJSONArray("messages");
        int before = thread.getChildCount();
        thread.removeAllViews();
        int n = msgs == null ? 0 : msgs.length();
        for (int i = 0; i < n; i++) {
            JSONObject m = msgs.optJSONObject(i);
            if (m != null) thread.addView(bubble(m, i >= before && before > 0));
        }
        if (n != before) dScroll.post(() -> dScroll.fullScroll(View.FOCUS_DOWN));
        highlightList();
    }

    private void stepStyle(TextView t, boolean on, boolean bad) {
        t.setTextColor(on ? 0xFFF4F2F7 : 0x73FFFFFF);
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(on ? (bad ? R.drawable.brevomobile_dot_off : R.drawable.brevomobile_dot_on) : R.drawable.brevomobile_dot_idle, 0, 0, 0);
    }

    private View bubble(JSONObject m, boolean fresh) {
        String author = m.optString("author");
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);

        if ("system".equals(author)) {
            lp.gravity = Gravity.CENTER_HORIZONTAL;
            TextView t = text(m.optString("text"), 12, 0xFFABA7BA, R.font.roboto_regular);
            t.setGravity(Gravity.CENTER);
            t.setTypeface(t.getTypeface(), Typeface.ITALIC);
            wrap.addView(t);
            wrap.setLayoutParams(lp);
            return wrap;
        }
        boolean admin = "admin".equals(author);
        lp.gravity = admin ? Gravity.START : Gravity.END;
        wrap.setBackgroundResource(admin ? R.drawable.brevomobile_bubble_admin : R.drawable.brevomobile_bubble_me);
        wrap.setPadding(dp(12), dp(8), dp(12), dp(10));
        TextView who = text((admin ? "ADMIN · " : "") + m.optString("name") + "  ·  " + m.optString("at"), 10,
                admin ? 0xFF3BE3FF : 0xFFFF8A9C, R.font.montserrat_bold);
        wrap.addView(who);
        TextView body = text(m.optString("text"), 14, 0xFFF4F2F7, R.font.roboto_regular);
        body.setTextIsSelectable(true);
        body.setMaxWidth(dp(420));
        wrap.addView(body);
        wrap.setLayoutParams(lp);
        if (fresh) {
            wrap.setAlpha(0f);
            wrap.setTranslationY(dp(10));
            wrap.animate().alpha(1f).translationY(0f).setDuration(300).start();
        }
        return wrap;
    }

    private void sendReply() {
        String t = reply.getText().toString().trim();
        if (t.length() < 2 || openId == 0) return;
        View btn = findViewById(R.id.em_rep_d_send);
        btn.setEnabled(false);
        ApiClient.call(this, "report_reply", ApiClient.body("id", openId, "message", t), true, (ok, msg, data) -> {
            if (isFinishing()) return;
            btn.setEnabled(true);
            if (!ok) { LauncherUi.toast(this, msg); return; }
            reply.setText("");
            showReport(data);
        });
    }

    // ================================================================ helpers

    private static int statusColor(String s) {
        switch (s) {
            case "review": return 0xFF3BE3FF;
            case "accepted": return 0xFF2EE59D;
            case "rejected": return 0xFFFF4D6D;
            default: return 0xFFFFC94D;
        }
    }

    private TextView pill(String status, String text) {
        TextView p = text(text.toUpperCase(), 9, 0xFF07070C, R.font.montserrat_black);
        p.setBackgroundResource(R.drawable.brevomobile_pill);
        p.setBackgroundTintList(ColorStateList.valueOf(statusColor(status)));
        p.setPadding(dp(8), dp(2), dp(8), dp(2));
        return p;
    }

    private TextView text(String s, int sp, int color, int font) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(ResourcesCompat.getFont(this, font));
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    private void openUrl(String url) {
        try {
            if (!validLink(url)) { LauncherUi.toast(this, "No proof link"); return; }
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            LauncherUi.toast(this, "No browser found");
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            View f = getCurrentFocus();
            if (imm != null && f != null) imm.hideSoftInputFromWindow(f.getWindowToken(), 0);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) LauncherUi.immersive(this);
    }

    private abstract static class Watch implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
    }
}
