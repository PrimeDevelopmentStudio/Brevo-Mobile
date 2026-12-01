package com.razxmobile.launcher.util;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.razxmobile.game.R;
import com.razxmobile.launcher.data.CharacterStore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/**
 * BrevoMobile RP - create character.
 * The citizen ID card on the left updates live: name, photo (flips when the gender changes), age, origin,
 * ID number and barcode. Random name button, age with birth year, origin chips, server-rules agreement.
 */
public final class CreateCharacterDialog {

    public interface OnCreate {
        /** Return an error text to keep the dialog open, or null to close it. */
        String create(String fullName, int gender, int age, int region);
    }

    public static final int MIN_AGE = 15, MAX_AGE = 90;

    private static final String[] MALE = {"Arjun", "Kabir", "Rohan", "Vikram", "Aditya", "Ishaan", "Marco", "Lucas",
            "Diego", "Hiro", "Omar", "Liam", "Rahul", "Karan", "Dev"};
    private static final String[] FEMALE = {"Meera", "Ananya", "Zoya", "Tara", "Sofia", "Emma", "Yuki", "Aisha",
            "Lena", "Maya", "Priya", "Nisha", "Sara", "Riya", "Elena"};
    private static final String[] LAST = {"Rathore", "Malhotra", "Khan", "Mehra", "Sethi", "Verma", "Kapoor", "Gill",
            "Rossi", "Weber", "Garcia", "Tanaka", "Silva", "Dubois", "Singh", "Chopra"};

    private int gender = 1;
    private int region = 0;
    private final TextView[] regionViews = new TextView[CharacterStore.REGIONS.length];
    private final Random random = new Random();

    private TextView preview, cardInfo, cardId, born, ageValue, error;
    private EditText name, surname;
    private SeekBar age;
    private BrevoMobileBarcodeView barcode;
    private CheckBox rules;
    private Button create;

    public static void show(Activity a, OnCreate cb) {
        new CreateCharacterDialog().build(a, cb);
    }

    private void build(Activity a, OnCreate cb) {
        Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(R.layout.dialog_create_character);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.9f);
            w.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            w.setWindowAnimations(R.style.BrevoMobile_DialogAnim);
            w.setDimAmount(0.7f);
        }

        name = d.findViewById(R.id.em_cc_name);
        surname = d.findViewById(R.id.em_cc_surname);
        preview = d.findViewById(R.id.em_cc_preview);
        cardInfo = d.findViewById(R.id.em_cc_card_info);
        cardId = d.findViewById(R.id.em_cc_card_id);
        born = d.findViewById(R.id.em_cc_born);
        barcode = d.findViewById(R.id.em_cc_barcode);
        error = d.findViewById(R.id.em_cc_error);
        ageValue = d.findViewById(R.id.em_cc_age_value);
        age = d.findViewById(R.id.em_cc_age);
        rules = d.findViewById(R.id.em_cc_rules);
        create = d.findViewById(R.id.em_cc_create);
        final View card = d.findViewById(R.id.em_cc_card);
        final ImageView photo = d.findViewById(R.id.em_cc_photo);
        TextView male = d.findViewById(R.id.em_cc_male);
        TextView female = d.findViewById(R.id.em_cc_female);
        LinearLayout regions = d.findViewById(R.id.em_cc_regions);
        TextView issued = d.findViewById(R.id.em_cc_card_date);

        issued.setText("ISSUED " + new SimpleDateFormat("dd.MM.yyyy", Locale.US).format(new Date()));
        card.setCameraDistance(8000 * a.getResources().getDisplayMetrics().density);

        // gender: flip the ID card and swap the photo
        male.setSelected(true);
        male.setOnClickListener(v -> setGender(1, male, female, card, photo));
        female.setOnClickListener(v -> setGender(2, male, female, card, photo));

        // age 15..90 with birth year
        age.setMax(MAX_AGE - MIN_AGE);
        age.setProgress(21 - MIN_AGE);
        age.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) { refresh(); }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });

        // origin chips
        float dp = a.getResources().getDisplayMetrics().density;
        for (int i = 0; i < CharacterStore.REGIONS.length; i++) {
            final int idx = i;
            TextView chip = new TextView(a);
            chip.setText(CharacterStore.REGIONS[i]);
            chip.setGravity(Gravity.CENTER);
            chip.setTextColor(0xFFFFFFFF);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            chip.setTypeface(ResourcesCompat.getFont(a, R.font.montserrat_bold));
            chip.setBackgroundResource(R.drawable.brevomobile_toggle);
            chip.setPadding((int) (14 * dp), 0, (int) (14 * dp), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT);
            if (i > 0) lp.leftMargin = (int) (8 * dp);
            chip.setOnClickListener(v -> {
                region = idx + 1;
                for (TextView t : regionViews) t.setSelected(t == chip);
                refresh();
            });
            BrevoMobileFx.press(chip);
            regions.addView(chip, lp);
            regionViews[i] = chip;
        }

        // live card
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a2) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { error.setVisibility(View.GONE); refresh(); }
        };
        name.addTextChangedListener(watcher);
        surname.addTextChangedListener(watcher);
        rules.setOnCheckedChangeListener((b, c) -> refresh());

        d.findViewById(R.id.em_cc_random).setOnClickListener(v -> {
            String[] first = gender == 2 ? FEMALE : MALE;
            name.setText(first[random.nextInt(first.length)]);
            surname.setText(LAST[random.nextInt(LAST.length)]);
            v.animate().rotationBy(360f).setDuration(450).start();
            pulse(preview);
        });
        d.findViewById(R.id.em_cc_rules_link).setOnClickListener(v -> BrevoMobileHome.showRules(a));

        d.findViewById(R.id.em_cc_cancel).setOnClickListener(v -> d.dismiss());
        create.setOnClickListener(v -> {
            String full = fullName();
            String err = CharacterStore.validate(full);
            if (err == null && region == 0) err = "Choose where your character is from";
            if (err == null && !rules.isChecked()) err = "Please agree to the server rules";
            if (err == null) err = cb.create(full, gender, age.getProgress() + MIN_AGE, region);
            if (err == null) {
                d.dismiss();
            } else {
                error.setText(err);
                error.setVisibility(View.VISIBLE);
                BrevoMobileFx.shake(d.findViewById(R.id.em_cc_root));
            }
        });

        BrevoMobileFx.press(male);
        BrevoMobileFx.press(female);
        BrevoMobileFx.press(create);
        BrevoMobileFx.press(d.findViewById(R.id.em_cc_cancel));
        BrevoMobileFx.press(d.findViewById(R.id.em_cc_random));
        refresh();

        try {
            d.show();
        } catch (Exception ignored) {
        }
    }

    private void setGender(int g, TextView male, TextView female, View card, ImageView photo) {
        if (gender == g) return;
        gender = g;
        male.setSelected(g == 1);
        female.setSelected(g == 2);
        card.animate().rotationY(90f).setDuration(160).withEndAction(() -> {
            photo.setImageResource(g == 2 ? R.drawable.brevomobile_silhouette_f : R.drawable.brevomobile_silhouette_m);
            card.setRotationY(-90f);
            card.animate().rotationY(0f).setDuration(220).start();
        }).start();
        refresh();
    }

    /** Updates the citizen ID card and the Create button from the form. */
    private void refresh() {
        String full = fullName();
        boolean ok = CharacterStore.validate(full) == null;
        preview.setText(full.equals("_") ? "Name_Surname" : full);
        preview.setTextColor(ok ? 0xFFFFFFFF : 0x73FFFFFF);

        int years = age.getProgress() + MIN_AGE;
        ageValue.setText(String.valueOf(years));
        born.setText("born " + (Calendar.getInstance().get(Calendar.YEAR) - years));
        String origin = region > 0 ? CharacterStore.REGIONS[region - 1] : "—";
        cardInfo.setText(years + "  ·  " + origin);

        int n = Math.floorMod((full + "#" + gender).hashCode(), 1_000_000);
        String id = String.format(Locale.US, "RZX-%06d", n);
        cardId.setText(id);
        barcode.setCode(id + full);

        create.setAlpha(ok && region > 0 && rules.isChecked() ? 1f : 0.6f);
    }

    private String fullName() {
        return CharacterStore.capitalizePart(name.getText().toString()) + "_" + CharacterStore.capitalizePart(surname.getText().toString());
    }

    private static void pulse(View v) {
        v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(120)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(180).start()).start();
    }
}
