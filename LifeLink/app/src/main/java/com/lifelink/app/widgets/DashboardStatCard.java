package com.lifelink.app.widgets;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.card.MaterialCardView;
import com.lifelink.app.R;
import com.lifelink.app.databinding.WidgetDashboardStatCardBinding;

public class DashboardStatCard extends MaterialCardView {
    private final WidgetDashboardStatCardBinding binding;

    public DashboardStatCard(@NonNull Context context) {
        this(context, null);
    }

    public DashboardStatCard(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.materialCardViewStyle);
    }

    public DashboardStatCard(@NonNull Context context, @Nullable AttributeSet attrs,
                            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetDashboardStatCardBinding.inflate(
                LayoutInflater.from(context), this, true);
        setRadius(getResources().getDimension(R.dimen.lifelink_corner_medium));
        setCardElevation(getResources().getDimension(R.dimen.lifelink_space_1));
        if (attrs != null) {
            TypedArray values = context.obtainStyledAttributes(
                    attrs, R.styleable.LifeLinkWidget, defStyleAttr, 0);
            CharSequence title = values.getText(R.styleable.LifeLinkWidget_widgetTitle);
            CharSequence value = values.getText(R.styleable.LifeLinkWidget_widgetValue);
            int icon = values.getResourceId(R.styleable.LifeLinkWidget_widgetIcon, 0);
            CharSequence description = values.getText(
                    R.styleable.LifeLinkWidget_widgetContentDescription);
            if (title != null) binding.tvStatTitle.setText(title);
            if (value != null) binding.tvStatValue.setText(value);
            if (icon != 0) binding.ivStatIcon.setImageResource(icon);
            if (description != null) binding.ivStatIcon.setContentDescription(description);
            updateContentDescription();
            values.recycle();
        }
    }

    public void setStat(@NonNull CharSequence title, @NonNull CharSequence value,
                        @DrawableRes int icon, @NonNull CharSequence contentDescription) {
        binding.tvStatTitle.setText(title);
        binding.tvStatValue.setText(value);
        binding.ivStatIcon.setImageResource(icon);
        binding.ivStatIcon.setContentDescription(contentDescription);
        updateContentDescription();
    }

    public void setTitle(@NonNull CharSequence title) {
        binding.tvStatTitle.setText(title);
        updateContentDescription();
    }

    public void setValue(@NonNull CharSequence value) {
        binding.tvStatValue.setText(value);
        updateContentDescription();
    }

    private void updateContentDescription() {
        CharSequence title = binding.tvStatTitle.getText();
        CharSequence value = binding.tvStatValue.getText();
        if (title.length() > 0 && value.length() > 0) {
            setContentDescription(getResources().getString(
                    R.string.dashboard_stat_content_description, title, value));
        }
    }
}
