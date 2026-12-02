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

public class RequestAdapter extends ListAdapter<BloodRequest, RequestAdapter.VH> {

    public interface Listener {
        void onCall(BloodRequest r);
        void onFulfilled(BloodRequest r);
    }

    private final Listener listener;
    private final String myUid;

    public RequestAdapter(String myUid, Listener listener) {
        super(new DiffUtil.ItemCallback<BloodRequest>() {
            @Override
            public boolean areItemsTheSame(@NonNull BloodRequest a, @NonNull BloodRequest b) {
                return a.id.equals(b.id);
            }

            @Override
            public boolean areContentsTheSame(@NonNull BloodRequest a, @NonNull BloodRequest b) {
                return a.status.equals(b.status) && a.units == b.units
                        && a.hospital.equals(b.hospital) && a.createdAt == b.createdAt;
            }
        });
        this.myUid = myUid;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_request, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        BloodRequest r = getItem(position);
        h.tvGroup.setText(r.bloodGroup);
        h.tvHospital.setText(r.units + " unit(s) \u2022 " + r.hospital);
        h.tvMeta.setText(r.city + " \u2022 " + r.requesterName + " \u2022 " + Util.ago(r.createdAt));
        h.tvNote.setText(r.note);
        h.tvNote.setVisibility(r.note.isEmpty() ? View.GONE : View.VISIBLE);
        h.btnCall.setOnClickListener(v -> listener.onCall(r));
        boolean mine = r.requesterId.equals(myUid);
        h.btnClose.setVisibility(mine ? View.VISIBLE : View.GONE);
        h.btnClose.setOnClickListener(v -> listener.onFulfilled(r));
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvGroup, tvHospital, tvMeta, tvNote;
        final Button btnCall, btnClose;

        VH(@NonNull View v) {
            super(v);
            tvGroup = v.findViewById(R.id.tvGroup);
            tvHospital = v.findViewById(R.id.tvHospital);
            tvMeta = v.findViewById(R.id.tvMeta);
            tvNote = v.findViewById(R.id.tvNote);
            btnCall = v.findViewById(R.id.btnCall);
            btnClose = v.findViewById(R.id.btnClose);
        }
    }
}
