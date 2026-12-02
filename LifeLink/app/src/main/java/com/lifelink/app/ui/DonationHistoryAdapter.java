package com.lifelink.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.lifelink.app.R;
import com.lifelink.app.model.DonationRecord;

public class DonationHistoryAdapter
        extends ListAdapter<DonationRecord, DonationHistoryAdapter.ViewHolder> {
    public DonationHistoryAdapter() {
        super(new DiffUtil.ItemCallback<DonationRecord>() {
            @Override
            public boolean areItemsTheSame(@NonNull DonationRecord oldItem,
                                           @NonNull DonationRecord newItem) {
                return oldItem.id.equals(newItem.id);
            }

            @Override
            public boolean areContentsTheSame(@NonNull DonationRecord oldItem,
                                              @NonNull DonationRecord newItem) {
                return oldItem.date == newItem.date
                        && oldItem.hospital.equals(newItem.hospital)
                        && oldItem.requestId.equals(newItem.requestId);
            }
        });
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_donation_record, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DonationRecord record = getItem(position);
        holder.hospital.setText(record.hospital.isEmpty()
                ? "Hospital not recorded" : record.hospital);
        holder.date.setText(record.date > 0
                ? Util.date(record.date) : "Donation date not recorded");
        holder.request.setText(record.requestId.isEmpty()
                ? "Verified donation" : "Request: " + record.requestId);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView hospital;
        final TextView date;
        final TextView request;

        ViewHolder(@NonNull View view) {
            super(view);
            hospital = view.findViewById(R.id.tvDonationHospital);
            date = view.findViewById(R.id.tvDonationDate);
            request = view.findViewById(R.id.tvDonationRequest);
        }
    }
}
