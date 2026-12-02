package com.lifelink.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.lifelink.app.R;
import com.lifelink.app.data.Repository;
import com.lifelink.app.model.Donor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SavedDonorsActivity extends AppCompatActivity {
    private Repository repository;
    private DonorAdapter adapter;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_donors);
        setTitle("Saved donors");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        repository = Repository.get(this);
        empty = findViewById(R.id.tvSavedDonorsEmpty);

        RecyclerView recyclerView = findViewById(R.id.rvSavedDonors);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DonorAdapter(
                donor -> DonorContactHelper.call(this, repository, donor.id, donor.name),
                donor -> DonorContactHelper.message(this, repository, donor.id, donor.name),
                this::removeDonor);
        adapter.setSavedListMode(true);
        recyclerView.setAdapter(adapter);
        loadDonors();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void loadDonors() {
        repository.loadSavedDonors((donors, error) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null) {
                empty.setText("Could not load saved donors.");
                empty.setVisibility(View.VISIBLE);
                Toast.makeText(this, "Could not load saved donors: " + error,
                        Toast.LENGTH_LONG).show();
                return;
            }
            List<Donor> saved = donors == null ? new java.util.ArrayList<>() : donors;
            adapter.submitList(saved);
            Set<String> ids = new HashSet<>();
            for (Donor donor : saved) ids.add(donor.id);
            adapter.setSavedDonorIds(ids);
            empty.setVisibility(saved.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void removeDonor(Donor donor) {
        repository.setDonorSaved(donor.id, false, (removed, error) -> {
            if (error != null || !Boolean.TRUE.equals(removed)) {
                Toast.makeText(this, "Could not remove donor: "
                        + (error == null ? "Please try again" : error),
                        Toast.LENGTH_LONG).show();
                return;
            }
            loadDonors();
            Toast.makeText(this, "Donor removed from saved list", Toast.LENGTH_SHORT).show();
        });
    }
}
