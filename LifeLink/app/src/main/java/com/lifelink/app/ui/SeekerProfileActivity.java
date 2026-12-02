package com.lifelink.app.ui;

import android.content.Intent;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.lifelink.app.R;
import com.lifelink.app.data.Repository;

public class SeekerProfileActivity extends AppCompatActivity {
    private EditText name;
    private EditText phone;
    private SwitchCompat notifications;
    private Repository repository;

    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_seeker_profile);
        setTitle("Seeker profile");
        repository = Repository.get(this);
        name = findViewById(R.id.etSeekerName);
        phone = findViewById(R.id.etSeekerPhone);
        notifications = findViewById(R.id.swSeekerNotifications);

        findViewById(R.id.btnSaveSeekerProfile).setOnClickListener(v -> saveProfile());
        findViewById(R.id.btnSavedDonors).setOnClickListener(v ->
                startActivity(new Intent(this, SavedDonorsActivity.class)));
        findViewById(R.id.btnChangeSeekerPassword).setOnClickListener(v ->
                showChangePasswordDialog());
        findViewById(R.id.btnSeekerHelp).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Help and support")
                        .setMessage("For help with your account or blood request, contact your LifeLink administrator.")
                        .setPositiveButton("OK", null)
                        .show());
        findViewById(R.id.btnSeekerLogout).setOnClickListener(v -> showLogoutDialog());

        BottomNavigationView navigation = findViewById(R.id.seekerBottomNav);
        SeekerNavigation.bind(this, navigation, R.id.seeker_nav_profile);
        loadProfile();
        configureNotifications();
    }

    private void loadProfile() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            toast("Sign in to load your profile");
            return;
        }
        findViewById(R.id.btnSaveSeekerProfile).setEnabled(false);
        FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener(user -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (!user.exists()) {
                        toast("Your account profile was not found");
                    } else {
                        String savedName = user.getString("name");
                        String savedPhone = user.getString("phone");
                        name.setText(savedName == null ? "" : savedName);
                        phone.setText(savedPhone == null ? "" : savedPhone);
                    }
                    findViewById(R.id.btnSaveSeekerProfile).setEnabled(true);
                })
                .addOnFailureListener(error -> {
                    if (isFinishing() || isDestroyed()) return;
                    findViewById(R.id.btnSaveSeekerProfile).setEnabled(true);
                    toast("Could not load profile: " + error.getMessage());
                });
    }

    private void saveProfile() {
        String profileName = name.getText().toString().trim();
        String profilePhone = phone.getText().toString().trim();
        if (profileName.length() < 2) {
            name.setError("Enter your name");
            return;
        }
        if (!Util.validPhone(profilePhone)) {
            phone.setError("Enter a valid phone number");
            return;
        }
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            toast("Sign in again before saving your profile");
            return;
        }

        findViewById(R.id.btnSaveSeekerProfile).setEnabled(false);
        FirebaseFirestore.getInstance().collection("users").document(uid)
                .update("name", profileName, "phone", profilePhone)
                .addOnSuccessListener(result -> {
                    findViewById(R.id.btnSaveSeekerProfile).setEnabled(true);
                    toast("Profile saved");
                })
                .addOnFailureListener(error -> {
                    findViewById(R.id.btnSaveSeekerProfile).setEnabled(true);
                    toast("Could not save profile: " + error.getMessage());
                });
    }

    private void configureNotifications() {
        notifications.setEnabled(false);
        repository.loadNotificationPreference((enabled, error) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null) {
                toast("Could not load notification settings: " + error);
                notifications.setChecked(true);
            } else {
                notifications.setChecked(Boolean.TRUE.equals(enabled));
            }
            notifications.setEnabled(true);
            configureNotificationListener();
        });
    }

    private void configureNotificationListener() {
        notifications.setOnCheckedChangeListener((button, checked) -> {
            notifications.setEnabled(false);
            repository.updateNotificationPreference(checked, (saved, error) -> {
                if (isFinishing() || isDestroyed()) return;
                notifications.setEnabled(true);
                if (error != null || !Boolean.TRUE.equals(saved)) {
                    notifications.setOnCheckedChangeListener(null);
                    notifications.setChecked(!checked);
                    configureNotificationListener();
                    toast("Could not save notification setting: "
                            + (error == null ? "Please try again" : error));
                }
            });
        });
    }

    private void showChangePasswordDialog() {
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        fields.setPadding(padding, 0, padding, 0);
        EditText current = passwordField("Current password");
        EditText updated = passwordField("New password (at least 8 characters)");
        EditText confirm = passwordField("Confirm new password");
        fields.addView(current);
        fields.addView(updated);
        fields.addView(confirm);

        new AlertDialog.Builder(this)
                .setTitle("Change password")
                .setView(fields)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Update", (dialog, which) ->
                        changePassword(current.getText().toString(),
                                updated.getText().toString(), confirm.getText().toString()))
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
                        .addOnSuccessListener(done -> toast("Password updated successfully"))
                        .addOnFailureListener(error ->
                                toast("Could not update password: " + error.getMessage())))
                .addOnFailureListener(error ->
                        toast("Current password could not be verified: " + error.getMessage()));
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Log out of LifeLink?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out", (dialog, which) -> {
                    repository.signOut((signedOut, error) -> {
                        if (error != null) toast("Signed out, but token cleanup failed: " + error);
                        startActivity(new Intent(this, LoginActivity.class));
                        finishAffinity();
                    });
                })
                .show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
