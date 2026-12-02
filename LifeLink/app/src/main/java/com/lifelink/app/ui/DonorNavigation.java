package com.lifelink.app.ui;

import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.lifelink.app.R;

public final class DonorNavigation {
    private DonorNavigation() { }

    public static void bind(AppCompatActivity activity, BottomNavigationView navigation,
                            int selectedItemId) {
        navigation.setSelectedItemId(selectedItemId);
        navigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == selectedItemId) return true;

            Intent intent;
            if (itemId == R.id.donor_nav_home) {
                intent = new Intent(activity, DonorHomeActivity.class);
            } else if (itemId == R.id.donor_nav_requests) {
                intent = new Intent(activity, DonorRequestsActivity.class);
            } else if (itemId == R.id.donor_nav_history) {
                intent = new Intent(activity, DonationHistoryActivity.class);
            } else if (itemId == R.id.donor_nav_profile) {
                intent = new Intent(activity, ProfileActivity.class);
                intent.putExtra(ProfileActivity.EXTRA_SHOW_DONOR_NAV, true);
            } else {
                return false;
            }

            activity.startActivity(intent);
            activity.finish();
            return true;
        });
    }
}
