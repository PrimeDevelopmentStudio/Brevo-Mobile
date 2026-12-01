package com.razxmobile.launcher.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;

import com.razxmobile.game.R;
import com.razxmobile.launcher.util.LauncherUi;
import com.razxmobile.launcher.util.BrevoMobileFx;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;

/**
 * BrevoMobile RP - official rulebook (assets/brevomobile_rules.json).
 * Left: Important notice, chapters 01-16 (server rules), RP meanings and terms, final declaration.
 * Right: the chapter as rule cards with a coloured punishment ladder, examples and a "Report" shortcut.
 * Search finds rules and terms across the whole book and jumps to the card.
 */
public class RulesActivity extends AppCompatActivity {

    public static final String EXTRA_OPEN = "open";   // section id like "04", "terms" or a rule code like "4.3"

    private static final int C_TEXT = 0xFFF4F2F7, C_DIM = 0xFFABA7BA, C_BREVOMOBILE = 0xFFFF2D55, C_EMBER = 0xFFFF7A3D, C_ICE = 0xFF3BE3FF;

    private JSONObject book;
    private JSONArray sections, terms;
    private LinearLayout nav, content;
    private ScrollView scroll;
    private EditText search;
    private View clear;
    private String current = "";
    private final Runnable doSearch = this::runSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rules);
        LauncherUi.immersive(this);

        nav = findViewById(R.id.em_rules_nav);
        content = findViewById(R.id.em_rules_content);
        scroll = findViewById(R.id.em_rules_scroll);
        search = findViewById(R.id.em_rules_search);
        clear = findViewById(R.id.em_rules_clear);

        findViewById(R.id.em_rules_back).setOnClickListener(v -> finish());
        findViewById(R.id.em_rules_report).setOnClickListener(v -> report(""));
        clear.setOnClickListener(v -> search.setText(""));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                clear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                search.removeCallbacks(doSearch);
                search.postDelayed(doSearch, 250);
            }
        });

        try {
            book = new JSONObject(readAsset("brevomobile_rules.json"));
            sections = book.optJSONArray("sections");
            terms = book.optJSONArray("terms");
            ((TextView) findViewById(R.id.em_rules_version)).setText(book.optString("version"));
        } catch (Exception e) {
            LauncherUi.toast(this, "Rules file is missing");
            finish();
            return;
        }
        buildNav();

        String open = getIntent().getStringExtra(EXTRA_OPEN);
        if (open == null || open.isEmpty()) showNotice();
        else if ("terms".equals(open)) showTerms(null);
        else if (open.contains(".")) jumpToRule(open);
        else showSection(open, null);
    }

    // ================================================================ navigation

    private void buildNav() {
        navHeader("START HERE");
        navItem("!", "Important notice", "", "notice", v -> showNotice());
        navHeader("SERVER RULES");
        for (int i = 0; i < sections.length(); i++) {
            JSONObject s = sections.optJSONObject(i);
            String id = s.optString("id");
            navItem(id, s.optString("title"), String.valueOf(s.optJSONArray("items").length()), id, v -> showSection(id, null));
        }
        navHeader("RP MEANING & TERMS");
        navItem("17", "RP terms and their meanings", String.valueOf(terms.length()), "terms", v -> showTerms(null));
        navItem("✓", "Final declaration", "", "final", v -> showFinal());
    }

    private void navHeader(String t) {
        TextView h = text(t, 11, C_DIM, R.font.montserrat_bold);
        h.setLetterSpacing(0.16f);
        h.setPadding(dp(4), dp(nav.getChildCount() == 0 ? 0 : 14), 0, dp(6));
        nav.addView(h);
    }

    private void navItem(String num, String title, String count, String key, View.OnClickListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.brevomobile_toggle);
        row.setPadding(dp(8), dp(8), dp(10), dp(8));
        row.setTag(key);
        row.setClickable(true);
        row.setFocusable(true);
        TextView n = text(num, 12, 0xFFFFFFFF, R.font.montserrat_black);
        n.setGravity(Gravity.CENTER);
        n.setBackgroundResource(R.drawable.brevomobile_seg_indicator);
        row.addView(n, new LinearLayout.LayoutParams(dp(30), dp(26)));
        TextView t = text(title, 13, C_TEXT, R.font.montserrat_bold);
        t.setMaxLines(2);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tl.leftMargin = dp(10);
        row.addView(t, tl);
        if (!count.isEmpty()) row.addView(text(count, 11, C_DIM, R.font.montserrat_bold));
        row.setOnClickListener(l);
        BrevoMobileFx.press(row);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        nav.addView(row, lp);
    }

    private void select(String key) {
        current = key;
        for (int i = 0; i < nav.getChildCount(); i++) {
            View c = nav.getChildAt(i);
            if (c.getTag() != null) c.setSelected(key.equals(c.getTag()));
        }
    }

    private void fresh(String key) {
        select(key);
        content.removeAllViews();
        scroll.scrollTo(0, 0);
        content.setAlpha(0f);
        content.setTranslationY(dp(10));
        content.animate().alpha(1f).translationY(0f).setDuration(260).start();
    }

    // ================================================================ pages

    private void showNotice() {
        fresh("notice");
        content.addView(title(book.optString("name"), "OFFICIAL SERVER RULES & REGULATIONS"));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.brevomobile_notice);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        TextView h = text("IMPORTANT NOTICE", 13, C_BREVOMOBILE, R.font.montserrat_black);
        h.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.brevomobile_ic_info, 0, 0, 0);
        h.setCompoundDrawablePadding(dp(8));
        h.setCompoundDrawableTintList(ColorStateList.valueOf(C_BREVOMOBILE));
        h.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(h);
        JSONArray n = book.optJSONArray("notice");
        for (int i = 0; n != null && i < n.length(); i++) {
            TextView p = text(n.optString(i), 14, C_TEXT, R.font.roboto_regular);
            p.setLineSpacing(0, 1.2f);
            p.setPadding(0, dp(6), 0, 0);
            if (i == n.length() - 1) p.setTypeface(ResourcesCompat.getFont(this, R.font.roboto_medium));
            box.addView(p);
        }
        content.addView(box, mw(12));

        int rules = 0;
        for (int i = 0; i < sections.length(); i++) rules += sections.optJSONObject(i).optJSONArray("items").length();
        LinearLayout stats = new LinearLayout(this);
        stats.addView(stat(String.valueOf(sections.length()), "Chapters"), weight(0));
        stats.addView(stat(String.valueOf(rules), "Rules"), weight(8));
        stats.addView(stat(String.valueOf(terms.length()), "RP terms"), weight(8));
        content.addView(stats, mw(12));

        content.addView(label("Punishment colours", 16));
        content.addView(legend(), mw(6));

        content.addView(label("Start reading", 16));
        LinearLayout quick = new LinearLayout(this);
        quick.addView(bigLink("01", "General rules", v -> showSection("01", null)), weight(0));
        quick.addView(bigLink("04", "Roleplay rules", v -> showSection("04", null)), weight(8));
        quick.addView(bigLink("17", "RP terms", v -> showTerms(null)), weight(8));
        content.addView(quick, mw(6));
    }

    private void showSection(String id, String highlight) {
        JSONObject s = section(id);
        if (s == null) { showNotice(); return; }
        fresh(id);
        JSONArray items = s.optJSONArray("items");
        content.addView(title(id + ". " + s.optString("title").toUpperCase(Locale.US), items.length() + " rules"));
        if (!s.optString("intro").isEmpty()) content.addView(para(s.optString("intro"), C_DIM), mw(8));
        content.addView(legend(), mw(10));

        JSONArray secPunish = s.optJSONArray("punish");
        if (secPunish != null && secPunish.length() > 0) {
            // numbered list + one punishment table for the whole chapter
            LinearLayout list = card();
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                LinearLayout row = new LinearLayout(this);
                row.setTag(it.optString("code"));
                row.setPadding(dp(4), dp(6), dp(4), dp(6));
                TextView num = text(it.optString("code"), 12, C_EMBER, R.font.montserrat_black);
                row.addView(num, new LinearLayout.LayoutParams(dp(46), ViewGroup.LayoutParams.WRAP_CONTENT));
                row.addView(para(it.optString("text"), C_TEXT), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                list.addView(row);
            }
            content.addView(list, mw(10));
            LinearLayout pc = card();
            pc.addView(label(s.optString("punishTitle", "Punishments"), 0));
            addLadder(pc, secPunish);
            content.addView(pc, mw(10));
            pc.addView(reportLink(id + " " + s.optString("title")), mw(8));
        } else {
            for (int i = 0; i < items.length(); i++) content.addView(ruleCard(items.optJSONObject(i), !"16".equals(id)), mw(10));
        }
        if (highlight != null) flash(highlight);
    }

    private View ruleCard(JSONObject it, boolean canReport) {
        LinearLayout c = card();
        c.setTag(it.optString("code"));
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView code = text(it.optString("code"), 12, 0xFFFFFFFF, R.font.montserrat_black);
        code.setBackgroundResource(R.drawable.brevomobile_seg_indicator);
        code.setGravity(Gravity.CENTER);
        code.setPadding(dp(8), 0, dp(8), 0);
        head.addView(code, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(24)));
        TextView t = text(it.optString("title"), 16, C_TEXT, R.font.montserrat_black);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tl.leftMargin = dp(10);
        head.addView(t, tl);
        if (canReport) head.addView(reportLink(it.optString("code") + " " + it.optString("title")));
        c.addView(head);

        if (!it.optString("text").isEmpty()) c.addView(para(it.optString("text"), C_TEXT), mw(8));
        JSONArray list = it.optJSONArray("list");
        for (int i = 0; list != null && i < list.length(); i++) {
            LinearLayout row = new LinearLayout(this);
            row.addView(text((i + 1) + ".", 13, C_EMBER, R.font.montserrat_black), new LinearLayout.LayoutParams(dp(24), ViewGroup.LayoutParams.WRAP_CONTENT));
            row.addView(para(list.optString(i), C_TEXT), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            c.addView(row, mw(6));
        }
        if (!it.optString("example").isEmpty()) {
            LinearLayout ex = new LinearLayout(this);
            ex.setOrientation(LinearLayout.VERTICAL);
            ex.setBackgroundResource(R.drawable.brevomobile_example);
            ex.setPadding(dp(12), dp(8), dp(12), dp(10));
            TextView el = text("EXAMPLE", 10, C_ICE, R.font.montserrat_black);
            el.setLetterSpacing(0.14f);
            ex.addView(el);
            ex.addView(para(it.optString("example"), C_TEXT));
            c.addView(ex, mw(8));
        }
        JSONArray p = it.optJSONArray("punish");
        if (p != null && p.length() > 0) {
            c.addView(label("Punishment", 10));
            addLadder(c, p);
        }
        return c;
    }

    /** Punishment steps: coloured dot on a line, label, value chip. */
    private void addLadder(LinearLayout parent, JSONArray p) {
        for (int i = 0; i < p.length(); i++) {
            JSONObject x = p.optJSONObject(i);
            int col = levelColor(x.optString("level"));
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            View dot = new View(this);
            dot.setBackgroundResource(R.drawable.brevomobile_pill);
            dot.setBackgroundTintList(ColorStateList.valueOf(col));
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(8), dp(8));
            dl.rightMargin = dp(10);
            row.addView(dot, dl);
            TextView lbl = text(x.optString("label"), 12, C_DIM, R.font.montserrat_bold);
            row.addView(lbl, new LinearLayout.LayoutParams(dp(190), ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView val = text(x.optString("value"), 12, levelTextColor(x.optString("level")), R.font.montserrat_black);
            val.setBackgroundResource(R.drawable.brevomobile_pill);
            val.setBackgroundTintList(ColorStateList.valueOf(col));
            val.setPadding(dp(10), dp(4), dp(10), dp(4));
            val.setMaxLines(3);
            LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            row.addView(val, vl);
            parent.addView(row, mw(6));
        }
    }

    private void showTerms(String highlight) {
        fresh("terms");
        content.addView(title("17. RP TERMS AND THEIR MEANINGS", terms.length() + " terms every player should know"));
        LinearLayout grid = null;
        for (int i = 0; i < terms.length(); i++) {
            if (i % 2 == 0) {
                grid = new LinearLayout(this);
                content.addView(grid, mw(10));
            }
            JSONObject t = terms.optJSONObject(i);
            LinearLayout c = card();
            c.setTag("term:" + t.optString("abbr"));
            TextView ab = text(t.optString("abbr"), 22, C_BREVOMOBILE, R.font.montserrat_black);
            ab.setTypeface(ab.getTypeface(), android.graphics.Typeface.BOLD_ITALIC);
            c.addView(ab);
            if (!t.optString("name").equalsIgnoreCase(t.optString("abbr"))) c.addView(text(t.optString("name"), 14, C_TEXT, R.font.montserrat_bold));
            c.addView(para(t.optString("meaning"), C_DIM), mw(4));
            String rule = t.optString("rule");
            if (!rule.isEmpty()) {
                TextView go = text("See rule " + rule + "  ›", 12, C_ICE, R.font.montserrat_bold);
                go.setPadding(0, dp(8), 0, 0);
                go.setOnClickListener(v -> jumpToRule(rule));
                c.addView(go);
            }
            grid.addView(c, weight(grid.getChildCount() == 0 ? 0 : 10));
        }
        if (grid != null && grid.getChildCount() == 1) grid.addView(new View(this), weight(10));
        LinearLayout f = card();
        f.setBackgroundResource(R.drawable.brevomobile_notice);
        f.addView(para("Not sure if something breaks the rules? Ask an admin before you act, or send a report with proof and let the admins decide.", C_TEXT));
        content.addView(f, mw(6));
        if (highlight != null) flash("term:" + highlight);
    }

    private void showFinal() {
        fresh("final");
        content.addView(title("FINAL DECLARATION", book.optString("name")));
        JSONArray f = book.optJSONArray("final");
        LinearLayout c = card();
        for (int i = 0; f != null && i < f.length(); i++) c.addView(para(f.optString(i), C_TEXT), mw(i == 0 ? 0 : 8));
        content.addView(c, mw(10));
        TextView m = text(book.optString("motto"), 22, C_TEXT, R.font.montserrat_black);
        m.setTypeface(m.getTypeface(), android.graphics.Typeface.BOLD_ITALIC);
        m.setGravity(Gravity.CENTER);
        content.addView(m, mw(24));
        TextView t = text(book.optString("tagline"), 13, C_EMBER, R.font.montserrat_bold);
        t.setLetterSpacing(0.2f);
        t.setGravity(Gravity.CENTER);
        content.addView(t, mw(8));
    }

    // ================================================================ search + jumps

    private void runSearch() {
        String q = search.getText().toString().trim().toLowerCase(Locale.US);
        if (q.length() < 2) { if (current.equals("search")) showNotice(); return; }
        fresh("search");
        int found = 0;
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < terms.length(); i++) {
            JSONObject t = terms.optJSONObject(i);
            String hay = (t.optString("abbr") + " " + t.optString("name") + " " + t.optString("meaning")).toLowerCase(Locale.US);
            if (!hay.contains(q)) continue;
            found++;
            String abbr = t.optString("abbr");
            list.addView(result("TERM", abbr + " · " + t.optString("name"), t.optString("meaning"), v -> showTerms(abbr)), mw(8));
        }
        for (int s = 0; s < sections.length(); s++) {
            JSONObject sec = sections.optJSONObject(s);
            JSONArray items = sec.optJSONArray("items");
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                StringBuilder hay = new StringBuilder(it.optString("code")).append(' ').append(it.optString("title")).append(' ')
                        .append(it.optString("text")).append(' ').append(it.optString("example"));
                JSONArray p = it.optJSONArray("punish");
                for (int k = 0; p != null && k < p.length(); k++) hay.append(' ').append(p.optJSONObject(k).optString("value"));
                if (!hay.toString().toLowerCase(Locale.US).contains(q)) continue;
                found++;
                String code = it.optString("code"), sid = sec.optString("id");
                String head = it.optString("title").isEmpty() ? code : code + " · " + it.optString("title");
                list.addView(result(sid + " " + sec.optString("title").toUpperCase(Locale.US), head, it.optString("text"), v -> showSection(sid, code)), mw(8));
                if (found > 60) break;
            }
        }
        content.addView(title(found == 0 ? "NOTHING FOUND" : found + " RESULTS", "for \"" + search.getText().toString().trim() + "\""));
        if (found == 0) content.addView(para("Try a shorter word, a rule number like 4.3, or a term like DM, MG or green zone.", C_DIM), mw(8));
        content.addView(list, mw(6));
    }

    private View result(String where, String head, String body, View.OnClickListener l) {
        LinearLayout c = card();
        TextView w = text(where, 10, C_EMBER, R.font.montserrat_black);
        w.setLetterSpacing(0.12f);
        c.addView(w);
        c.addView(text(head, 15, C_TEXT, R.font.montserrat_black), mw(2));
        TextView b = para(body, C_DIM);
        b.setMaxLines(2);
        b.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(b, mw(2));
        c.setClickable(true);
        c.setOnClickListener(l);
        BrevoMobileFx.press(c);
        return c;
    }

    private void jumpToRule(String code) {
        String sid = code.contains(".") ? String.format(Locale.US, "%02d", parseIntSafe(code.substring(0, code.indexOf('.')))) : code;
        showSection(sid, code);
    }

    /** Scrolls to the card with this tag and lights it up for a moment. */
    private void flash(String tag) {
        content.post(() -> {
            View v = content.findViewWithTag(tag);
            if (v == null) return;
            int y = 0;
            View p = v;
            while (p != null && p != content) { y += p.getTop(); p = (View) p.getParent(); }
            scroll.smoothScrollTo(0, Math.max(0, y - dp(12)));
            android.graphics.drawable.Drawable old = v.getBackground();
            v.setBackgroundResource(R.drawable.brevomobile_rule_flash);
            v.postDelayed(() -> v.setBackground(old), 1800);
        });
    }

    private void report(String rule) {
        Intent i = new Intent(this, ReportsActivity.class);
        if (!rule.isEmpty()) i.putExtra(ReportsActivity.EXTRA_RULE, rule);
        startActivity(i);
    }

    // ================================================================ small builders

    private JSONObject section(String id) {
        for (int i = 0; i < sections.length(); i++) if (id.equals(sections.optJSONObject(i).optString("id"))) return sections.optJSONObject(i);
        return null;
    }

    private View title(String big, String small) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        TextView b = text(big, 20, C_TEXT, R.font.montserrat_black);
        b.setTypeface(b.getTypeface(), android.graphics.Typeface.BOLD_ITALIC);
        l.addView(b);
        if (!small.isEmpty()) l.addView(text(small, 12, C_DIM, R.font.montserrat_bold));
        View rule = new View(this);
        rule.setBackgroundResource(R.drawable.brevomobile_rule);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        rl.topMargin = dp(8);
        l.addView(rule, rl);
        return l;
    }

    private View legend() {
        LinearLayout l = new LinearLayout(this);
        String[][] items = {{"warn", "Warning"}, {"mute", "Mute"}, {"jail", "Jail"}, {"ban", "Ban"}, {"perm", "Permanent"}, {"org", "Org / staff"}};
        for (String[] it : items) {
            TextView t = text(it[1], 11, levelTextColor(it[0]), R.font.montserrat_black);
            t.setBackgroundResource(R.drawable.brevomobile_pill);
            t.setBackgroundTintList(ColorStateList.valueOf(levelColor(it[0])));
            t.setPadding(dp(9), dp(3), dp(9), dp(3));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(6);
            l.addView(t, lp);
        }
        return l;
    }

    private View stat(String n, String l) {
        LinearLayout c = card();
        c.setGravity(Gravity.CENTER);
        TextView a = text(n, 26, C_TEXT, R.font.montserrat_black);
        a.setGravity(Gravity.CENTER);
        c.addView(a);
        TextView b = text(l.toUpperCase(Locale.US), 10, C_DIM, R.font.montserrat_bold);
        b.setGravity(Gravity.CENTER);
        b.setLetterSpacing(0.14f);
        c.addView(b);
        return c;
    }

    private View bigLink(String num, String t, View.OnClickListener l) {
        LinearLayout c = card();
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        TextView n = text(num, 14, 0xFFFFFFFF, R.font.montserrat_black);
        n.setGravity(Gravity.CENTER);
        n.setBackgroundResource(R.drawable.brevomobile_seg_indicator);
        c.addView(n, new LinearLayout.LayoutParams(dp(34), dp(30)));
        TextView tt = text(t + "  ›", 14, C_TEXT, R.font.montserrat_bold);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tl.leftMargin = dp(10);
        c.addView(tt, tl);
        c.setClickable(true);
        c.setOnClickListener(l);
        BrevoMobileFx.press(c);
        return c;
    }

    private TextView reportLink(String rule) {
        TextView r = text("REPORT", 11, C_BREVOMOBILE, R.font.montserrat_black);
        r.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.brevomobile_ic_flag, 0, 0, 0);
        r.setCompoundDrawableTintList(ColorStateList.valueOf(C_BREVOMOBILE));
        r.setCompoundDrawablePadding(dp(4));
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(8), dp(6), dp(4), dp(6));
        r.setClickable(true);
        r.setOnClickListener(v -> report(rule));
        BrevoMobileFx.press(r);
        return r;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.brevomobile_rule_card);
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        return c;
    }

    private TextView label(String t, int top) {
        TextView l = text(t.toUpperCase(Locale.US), 10, C_DIM, R.font.montserrat_black);
        l.setLetterSpacing(0.14f);
        l.setPadding(0, dp(top), 0, dp(2));
        return l;
    }

    private TextView para(String s, int color) {
        TextView t = text(s, 14, color, R.font.roboto_regular);
        t.setLineSpacing(0, 1.2f);
        return t;
    }

    private TextView text(String s, int sp, int color, int font) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(ResourcesCompat.getFont(this, font));
        return t;
    }

    private LinearLayout.LayoutParams mw(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        return lp;
    }

    private LinearLayout.LayoutParams weight(int leftDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.leftMargin = dp(leftDp);
        return lp;
    }

    private static int levelColor(String l) {
        switch (l) {
            case "mute": return 0xFF3BE3FF;
            case "jail": return 0xFFFF7A3D;
            case "ban": return 0xFFFF4D6D;
            case "perm": return 0xFFE0153C;
            case "org": return 0xFFA78BFA;
            default: return 0xFFFFC94D;
        }
    }

    private static int levelTextColor(String l) {
        return "perm".equals(l) ? 0xFFFFFFFF : 0xFF07070C;
    }

    private static int parseIntSafe(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    private String readAsset(String name) throws Exception {
        try (InputStream in = getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) LauncherUi.immersive(this);
    }
}
