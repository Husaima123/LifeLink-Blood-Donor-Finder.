package com.lifelink.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;
import com.lifelink.app.R;
import com.lifelink.app.data.Repository;
import com.lifelink.app.model.Donor;
import com.lifelink.app.notifications.FcmTokenManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private Repository repo;
    private ListenerRegistration notificationBadgeListener;
    private DonorAdapter adapter;
    private EditText etDistrict;
    private ChipGroup chipBloodGroups;
    private ChipGroup chipDonorFilters;
    private TextView tvEmpty;
    private List<Donor> searchResults = new ArrayList<>();
    private Set<String> savedDonorIds = new HashSet<>();
    private String lastSearchDistrict = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        setTitle("Search donors");

        repo = Repository.get(this);
        FcmTokenManager.requestNotificationPermission(this);
        etDistrict = findViewById(R.id.etCity);
        chipBloodGroups = findViewById(R.id.chipBloodGroups);
        chipDonorFilters = findViewById(R.id.chipDonorFilters);
        tvEmpty = findViewById(R.id.tvEmpty);
        RecyclerView results = findViewById(R.id.rvDonors);
        results.setLayoutManager(new LinearLayoutManager(this));

        adapter = new DonorAdapter(this::callDonor, this::messageDonor, this::toggleSavedDonor);
        results.setAdapter(adapter);
        repo.loadSavedDonorIds((ids, error) -> {
            if (error != null) {
                toast("Could not load saved donors: " + error);
                return;
            }
            savedDonorIds = ids;
            adapter.setSavedDonorIds(ids);
        });

        findViewById(R.id.btnSearch).setOnClickListener(v -> search());
        chipDonorFilters.setOnCheckedStateChangeListener((group, checkedIds) -> applyFilters());

        BottomNavigationView navigation = findViewById(R.id.bottomNav);
        SeekerNavigation.bind(this, navigation, R.id.seeker_nav_search);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (notificationBadgeListener == null) {
            notificationBadgeListener = NotificationEntryPoint.bind(this, repo,
                    findViewById(R.id.btnNotificationEntry),
                    findViewById(R.id.tvNotificationBadge));
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (notificationBadgeListener != null) {
            notificationBadgeListener.remove();
            notificationBadgeListener = null;
        }
    }

    private void search() {
        int checkedId = chipBloodGroups.getCheckedChipId();
        if (checkedId == View.NO_ID) {
            toast("Select a blood group");
            return;
        }
        Chip selectedBloodGroup = findViewById(checkedId);
        String bloodGroup = selectedBloodGroup.getText().toString();
        String district = etDistrict.getText().toString().trim();
        if (district.isEmpty()) {
            etDistrict.setError("Enter a district");
            return;
        }

        lastSearchDistrict = district;
        tvEmpty.setText("Searching available donors...");
        tvEmpty.setVisibility(View.VISIBLE);
        repo.searchAvailableDonors(bloodGroup, district, (donors, error) -> {
            if (error != null) {
                tvEmpty.setText("Could not load donors. Check your connection and try again.");
                Toast.makeText(this, "Donor search failed: " + error, Toast.LENGTH_LONG).show();
                return;
            }
            searchResults = donors == null ? new ArrayList<>() : donors;
            applyFilters();
        });
    }

    private void applyFilters() {
        if (adapter == null) return;
        int filterId = chipDonorFilters.getCheckedChipId();
        List<Donor> filtered = new ArrayList<>();
        long recentlyActiveCutoff = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L;
        for (Donor donor : searchResults) {
            if (filterId == R.id.chipSameDistrict
                    && !donor.city.equalsIgnoreCase(lastSearchDistrict)) {
                continue;
            }
            if (filterId == R.id.chipRecentlyActive
                    && donor.updatedAt < recentlyActiveCutoff) {
                continue;
            }
            filtered.add(donor);
        }
        adapter.submitList(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        if (filtered.isEmpty()) {
            tvEmpty.setText(searchResults.isEmpty()
                    ? "No available donors match this blood group and district."
                    : "No donors match this filter.");
        }
    }

    private void callDonor(Donor donor) {
        DonorContactHelper.call(this, repo, donor.id, donor.name);
    }

    private void messageDonor(Donor donor) {
        DonorContactHelper.message(this, repo, donor.id, donor.name);
    }

    private void toggleSavedDonor(Donor donor) {
        boolean save = !savedDonorIds.contains(donor.id);
        repo.setDonorSaved(donor.id, save, (updated, error) -> {
            if (error != null || !Boolean.TRUE.equals(updated)) {
                toast("Could not update saved donors: "
                        + (error == null ? "Please try again" : error));
                return;
            }
            Set<String> updatedIds = new HashSet<>(savedDonorIds);
            if (save) updatedIds.add(donor.id);
            else updatedIds.remove(donor.id);
            savedDonorIds = updatedIds;
            adapter.setSavedDonorIds(updatedIds);
            toast(save ? "Donor saved" : "Donor removed from saved list");
        });
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
