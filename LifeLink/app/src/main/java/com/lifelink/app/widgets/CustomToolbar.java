package com.lifelink.app.widgets;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import com.google.android.material.appbar.MaterialToolbar;
import com.lifelink.app.R;

public class CustomToolbar extends MaterialToolbar {
    public CustomToolbar(Context context) {
        this(context, null);
    }

    public CustomToolbar(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CustomToolbar(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        if (attrs != null) {
            TypedArray values = context.obtainStyledAttributes(
                    attrs, R.styleable.LifeLinkWidget, defStyleAttr, 0);
            CharSequence customTitle = values.getText(R.styleable.LifeLinkWidget_widgetTitle);
            CharSequence customDescription = values.getText(
                    R.styleable.LifeLinkWidget_widgetContentDescription);
            if (customTitle != null) {
                setTitle(customTitle);
            }
            if (customDescription != null) {
                setContentDescription(customDescription);
            }
            values.recycle();
        }
        setTitleTextColor(getCurrentTextColor());
        if (getContentDescription() == null) {
            CharSequence description = getTitle();
            setContentDescription(description == null
                    ? context.getString(R.string.app_name) : description);
        }
    }

    private int getCurrentTextColor() {
        return getResources().getColor(R.color.lifelink_text, getContext().getTheme());
    }
}
