package com.lifelink.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.lifelink.app.R;
import com.lifelink.app.model.BloodRequest;

public class MyRequestsAdapter extends ListAdapter<BloodRequest, MyRequestsAdapter.ViewHolder> {
    public interface Listener {
        void onViewResponses(BloodRequest request);
        void onMarkFulfilled(BloodRequest request);
        void onClose(BloodRequest request);
    }

    private final Listener listener;

    public MyRequestsAdapter(Listener listener) {
        super(new DiffUtil.ItemCallback<BloodRequest>() {
            @Override
            public boolean areItemsTheSame(@NonNull BloodRequest oldRequest,
                                           @NonNull BloodRequest newRequest) {
                return oldRequest.id.equals(newRequest.id);
            }

            @Override
            public boolean areContentsTheSame(@NonNull BloodRequest oldRequest,
                                              @NonNull BloodRequest newRequest) {
                return oldRequest.status.equals(newRequest.status)
                        && oldRequest.requesterName.equals(newRequest.requesterName)
                        && oldRequest.bloodGroup.equals(newRequest.bloodGroup)
                        && oldRequest.hospital.equals(newRequest.hospital)
                        && oldRequest.city.equals(newRequest.city)
                        && oldRequest.units == newRequest.units
                        && oldRequest.urgency.equals(newRequest.urgency)
                        && oldRequest.note.equals(newRequest.note);
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_my_request, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BloodRequest request = getItem(position);
        String status = ("cancelled".equals(request.status) || "closed".equals(request.status))
                ? "Closed"
                : "fulfilled".equals(request.status) ? "Fulfilled" : "Open";
        holder.group.setText(request.bloodGroup);
        holder.patient.setText(request.requesterName);
        holder.hospital.setText(request.hospital);
        holder.details.setText(request.units + " unit(s)  \u2022  District: " + request.city);
        String urgency = request.displayUrgency();
        holder.urgencyStatus.setText(urgency.toUpperCase(java.util.Locale.ROOT)
                + "  \u2022  " + status);
        holder.urgencyStatus.setTextColor("Emergency".equalsIgnoreCase(urgency)
                ? 0xFFC62828 : 0xFF555555);
        holder.date.setText("Requested " + Util.ago(request.createdAt)
                + "  \u2022  " + Util.date(request.createdAt));
        holder.note.setText(request.note);
        holder.note.setVisibility(request.note.isEmpty() ? View.GONE : View.VISIBLE);
        holder.openActions.setVisibility("open".equals(request.status) ? View.VISIBLE : View.GONE);
        holder.responses.setOnClickListener(v -> listener.onViewResponses(request));
        holder.fulfilled.setOnClickListener(v -> listener.onMarkFulfilled(request));
        holder.close.setOnClickListener(v -> listener.onClose(request));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView group, patient, hospital, details, urgencyStatus, date, note;
        final Button responses, fulfilled, close;
        final LinearLayout openActions;

        ViewHolder(@NonNull View view) {
            super(view);
            group = view.findViewById(R.id.tvMyRequestGroup);
            patient = view.findViewById(R.id.tvMyRequestPatient);
            hospital = view.findViewById(R.id.tvMyRequestHospital);
            details = view.findViewById(R.id.tvMyRequestDetails);
            urgencyStatus = view.findViewById(R.id.tvMyRequestUrgencyStatus);
            date = view.findViewById(R.id.tvMyRequestDate);
            note = view.findViewById(R.id.tvMyRequestNote);
            responses = view.findViewById(R.id.btnViewResponses);
            fulfilled = view.findViewById(R.id.btnMarkFulfilled);
            close = view.findViewById(R.id.btnCloseRequest);
            openActions = view.findViewById(R.id.openRequestActions);
        }
    }
}
