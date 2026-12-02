package com.lifelink.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.lifecycle.Observer;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;
import com.lifelink.app.R;
import com.lifelink.app.data.Repository;
import com.lifelink.app.model.BloodRequest;
import com.lifelink.app.model.DonationRecord;
import com.lifelink.app.model.Donor;
import com.lifelink.app.notifications.FcmTokenManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class DonorHomeActivity extends AppCompatActivity {
    private Repository repository;
    private ListenerRegistration requestsListener;
    private ListenerRegistration notificationBadgeListener;
    private Donor donor;
    private boolean profileLoaded;
    private boolean changingAvailability;
    private SwitchCompat availabilitySwitch;
    private TextView nearbySummary;
    private List<BloodRequest> currentRequests = new ArrayList<>();
    private final Observer<List<BloodRequest>> requestsObserver = requests -> {
        currentRequests = requests == null ? new ArrayList<>() : requests;
        updateNearby(currentRequests);
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_donor_home);
        setTitle("Donor home");
        repository = Repository.get(this);
        FcmTokenManager.requestNotificationPermission(this);

        availabilitySwitch = findViewById(R.id.swHomeAvailable);
        availabilitySwitch.setEnabled(false);
        nearbySummary = findViewById(R.id.tvNearbyUrgent);
        findViewById(R.id.btnCompleteDonorProfile).setOnClickListener(v -> openProfile());
        findViewById(R.id.btnViewDonorRequests).setOnClickListener(v ->
                startActivity(new Intent(this, DonorRequestsActivity.class)));

        BottomNavigationView navigation = findViewById(R.id.donorBottomNav);
        DonorNavigation.bind(this, navigation, R.id.donor_nav_home);
        repository.requests().observe(this, requestsObserver);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (notificationBadgeListener == null) {
            notificationBadgeListener = NotificationEntryPoint.bind(this, repository,
                    findViewById(R.id.btnNotificationEntry),
                    findViewById(R.id.tvNotificationBadge));
        }
        requestsListener = repository.listenRequests((value, error) ->
                Toast.makeText(this, "Could not refresh requests: " + error,
                        Toast.LENGTH_LONG).show());
        loadDonorProfile();
        loadDonationStats();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (requestsListener != null) {
            requestsListener.remove();
            requestsListener = null;
        }
        if (notificationBadgeListener != null) {
            notificationBadgeListener.remove();
            notificationBadgeListener = null;
        }
    }

    private void loadDonorProfile() {
        repository.loadProfile((profile, error) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null) {
                Toast.makeText(this, "Could not load donor profile: " + error,
                        Toast.LENGTH_LONG).show();
                showProfileSetup(false);
                return;
            }
            if (profile == null || !profile.profileExists) {
                showProfileSetup(true);
                return;
            }

            donor = profile;
            profileLoaded = true;
            findViewById(R.id.btnCompleteDonorProfile).setVisibility(android.view.View.GONE);
            TextView welcome = findViewById(R.id.tvWelcome);
            welcome.setText("Welcome, " + donor.name);
            TextView bloodGroup = findViewById(R.id.tvDonorBloodGroup);
            bloodGroup.setText(donor.bloodGroup);
            TextView avatar = findViewById(R.id.tvDonorAvatar);
            avatar.setText(donor.name.isEmpty()
                    ? "?" : donor.name.substring(0, 1).toUpperCase(Locale.ROOT));

            changingAvailability = true;
            availabilitySwitch.setChecked(donor.available);
            updateAvailabilityLabel(donor.available);
            availabilitySwitch.setEnabled(true);
            changingAvailability = false;
            availabilitySwitch.setOnCheckedChangeListener((button, available) -> {
                if (changingAvailability || !profileLoaded) return;
                updateAvailability(available);
            });
            updateNearby(currentRequests);
        });
    }

    private void showProfileSetup(boolean missing) {
        profileLoaded = false;
        donor = null;
        availabilitySwitch.setEnabled(false);
        findViewById(R.id.btnCompleteDonorProfile).setVisibility(android.view.View.VISIBLE);
        nearbySummary.setText(missing
                ? "Set up your donor profile to see requests in your district."
                : "Profile is unavailable. Retry from your profile screen.");
    }

    private void openProfile() {
        Intent intent = new Intent(this, ProfileActivity.class);
        intent.putExtra(ProfileActivity.EXTRA_FIRST_TIME, true);
        intent.putExtra(ProfileActivity.EXTRA_SHOW_DONOR_NAV, true);
        startActivity(intent);
    }

    private void updateAvailability(boolean available) {
        availabilitySwitch.setEnabled(false);
        repository.updateAvailability(available, (updated, error) -> {
            if (isFinishing() || isDestroyed()) return;
            availabilitySwitch.setEnabled(true);
            if (error != null || !Boolean.TRUE.equals(updated)) {
                changingAvailability = true;
                availabilitySwitch.setChecked(donor.available);
                updateAvailabilityLabel(donor.available);
                changingAvailability = false;
                Toast.makeText(this, "Could not update availability: "
                                + (error == null ? "Please try again" : error),
                        Toast.LENGTH_LONG).show();
                return;
            }
            donor.available = available;
            updateAvailabilityLabel(available);
            Toast.makeText(this, available ? "You are available to donate"
                    : "You are unavailable to donate", Toast.LENGTH_SHORT).show();
        });
    }

    private void updateAvailabilityLabel(boolean available) {
        availabilitySwitch.setText(available ? "Available to donate" : "Unavailable to donate");
    }

    private void loadDonationStats() {
        repository.loadDonationHistory((records, error) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null) {
                Toast.makeText(this, "Could not load donation statistics: " + error,
                        Toast.LENGTH_LONG).show();
                return;
            }
            List<DonationRecord> donations = records;
            int total = donations == null ? 0 : donations.size();
            ((TextView) findViewById(R.id.tvHomeTotalDonations))
                    .setText("Total donations: " + total);
            if (total == 0) {
                ((TextView) findViewById(R.id.tvHomeLastDonation))
                        .setText("Last donation: No records yet");
                ((TextView) findViewById(R.id.tvHomeNextEligible))
                        .setText("Next eligible: No donation record");
                return;
            }

            long lastDate = donations.get(0).date;
            ((TextView) findViewById(R.id.tvHomeLastDonation))
                    .setText("Last donation: " + Util.date(lastDate));
            if (lastDate <= 0) {
                ((TextView) findViewById(R.id.tvHomeLastDonation))
                        .setText("Last donation: Date not recorded");
                ((TextView) findViewById(R.id.tvHomeNextEligible))
                        .setText("Next eligible: Date not available");
                return;
            }
            long nextEligible = Util.nextEligibleAt(lastDate);
            String nextText = nextEligible <= System.currentTimeMillis()
                    ? "Eligible now" : Util.date(nextEligible);
            ((TextView) findViewById(R.id.tvHomeNextEligible))
                    .setText("Next eligible: " + nextText);
        });
    }

    private void updateNearby(List<BloodRequest> requests) {
        if (donor == null || donor.cityLower.isEmpty() || requests == null) {
            nearbySummary.setText("Set up your donor profile to see requests in your district.");
            return;
        }
        int urgent = 0;
        for (BloodRequest request : requests) {
            if (request.isUrgent()
                    && donor.cityLower.equals(request.cityLower.toLowerCase(Locale.ROOT))) {
                urgent++;
            }
        }
        if (urgent == 0) {
            nearbySummary.setText("No urgent requests in " + donor.city + " right now.");
            return;
        }
        StringBuilder summary = new StringBuilder(urgent + " urgent request(s) in "
                + donor.city + ":");
        int displayed = 0;
        for (BloodRequest request : requests) {
            if (request.isUrgent()
                    && donor.cityLower.equals(request.cityLower.toLowerCase(Locale.ROOT))
                    && displayed < 3) {
                summary.append("\n")
                        .append(request.bloodGroup)
                        .append(" \u2022 ")
                        .append(request.units)
                        .append(" unit(s) \u2022 ")
                        .append(request.hospital);
                displayed++;
            }
        }
        nearbySummary.setText(summary.toString());
    }

}
