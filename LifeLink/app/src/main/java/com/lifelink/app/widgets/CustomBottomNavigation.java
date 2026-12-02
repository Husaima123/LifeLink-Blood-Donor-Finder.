package com.lifelink.app.widgets;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.lifelink.app.R;

public class CustomBottomNavigation extends BottomNavigationView {
    public interface OnDestinationSelectedListener {
        boolean onDestinationSelected(int itemId);
    }

    public CustomBottomNavigation(@NonNull Context context) {
        this(context, null);
    }

    public CustomBottomNavigation(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, com.google.android.material.R.attr.bottomNavigationStyle);
    }

    public CustomBottomNavigation(@NonNull Context context, @Nullable AttributeSet attrs,
                                  int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setItemActiveIndicatorEnabled(true);
    }

    public void setOnDestinationSelectedListener(
            @Nullable OnDestinationSelectedListener listener) {
        setOnItemSelectedListener(item -> listener != null
                && listener.onDestinationSelected(item.getItemId()));
    }

    public void showSeekerDestinations() {
        getMenu().findItem(R.id.menu_search).setVisible(true);
        getMenu().findItem(R.id.menu_request).setVisible(true);
        getMenu().findItem(R.id.menu_my_requests).setVisible(true);
        getMenu().findItem(R.id.menu_profile).setVisible(true);
    }
}
