package com.lifelink.app.widgets;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.lifelink.app.R;

public class SecondaryButton extends MaterialButton {
    public SecondaryButton(@NonNull Context context) {
        this(context, null);
    }

    public SecondaryButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.materialButtonStyle);
    }

    public SecondaryButton(@NonNull Context context, @Nullable AttributeSet attrs,
                           int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setStrokeColor(getResources().getColorStateList(R.color.lifelink_primary, context.getTheme()));
        setTextColor(getResources().getColor(R.color.lifelink_primary, context.getTheme()));
        setBackgroundTintList(ColorStateList.valueOf(
                getResources().getColor(R.color.lifelink_white, context.getTheme())));
        setStrokeWidth((int) getResources().getDimension(R.dimen.lifelink_space_1) / 4);
        setCornerRadius((int) getResources().getDimension(R.dimen.lifelink_corner_small));
        setAllCaps(false);
        setMinHeight((int) getResources().getDimension(R.dimen.lifelink_touch_target));
    }
}
