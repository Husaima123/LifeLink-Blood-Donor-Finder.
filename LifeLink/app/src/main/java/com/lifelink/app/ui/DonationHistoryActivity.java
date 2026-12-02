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
import com.google.firebase.auth.FirebaseAuth;
import com.lifelink.app.R;
import com.lifelink.app.data.Repository;
import com.lifelink.app.model.DonationRecord;

import java.util.List;

public class DonationHistoryActivity extends AppCompatActivity {
    private Repository repository;
    private DonationHistoryAdapter adapter;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_donation_history);
        setTitle("Donation history");
        repository = Repository.get(this);

        empty = findViewById(R.id.tvDonationHistoryEmpty);
        RecyclerView recyclerView = findViewById(R.id.rvDonationHistory);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DonationHistoryAdapter();
        recyclerView.setAdapter(adapter);

        BottomNavigationView navigation = findViewById(R.id.donorBottomNav);
        DonorNavigation.bind(this, navigation, R.id.donor_nav_history);
        loadHistory();
    }

    private void loadHistory() {
        repository.loadDonationHistory((records, error) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null) {
                empty.setText("Could not load donation history. Reopen this page to retry.");
                empty.setVisibility(View.VISIBLE);
                Toast.makeText(this, "History load failed: " + error, Toast.LENGTH_LONG).show();
                return;
            }
            List<DonationRecord> donations = records;
            adapter.submitList(donations);
            empty.setText("No verified donation records yet.");
            empty.setVisibility(donations == null || donations.isEmpty()
                    ? View.VISIBLE : View.GONE);

            int total = donations == null ? 0 : donations.size();
            ((TextView) findViewById(R.id.tvHistoryTotal))
                    .setText("Total donations: " + total);
            if (total == 0) {
                ((TextView) findViewById(R.id.tvHistoryLast))
                        .setText("Last donation: —");
                ((TextView) findViewById(R.id.tvHistoryNext))
                        .setText("Next eligible: —");
                return;
            }
            long latestDate = donations.get(0).date;
            ((TextView) findViewById(R.id.tvHistoryLast))
                    .setText("Last donation: " + (latestDate > 0
                            ? Util.date(latestDate) : "Date not recorded"));
            if (latestDate <= 0) {
                ((TextView) findViewById(R.id.tvHistoryNext))
                        .setText("Next eligible: Date not available");
            } else {
                long nextEligible = Util.nextEligibleAt(latestDate);
                String nextText = nextEligible <= System.currentTimeMillis()
                        ? "Eligible now" : Util.date(nextEligible);
                ((TextView) findViewById(R.id.tvHistoryNext))
                        .setText("Next eligible: " + nextText);
            }
        });
    }
}
