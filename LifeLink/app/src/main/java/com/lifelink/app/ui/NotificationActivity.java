package com.lifelink.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.FirebaseFirestore;
import com.lifelink.app.R;
import com.lifelink.app.data.Repository;

import java.util.List;

public class NotificationActivity extends AppCompatActivity {
    public static final String EXTRA_REQUEST_ID = "request_id";
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";

    private Repository repository;
    private ListenerRegistration notificationsListener;
    private NotificationAdapter adapter;
    private TextView empty;
    private Button markAll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_notifications);
        setTitle("Notifications");
        repository = Repository.get(this);
        empty = findViewById(R.id.tvNotificationsEmpty);
        markAll = findViewById(R.id.btnMarkAllRead);

        RecyclerView list = findViewById(R.id.rvNotifications);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(this::openNotification);
        list.setAdapter(adapter);
        markAll.setOnClickListener(view -> markAllRead());

        String notificationId = getIntent().getStringExtra(EXTRA_NOTIFICATION_ID);
        if (notificationId != null && !notificationId.isEmpty()) {
            repository.markNotificationRead(notificationId, (saved, error) -> {
                if (error != null) toast("Could not mark notification read: " + error);
            });
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        notificationsListener = repository.listenNotifications((notifications, error) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null) {
                empty.setText("Could not load notifications. Check your connection.");
                empty.setVisibility(View.VISIBLE);
                toast("Could not load notifications: " + error);
                return;
            }

            List<DocumentSnapshot> values = notifications;
            adapter.submit(values);
            empty.setText("You're all caught up.");
            empty.setVisibility(values == null || values.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String notificationId = intent.getStringExtra(EXTRA_NOTIFICATION_ID);
        if (notificationId != null && !notificationId.isEmpty() && repository != null) {
            repository.markNotificationRead(notificationId, (saved, error) -> {
                if (error != null) toast("Could not mark notification read: " + error);
            });
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (notificationsListener != null) {
            notificationsListener.remove();
            notificationsListener = null;
        }
    }

    private void markAllRead() {
        markAll.setEnabled(false);
        repository.markAllNotificationsRead((saved, error) -> {
            markAll.setEnabled(true);
            if (error != null || !Boolean.TRUE.equals(saved)) {
                toast("Could not mark notifications read: "
                        + (error == null ? "Please try again" : error));
            } else {
                toast("All notifications marked as read");
            }
        });
    }

    private void openNotification(DocumentSnapshot notification) {
        String notificationId = notification.getId();
        String requestId = notification.getString("requestId");
        repository.markNotificationRead(notificationId, (saved, error) -> {
            if (error != null) toast("Could not mark notification read: " + error);
        });
        if (requestId == null || requestId.isEmpty()) return;

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;
        FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener(user -> {
                    String role = user.getString("role");
                    Class<?> destination = "donor".equals(role)
                            ? DonorRequestsActivity.class : MyRequestsActivity.class;
                    Intent intent = new Intent(this, destination);
                    intent.putExtra(EXTRA_REQUEST_ID, requestId);
                    startActivity(intent);
                })
                .addOnFailureListener(error ->
                        toast("Could not open this request: " + error.getMessage()));
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
