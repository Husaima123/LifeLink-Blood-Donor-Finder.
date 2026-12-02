package com.lifelink.app.widgets;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.R;

public class RequestStatusBadge extends TextView {
    public RequestStatusBadge(@NonNull Context context) {
        this(context, null);
    }

    public RequestStatusBadge(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, android.R.attr.textViewStyle);
    }

    public RequestStatusBadge(@NonNull Context context, @Nullable AttributeSet attrs,
                              int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setBackgroundResource(R.drawable.widget_badge_background);
        setStatus("Open");
    }

    public void setStatus(@NonNull String status) {
        String normalized = status.trim().toLowerCase(java.util.Locale.ROOT);
        int foreground;
        if ("open".equals(normalized)) {
            foreground = R.color.lifelink_warning;
        } else if ("fulfilled".equals(normalized)) {
            foreground = R.color.lifelink_success;
        } else if ("closed".equals(normalized)) {
            foreground = R.color.lifelink_text_secondary;
        } else {
            throw new IllegalArgumentException("Unsupported request status: " + status);
        }
        String display = normalized.substring(0, 1).toUpperCase(java.util.Locale.ROOT)
                + normalized.substring(1);
        setText(display);
        setTextColor(getResources().getColor(foreground, getContext().getTheme()));
        setBackgroundTintList(ColorStateList.valueOf(
                getResources().getColor(R.color.lifelink_light_grey, getContext().getTheme())));
        setContentDescription(getResources().getString(R.string.request_status_content_description,
                display));
    }
}
