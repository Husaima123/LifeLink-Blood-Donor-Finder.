package com.lifelink.app.ui;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.lifelink.app.R;

public class ForgotPasswordActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);
        setTitle("Forgot password");

        EditText email = findViewById(R.id.etResetEmail);
        findViewById(R.id.btnSendReset).setOnClickListener(v -> {
            String value = email.getText().toString().trim();
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(value).matches()) {
                Toast.makeText(this, "Enter a valid email address", Toast.LENGTH_SHORT).show();
                return;
            }
            FirebaseAuth.getInstance().sendPasswordResetEmail(value)
                    .addOnSuccessListener(r -> {
                        Toast.makeText(this, "Password reset link sent", Toast.LENGTH_LONG).show();
                        finish();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
        });
    }
}
