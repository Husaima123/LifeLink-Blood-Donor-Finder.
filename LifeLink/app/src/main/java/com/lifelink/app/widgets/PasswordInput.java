package com.lifelink.app.widgets;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class PasswordInput extends CustomTextInput {
    public PasswordInput(@NonNull Context context) {
        this(context, null);
    }

    public PasswordInput(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.textInputStyle);
    }

    public PasswordInput(@NonNull Context context, @Nullable AttributeSet attrs,
                         int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setEndIconMode(END_ICON_PASSWORD_TOGGLE);
    }
}
