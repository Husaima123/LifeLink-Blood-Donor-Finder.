package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.databinding.WidgetBloodGroupDistributionChartBinding;
import com.lifelink.app.databinding.WidgetBloodGroupDistributionRowBinding;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BloodGroupDistributionChart extends LinearLayout {
    private static final List<String> BLOOD_GROUPS = Collections.unmodifiableList(
            Arrays.asList("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"));
    private final WidgetBloodGroupDistributionChartBinding binding;

    public BloodGroupDistributionChart(@NonNull Context context) {
        this(context, null);
    }

    public BloodGroupDistributionChart(@NonNull Context context,
                                       @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BloodGroupDistributionChart(@NonNull Context context,
                                       @Nullable android.util.AttributeSet attrs,
                                       int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetBloodGroupDistributionChartBinding.inflate(
                LayoutInflater.from(context), this, true);
    }

    public void setDistribution(@NonNull Map<String, Integer> distribution) {
        Map<String, Integer> values = new LinkedHashMap<>();
        int maximum = 0;
        for (String bloodGroup : distribution.keySet()) {
            if (!BLOOD_GROUPS.contains(bloodGroup)) {
                throw new IllegalArgumentException("Unsupported blood group: " + bloodGroup);
            }
        }
        for (String bloodGroup : BLOOD_GROUPS) {
            Integer count = distribution.get(bloodGroup);
            if (distribution.containsKey(bloodGroup) && count == null) {
                throw new IllegalArgumentException("Count cannot be null for " + bloodGroup);
            }
            int value = count == null ? 0 : count;
            if (value < 0) throw new IllegalArgumentException("Counts cannot be negative");
            values.put(bloodGroup, value);
            maximum = Math.max(maximum, value);
        }
        binding.layoutDistributionRows.removeAllViews();
        int scale = Math.max(maximum, 1);
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            WidgetBloodGroupDistributionRowBinding row = WidgetBloodGroupDistributionRowBinding
                    .inflate(LayoutInflater.from(getContext()), binding.layoutDistributionRows, false);
            row.tvDistributionGroup.setText(entry.getKey());
            row.tvDistributionCount.setText(String.valueOf(entry.getValue()));
            row.progressDistribution.setProgress((int) ((long) entry.getValue() * 100L / scale));
            row.getRoot().setContentDescription(getResources().getString(
                    com.lifelink.app.R.string.distribution_row_description,
                    entry.getKey(), entry.getValue()));
            binding.layoutDistributionRows.addView(row.getRoot());
        }
        setContentDescription(getResources().getString(
                com.lifelink.app.R.string.blood_group_distribution));
    }
}
