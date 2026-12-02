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
import com.lifelink.app.model.Donor;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class DonorAdapter extends ListAdapter<Donor, DonorAdapter.VH> {

    public interface OnContact { void onContact(Donor donor); }

    private final OnContact callListener;
    private final OnContact messageListener;
    private final OnContact saveListener;
    private final boolean respectContactPrivacy;
    private Set<String> savedDonorIds = Collections.emptySet();
    private boolean savedListMode;

    public DonorAdapter(OnContact listener) {
        this(listener, null, null);
    }

    public DonorAdapter(OnContact callListener, OnContact messageListener,
                        OnContact saveListener) {
        super(new DiffUtil.ItemCallback<Donor>() {
            @Override
            public boolean areItemsTheSame(@NonNull Donor a, @NonNull Donor b) {
                return a.id.equals(b.id);
            }

            @Override
            public boolean areContentsTheSame(@NonNull Donor a, @NonNull Donor b) {
                return a.name.equals(b.name) && a.bloodGroup.equals(b.bloodGroup)
                        && a.city.equals(b.city) && a.lastDonation == b.lastDonation
                        && a.available == b.available && a.updatedAt == b.updatedAt;
            }
        });
        this.callListener = callListener;
        this.messageListener = messageListener;
        this.saveListener = saveListener;
        this.respectContactPrivacy = messageListener != null;
    }

    public void setSavedDonorIds(Set<String> ids) {
        savedDonorIds = ids == null ? Collections.emptySet() : new HashSet<>(ids);
        notifyDataSetChanged();
    }

    public void setSavedListMode(boolean savedListMode) {
        this.savedListMode = savedListMode;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_donor, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Donor d = getItem(position);
        h.tvName.setText(d.name);
        h.tvGroup.setText(d.bloodGroup);
        h.tvCity.setText(d.city);
        h.tvAvailability.setText(d.available ? "Available to donate" : "Unavailable");
        h.tvAvailability.setTextColor(d.available ? 0xFF2E7D32 : 0xFF777777);
        if (d.lastDonation == 0) {
            h.tvLast.setText("Never donated / not recorded");
        } else {
            h.tvLast.setText("Last donated " + Util.date(d.lastDonation)
                    + (Util.eligible(d.lastDonation) ? "  \u2022 Eligible" : "  \u2022 Resting"));
        }
        if (d.updatedAt > 0) {
            h.tvLast.append("  \u2022 Active " + Util.ago(d.updatedAt));
        }
        boolean phonePublic = !respectContactPrivacy || d.showPhone;
        h.btnCall.setVisibility(callListener == null || !phonePublic
                ? View.GONE : View.VISIBLE);
        h.btnMessage.setVisibility(messageListener == null || !phonePublic
                ? View.GONE : View.VISIBLE);
        h.tvContactPrivacy.setVisibility(respectContactPrivacy && !d.showPhone
                ? View.VISIBLE : View.GONE);
        h.btnSave.setVisibility(saveListener == null ? View.GONE : View.VISIBLE);
        h.btnCall.setOnClickListener(v -> {
            if (callListener != null) callListener.onContact(d);
        });
        h.btnMessage.setOnClickListener(v -> {
            if (messageListener != null) messageListener.onContact(d);
        });
        h.btnSave.setText(savedListMode || savedDonorIds.contains(d.id) ? "Remove" : "Save");
        h.btnSave.setOnClickListener(v -> {
            if (saveListener != null) saveListener.onContact(d);
        });
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvName, tvGroup, tvCity, tvLast, tvAvailability, tvContactPrivacy;
        final Button btnCall, btnMessage, btnSave;

        VH(@NonNull View v) {
            super(v);
            tvName = v.findViewById(R.id.tvName);
            tvGroup = v.findViewById(R.id.tvGroup);
            tvCity = v.findViewById(R.id.tvCity);
            tvLast = v.findViewById(R.id.tvLast);
            tvAvailability = v.findViewById(R.id.tvAvailability);
            tvContactPrivacy = v.findViewById(R.id.tvContactPrivacy);
            btnCall = v.findViewById(R.id.btnCall);
            btnMessage = v.findViewById(R.id.btnMessage);
            btnSave = v.findViewById(R.id.btnSave);
        }
    }
}
