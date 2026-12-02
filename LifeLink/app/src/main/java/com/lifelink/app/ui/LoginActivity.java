package com.lifelink.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.lifelink.app.R;
import com.lifelink.app.notifications.FcmTokenManager;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);

        findViewById(R.id.btnLogin).setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String pass = etPassword.getText().toString();
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() || pass.isEmpty()) {
                Toast.makeText(this, "Enter a valid email and password", Toast.LENGTH_SHORT).show();
                return;
            }
            FirebaseAuth.getInstance().signInWithEmailAndPassword(email, pass)
                    .addOnSuccessListener(r -> openRoleDashboard())
                    .addOnFailureListener(e ->
                            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
        });

        findViewById(R.id.btnGoRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        findViewById(R.id.tvForgotPassword).setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            openRoleDashboard();
        }
    }

    private void openRoleDashboard() {
        String uid = FirebaseAuth.getInstance().getUid();
        com.google.firebase.auth.FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (uid == null || user == null) {
            Toast.makeText(this, "Please sign in again", Toast.LENGTH_LONG).show();
            return;
        }
        FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener(snapshot -> {
                    String role = snapshot.getString("role");
                    if (role != null) role = role.trim();
                    if (!snapshot.exists() || !isSupportedRole(role)) {
                        showRoleSetupDialog(uid, user);
                        return;
                    }
                    if ("suspended".equals(snapshot.getString("accountStatus"))) {
                        Toast.makeText(this, "This account has been suspended.",
                                Toast.LENGTH_LONG).show();
                        FirebaseAuth.getInstance().signOut();
                        return;
                    }
                    openForRole(user, role);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Could not verify your account: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                    FirebaseAuth.getInstance().signOut();
                });
    }

    private boolean isSupportedRole(String role) {
        return "admin".equals(role) || "seeker".equals(role) || "donor".equals(role);
    }

    private void showRoleSetupDialog(String uid, FirebaseUser user) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Finish setting up your account")
                .setMessage("This account has no LifeLink role yet. Choose Donor or Seeker to continue.")
                .setItems(new String[]{"Donor", "Seeker"}, (dialog, which) ->
                        saveMissingRole(uid, user, which == 0 ? "donor" : "seeker"))
                .setNegativeButton("Cancel", (dialog, which) -> FirebaseAuth.getInstance().signOut())
                .setCancelable(false)
                .show();
    }

    private void saveMissingRole(String uid, FirebaseUser user, String role) {
        Map<String, Object> roleData = new HashMap<>();
        roleData.put("role", role);
        if (user.getEmail() != null) roleData.put("email", user.getEmail());

        FirebaseFirestore.getInstance().collection("users").document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        snapshot.getReference().update("role", role)
                                .addOnSuccessListener(result -> openForRole(user, role))
                                .addOnFailureListener(e -> Toast.makeText(this,
                                        "Could not save your role: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show());
                        return;
                    }

                    roleData.put("uid", uid);
                    roleData.put("isAvailable", false);
                    roleData.put("isVerified", user.isEmailVerified());
                    roleData.put("accountStatus", "active");
                    roleData.put("createdAt", com.google.firebase.Timestamp.now());
                    FirebaseFirestore.getInstance().collection("users").document(uid)
                            .set(roleData, SetOptions.merge())
                            .addOnSuccessListener(result -> openForRole(user, role))
                            .addOnFailureListener(e -> Toast.makeText(this,
                                    "Could not finish account setup: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not check your account: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }

    private void openForRole(FirebaseUser user, String role) {
        if (user.isEmailVerified()) FcmTokenManager.syncCurrentUser(this);
        Intent intent;
        if (!user.isEmailVerified()) {
            intent = new Intent(this, VerifyEmailActivity.class);
            intent.putExtra(VerifyEmailActivity.EXTRA_ROLE, role);
        } else if ("admin".equals(role)) {
            intent = new Intent(this, AdminDashboardActivity.class);
        } else if ("seeker".equals(role)) {
            intent = new Intent(this, MainActivity.class);
        } else {
            intent = new Intent(this, DonorHomeActivity.class);
        }
        startActivity(intent);
        finish();
    }
}
