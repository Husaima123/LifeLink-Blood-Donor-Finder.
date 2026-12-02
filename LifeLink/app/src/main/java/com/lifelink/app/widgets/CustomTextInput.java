package com.lifelink.app.widgets;

import android.content.Context;
import android.text.Editable;
import android.util.AttributeSet;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.lifelink.app.R;

public class CustomTextInput extends TextInputLayout {
    public CustomTextInput(@NonNull Context context) {
        this(context, null);
    }

    public CustomTextInput(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.textInputStyle);
    }

    public CustomTextInput(@NonNull Context context, @Nullable AttributeSet attrs,
                           int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setBoxBackgroundMode(BOX_BACKGROUND_OUTLINE);
        setBoxCornerRadii(
                getResources().getDimension(R.dimen.lifelink_corner_small),
                getResources().getDimension(R.dimen.lifelink_corner_small),
                getResources().getDimension(R.dimen.lifelink_corner_small),
                getResources().getDimension(R.dimen.lifelink_corner_small));
    }

    public void setLabel(@NonNull CharSequence label) {
        setHint(label);
    }

    public void setInputText(@NonNull CharSequence text) {
        EditText editText = getEditText();
        if (editText == null) {
            throw new IllegalStateException("Add a TextInputEditText to CustomTextInput");
        }
        editText.setText(text);
    }

    @NonNull
    public String getInputText() {
        Editable text = getEditText() == null ? null : getEditText().getText();
        return text == null ? "" : text.toString();
    }

    @NonNull
    public TextInputEditText requireInputView() {
        if (!(getEditText() instanceof TextInputEditText)) {
            throw new IllegalStateException("CustomTextInput requires a TextInputEditText child");
        }
        return (TextInputEditText) getEditText();
    }
}
