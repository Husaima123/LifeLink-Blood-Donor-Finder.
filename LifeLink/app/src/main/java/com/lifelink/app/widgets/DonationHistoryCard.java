package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.R;
import com.lifelink.app.databinding.ItemDonationRecordBinding;
import com.lifelink.app.model.DonationRecord;

public class DonationHistoryCard extends FrameLayout {
    private final ItemDonationRecordBinding binding;

    public DonationHistoryCard(@NonNull Context context) {
        this(context, null);
    }

    public DonationHistoryCard(@NonNull Context context,
                              @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public DonationHistoryCard(@NonNull Context context,
                               @Nullable android.util.AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = ItemDonationRecordBinding.inflate(LayoutInflater.from(context), this, true);
    }

    public void setDonation(@NonNull DonationRecord record) {
        binding.tvDonationHospital.setText(record.hospital.isEmpty()
                ? getResources().getString(R.string.hospital_not_recorded) : record.hospital);
        binding.tvDonationDate.setText(record.date > 0
                ? DateFormatters.mediumDate(record.date)
                : getResources().getString(R.string.donation_date_not_recorded));
        binding.tvDonationRequest.setText(record.requestId.isEmpty()
                ? getResources().getString(R.string.verified_donation)
                : getResources().getString(R.string.request_id_label, record.requestId));
        setContentDescription(getResources().getString(
                R.string.donation_card_content_description,
                record.hospital, binding.tvDonationDate.getText()));
    }
}
