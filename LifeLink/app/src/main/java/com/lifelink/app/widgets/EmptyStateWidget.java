package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.databinding.WidgetEmptyStateBinding;

public class EmptyStateWidget extends LinearLayout {
    private final WidgetEmptyStateBinding binding;

    public EmptyStateWidget(@NonNull Context context) {
        this(context, null);
    }

    public EmptyStateWidget(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public EmptyStateWidget(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetEmptyStateBinding.inflate(LayoutInflater.from(context), this, true);
    }

    public void setState(@NonNull CharSequence title, @NonNull CharSequence message) {
        binding.tvEmptyTitle.setText(title);
        binding.tvEmptyMessage.setText(message);
        setContentDescription(title + ". " + message);
    }

    public void setIcon(@DrawableRes int drawable) {
        binding.ivEmptyState.setImageResource(drawable);
    }

    public void setAction(@NonNull CharSequence label, @Nullable OnClickListener listener) {
        binding.btnEmptyAction.setText(label);
        binding.btnEmptyAction.setOnClickListener(listener);
        binding.btnEmptyAction.setVisibility(listener == null ? View.GONE : View.VISIBLE);
    }
}
