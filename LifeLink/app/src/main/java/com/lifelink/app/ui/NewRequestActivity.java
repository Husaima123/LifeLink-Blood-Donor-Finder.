package com.lifelink.app.ui;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.lifelink.app.R;
import com.lifelink.app.data.Repository;
import com.lifelink.app.model.BloodRequest;

public class NewRequestActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_request);
        setTitle("Submit blood request");

        Repository repo = Repository.get(this);
        EditText etName = findViewById(R.id.etName);
        EditText etHospital = findViewById(R.id.etHospital);
        EditText etCity = findViewById(R.id.etCity);
        EditText etUnits = findViewById(R.id.etUnits);
        EditText etPhone = findViewById(R.id.etPhone);
        EditText etNote = findViewById(R.id.etNote);
        Spinner spGroup = findViewById(R.id.spGroup);
        Spinner spUrgency = findViewById(R.id.spUrgency);
        Button btnSubmit = findViewById(R.id.btnSubmit);

        ArrayAdapter<CharSequence> groups = ArrayAdapter.createFromResource(
                this, R.array.blood_groups, android.R.layout.simple_spinner_item);
        groups.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spGroup.setAdapter(groups);

        ArrayAdapter<CharSequence> urgencyLevels = ArrayAdapter.createFromResource(
                this, R.array.urgency_levels, android.R.layout.simple_spinner_item);
        urgencyLevels.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spUrgency.setAdapter(urgencyLevels);

        com.google.android.material.bottomnavigation.BottomNavigationView navigation =
                findViewById(R.id.seekerBottomNav);
        SeekerNavigation.bind(this, navigation, R.id.seeker_nav_request);

        btnSubmit.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String hospital = etHospital.getText().toString().trim();
            String city = etCity.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            int units;
            try {
                units = Integer.parseInt(etUnits.getText().toString().trim());
            } catch (NumberFormatException e) {
                units = 0;
            }

            if (name.length() < 2 || name.length() > 60) {
                etName.setError("Enter a name between 2 and 60 characters");
                return;
            }
            if (hospital.length() < 2 || hospital.length() > 100) {
                etHospital.setError("Enter a hospital name between 2 and 100 characters");
                return;
            }
            if (city.isEmpty() || city.length() > 60) {
                etCity.setError("Enter a district between 1 and 60 characters");
                return;
            }
            if (units < 1 || units > 10) { toast("Units must be 1-10"); return; }
            if (!Util.validPhone(phone)) { toast("Phone: 7-15 digits, optional leading +"); return; }
            if (etNote.getText().toString().trim().length() > 300) {
                etNote.setError("Keep the note under 300 characters");
                return;
            }

            BloodRequest r = new BloodRequest();
            r.requesterName = name;
            r.bloodGroup = spGroup.getSelectedItem().toString();
            r.hospital = hospital;
            r.city = city;
            r.units = units;
            r.phone = phone;
            r.note = etNote.getText().toString().trim();
            r.urgency = spUrgency.getSelectedItem().toString();

            btnSubmit.setEnabled(false);
            btnSubmit.setText("Posting request...");
            repo.createRequest(r, (ok, err) -> {
                if (ok != null) {
                    if (err != null) {
                        toast(err);
                    } else {
                        toast("Request posted. We'll notify eligible donors if there is a match.");
                    }
                    finish();
                    return;
                }
                btnSubmit.setEnabled(true);
                btnSubmit.setText("Post blood request");
                toast("Could not post request: "
                        + (err == null ? "Please try again" : err));
            });
        });
    }

    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
