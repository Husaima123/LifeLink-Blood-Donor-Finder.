package com.lifelink.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.lifelink.app.R;
import com.lifelink.app.model.BloodRequest;

import java.util.HashSet;
import java.util.Set;

public class DonorRequestAdapter extends ListAdapter<BloodRequest, DonorRequestAdapter.ViewHolder> {
    public interface Listener {
        void onCanDonate(BloodRequest request);
    }

    private final Listener listener;
    private final Set<String> respondedRequestIds = new HashSet<>();
    private boolean donorAvailable;

    public DonorRequestAdapter(Listener listener) {
        super(new DiffUtil.ItemCallback<BloodRequest>() {
            @Override
            public boolean areItemsTheSame(@NonNull BloodRequest oldItem,
                                           @NonNull BloodRequest newItem) {
                return oldItem.id.equals(newItem.id);
            }

            @Override
            public boolean areContentsTheSame(@NonNull BloodRequest oldItem,
                                              @NonNull BloodRequest newItem) {
                return oldItem.requesterName.equals(newItem.requesterName)
                        && oldItem.bloodGroup.equals(newItem.bloodGroup)
                        && oldItem.units == newItem.units
                        && oldItem.hospital.equals(newItem.hospital)
                        && oldItem.city.equals(newItem.city)
                        && oldItem.status.equals(newItem.status)
                        && oldItem.urgency.equals(newItem.urgency)
                        && oldItem.createdAt == newItem.createdAt;
            }
        });
        this.listener = listener;
    }

    public void setDonorAvailable(boolean available) {
        donorAvailable = available;
        notifyDataSetChanged();
    }

    public void setRespondedRequestIds(Set<String> requestIds) {
        respondedRequestIds.clear();
        if (requestIds != null) respondedRequestIds.addAll(requestIds);
        notifyDataSetChanged();
    }

    public void markResponded(String requestId) {
        respondedRequestIds.add(requestId);
        for (int i = 0; i < getCurrentList().size(); i++) {
            if (getItem(i).id.equals(requestId)) {
                notifyItemChanged(i);
                break;
            }
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_donor_request, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BloodRequest request = getItem(position);
        holder.bloodGroup.setText(request.bloodGroup);
        holder.patient.setText(request.requesterName);
        holder.hospital.setText(request.hospital);
        holder.unitsDistrict.setText(request.units + " unit(s)  \u2022  District: " + request.city);
        String urgency = request.displayUrgency();
        holder.urgency.setText(urgency.toUpperCase(java.util.Locale.ROOT));
        holder.urgency.setTextColor("Normal".equalsIgnoreCase(urgency)
                ? 0xFF555555 : 0xFFC62828);
        holder.status.setText("Status: " + request.status);
        holder.date.setText("Requested " + Util.ago(request.createdAt)
                + "  \u2022  " + Util.date(request.createdAt));

        boolean alreadyResponded = respondedRequestIds.contains(request.id);
        holder.respond.setEnabled(donorAvailable && !alreadyResponded);
        holder.respond.setText(alreadyResponded ? "Response sent"
                : donorAvailable ? "I Can Donate" : "Set availability to respond");
        holder.respond.setOnClickListener(v -> listener.onCanDonate(request));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView bloodGroup;
        final TextView patient;
        final TextView hospital;
        final TextView unitsDistrict;
        final TextView urgency;
        final TextView status;
        final TextView date;
        final Button respond;

        ViewHolder(@NonNull View view) {
            super(view);
            bloodGroup = view.findViewById(R.id.tvRequestBloodGroup);
            patient = view.findViewById(R.id.tvRequestPatient);
            hospital = view.findViewById(R.id.tvRequestHospital);
            unitsDistrict = view.findViewById(R.id.tvRequestUnitsDistrict);
            urgency = view.findViewById(R.id.tvRequestUrgency);
            status = view.findViewById(R.id.tvRequestStatus);
            date = view.findViewById(R.id.tvRequestDate);
            respond = view.findViewById(R.id.btnICanDonate);
        }
    }
}
