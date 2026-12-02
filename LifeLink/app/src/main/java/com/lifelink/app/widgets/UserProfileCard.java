package com.lifelink.app.widgets;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.card.MaterialCardView;
import com.lifelink.app.databinding.WidgetUserProfileCardBinding;

public class UserProfileCard extends MaterialCardView {
    private final WidgetUserProfileCardBinding binding;

    public UserProfileCard(@NonNull Context context) {
        this(context, null);
    }

    public UserProfileCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.materialCardViewStyle);
    }

    public UserProfileCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                           int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetUserProfileCardBinding.inflate(
                LayoutInflater.from(context), this, true);
        setRadius(getResources().getDimension(com.lifelink.app.R.dimen.lifelink_corner_medium));
        setCardElevation(getResources().getDimension(com.lifelink.app.R.dimen.lifelink_space_1));
    }

    public void setProfile(@NonNull CharSequence name, @NonNull CharSequence subtitle) {
        binding.tvProfileName.setText(name);
        binding.tvProfileSubtitle.setText(subtitle);
        String initial = TextUtils.isEmpty(name) ? "" : name.subSequence(0, 1).toString();
        binding.tvProfileInitial.setText(initial.toUpperCase(java.util.Locale.ROOT));
        setContentDescription(name + ", " + subtitle);
    }
}
