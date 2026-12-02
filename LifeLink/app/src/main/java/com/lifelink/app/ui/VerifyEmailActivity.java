package com.lifelink.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.lifelink.app.R;

public class VerifyEmailActivity extends AppCompatActivity {
    public static final String EXTRA_ROLE = "role";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verify_email);
        setTitle("Verify account");

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        findViewById(R.id.btnResendVerification).setOnClickListener(v -> {
            if (user == null) {
                returnToLogin();
                return;
            }
            user.sendEmailVerification()
                    .addOnSuccessListener(r ->
                            Toast.makeText(this, "Verification email sent", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Could not send verification email: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show());
        });
        findViewById(R.id.btnCheckVerified).setOnClickListener(v -> {
            if (user == null) {
                returnToLogin();
                return;
            }
            user.reload().addOnSuccessListener(r -> {
                if (!user.isEmailVerified()) {
                    Toast.makeText(this, "Email is not verified yet", Toast.LENGTH_LONG).show();
                    return;
                }
                FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                        .addOnSuccessListener(snapshot -> {
                            String role = snapshot.getString("role");
                            if (role != null) role = role.trim();
                            Intent intent;
                            if ("admin".equals(role)) {
                                intent = new Intent(this, AdminDashboardActivity.class);
                            } else if ("seeker".equals(role)) {
                                intent = new Intent(this, MainActivity.class);
                            } else if ("donor".equals(role)) {
                                intent = new Intent(this, ProfileActivity.class);
                                intent.putExtra(ProfileActivity.EXTRA_FIRST_TIME, true);
                            } else {
                                Toast.makeText(this, "Your account role could not be verified",
                                        Toast.LENGTH_LONG).show();
                                FirebaseAuth.getInstance().signOut();
                                returnToLogin();
                                return;
                            }
                            FirebaseFirestore.getInstance().collection("users").document(user.getUid())
                                    .update("isVerified", true)
                                    .addOnCompleteListener(updateTask -> {
                                        if (!updateTask.isSuccessful()) {
                                            Exception error = updateTask.getException();
                                            Toast.makeText(this, "Could not update verification status: "
                                                            + (error == null ? "Unknown error"
                                                            : error.getMessage()),
                                                    Toast.LENGTH_LONG).show();
                                        }
                                        startActivity(intent);
                                        finishAffinity();
                                    });
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "Could not check your account: " + e.getMessage(),
                                        Toast.LENGTH_LONG).show());
            }).addOnFailureListener(e ->
                    Toast.makeText(this, "Could not refresh verification status: " + e.getMessage(),
                            Toast.LENGTH_LONG).show());
        });
    }

    private void returnToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finishAffinity();
    }
}
