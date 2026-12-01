package com.razxmobile.game.ui;
//      by t.me/bkuzn
//      ⣿⣿⡟⠄⠄⠄⠄⠄⠄⠄⠄⠄⠄⠄⣿
//      ⣿⣿⡇⠄⠄⠄⠐⠄⠄⠄⠄⠄⠄⠄⠠⣿
//      ⣿⣿⡇⠄⢀⡀⠠⠃⡐⡀⠠⣶⠄⠄⢀⣿
//      ⣿⣿⣶⠄⠰⣤⣕⣿⣾⡇⠄⢛⠃⠄⢈⣿
//      ⣿⣿⣿⡇⢀⣻⠟⣻⣿⡇⠄⠧⠄⢀⣾
//      ⣿⣿⣿⣟⢸⣻⣭⡙⢄⢀⠄⠄⠄⠈⢹⣯
//      ⣿⣿⣿⣭⣿⣿⣿⣧⢸⠄⠄⠄⠄⠄⠈⢸
//      ⣿⣿⣿⣼⣿⣿⣿⣽⠘⡄⠄⠄⠄⠄⢀⠸
//      ⡿⣿⣳⣿⣿⣿⣿⣿⠄⠓⠦⠤⠤⠤⠼⢸
//      ⡹⣧⣿⣿⣿⠿⣿⣿⣿⣿⣿⣿⣿⢇⣓⣾
//      ⡞⣸⣿⣿⢏⣼⣶⣶⣶⣶⣤⣶⡤⠐⣿
//      ⣯⣽⣛⠅⣾⣿⣿⣿⣿⣿⡽⣿⣧⡸⢿
//      ⣿⣿⣿⡷⠹⠛⠉⠁⠄⠄⠄⠄⠄⠄⠐⠛⠻
//      ⣿⣿⣿⠃⠄⠄⠄⠄⠄⣠⣤⣤⣤⡄⢤⣤⣤⣤⡘
//      ⣿⣿⡟⠄⠄⣀⣤⣶⣿⣿⣿⣿⣿⣿⣆⢻⣿⣿⣿⡎
//      ⣿⡏⠄⢀⣼⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⡎⣿⣿⣿⣿
//      ⣿⡏⣲⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⢇⣿⣿⣿⡟
//      ⣿⡠⠜⣿⣿⣿⣿⣟⡛⠿⠿⠿⠿⠟⠃⠾⠿⢟⡋
//      ⣿⣧⣄⠙⢿⣿⣿⣿⣿⣿⣷⣦⡀⢰⣾⣿⣿⡿
import android.app.Activity;
import android.widget.Button;
import android.widget.EditText;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.joom.paranoid.Obfuscate;
import com.razxmobile.game.R;

import android.content.Context;
import android.text.Editable;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
@Obfuscate
public class CustomKeyboard {

    public interface InputListener
    {
        public void OnInputEnd(String str);
    }

    private LinearLayout mInputLayout = null;
    private EditText mInputEt = null;

    private Button mButtonSlash = null;
    private Button mButtonHistoryNext = null;
    private Button mButtonHistoryPrev = null;

    private Activity mContext = null;
    private boolean mIsShowing = false;

    private String mSavedInput = null;

    private final int mMaxHistory = 20;
    private ArrayList<String> mInputHistory = null;
    private int mCurrentHistoryMessage = 0;

    private Runnable mAnimTask = null;

    public boolean IsShowing()
    {
        return mIsShowing;
    }

    public CustomKeyboard(Activity act)
    {
        mContext = act;

        ConstraintLayout layout = (ConstraintLayout) act.getLayoutInflater().inflate(R.layout.layout_keyboard, null);
        mContext.addContentView(layout, new ConstraintLayout.LayoutParams(-1, -1));

        mInputLayout = layout.findViewById(R.id.main_input);
        mInputEt = layout.findViewById(R.id.main_et_input);
        mButtonSlash = layout.findViewById(R.id.main_but_input_slash);
        mButtonHistoryPrev = layout.findViewById(R.id.main_but_input_prev);
        mButtonHistoryNext = layout.findViewById(R.id.main_but_input_next);

        mInputHistory = new ArrayList<String>();

        // BrevoMobile chat channels (LOCAL, OOC, ACTION, RADIO ...)
        try {
            com.razxmobile.game.ui.brevomobile.BrevoMobileChat.attach(act, layout.findViewById(R.id.main_input_channels), layout.findViewById(R.id.main_input_channels_bar));
        } catch (Exception ignored) {
        }

        mButtonSlash.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mInputEt.getText().insert(mInputEt.getSelectionStart(), "/");
            }
        });

        mButtonHistoryPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mCurrentHistoryMessage--;
                if(mCurrentHistoryMessage < 0)
                {
                    mCurrentHistoryMessage = 0;
                }
                if(mCurrentHistoryMessage <= 0)
                {
                    mInputEt.setText("");
                    return;
                }

                mInputEt.setText(mInputHistory.get(mCurrentHistoryMessage - 1));
                mInputEt.setSelection(mInputEt.getText().length());
            }
        });

        mButtonHistoryNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mCurrentHistoryMessage++;
                if((mCurrentHistoryMessage - 1) >= mInputHistory.size())
                {
                    mCurrentHistoryMessage--;
                }
                if(mCurrentHistoryMessage <= 0)
                {
                    return;
                }

                mInputEt.setText(mInputHistory.get(mCurrentHistoryMessage - 1));
                mInputEt.setSelection(mInputEt.getText().length());
            }
        });

        mInputEt.setOnEditorActionListener(new EditText.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent)
            {
                boolean enterPressed = keyEvent != null
                        && keyEvent.getKeyCode() == KeyEvent.KEYCODE_ENTER
                        && keyEvent.getAction() == KeyEvent.ACTION_DOWN;
                if (i == EditorInfo.IME_ACTION_DONE
                        || i == EditorInfo.IME_ACTION_NEXT
                        || i == EditorInfo.IME_ACTION_GO
                        || i == EditorInfo.IME_ACTION_SEND
                        || enterPressed)
                {
                    Editable editableText = mInputEt.getText();
                    if(editableText != null)
                    {
                        String str = editableText.toString();

                        mInputEt.setText("");

                        OnInputEnd(str);
                    }
                    return true;
                }
                return false;
            }
        });

        HideInputLayout();
    }

    public void onHeightChanged(int height)
    {
        if (mInputLayout.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams) {
            android.view.ViewGroup.MarginLayoutParams params = (android.view.ViewGroup.MarginLayoutParams) mInputLayout.getLayoutParams();
            params.setMargins(0, 0, 0, height);
            mInputLayout.setLayoutParams(params);
        }
    }

    public void ShowInputLayout()
    {
        mIsShowing = true;
        mInputLayout.setVisibility(View.VISIBLE);
        mInputEt.requestFocus();

        if(mAnimTask != null)
        {
            mInputLayout.removeCallbacks(mAnimTask);
            mAnimTask = null;
        }

        mAnimTask = new Runnable() {
            @Override
            public void run() {
                if (!mIsShowing || !mInputEt.isShown()) return;
                mInputEt.requestFocus();
                InputMethodManager imm = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(mInputEt, InputMethodManager.SHOW_IMPLICIT);
                }
            }
        };

        mInputLayout.post(mAnimTask);

        mCurrentHistoryMessage = 0;

        if(mSavedInput != null)
        {
            mInputEt.setText(mSavedInput);
            mInputEt.setSelection(mInputEt.getText().length());
        }
    }

    public void HideInputLayout()
    {

        mCurrentHistoryMessage = 0;

        if(mInputEt.getEditableText() != null)
        {
            mSavedInput = mInputEt.getEditableText().toString();
        }

        if(mAnimTask != null)
        {
            mInputLayout.removeCallbacks(mAnimTask);
            mAnimTask = null;
        }

        if (mInputEt.getWindowToken() != null)
        {
            InputMethodManager inputMethodManager = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (inputMethodManager != null) {
                inputMethodManager.hideSoftInputFromWindow(mInputEt.getWindowToken(), 0);
            }
        }
        mInputLayout.setVisibility(View.GONE);

        mIsShowing = false;
    }

    private void OnInputEnd(String str)
    {
        if(mInputHistory.size() >= mMaxHistory)
        {
            mInputHistory.remove(mInputHistory.size() - 1);
        }
        mInputHistory.add(0, str);

        InputListener listener = (InputListener)mContext;

        listener.OnInputEnd(com.razxmobile.game.ui.brevomobile.BrevoMobileChat.apply(str));
    }
}

