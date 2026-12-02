package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.databinding.WidgetHospitalCardBinding;
import com.google.android.material.card.MaterialCardView;

public class HospitalCard extends MaterialCardView {
    private final WidgetHospitalCardBinding binding;

    public HospitalCard(@NonNull Context context) {
        this(context, null);
    }

    public HospitalCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.materialCardViewStyle);
    }

    public HospitalCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                        int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetHospitalCardBinding.inflate(LayoutInflater.from(context), this, true);
        setRadius(getResources().getDimension(com.lifelink.app.R.dimen.lifelink_corner_medium));
        setCardElevation(getResources().getDimension(com.lifelink.app.R.dimen.lifelink_space_1));
    }

    public void setHospital(@NonNull CharSequence name, @NonNull CharSequence address,
                            @Nullable CharSequence phone) {
        binding.tvHospitalName.setText(name);
        binding.tvHospitalAddress.setText(address);
        binding.tvHospitalPhone.setText(phone == null || phone.length() == 0 ? "" : phone);
        setContentDescription(name + ", " + address);
    }
}
