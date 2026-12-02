package com.lifelink.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.AdapterView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.lifelink.app.R;

import java.util.HashMap;
import java.util.Map;
import com.google.firebase.Timestamp;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        EditText etEmail = findViewById(R.id.etEmail);
        EditText etPassword = findViewById(R.id.etPassword);
        EditText etName = findViewById(R.id.etName);
        EditText etAge = findViewById(R.id.etAge);
        EditText etDistrict = findViewById(R.id.etDistrict);
        EditText etPhone = findViewById(R.id.etPhone);
        EditText etConfirmPassword = findViewById(R.id.etConfirmPassword);
        Spinner spBloodGroup = findViewById(R.id.spBloodGroup);
        Spinner spRole = findViewById(R.id.spRole);
        ArrayAdapter<CharSequence> bloodGroups = ArrayAdapter.createFromResource(
                this, R.array.signup_blood_groups,
                android.R.layout.simple_spinner_item
        );
        bloodGroups.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spBloodGroup.setAdapter(bloodGroups);
        ArrayAdapter<CharSequence> roles = ArrayAdapter.createFromResource(
                this, R.array.account_roles, android.R.layout.simple_spinner_item);
        roles.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spRole.setAdapter(roles);
        spRole.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int visibility = position == 0 ? View.VISIBLE : View.GONE;
                findViewById(R.id.donorFields).setVisibility(visibility);
                etDistrict.setVisibility(visibility);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        findViewById(R.id.tvGoLogin).setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        findViewById(R.id.btnRegister).setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String pass = etPassword.getText().toString();
            String confirm = etConfirmPassword.getText().toString();
            String name = etName.getText().toString().trim();
            String district = etDistrict.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String role = spRole.getSelectedItemPosition() == 0 ? "donor" : "seeker";
            int parsedAge;
            try {
                parsedAge = Integer.parseInt(etAge.getText().toString().trim());
            } catch (NumberFormatException e) {
                parsedAge = 0;
            }
            final int age = parsedAge;
            String bloodGroup = spBloodGroup.getSelectedItemPosition() == 0
                    ? "" : spBloodGroup.getSelectedItem().toString();
            if (name.isEmpty() || phone.isEmpty() || email.isEmpty()
                    || pass.length() < 8 || !pass.equals(confirm)) {
                Toast.makeText(this, "Enter valid details and matching 8+ character passwords",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if ("donor".equals(role) && (district.isEmpty() || age < 18 || age > 75
                    || bloodGroup.isEmpty())) {
                Toast.makeText(this,
                        "Donors must select a blood group, be age 18-75, and enter a district",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Enter a valid email address", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!Util.validPhone(phone)) {
                Toast.makeText(this, "Enter a valid phone number", Toast.LENGTH_SHORT).show();
                return;
            }
            FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, pass)
                    .addOnSuccessListener(r -> {
                        Map<String, Object> userData = new HashMap<>();
                        userData.put("uid", r.getUser().getUid());
                        userData.put("name", name);
                        userData.put("phone", phone);
                        userData.put("email", email);
                        userData.put("role", role);
                        userData.put("isAvailable", false);
                        userData.put("createdAt", Timestamp.now());
                        userData.put("isVerified", false);
                        userData.put("accountStatus", "active");
                        if ("donor".equals(role)) {
                            userData.put("age", age);
                            userData.put("bloodGroup", bloodGroup);
                            userData.put("district", district);
                            userData.put("lastDonated", 0);
                        }
                        FirebaseFirestore.getInstance().collection("users")
                                .document(r.getUser().getUid())
                                .set(userData)
                                .addOnSuccessListener(result -> r.getUser().sendEmailVerification()
                                        .addOnCompleteListener(task -> {
                                            if (!task.isSuccessful()) {
                                                Exception error = task.getException();
                                                Toast.makeText(this,
                                                        "Account created, but verification email failed: "
                                                                + (error == null ? "Unknown error"
                                                                : error.getMessage()),
                                                        Toast.LENGTH_LONG).show();
                                            }
                                            Intent i = new Intent(this, VerifyEmailActivity.class);
                                            i.putExtra(VerifyEmailActivity.EXTRA_ROLE, role);
                                            startActivity(i);
                                            finishAffinity();
                                        }))
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
        });
    }
}
