package com.lifelink.app.ui;

import android.content.Intent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.lifelink.app.data.Repository;

import java.util.List;

final class NotificationEntryPoint {
    private NotificationEntryPoint() { }

    static ListenerRegistration bind(AppCompatActivity activity, Repository repository,
                                    View button, TextView badge) {
        button.setOnClickListener(view ->
                activity.startActivity(new Intent(activity, NotificationActivity.class)));
        return repository.listenNotifications((notifications, error) -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (error != null) {
                Toast.makeText(activity, "Could not load notification count: " + error,
                        Toast.LENGTH_LONG).show();
                return;
            }
            int unread = 0;
            if (notifications != null) {
                for (DocumentSnapshot notification : notifications) {
                    if (!Boolean.TRUE.equals(notification.getBoolean("read"))) unread++;
                }
            }
            badge.setVisibility(unread == 0 ? View.GONE : View.VISIBLE);
            badge.setText(unread > 99 ? "99+" : String.valueOf(unread));
        });
    }
}
