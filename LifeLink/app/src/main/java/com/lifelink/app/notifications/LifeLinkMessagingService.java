package com.lifelink.app.notifications;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.lifelink.app.R;
import com.lifelink.app.ui.NotificationActivity;

public class LifeLinkMessagingService extends FirebaseMessagingService {
    private static final String CHANNEL_ID = "lifelink_notifications";

    @Override
    public void onNewToken(String token) {
        FcmTokenManager.onNewToken(getApplicationContext(), token);
    }

    @Override
    public void onMessageReceived(RemoteMessage message) {
        String title = message.getData().get("title");
        String body = message.getData().get("body");
        if (title == null || title.trim().isEmpty()
                || body == null || body.trim().isEmpty()) return;

        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return;

        createNotificationChannel();
        Intent intent = new Intent(this, NotificationActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        String notificationId = message.getData().get("notificationId");
        if (notificationId != null && !notificationId.isEmpty()) {
            intent.putExtra(NotificationActivity.EXTRA_NOTIFICATION_ID, notificationId);
        }
        String requestId = message.getData().get("requestId");
        if (requestId != null && !requestId.isEmpty()) {
            intent.putExtra(NotificationActivity.EXTRA_REQUEST_ID, requestId);
        }
        int systemNotificationId = notificationId == null
                ? (int) System.currentTimeMillis()
                : notificationId.hashCode();
        PendingIntent pendingIntent = PendingIntent.getActivity(this, systemNotificationId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);
        NotificationManagerCompat.from(this).notify(systemNotificationId, notification.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    "LifeLink notifications", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Blood requests, donor responses, and reminders");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }
}
