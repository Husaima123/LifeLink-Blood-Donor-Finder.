package com.lifelink.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.lifelink.app.R;
import com.lifelink.app.data.Repository;
import com.lifelink.app.model.Donor;

import java.util.Calendar;

public class ProfileActivity extends AppCompatActivity {

    public static final String EXTRA_FIRST_TIME = "first_time";
    public static final String EXTRA_SHOW_DONOR_NAV = "show_donor_nav";

    private EditText etName, etAge, etCity, etPhone;
    private Spinner spGroup;
    private SwitchCompat swAvailable, swShowPhone, swNotifications;
    private Button btnDate, btnSave, btnRetryProfile;
    private ArrayAdapter<CharSequence> groups;
    private long lastDonation = 0L;
    private Repository repo;
    private boolean hasExistingProfile;
    private boolean applyingAvailability;
    private boolean savedAvailability;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_profile);
        setTitle("My donor profile");
        repo = Repository.get(this);

        etName = findViewById(R.id.etName);
        etAge = findViewById(R.id.etAge);
        etCity = findViewById(R.id.etCity);
        etPhone = findViewById(R.id.etPhone);
        spGroup = findViewById(R.id.spGroup);
        swAvailable = findViewById(R.id.swAvailable);
        swShowPhone = findViewById(R.id.swShowPhone);
        swNotifications = findViewById(R.id.swNotifications);
        btnDate = findViewById(R.id.btnDate);
        btnSave = findViewById(R.id.btnSave);
        btnRetryProfile = findViewById(R.id.btnRetryProfile);

        groups = ArrayAdapter.createFromResource(
                this, R.array.blood_groups, android.R.layout.simple_spinner_item);
        groups.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spGroup.setAdapter(groups);

        btnDate.setOnClickListener(v -> pickDate());
        btnSave.setOnClickListener(v -> save());
        btnRetryProfile.setOnClickListener(v -> loadProfile());
        findViewById(R.id.btnChangePassword).setOnClickListener(v -> showChangePasswordDialog());
        findViewById(R.id.btnHelpSupport).setOnClickListener(v -> showHelpDialog());
        findViewById(R.id.btnLogout).setOnClickListener(v -> showLogoutDialog());
        configureNotificationPreference();

        BottomNavigationView navigation = findViewById(R.id.donorBottomNav);
        if (getIntent().getBooleanExtra(EXTRA_SHOW_DONOR_NAV, false)) {
            DonorNavigation.bind(this, navigation, R.id.donor_nav_profile);
        } else {
            navigation.setVisibility(View.GONE);
        }
        loadProfile();
    }

    private void configureNotificationPreference() {
        swNotifications.setEnabled(false);
        repo.loadNotificationPreference((enabled, error) -> {
            if (error != null) {
                toast("Could not load notification settings: " + error);
                swNotifications.setChecked(true);
            } else {
                swNotifications.setChecked(Boolean.TRUE.equals(enabled));
            }
            swNotifications.setEnabled(true);
            bindNotificationListener();
        });
    }

    private void bindNotificationListener() {
        swNotifications.setOnCheckedChangeListener((button, checked) ->
                saveNotificationPreference(checked));
    }

    private void saveNotificationPreference(boolean enabled) {
        swNotifications.setEnabled(false);
        repo.updateNotificationPreference(enabled, (saved, error) -> {
            swNotifications.setEnabled(true);
            if (error != null || !Boolean.TRUE.equals(saved)) {
                swNotifications.setOnCheckedChangeListener(null);
                swNotifications.setChecked(!enabled);
                bindNotificationListener();
                toast("Could not save notification setting: "
                        + (error == null ? "Please try again" : error));
            }
        });
    }

    private void showChangePasswordDialog() {
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        fields.setPadding(padding, 0, padding, 0);

        EditText currentPassword = passwordField("Current password");
        EditText newPassword = passwordField("New password (at least 8 characters)");
        EditText confirmPassword = passwordField("Confirm new password");
        fields.addView(currentPassword);
        fields.addView(newPassword);
        fields.addView(confirmPassword);

        new AlertDialog.Builder(this)
                .setTitle("Change password")
                .setView(fields)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Update", (dialog, which) -> changePassword(
                        currentPassword.getText().toString(),
                        newPassword.getText().toString(),
                        confirmPassword.getText().toString()))
                .show();
    }

    private EditText passwordField(String hint) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return field;
    }

    private void changePassword(String current, String updated, String confirmation) {
        if (updated.length() < 8 || !updated.equals(confirmation)) {
            toast("Use at least 8 characters and confirm the new password");
            return;
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.getEmail() == null) {
            toast("Sign in again before changing your password");
            return;
        }
        user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), current))
                .addOnSuccessListener(result -> user.updatePassword(updated)
                        .addOnSuccessListener(updatedResult ->
                                toast("Password updated successfully"))
                        .addOnFailureListener(error ->
                                toast("Could not update password: " + error.getMessage())))
                .addOnFailureListener(error ->
                        toast("Current password could not be verified: " + error.getMessage()));
    }

    private void showHelpDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Help and support")
                .setMessage("For help with your donor account or a donation record, contact your LifeLink administrator.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Log out of LifeLink?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out", (dialog, which) -> {
                    repo.signOut((signedOut, error) -> {
                        if (error != null) toast("Signed out, but token cleanup failed: " + error);
                        startActivity(new Intent(this, LoginActivity.class));
                        finishAffinity();
                    });
                })
                .show();
    }

    private void loadProfile() {
        btnSave.setEnabled(false);
        btnRetryProfile.setVisibility(View.GONE);
        repo.loadProfile((d, err) -> {
            if (isFinishing() || isDestroyed()) return;
            if (err != null) {
                toast("Could not load saved profile: " + err);
                btnRetryProfile.setVisibility(View.VISIBLE);
                return;
            }
            if (d != null) {
                hasExistingProfile = d.profileExists;
                etName.setText(d.name);
                etAge.setText(d.age > 0 ? String.valueOf(d.age) : "");
                etCity.setText(d.city);
                etPhone.setText(d.phone);
                swAvailable.setOnCheckedChangeListener(null);
                applyingAvailability = true;
                swAvailable.setChecked(d.available);
                applyingAvailability = false;
                savedAvailability = d.available;
                if (d.profileExists) {
                    swAvailable.setOnCheckedChangeListener((button, checked) -> {
                        if (!applyingAvailability) updateAvailability(checked);
                    });
                }
                swShowPhone.setChecked(d.showPhone);
                for (int i = 0; i < groups.getCount(); i++) {
                    if (groups.getItem(i).toString().equals(d.bloodGroup)) spGroup.setSelection(i);
                }
                lastDonation = d.lastDonation;
                updateDateButton();
            }
            btnSave.setText(hasExistingProfile ? "Update profile" : "Create profile");
            btnSave.setEnabled(true);
        });
    }

    private void updateAvailability(boolean available) {
        btnSave.setEnabled(false);
        swAvailable.setEnabled(false);
        repo.updateAvailability(available, (updated, error) -> {
            if (isFinishing() || isDestroyed()) return;
            swAvailable.setEnabled(true);
            btnSave.setEnabled(true);
            if (error != null || !Boolean.TRUE.equals(updated)) {
                applyingAvailability = true;
                swAvailable.setChecked(savedAvailability);
                applyingAvailability = false;
                toast("Could not update availability: "
                        + (error == null ? "Please try again" : error));
                return;
            }
            savedAvailability = available;
            toast(available ? "You are available to donate" : "You are unavailable to donate");
        });
    }

    private void pickDate() {
        Calendar c = Calendar.getInstance();
        if (lastDonation > 0) c.setTimeInMillis(lastDonation);
        new android.app.DatePickerDialog(this, (view, y, m, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(y, m, day, 0, 0, 0);
            if (picked.getTimeInMillis() > System.currentTimeMillis()) {
                Toast.makeText(this, "Date can't be in the future", Toast.LENGTH_SHORT).show();
                return;
            }
            lastDonation = picked.getTimeInMillis();
            updateDateButton();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateButton() {
        btnDate.setText(lastDonation == 0 ? "Last donation date: not set"
                : "Last donation: " + Util.date(lastDonation));
    }

    private void save() {
        String name = etName.getText().toString().trim();
        String city = etCity.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        int age;
        try {
            age = Integer.parseInt(etAge.getText().toString().trim());
        } catch (NumberFormatException e) {
            toast("Enter your age");
            return;
        }

        if (name.length() < 2) { toast("Enter your name"); return; }
        if (age < 18 || age > 75) { toast("Donors must be age 18-75"); return; }
        if (city.isEmpty()) { toast("Enter your district"); return; }
        if (!Util.validPhone(phone)) { toast("Phone: 7-15 digits, optional leading +"); return; }

        Donor d = new Donor();
        d.name = name;
        d.age = age;
        d.city = city;
        d.cityLower = city.toLowerCase(java.util.Locale.ROOT);
        d.phone = phone;
        d.bloodGroup = spGroup.getSelectedItem().toString();
        d.available = swAvailable.isChecked();
        d.showPhone = swShowPhone.isChecked();
        d.lastDonation = lastDonation;

        btnSave.setEnabled(false);
        swAvailable.setEnabled(false);
        btnSave.setText("Saving...");
        repo.saveProfile(d, (ok, err) -> {
            if (err != null) {
                toast("Save failed: " + err);
                btnSave.setEnabled(true);
                swAvailable.setEnabled(true);
                btnSave.setText(hasExistingProfile ? "Update profile" : "Create profile");
                return;
            }
            if (!Boolean.TRUE.equals(ok)) {
                toast("Save failed. Please try again.");
                btnSave.setEnabled(true);
                swAvailable.setEnabled(true);
                btnSave.setText(hasExistingProfile ? "Update profile" : "Create profile");
                return;
            }
            hasExistingProfile = true;
            savedAvailability = d.available;
            toast("Profile saved");
            if (getIntent().getBooleanExtra(EXTRA_FIRST_TIME, false)) {
                startActivity(new Intent(this, DonorHomeActivity.class));
            }
            finish();
        });
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
