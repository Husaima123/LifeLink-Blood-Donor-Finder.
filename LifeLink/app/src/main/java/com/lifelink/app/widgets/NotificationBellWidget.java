package com.lifelink.app.widgets;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.databinding.ViewNotificationEntryBinding;

public class NotificationBellWidget extends FrameLayout {
    private final ViewNotificationEntryBinding binding;

    public NotificationBellWidget(@NonNull Context context) {
        this(context, null);
    }

    public NotificationBellWidget(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public NotificationBellWidget(@NonNull Context context, @Nullable AttributeSet attrs,
                                  int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = ViewNotificationEntryBinding.inflate(
                LayoutInflater.from(context), this, true);
    }

    public void setUnreadCount(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Unread count cannot be negative");
        }
        if (count == 0) {
            binding.tvNotificationBadge.setVisibility(View.GONE);
            binding.btnNotificationEntry.setContentDescription(
                    getResources().getString(com.lifelink.app.R.string.open_notifications));
            return;
        }
        binding.tvNotificationBadge.setText(count > 99 ? "99+" : String.valueOf(count));
        binding.tvNotificationBadge.setVisibility(View.VISIBLE);
        binding.btnNotificationEntry.setContentDescription(
                getResources().getQuantityString(
                        com.lifelink.app.R.plurals.unread_notifications, count, count));
    }

    public void setOnBellClickListener(OnClickListener listener) {
        binding.btnNotificationEntry.setOnClickListener(listener);
    }
}
