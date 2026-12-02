package com.lifelink.app.ui;

import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.lifelink.app.R;

public final class SeekerNavigation {
    private SeekerNavigation() { }

    public static void bind(AppCompatActivity activity, BottomNavigationView navigation,
                            int selectedItemId) {
        navigation.setSelectedItemId(selectedItemId);
        navigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == selectedItemId) return true;

            Intent intent;
            if (itemId == R.id.seeker_nav_search) {
                intent = new Intent(activity, MainActivity.class);
            } else if (itemId == R.id.seeker_nav_request) {
                intent = new Intent(activity, NewRequestActivity.class);
            } else if (itemId == R.id.seeker_nav_my_requests) {
                intent = new Intent(activity, MyRequestsActivity.class);
            } else if (itemId == R.id.seeker_nav_profile) {
                intent = new Intent(activity, SeekerProfileActivity.class);
            } else {
                return false;
            }

            activity.startActivity(intent);
            activity.finish();
            return true;
        });
    }
}
