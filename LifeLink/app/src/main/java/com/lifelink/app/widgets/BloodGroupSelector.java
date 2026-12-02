package com.lifelink.app.widgets;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.lifelink.app.R;
import com.lifelink.app.databinding.WidgetBloodGroupSelectorBinding;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class BloodGroupSelector extends android.widget.LinearLayout {
    private static final List<String> BLOOD_GROUPS = Collections.unmodifiableList(
            Arrays.asList("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"));
    private final WidgetBloodGroupSelectorBinding binding;
    private OnBloodGroupSelectedListener listener;

    public interface OnBloodGroupSelectedListener {
        void onBloodGroupSelected(@NonNull String bloodGroup);
    }

    public BloodGroupSelector(@NonNull Context context) {
        this(context, null);
    }

    public BloodGroupSelector(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BloodGroupSelector(@NonNull Context context, @Nullable AttributeSet attrs,
                              int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetBloodGroupSelectorBinding.inflate(
                LayoutInflater.from(context), this, true);
        createBloodGroupChips(context);
        binding.chipBloodGroups.setOnCheckedStateChangeListener(
                (group, checkedIds) -> notifySelection(group, checkedIds));
    }

    public void setSelectedBloodGroup(@NonNull String bloodGroup) {
        if (!BLOOD_GROUPS.contains(bloodGroup)) {
            throw new IllegalArgumentException("Unsupported blood group: " + bloodGroup);
        }
        for (int i = 0; i < binding.chipBloodGroups.getChildCount(); i++) {
            Chip chip = (Chip) binding.chipBloodGroups.getChildAt(i);
            if (bloodGroup.contentEquals(chip.getText())) {
                chip.setChecked(true);
                return;
            }
        }
    }

    public void clearSelection() {
        binding.chipBloodGroups.clearCheck();
    }

    @Nullable
    public String getSelectedBloodGroup() {
        int id = binding.chipBloodGroups.getCheckedChipId();
        Chip selected = binding.chipBloodGroups.findViewById(id);
        return selected == null ? null : selected.getText().toString();
    }

    public void setOnBloodGroupSelectedListener(@Nullable OnBloodGroupSelectedListener listener) {
        this.listener = listener;
    }

    private void createBloodGroupChips(Context context) {
        for (String bloodGroup : BLOOD_GROUPS) {
            Chip chip = new Chip(context);
            chip.setId(generateViewId());
            chip.setText(bloodGroup);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setEnsureMinTouchTargetSize(true);
            chip.setChipBackgroundColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{getResources().getColor(R.color.lifelink_primary, context.getTheme()),
                            getResources().getColor(R.color.lifelink_light_grey, context.getTheme())}));
            chip.setTextColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{getResources().getColor(R.color.lifelink_white, context.getTheme()),
                            getResources().getColor(R.color.lifelink_text, context.getTheme())}));
            binding.chipBloodGroups.addView(chip);
        }
    }

    private void notifySelection(ChipGroup group, List<Integer> checkedIds) {
        if (listener == null || checkedIds.isEmpty()) return;
        Chip selected = group.findViewById(checkedIds.get(0));
        if (selected != null) listener.onBloodGroupSelected(selected.getText().toString());
    }
}
