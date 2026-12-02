package com.lifelink.app.widgets;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.lifelink.app.R;
import com.lifelink.app.databinding.WidgetAdminSidebarBinding;

public class AdminSidebar extends LinearLayout {
    public interface OnSectionSelectedListener {
        void onSectionSelected(int sectionId);
    }

    private final WidgetAdminSidebarBinding binding;
    private OnSectionSelectedListener sectionListener;
    private OnClickListener logoutListener;

    public AdminSidebar(@NonNull Context context) {
        this(context, null);
    }

    public AdminSidebar(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AdminSidebar(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                        int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetAdminSidebarBinding.inflate(LayoutInflater.from(context), this, true);
        bindSection(binding.btnAdminOverview, R.id.btnAdminOverview);
        bindSection(binding.btnAdminDonors, R.id.btnAdminDonors);
        bindSection(binding.btnAdminRequests, R.id.btnAdminRequests);
        bindSection(binding.btnAdminHospitals, R.id.btnAdminHospitals);
        bindSection(binding.btnAdminReports, R.id.btnAdminReports);
        bindSection(binding.btnAdminSettings, R.id.btnAdminSettings);
        binding.btnAdminLogout.setOnClickListener(view -> {
            if (logoutListener != null) logoutListener.onClick(view);
        });
    }

    public void setOnSectionSelectedListener(@Nullable OnSectionSelectedListener listener) {
        sectionListener = listener;
    }

    public void setOnLogoutListener(@Nullable OnClickListener listener) {
        logoutListener = listener;
    }

    public void setSelectedSection(int sectionId) {
        MaterialButton[] buttons = {
                binding.btnAdminOverview, binding.btnAdminDonors, binding.btnAdminRequests,
                binding.btnAdminHospitals, binding.btnAdminReports, binding.btnAdminSettings
        };
        boolean found = false;
        for (MaterialButton button : buttons) {
            found = found || button.getId() == sectionId;
        }
        if (!found) {
            throw new IllegalArgumentException("Unknown admin section id: " + sectionId);
        }
        for (MaterialButton button : buttons) {
            boolean selected = button.getId() == sectionId;
            button.setSelected(selected);
            button.setTextColor(getResources().getColor(
                    selected ? R.color.lifelink_primary : R.color.lifelink_text,
                    getContext().getTheme()));
            button.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(
                    selected ? R.color.lifelink_light_grey : R.color.lifelink_white,
                    getContext().getTheme())));
        }
    }

    private void bindSection(MaterialButton button, int id) {
        button.setOnClickListener(view -> {
            setSelectedSection(id);
            if (sectionListener != null) sectionListener.onSectionSelected(id);
        });
    }
}
