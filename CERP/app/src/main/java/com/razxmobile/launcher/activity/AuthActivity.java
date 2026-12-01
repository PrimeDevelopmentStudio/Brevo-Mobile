package com.razxmobile.launcher.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.razxmobile.Settings;
import com.razxmobile.game.R;
import com.razxmobile.launcher.auth.AuthManager;
import com.razxmobile.launcher.data.CharacterStore;
import com.razxmobile.launcher.net.ApiClient;
import com.razxmobile.launcher.util.LauncherUi;
import com.razxmobile.launcher.util.BrevoMobileDialog;
import com.razxmobile.launcher.util.BrevoMobileFx;

/**
 * BrevoMobile RP - e-mail Sign Up / Log In.
 * Sliding tabs, live e-mail check, password strength meter, "passwords match" check,
 * remember me, forgot password, loading state and a shake on errors.
 */
public class AuthActivity extends AppCompatActivity {

    private static final String UI_PREFS = "brevomobile_auth_ui";
    private static final int[] STRENGTH_COLORS = {0xFFFF4D6D, 0xFFFF4D6D, 0xFFFF7A3D, 0xFFFFC94D, 0xFF2EE59D};
    private static final String[] STRENGTH_TEXT = {"Too short", "Weak", "Okay", "Strong", "Very strong"};

    private boolean signUpMode = true;
    private boolean passwordVisible = false;
    private boolean busy = false;
    private static final int RC_GOOGLE_SIGN_IN = 9001;
    private GoogleSignInClient googleSignIn;

    private TextView tabSignUp, tabLogin, error, switchText, title, subtitle, strengthLabel;
    private EditText email, password, confirm;
    private CheckBox terms, remember;
    private Button submit;
    private ProgressBar spinner;
    private View indicator, panel, emailBox, passwordBox, confirmBox, strengthBox, loginRow, termsRow;
    private ImageView emailOk, match;
    private View[] bars;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);
        LauncherUi.immersive(this);

        tabSignUp = findViewById(R.id.em_auth_tab_signup);
        tabLogin = findViewById(R.id.em_auth_tab_login);
        email = findViewById(R.id.em_auth_email);
        password = findViewById(R.id.em_auth_password);
        confirm = findViewById(R.id.em_auth_confirm);
        terms = findViewById(R.id.em_auth_terms);
        remember = findViewById(R.id.em_auth_remember);
        error = findViewById(R.id.em_auth_error);
        submit = findViewById(R.id.em_auth_submit);
        spinner = findViewById(R.id.em_auth_spinner);
        switchText = findViewById(R.id.em_auth_switch);
        title = findViewById(R.id.em_auth_title);
        subtitle = findViewById(R.id.em_auth_subtitle);
        strengthLabel = findViewById(R.id.em_auth_strength_label);
        indicator = findViewById(R.id.em_auth_indicator);
        panel = findViewById(R.id.em_auth_panel);
        emailBox = findViewById(R.id.em_auth_email_box);
        passwordBox = findViewById(R.id.em_auth_password_box);
        confirmBox = findViewById(R.id.em_auth_confirm_box);
        strengthBox = findViewById(R.id.em_auth_strength_box);
        loginRow = findViewById(R.id.em_auth_login_row);
        termsRow = findViewById(R.id.em_auth_terms_row);
        emailOk = findViewById(R.id.em_auth_email_ok);
        match = findViewById(R.id.em_auth_match);
        bars = new View[]{findViewById(R.id.em_auth_s1), findViewById(R.id.em_auth_s2),
                findViewById(R.id.em_auth_s3), findViewById(R.id.em_auth_s4)};
        ImageView eye = findViewById(R.id.em_auth_eye);
        TextView privacy = findViewById(R.id.em_auth_privacy);

        // remembered e-mail
        SharedPreferences ui = getSharedPreferences(UI_PREFS, MODE_PRIVATE);
        remember.setChecked(ui.getBoolean("remember", true));
        String saved = ui.getString("email", "");
        if (remember.isChecked() && !saved.isEmpty()) email.setText(saved);

        // First start -> Sign Up. Returning users (account exists on device) -> Log In.
        setMode(!AuthManager.hasAnyAccount(this), false);
        View tabs = findViewById(R.id.em_auth_tabs);
        tabs.post(() -> {                       // thumb = half of the track
            int w = (tabs.getWidth() - tabs.getPaddingLeft() - tabs.getPaddingRight()) / 2;
            indicator.getLayoutParams().width = w;
            indicator.requestLayout();
            indicator.setTranslationX(signUpMode ? 0 : w);
        });

        tabSignUp.setOnClickListener(v -> setMode(true, true));
        tabLogin.setOnClickListener(v -> setMode(false, true));
        switchText.setOnClickListener(v -> setMode(!signUpMode, true));
        submit.setOnClickListener(v -> submit());

        GoogleSignInOptions options = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .build();
        googleSignIn = GoogleSignIn.getClient(this, options);

        Button google = findViewById(R.id.em_auth_google);
        Button guest = findViewById(R.id.em_auth_guest);
        google.setOnClickListener(v -> startActivityForResult(googleSignIn.getSignInIntent(), RC_GOOGLE_SIGN_IN));
        guest.setOnClickListener(v -> {
            AuthManager.setGuestSession(this);
            proceedAsGuest();
        });

        eye.setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            int type = InputType.TYPE_CLASS_TEXT | (passwordVisible
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_TEXT_VARIATION_PASSWORD);
            android.graphics.Typeface tf = password.getTypeface();
            password.setInputType(type);
            confirm.setInputType(type);
            password.setTypeface(tf);   // setInputType resets the font
            confirm.setTypeface(tf);
            password.setSelection(password.getText().length());
            eye.setAlpha(passwordVisible ? 1f : 0.6f);
            eye.setContentDescription(passwordVisible ? "Hide password" : "Show password");
        });

        privacy.setOnClickListener(v -> openUrl(Settings.privacyLink));
        findViewById(R.id.em_auth_forgot).setOnClickListener(v -> forgotPassword());

        email.addTextChangedListener(new Watch() {
            @Override public void afterTextChanged(Editable s) {
                boolean ok = AuthManager.isValidEmail(s.toString());
                fadeTo(emailOk, ok);
                emailBox.setActivated(false);
                showError(null);
            }
        });
        password.addTextChangedListener(new Watch() {
            @Override public void afterTextChanged(Editable s) {
                passwordBox.setActivated(false);
                updateStrength(s.toString());
                updateMatch();
                showError(null);
            }
        });
        confirm.addTextChangedListener(new Watch() {
            @Override public void afterTextChanged(Editable s) {
                confirmBox.setActivated(false);
                updateMatch();
                showError(null);
            }
        });

        confirm.setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) { submit(); return true; }
            return false;
        });
        password.setOnEditorActionListener((v, actionId, e) -> {
            if (!signUpMode && (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT)) {
                submit();
                return true;
            }
            return false;
        });
        fadeTo(emailOk, AuthManager.isValidEmail(email.getText().toString()));
    }

    // ------------------------------------------------------------------ modes

    private void setMode(boolean signUp, boolean animate) {
        signUpMode = signUp;
        tabSignUp.setSelected(signUp);
        tabLogin.setSelected(!signUp);
        tabSignUp.setTextColor(signUp ? 0xFFFFFFFF : 0xFFABA7BA);
        tabLogin.setTextColor(signUp ? 0xFFABA7BA : 0xFFFFFFFF);

        float target = signUp ? 0 : indicator.getWidth();
        if (animate) {
            indicator.animate().translationX(target).setDuration(260)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(1.2f)).start();
        } else {
            indicator.setTranslationX(target);
        }

        swapText(title, signUp ? "Create your account" : "Welcome back", animate);
        swapText(subtitle, signUp ? "Free, and it takes less than a minute." : "Log in to continue your story.", animate);

        showRow(confirmBox, signUp, animate);
        showRow(strengthBox, signUp, animate);
        showRow(termsRow, signUp, animate);
        showRow(loginRow, !signUp, animate);

        submit.setText(signUp ? "Create account" : "Log in");
        switchText.setText(signUp ? "Already have an account? Log in" : "New here? Create an account");
        password.setImeOptions(signUp ? EditorInfo.IME_ACTION_NEXT : EditorInfo.IME_ACTION_DONE);
        password.setHint(signUp ? "Password (6+ characters)" : "Password");
        updateStrength(password.getText().toString());
        updateMatch();
        showError(null);
    }

    private static void swapText(TextView t, String text, boolean animate) {
        if (!animate) { t.setText(text); return; }
        t.animate().alpha(0f).setDuration(120).withEndAction(() -> {
            t.setText(text);
            t.animate().alpha(1f).setDuration(200).start();
        }).start();
    }

    private static void showRow(View v, boolean show, boolean animate) {
        if (!animate) { v.setVisibility(show ? View.VISIBLE : View.GONE); v.setAlpha(1f); return; }
        if (show && v.getVisibility() != View.VISIBLE) {
            v.setAlpha(0f);
            v.setVisibility(View.VISIBLE);
            v.animate().alpha(1f).setDuration(240).start();
        } else if (!show) {
            v.setVisibility(View.GONE);
        }
    }

    private static void fadeTo(View v, boolean visible) {
        if (visible && v.getVisibility() != View.VISIBLE) {
            v.setVisibility(View.VISIBLE);
            v.setScaleX(0.4f); v.setScaleY(0.4f); v.setAlpha(0f);
            v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();
        } else if (!visible) {
            v.setVisibility(View.INVISIBLE);
        }
    }

    // ------------------------------------------------------------------ live checks

    /** 0..4 : length 6+, length 10+, letters and digits, upper+lower or a symbol. */
    static int strength(String p) {
        if (p.length() < AuthManager.MIN_PASSWORD) return 0;
        int s = 1;
        if (p.length() >= 10) s++;
        boolean letter = false, digit = false, upper = false, lower = false, symbol = false;
        for (char c : p.toCharArray()) {
            if (Character.isLetter(c)) { letter = true; if (Character.isUpperCase(c)) upper = true; else lower = true; }
            else if (Character.isDigit(c)) digit = true;
            else symbol = true;
        }
        if (letter && digit) s++;
        if ((upper && lower) || symbol) s++;
        return Math.min(4, s);
    }

    private void updateStrength(String p) {
        if (!signUpMode) return;
        int s = strength(p);
        for (int i = 0; i < bars.length; i++) {
            int col = p.isEmpty() ? 0x1FFFFFFF : (i < Math.max(1, s) ? STRENGTH_COLORS[s] : 0x1FFFFFFF);
            bars[i].setBackgroundTintList(ColorStateList.valueOf(col));
        }
        strengthLabel.setText(p.isEmpty() ? "" : STRENGTH_TEXT[s]);
        strengthLabel.setTextColor(STRENGTH_COLORS[s]);
    }

    private void updateMatch() {
        String c = confirm.getText().toString();
        if (!signUpMode || c.isEmpty()) { match.setVisibility(View.INVISIBLE); return; }
        boolean same = c.equals(password.getText().toString());
        match.setImageResource(same ? R.drawable.brevomobile_ic_check : R.drawable.brevomobile_ic_x);
        match.setImageTintList(ColorStateList.valueOf(same ? 0xFF2EE59D : 0xFFFF4D6D));
        fadeTo(match, true);
    }

    // ------------------------------------------------------------------ submit

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != RC_GOOGLE_SIGN_IN) return;
        try {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            GoogleSignInAccount account = task.getResult(ApiException.class);
            if (account == null || account.getEmail() == null) {
                fail("Google account could not be used", null);
                return;
            }
            AuthManager.setRemoteSession(this, account.getEmail(), "google:" + account.getId());
            proceedAsGoogle(account.getDisplayName(), account.getEmail());
        } catch (ApiException ex) {
            fail("Google sign-in failed (" + ex.getStatusCode() + ")", null);
        }
    }

    private void proceedAsGuest() {
        hideKeyboard();
        submit.setEnabled(false);
        submit.setText("Continue as guest");
        LauncherUi.toast(this, "Continuing as guest");
        submit.postDelayed(this::openMain, 350);
    }

    private void proceedAsGoogle(String name, String email) {
        hideKeyboard();
        submit.setEnabled(false);
        submit.setText(name == null || name.isEmpty() ? "Signed in with Google" : "Welcome, " + name);
        LauncherUi.toast(this, "Signed in with Google: " + email);
        submit.postDelayed(this::openMain, 450);
    }

    private void openMain() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        finish();
    }

    private void submit() {
        if (busy) return;
        String e = email.getText().toString();
        String p = password.getText().toString();

        if (!AuthManager.isValidEmail(e)) { fail("Enter a valid e-mail address", emailBox); return; }
        if (p.length() < AuthManager.MIN_PASSWORD) {
            fail("Password must be at least " + AuthManager.MIN_PASSWORD + " characters", passwordBox);
            return;
        }
        if (signUpMode && !p.equals(confirm.getText().toString())) { fail("Passwords do not match", confirmBox); return; }
        if (signUpMode && !terms.isChecked()) { fail("Please accept the Privacy Policy", termsRow); return; }

        if (ApiClient.enabled()) {            // accounts stored in the MySQL database through the API
            final String mail = AuthManager.normalize(e);
            setBusy(true);
            ApiClient.call(this, signUpMode ? "register" : "login", ApiClient.body("email", mail, "password", p), false,
                    (ok, msg, data) -> {
                        if (isFinishing()) return;
                        setBusy(false);
                        if (!ok) { fail(msg, null); return; }
                        String token = data.optString("token", "");
                        if (token.isEmpty()) { fail("Unexpected server answer", null); return; }
                        AuthManager.setRemoteSession(this, mail, token);
                        syncCharactersThenContinue(data);
                    });
            return;
        }

        AuthManager.Result r = signUpMode
                ? AuthManager.register(this, e, p, confirm.getText().toString())
                : AuthManager.login(this, e, p);
        if (!r.ok) {
            fail(r.message, null);
            return;
        }
        proceed();
    }

    private void setBusy(boolean b) {
        busy = b;
        submit.setEnabled(!b);
        spinner.setVisibility(b ? View.VISIBLE : View.GONE);
        submit.setText(b ? (signUpMode ? "Creating account..." : "Logging in...") : (signUpMode ? "Create account" : "Log in"));
    }

    private void fail(String msg, View field) {
        showError(msg);
        if (field != null) field.setActivated(true);
        BrevoMobileFx.shake(panel);
    }

    /** Server sent the account's characters together with the login: cache them locally. */
    private void syncCharactersThenContinue(org.json.JSONObject data) {
        try {
            CharacterStore.deleteAllForCurrent(this);
            org.json.JSONArray arr = data.optJSONArray("characters");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    org.json.JSONObject c = arr.optJSONObject(i);
                    if (c != null) CharacterStore.setName(this, c.optInt("slot", -1), c.optString("name", ""));
                }
            }
        } catch (Exception ignored) {
        }
        proceed();
    }

    private void proceed() {
        hideKeyboard();
        SharedPreferences.Editor ed = getSharedPreferences(UI_PREFS, MODE_PRIVATE).edit();
        boolean keep = signUpMode || remember.isChecked();
        ed.putBoolean("remember", keep).putString("email", keep ? AuthManager.normalize(email.getText().toString()) : "").apply();

        submit.setEnabled(false);
        submit.setText(signUpMode ? "Account created" : "Welcome back");
        submit.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.brevomobile_ic_check, 0, 0, 0);
        LauncherUi.toast(this, signUpMode ? "Account created. Welcome to Brevo Mobile!" : "Welcome back!");
        submit.postDelayed(this::openMain, 450);
    }

    private void forgotPassword() {
        String mail = email.getText().toString().trim();
        BrevoMobileDialog.create(this, "Forgot your password?",
                "The Brevo Mobile team can reset it for you. Write to support from the e-mail of your account"
                        + (mail.isEmpty() ? "." : " (" + mail + ").")
                        + " You can also ask an admin on Discord.")
                .show("Write to support", (a, b) -> {
                    try {
                        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Settings.SUPPORT_EMAIL));
                        i.putExtra(Intent.EXTRA_SUBJECT, "Password reset - Brevo Mobile");
                        i.putExtra(Intent.EXTRA_TEXT, "Please reset the password of my account: " + mail);
                        startActivity(i);
                    } catch (Exception ex) {
                        LauncherUi.toast(this, "Support: " + Settings.SUPPORT_EMAIL);
                    }
                    return null;
                });
    }

    private void showError(String msg) {
        if (msg == null) {
            error.setVisibility(View.GONE);
        } else {
            error.setText(msg);
            if (error.getVisibility() != View.VISIBLE) {
                error.setAlpha(0f);
                error.setVisibility(View.VISIBLE);
                error.animate().alpha(1f).setDuration(200).start();
            }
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

    private void openUrl(String url) {
        try {
            if (url == null || url.isEmpty()) { LauncherUi.toast(this, "Link not set yet"); return; }
            if (!url.startsWith("http")) url = "https://" + url;
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ex) {
            LauncherUi.toast(this, "No browser found");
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
