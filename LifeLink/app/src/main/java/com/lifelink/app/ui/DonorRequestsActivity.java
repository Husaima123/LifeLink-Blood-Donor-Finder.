package com.lifelink.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;
import com.lifelink.app.R;
import com.lifelink.app.data.Repository;
import com.lifelink.app.model.BloodRequest;
import com.lifelink.app.model.Donor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DonorRequestsActivity extends AppCompatActivity {
    private Repository repository;
    private ListenerRegistration requestsListener;
    private Donor donor;
    private DonorRequestAdapter adapter;
    private RecyclerView recyclerView;
    private TextView empty;
    private Spinner filter;
    private List<BloodRequest> requests = new ArrayList<>();
    private final Set<String> responseStatusChecked = new HashSet<>();
    private final Set<String> respondedRequestIds = new HashSet<>();
    private int selectedFilter;
    private String targetRequestId;

    private final Observer<List<BloodRequest>> requestsObserver = list -> {
        requests = list == null ? new ArrayList<>() : list;
        updateList();
        loadResponseStatus(requests);
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_donor_requests);
        setTitle("Requests");
        repository = Repository.get(this);

        empty = findViewById(R.id.tvDonorRequestsEmpty);
        filter = findViewById(R.id.spRequestFilter);
        recyclerView = findViewById(R.id.rvDonorRequests);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        targetRequestId = getIntent().getStringExtra(NotificationActivity.EXTRA_REQUEST_ID);
        adapter = new DonorRequestAdapter(this::respondToRequest);
        recyclerView.setAdapter(adapter);

        ArrayAdapter<CharSequence> filters = ArrayAdapter.createFromResource(
                this, R.array.donor_request_filters, android.R.layout.simple_spinner_item);
        filters.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        filter.setAdapter(filters);
        filter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view,
                                       int position, long id) {
                selectedFilter = position;
                updateList();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });

        BottomNavigationView navigation = findViewById(R.id.donorBottomNav);
        DonorNavigation.bind(this, navigation, R.id.donor_nav_requests);
        repository.requests().observe(this, requestsObserver);
        repository.loadProfile((profile, error) -> {
            if (error != null) {
                Toast.makeText(this, "Could not load donor profile: " + error,
                        Toast.LENGTH_LONG).show();
                return;
            }
            donor = profile != null && profile.profileExists ? profile : null;
            adapter.setDonorAvailable(donor != null && donor.available);
            updateList();
        });
    }

    @Override
    protected void onStart() {
        responseStatusChecked.clear();
        respondedRequestIds.clear();
        adapter.setRespondedRequestIds(respondedRequestIds);
        super.onStart();
        requestsListener = repository.listenRequests((value, error) ->
                Toast.makeText(this, "Could not refresh requests: " + error,
                        Toast.LENGTH_LONG).show());
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (requestsListener != null) {
            requestsListener.remove();
            requestsListener = null;
        }
    }

    private void loadResponseStatus(List<BloodRequest> currentRequests) {
        List<String> requestIdsToCheck = new ArrayList<>();
        for (BloodRequest request : currentRequests) {
            if (responseStatusChecked.add(request.id)) {
                requestIdsToCheck.add(request.id);
            }
        }
        if (requestIdsToCheck.isEmpty()) return;

        repository.loadDonorResponseIds(requestIdsToCheck, (respondedIds, error) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null) {
                responseStatusChecked.removeAll(requestIdsToCheck);
                Toast.makeText(this, "Could not load previous responses: " + error,
                        Toast.LENGTH_LONG).show();
                return;
            }
            respondedRequestIds.addAll(respondedIds);
            adapter.setRespondedRequestIds(respondedRequestIds);
        });
    }

    private void updateList() {
        if (adapter == null) return;
        List<BloodRequest> filtered = new ArrayList<>();
        for (BloodRequest request : requests) {
            if (selectedFilter == 1 && !request.isUrgent()) continue;
            if (selectedFilter == 2 && (donor == null
                    || !donor.bloodGroup.equals(request.bloodGroup))) continue;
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
    }

    private void respondToRequest(BloodRequest request) {
        if (donor == null) {
            Toast.makeText(this, "Complete your donor profile before responding",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (!donor.available) {
            Toast.makeText(this, "Set your availability to Available first",
                    Toast.LENGTH_LONG).show();
            return;
        }
        repository.respondToRequest(request, donor, (result, error) -> {
            if (error != null) {
                Toast.makeText(this, "Could not send response: " + error,
                        Toast.LENGTH_LONG).show();
                return;
            }
            if ("sent".equals(result)) {
                responseStatusChecked.add(request.id);
                respondedRequestIds.add(request.id);
                adapter.markResponded(request.id);
                Toast.makeText(this, "Your response was sent to the seeker",
                        Toast.LENGTH_LONG).show();
            } else if ("duplicate".equals(result)) {
                responseStatusChecked.add(request.id);
                respondedRequestIds.add(request.id);
                adapter.markResponded(request.id);
                Toast.makeText(this, "You have already responded to this request",
                        Toast.LENGTH_LONG).show();
            } else if ("own".equals(result)) {
                Toast.makeText(this, "You cannot respond to your own request",
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "This request is no longer open",
                        Toast.LENGTH_LONG).show();
                updateList();
            }
        });
    }
}
