package com.lifelink.app.widgets;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.R;

public class UrgencyBadge extends TextView {
    public UrgencyBadge(@NonNull Context context) {
        this(context, null);
    }

    public UrgencyBadge(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, android.R.attr.textViewStyle);
    }

    public UrgencyBadge(@NonNull Context context, @Nullable AttributeSet attrs,
                        int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setBackgroundResource(R.drawable.widget_badge_background);
        setUrgency("Normal");
    }

    public void setUrgency(@NonNull String urgency) {
        String normalized = urgency.trim().toLowerCase(java.util.Locale.ROOT);
        int color;
        if ("normal".equals(normalized)) {
            color = R.color.lifelink_success;
        } else if ("urgent".equals(normalized)) {
            color = R.color.lifelink_warning;
        } else if ("emergency".equals(normalized)) {
            color = R.color.lifelink_dark_red;
        } else {
            throw new IllegalArgumentException("Unsupported urgency: " + urgency);
        }
        setText(urgency.toUpperCase(java.util.Locale.ROOT));
        setTextColor(getResources().getColor(color, getContext().getTheme()));
        setBackgroundTintList(ColorStateList.valueOf(
                getResources().getColor(R.color.lifelink_light_grey, getContext().getTheme())));
        setContentDescription(getResources().getString(R.string.urgency_content_description, urgency));
    }
}
