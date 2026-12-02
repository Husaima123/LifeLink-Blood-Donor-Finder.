package com.lifelink.app.widgets;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.lifelink.app.R;

public class AvailabilitySwitch extends SwitchMaterial {
    public AvailabilitySwitch(@NonNull Context context) {
        this(context, null);
    }

    public AvailabilitySwitch(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.switchStyle);
    }

    public AvailabilitySwitch(@NonNull Context context, @Nullable AttributeSet attrs,
                              int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setTextOn(getResources().getString(R.string.available_to_donate));
        setTextOff(getResources().getString(R.string.not_available_to_donate));
    }

    public void setAvailable(boolean available) {
        setChecked(available);
    }

    public boolean isAvailable() {
        return isChecked();
    }
}
