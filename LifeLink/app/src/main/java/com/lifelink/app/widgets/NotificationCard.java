package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.card.MaterialCardView;
import com.lifelink.app.R;
import com.lifelink.app.databinding.WidgetNotificationCardBinding;

public class NotificationCard extends MaterialCardView {
    private final WidgetNotificationCardBinding binding;

    public NotificationCard(@NonNull Context context) {
        this(context, null);
    }

    public NotificationCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.materialCardViewStyle);
    }

    public NotificationCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetNotificationCardBinding.inflate(
                LayoutInflater.from(context), this, true);
        setRadius(getResources().getDimension(R.dimen.lifelink_corner_medium));
        setCardElevation(getResources().getDimension(R.dimen.lifelink_space_1));
    }

    public void setNotification(@NonNull CharSequence title, @NonNull CharSequence body,
                                @NonNull CharSequence time, boolean unread) {
        binding.tvNotificationTitle.setText(title);
        binding.tvNotificationBody.setText(body);
        binding.tvNotificationTime.setText(time);
        binding.viewUnreadIndicator.setVisibility(unread ? View.VISIBLE : View.GONE);
        binding.viewUnreadIndicator.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                getResources().getColor(R.color.lifelink_primary, getContext().getTheme())));
        setContentDescription(getResources().getString(
                R.string.notification_card_content_description, title, body, time, unread));
    }
}
