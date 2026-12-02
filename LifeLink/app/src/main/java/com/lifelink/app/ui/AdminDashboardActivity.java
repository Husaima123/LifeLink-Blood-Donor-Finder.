package com.lifelink.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.auth.FirebaseAuth;
import com.lifelink.app.R;
import com.lifelink.app.model.Donor;
import com.lifelink.app.data.Repository;

import java.util.ArrayList;
import java.util.List;

public class AdminDashboardActivity extends AppCompatActivity {

    private ListenerRegistration donorsListener;
    private ListenerRegistration requestsListener;
    private TextView tvTotalDonors;
    private TextView tvAvailableDonors;
    private TextView tvOpenRequests;
    private TextView tvEmpty;
    private DonorAdapter adapter;
    private boolean authorized;
    private boolean listenersActive;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            goToLogin();
            return;
        }

        FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener(snapshot -> {
                    if (!"admin".equals(snapshot.getString("role"))) {
                        Toast.makeText(this, "Admin access required", Toast.LENGTH_LONG).show();
                        goToLogin();
                        return;
                    }
                    authorized = true;
                    showDashboard();
                    if (getLifecycle().getCurrentState().isAtLeast(
                            androidx.lifecycle.Lifecycle.State.STARTED)) {
                        startListeners();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Could not verify admin access: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                    goToLogin();
                });
    }

    private void showDashboard() {
        setContentView(R.layout.activity_admin_dashboard);
        setTitle("Admin");

        tvTotalDonors = findViewById(R.id.tvTotalDonors);
        tvAvailableDonors = findViewById(R.id.tvAvailableDonors);
        tvOpenRequests = findViewById(R.id.tvOpenRequests);
        tvEmpty = findViewById(R.id.tvAdminEmpty);

        RecyclerView recyclerView = findViewById(R.id.rvAdminDonors);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DonorAdapter(donor -> Toast.makeText(
                this, "Donor: " + donor.name, Toast.LENGTH_SHORT).show());
        recyclerView.setAdapter(adapter);

        BottomNavigationView bottomNav = findViewById(R.id.adminBottomNav);
        bottomNav.setSelectedItemId(R.id.admin_nav_dashboard);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.admin_nav_dashboard) return true;
            if (id == R.id.admin_nav_donors) {
                Toast.makeText(this, "Donor records are shown on this dashboard",
                        Toast.LENGTH_SHORT).show();
                return true;
            }
            if (id == R.id.admin_nav_requests) {
                startActivity(new Intent(this, RequestsActivity.class));
                return true;
            }
            if (id == R.id.admin_nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }
            if (id == R.id.admin_nav_logout) {
                showLogoutDialog();
                return false;
            }
            return false;
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (authorized) startListeners();
    }

    private void startListeners() {
        if (listenersActive) return;
        listenersActive = true;
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();

        donorsListener = firestore.collection("donors")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Could not load donors", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (snapshot == null) return;

                    List<Donor> donors = new ArrayList<>();
                    int available = 0;
                    for (QueryDocumentSnapshot document : snapshot) {
                        Donor donor = Donor.from(document);
                        donors.add(donor);
                        if (donor.available) available++;
                    }
                    tvTotalDonors.setText(String.valueOf(donors.size()));
                    tvAvailableDonors.setText(String.valueOf(available));
                    adapter.submitList(donors);
                    tvEmpty.setVisibility(donors.isEmpty() ? View.VISIBLE : View.GONE);
                });

        requestsListener = firestore.collection("bloodRequests")
                .whereEqualTo("status", "open")
                .addSnapshotListener((snapshot, error) -> {
                    if (error == null && snapshot != null) {
                        tvOpenRequests.setText(String.valueOf(snapshot.size()));
                    }
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (donorsListener != null) donorsListener.remove();
        if (requestsListener != null) requestsListener.remove();
        listenersActive = false;
    }

    private void showLogoutDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Log out of LifeLink?")
                .setMessage("You will need to log in again to manage donors and requests.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out", (dialog, which) -> {
                    Repository.get(this).signOut((signedOut, error) -> {
                        if (error != null) {
                            Toast.makeText(this, "Signed out, but token cleanup failed: " + error,
                                    Toast.LENGTH_LONG).show();
                        }
                        goToLogin();
                    });
                })
                .show();
    }

    private void goToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
