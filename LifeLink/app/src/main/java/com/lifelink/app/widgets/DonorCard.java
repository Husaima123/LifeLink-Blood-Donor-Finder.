package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.R;
import com.lifelink.app.databinding.ItemDonorBinding;
import com.lifelink.app.model.Donor;

import java.text.DateFormat;
import java.util.Date;

public class DonorCard extends FrameLayout {
    private final ItemDonorBinding binding;
    private Donor donor;
    private OnDonorActionListener callListener;
    private OnDonorActionListener messageListener;

    public interface OnDonorActionListener {
        void onAction(@NonNull Donor donor);
    }

    public DonorCard(@NonNull Context context) {
        this(context, null);
    }

    public DonorCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public DonorCard(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                     int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = ItemDonorBinding.inflate(LayoutInflater.from(context), this, true);
        binding.btnCall.setOnClickListener(view -> dispatch(callListener));
        binding.btnMessage.setOnClickListener(view -> dispatch(messageListener));
        binding.btnSave.setVisibility(View.GONE);
    }

    public void setDonor(@NonNull Donor donor) {
        this.donor = donor;
        binding.tvName.setText(donor.name);
        binding.tvGroup.setText(donor.bloodGroup);
        binding.tvGroup.setContentDescription(getResources().getString(
                R.string.blood_group_content_description, donor.bloodGroup));
        binding.tvCity.setText(donor.city);
        binding.tvAvailability.setText(donor.available
                ? R.string.available_to_donate : R.string.not_available_to_donate);
        binding.tvAvailability.setTextColor(getResources().getColor(
                donor.available ? R.color.lifelink_success : R.color.lifelink_text_secondary,
                getContext().getTheme()));
        binding.tvLast.setText(donor.lastDonation > 0
                ? getResources().getString(R.string.last_donation_date,
                DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(donor.lastDonation)))
                : getResources().getString(R.string.last_donation_not_recorded));
        binding.tvContactPrivacy.setVisibility(donor.showPhone ? View.GONE : View.VISIBLE);
        binding.btnCall.setVisibility(donor.showPhone ? View.VISIBLE : View.GONE);
        binding.btnMessage.setVisibility(donor.showPhone ? View.VISIBLE : View.GONE);
        setContentDescription(getResources().getString(
                R.string.donor_card_content_description, donor.name, donor.bloodGroup, donor.city));
    }

    public void setOnCallListener(@Nullable OnDonorActionListener listener) {
        callListener = listener;
    }

    public void setOnMessageListener(@Nullable OnDonorActionListener listener) {
        messageListener = listener;
    }

    private void dispatch(@Nullable OnDonorActionListener listener) {
        if (donor != null && donor.showPhone && listener != null) {
            listener.onAction(donor);
        }
    }
}
