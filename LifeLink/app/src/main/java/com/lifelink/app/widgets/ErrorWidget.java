package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.databinding.WidgetErrorBinding;

public class ErrorWidget extends LinearLayout {
    private final WidgetErrorBinding binding;

    public ErrorWidget(@NonNull Context context) {
        this(context, null);
    }

    public ErrorWidget(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ErrorWidget(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                       int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetErrorBinding.inflate(LayoutInflater.from(context), this, true);
    }

    public void setErrorMessage(@NonNull CharSequence message) {
        binding.tvErrorMessage.setText(message);
        setContentDescription(getResources().getString(
                com.lifelink.app.R.string.something_went_wrong) + ". " + message);
    }

    public void setOnRetryListener(@Nullable OnClickListener listener) {
        binding.btnRetry.setOnClickListener(listener);
        binding.btnRetry.setVisibility(listener == null ? GONE : VISIBLE);
    }
}
