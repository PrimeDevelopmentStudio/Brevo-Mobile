package com.razxmobile.launcher.util;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.razxmobile.game.R;

/** Themed dialog used by the launcher (confirmations and text input). */
public final class BrevoMobileDialog {

    /** Return an error text to keep the dialog open, or null to close it. */
    public interface OnOk { String onOk(String input, String input2); }

    private final Dialog dialog;
    private final EditText input, input2;
    private final TextView error;

    private BrevoMobileDialog(Activity a) {
        dialog = new Dialog(a);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_brevomobile);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
            w.setWindowAnimations(R.style.BrevoMobile_DialogAnim);   // BrevoMobile RP: pop in
            w.setDimAmount(0.7f);
        }
        input = dialog.findViewById(R.id.em_dialog_input);
        input2 = dialog.findViewById(R.id.em_dialog_input2);
        error = dialog.findViewById(R.id.em_dialog_error);
    }

    public static BrevoMobileDialog create(Activity a, String title, String message) {
        BrevoMobileDialog d = new BrevoMobileDialog(a);
        ((TextView) d.dialog.findViewById(R.id.em_dialog_title)).setText(title);
        TextView msg = d.dialog.findViewById(R.id.em_dialog_message);
        if (message == null || message.isEmpty()) msg.setVisibility(View.GONE); else msg.setText(message);
        return d;
    }

    public BrevoMobileDialog input(String hint, String value, int inputType) {
        input.setVisibility(View.VISIBLE);
        input.setHint(hint);
        if (value != null) input.setText(value);
        input.setInputType(inputType);
        return this;
    }

    public BrevoMobileDialog input2(String hint, int inputType) {
        input2.setVisibility(View.VISIBLE);
        input2.setHint(hint);
        input2.setInputType(inputType);
        return this;
    }

    public BrevoMobileDialog danger() {
        dialog.findViewById(R.id.em_dialog_ok).setBackgroundResource(R.drawable.em_btn_danger);
        return this;
    }

    public void show(String okText, OnOk onOk) {
        Button ok = dialog.findViewById(R.id.em_dialog_ok);
        Button cancel = dialog.findViewById(R.id.em_dialog_cancel);
        ok.setText(okText);
        cancel.setOnClickListener(v -> dialog.dismiss());
        ok.setOnClickListener(v -> {
            String err = onOk == null ? null : onOk.onOk(input.getText().toString(), input2.getText().toString());
            if (err == null) {
                dialog.dismiss();
            } else {
                error.setText(err);
                error.setVisibility(View.VISIBLE);
            }
        });
        try {
            dialog.show();
        } catch (Exception ignored) {
            // activity already finishing
        }
    }
}
