package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.R;
import com.lifelink.app.databinding.WidgetDonationProgressBinding;

public class DonationProgressWidget extends LinearLayout {
    private final WidgetDonationProgressBinding binding;

    public DonationProgressWidget(@NonNull Context context) {
        this(context, null);
    }

    public DonationProgressWidget(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public DonationProgressWidget(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                                  int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetDonationProgressBinding.inflate(
                LayoutInflater.from(context), this, true);
    }

    public void setProgress(int completed, int target) {
        if (completed < 0 || target <= 0) {
            throw new IllegalArgumentException("Completed must be non-negative and target positive");
        }
        int progress = (int) Math.min(100L, (long) completed * 100L / target);
        binding.progressDonation.setProgress(progress);
        binding.tvProgressLabel.setText(getResources().getString(
                R.string.donation_progress_label, completed, target));
        setContentDescription(getResources().getString(
                R.string.donation_progress_description, completed, target, progress));
    }
}
