package com.lifelink.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.lifelink.app.R;
import com.lifelink.app.data.Repository;
import com.lifelink.app.model.BloodRequest;

import java.util.ArrayList;
import java.util.List;

public class MyRequestsActivity extends AppCompatActivity {
    private Repository repository;
    private ListenerRegistration requestsListener;
    private MyRequestsAdapter adapter;
    private ChipGroup statusFilters;
    private TextView empty;
    private RecyclerView recyclerView;
    private List<BloodRequest> requests = new ArrayList<>();
    private String targetRequestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_requests);
        setTitle("My requests");
        repository = Repository.get(this);

        statusFilters = findViewById(R.id.chipRequestStatus);
        empty = findViewById(R.id.tvMyRequestsEmpty);
        recyclerView = findViewById(R.id.rvMyRequests);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        targetRequestId = getIntent().getStringExtra(NotificationActivity.EXTRA_REQUEST_ID);
        adapter = new MyRequestsAdapter(new MyRequestsAdapter.Listener() {
            @Override
            public void onViewResponses(BloodRequest request) {
                showResponses(request);
            }

            @Override
            public void onMarkFulfilled(BloodRequest request) {
                confirmStatusChange(request, true);
            }

            @Override
            public void onClose(BloodRequest request) {
                confirmStatusChange(request, false);
            }
        });
        recyclerView.setAdapter(adapter);
        statusFilters.setOnCheckedStateChangeListener((group, checkedIds) -> updateList());

        BottomNavigationView navigation = findViewById(R.id.seekerBottomNav);
        SeekerNavigation.bind(this, navigation, R.id.seeker_nav_my_requests);
    }

    @Override
    protected void onStart() {
        super.onStart();
        requestsListener = repository.listenMyRequests((latest, error) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null) {
                Toast.makeText(this, "Could not load your requests: " + error,
                        Toast.LENGTH_LONG).show();
                return;
            }
            requests = latest == null ? new ArrayList<>() : latest;
            updateList();
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (requestsListener != null) {
            requestsListener.remove();
            requestsListener = null;
        }
    }

    private void updateList() {
        if (adapter == null) return;
        int filterId = statusFilters.getCheckedChipId();
        List<BloodRequest> filtered = new ArrayList<>();
        for (BloodRequest request : requests) {
            if (filterId == R.id.chipRequestsOpen && !"open".equals(request.status)) continue;
            if (filterId == R.id.chipRequestsFulfilled
                    && !"fulfilled".equals(request.status)) continue;
            if (filterId == R.id.chipRequestsClosed
                    && !"cancelled".equals(request.status)
                    && !"closed".equals(request.status)) continue;
            filtered.add(request);
        }
        int targetPosition = -1;
        if (targetRequestId != null) {
            for (int i = 0; i < filtered.size(); i++) {
                if (targetRequestId.equals(filtered.get(i).id)) {
                    targetPosition = i;
                    break;
                }
            }
        }
        final int scrollPosition = targetPosition;
        adapter.submitList(filtered, () -> {
            if (scrollPosition >= 0) recyclerView.scrollToPosition(scrollPosition);
        });
        empty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        if (filtered.isEmpty()) {
            empty.setText(requests.isEmpty() ? "You have no blood requests yet."
                    : "No requests in this status.");
        }
    }

    private void confirmStatusChange(BloodRequest request, boolean fulfilled) {
        String title = fulfilled ? "Mark request fulfilled?" : "Close this request?";
        String message = fulfilled
                ? "Donors will no longer be able to respond to this request."
                : "This request will be closed and hidden from donor searches.";
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(fulfilled ? "Mark fulfilled" : "Close request",
                        (dialog, which) -> {
                            if (fulfilled) {
                                repository.markFulfilled(request.id,
                                        (updated, error) -> showStatusResult(
                                                updated, error, "Request marked fulfilled"));
                            } else {
                                repository.closeRequest(request.id,
                                        (updated, error) -> showStatusResult(
                                                updated, error, "Request closed"));
                            }
                        })
                .show();
    }

    private void showStatusResult(Boolean updated, String error, String successMessage) {
        if (error != null || !Boolean.TRUE.equals(updated)) {
            Toast.makeText(this, "Could not update request: "
                    + (error == null ? "Please try again" : error), Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, successMessage, Toast.LENGTH_SHORT).show();
        }
    }

    private void showResponses(BloodRequest request) {
        repository.loadRequestResponses(request.id, (responses, error) -> {
            if (error != null) {
                Toast.makeText(this, "Could not load donor responses: " + error,
                        Toast.LENGTH_LONG).show();
                return;
            }
            if (responses == null || responses.isEmpty()) {
                new AlertDialog.Builder(this)
                        .setTitle("Donor responses")
                        .setMessage("No donors have responded to this request yet.")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }
            showResponseDialog(responses);
        });
    }

    private void showResponseDialog(List<DocumentSnapshot> responses) {
        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        rows.setPadding(padding, dp(8), padding, dp(8));

        for (DocumentSnapshot response : responses) {
            String donorUid = response.getString("donorUid");
            String donorName = response.getString("donorName");
            String bloodGroup = response.getString("bloodGroup");
            LinearLayout row = new LinearLayout(this);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setOrientation(LinearLayout.HORIZONTAL);

            TextView details = new TextView(this);
            details.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            details.setText((donorName == null ? "Donor" : donorName)
                    + "  \u2022  " + (bloodGroup == null ? "" : bloodGroup));
            details.setTextColor(0xFF202020);
            row.addView(details);

            Button call = new Button(this);
            call.setText("Call");
            call.setAllCaps(false);
            call.setOnClickListener(v -> callRespondingDonor(donorUid, donorName));
            row.addView(call);
            rows.addView(row);
        }

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(rows);
        new AlertDialog.Builder(this)
                .setTitle("Donor responses (" + responses.size() + ")")
                .setView(scrollView)
                .setPositiveButton("Done", null)
                .show();
    }

    private void callRespondingDonor(String donorUid, String donorName) {
        if (donorUid == null || donorUid.isEmpty()) {
            Toast.makeText(this, "Donor contact is unavailable", Toast.LENGTH_SHORT).show();
            return;
        }
        DonorContactHelper.call(this, repository, donorUid,
                donorName == null ? "This donor" : donorName);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
