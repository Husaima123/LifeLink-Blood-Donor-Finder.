package com.lifelink.app.widgets;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.R;
import com.lifelink.app.databinding.WidgetBloodGroupCardBinding;

public class BloodGroupCard extends com.google.android.material.card.MaterialCardView {
    private final WidgetBloodGroupCardBinding binding;

    public BloodGroupCard(@NonNull Context context) {
        this(context, null);
    }

    public BloodGroupCard(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.materialCardViewStyle);
    }

    public BloodGroupCard(@NonNull Context context, @Nullable AttributeSet attrs,
                          int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetBloodGroupCardBinding.inflate(
                LayoutInflater.from(context), this, true);
        setRadius(getResources().getDimension(R.dimen.lifelink_corner_medium));
        setCardElevation(getResources().getDimension(R.dimen.lifelink_space_1));
        if (attrs != null) {
            android.content.res.TypedArray values = context.obtainStyledAttributes(
                    attrs, R.styleable.LifeLinkWidget, defStyleAttr, 0);
            String group = values.getString(R.styleable.LifeLinkWidget_widgetValue);
            if (group != null) setBloodGroup(group);
            values.recycle();
        }
    }

    public void setBloodGroup(@NonNull String bloodGroup) {
        binding.tvBloodGroup.setText(bloodGroup);
        binding.tvBloodGroup.setContentDescription(
                getResources().getString(R.string.blood_group_content_description, bloodGroup));
        setContentDescription(binding.tvBloodGroup.getContentDescription());
    }

    public void setCaption(@NonNull CharSequence caption) {
        binding.tvBloodGroupCaption.setText(caption);
    }
}
