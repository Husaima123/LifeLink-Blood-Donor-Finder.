package com.lifelink.app.widgets;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.chip.Chip;
import com.lifelink.app.R;

public class CustomFilterChip extends Chip {
    public CustomFilterChip(@NonNull Context context) {
        this(context, null);
    }

    public CustomFilterChip(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.chipStyle);
    }

    public CustomFilterChip(@NonNull Context context, @Nullable AttributeSet attrs,
                            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setChipBackgroundColorResource(R.color.lifelink_light_grey);
        setTextColor(getResources().getColor(R.color.lifelink_text, context.getTheme()));
        setEnsureMinTouchTargetSize(true);
    }

    public void setFilterLabel(@NonNull CharSequence label) {
        setText(label);
        setContentDescription(label);
    }
}
