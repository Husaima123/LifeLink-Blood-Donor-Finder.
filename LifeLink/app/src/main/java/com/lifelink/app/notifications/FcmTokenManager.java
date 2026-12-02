package com.lifelink.app.notifications;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.HashMap;
import java.util.Map;

public final class FcmTokenManager {
    private static final String TAG = "LifeLinkMessaging";
    private static final String PREFS = "lifelink_messaging";
    private static final String TOKEN_KEY = "pending_token";
    private static final int POST_NOTIFICATIONS_REQUEST = 1401;

    private FcmTokenManager() { }

    public static void requestNotificationPermission(Activity activity) {
        if (Build.VERSION.SDK_INT >= 33
                && activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
                && !activity.getPreferences(Context.MODE_PRIVATE)
                    .getBoolean("notification_permission_requested", false)) {
            activity.getPreferences(Context.MODE_PRIVATE).edit()
                    .putBoolean("notification_permission_requested", true).apply();
            ActivityCompat.requestPermissions(activity,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    POST_NOTIFICATIONS_REQUEST);
        }
    }

    public static void syncCurrentUser(Context context) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;
        String pendingToken = preferences(context).getString(TOKEN_KEY, null);
        if (pendingToken != null) saveToken(context, uid, pendingToken);
        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> saveToken(context, uid, token))
                .addOnFailureListener(error ->
                        Log.e(TAG, "Could not retrieve FCM token", error));
    }

    public static void onNewToken(Context context, String token) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            preferences(context).edit().putString(TOKEN_KEY, token).apply();
            return;
        }
        saveToken(context, uid, token);
    }

    private static void saveToken(Context context, String uid, String token) {
        Map<String, Object> values = new HashMap<>();
        values.put("token", token);
        values.put("platform", "android");
        values.put("updatedAt", FieldValue.serverTimestamp());
        FirebaseFirestore.getInstance().collection("users").document(uid)
                .collection("fcmTokens").document(token)
                .set(values)
                .addOnSuccessListener(result -> preferences(context).edit()
                        .remove(TOKEN_KEY).apply())
                .addOnFailureListener(error ->
                        Log.e(TAG, "Could not register FCM token", error));
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
