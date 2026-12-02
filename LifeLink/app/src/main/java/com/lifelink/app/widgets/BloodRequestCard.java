package com.lifelink.app.widgets;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.R;
import com.lifelink.app.databinding.ItemDonorRequestBinding;
import com.lifelink.app.model.BloodRequest;

public class BloodRequestCard extends FrameLayout {
    private final ItemDonorRequestBinding binding;
    private BloodRequest request;
    private OnDonateListener donateListener;

    public interface OnDonateListener {
        void onDonate(@NonNull BloodRequest request);
    }

    public BloodRequestCard(@NonNull Context context) {
        this(context, null);
    }

    public BloodRequestCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BloodRequestCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = ItemDonorRequestBinding.inflate(LayoutInflater.from(context), this, true);
        binding.btnICanDonate.setOnClickListener(view -> {
            if (request != null && donateListener != null && isOpen(request.status)) {
                donateListener.onDonate(request);
            }
        });
    }

    public void setRequest(@NonNull BloodRequest request) {
        this.request = request;
        binding.tvRequestBloodGroup.setText(request.bloodGroup);
        binding.tvRequestPatient.setText(request.requesterName);
        binding.tvRequestHospital.setText(request.hospital);
        binding.tvRequestUnitsDistrict.setText(getResources().getString(
                R.string.request_units_district, request.units, request.city));
        binding.tvRequestUrgency.setText(request.displayUrgency().toUpperCase(java.util.Locale.ROOT));
        binding.tvRequestStatus.setText(getResources().getString(
                R.string.request_status_prefix, request.status));
        binding.tvRequestDate.setText(request.createdAt > 0
                ? getResources().getString(R.string.request_date,
                DateFormatters.mediumDate(request.createdAt)) : "");
        boolean open = isOpen(request.status);
        binding.btnICanDonate.setEnabled(open);
        binding.btnICanDonate.setText(open ? R.string.i_can_donate : R.string.request_closed);
        setContentDescription(getResources().getString(
                R.string.blood_request_content_description,
                request.bloodGroup, request.units, request.city));
    }

    public void setOnDonateListener(@Nullable OnDonateListener listener) {
        donateListener = listener;
    }

    private static boolean isOpen(String status) {
        return "open".equalsIgnoreCase(TextUtils.isEmpty(status) ? "" : status.trim());
    }
}
