package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.databinding.WidgetLoadingBinding;

public class LoadingWidget extends LinearLayout {
    private final WidgetLoadingBinding binding;

    public LoadingWidget(@NonNull Context context) {
        this(context, null);
    }

    public LoadingWidget(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public LoadingWidget(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                         int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetLoadingBinding.inflate(LayoutInflater.from(context), this, true);
    }

    public void setMessage(@NonNull CharSequence message) {
        binding.tvLoadingMessage.setText(message);
        setContentDescription(message);
    }

    public void setIndeterminate(boolean indeterminate) {
        binding.progressLoading.setIndeterminate(indeterminate);
    }
}
