package com.lifelink.app.widgets;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.lifelink.app.R;

public class PrimaryButton extends MaterialButton {
    public PrimaryButton(@NonNull Context context) {
        this(context, null);
    }

    public PrimaryButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.materialButtonStyle);
    }

    public PrimaryButton(@NonNull Context context, @Nullable AttributeSet attrs,
                         int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setBackgroundTintList(getResources().getColorStateList(
                R.color.lifelink_button_background, context.getTheme()));
        setTextColor(getResources().getColorStateList(
                R.color.lifelink_button_foreground, context.getTheme()));
        setCornerRadius((int) getResources().getDimension(R.dimen.lifelink_corner_small));
        setAllCaps(false);
        setMinHeight((int) getResources().getDimension(R.dimen.lifelink_touch_target));
    }
}
