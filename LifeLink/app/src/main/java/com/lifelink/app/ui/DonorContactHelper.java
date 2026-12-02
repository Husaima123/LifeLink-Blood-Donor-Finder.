package com.lifelink.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.lifelink.app.data.Repository;

import java.util.Locale;

final class DonorContactHelper {
    private DonorContactHelper() { }

    static void call(AppCompatActivity activity, Repository repository,
                     String donorUid, String donorName) {
        contact(activity, repository, donorUid, donorName, false);
    }

    static void message(AppCompatActivity activity, Repository repository,
                        String donorUid, String donorName) {
        contact(activity, repository, donorUid, donorName, true);
    }

    private static void contact(AppCompatActivity activity, Repository repository,
                                String donorUid, String donorName, boolean message) {
        repository.fetchPhone(donorUid, (phone, error) -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (error != null || phone == null || phone.isEmpty()) {
                if (error != null && !error.toLowerCase(Locale.ROOT).contains("permission")) {
                    Toast.makeText(activity, "Could not load donor contact: " + error,
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(activity, donorName
                            + " has chosen to keep their number private.", Toast.LENGTH_LONG).show();
                }
                return;
            }
            Uri number = Uri.fromParts(message ? "smsto" : "tel", phone, null);
            Intent intent = new Intent(message ? Intent.ACTION_SENDTO : Intent.ACTION_DIAL, number);
            if (intent.resolveActivity(activity.getPackageManager()) == null) {
                Toast.makeText(activity, message ? "No messaging app is available"
                        : "No phone app is available", Toast.LENGTH_SHORT).show();
                return;
            }
            activity.startActivity(intent);
        });
    }
}
