package com.lifelink.app.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

final class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.Holder> {
    interface Listener {
        void onOpen(DocumentSnapshot notification);
    }

    private final Listener listener;
    private final List<DocumentSnapshot> notifications = new ArrayList<>();

    NotificationAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<DocumentSnapshot> documents) {
        notifications.clear();
        if (documents != null) notifications.addAll(documents);
        Collections.sort(notifications, Comparator.comparingLong(
                NotificationAdapter::createdAt).reversed());
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int padding = dp(parent, 14);
        LinearLayout content = new LinearLayout(parent.getContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(padding, padding, padding, padding);

        TextView heading = new TextView(parent.getContext());
        heading.setTextColor(Color.rgb(32, 32, 32));
        heading.setTextSize(16);
        content.addView(heading);

        TextView body = new TextView(parent.getContext());
        body.setTextColor(Color.rgb(90, 90, 90));
        body.setTextSize(14);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = dp(parent, 6);
        content.addView(body, bodyParams);

        TextView date = new TextView(parent.getContext());
        date.setTextColor(Color.rgb(120, 120, 120));
        date.setTextSize(12);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dateParams.topMargin = dp(parent, 8);
        content.addView(date, dateParams);

        com.google.android.material.card.MaterialCardView card =
                new com.google.android.material.card.MaterialCardView(parent.getContext());
        card.setRadius(dp(parent, 12));
        card.setCardElevation(dp(parent, 1));
        card.setUseCompatPadding(true);
        card.addView(content);
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(parent, 8);
        card.setLayoutParams(params);
        return new Holder(card, heading, body, date);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        DocumentSnapshot notification = notifications.get(position);
        boolean unread = !Boolean.TRUE.equals(notification.getBoolean("read"));
        String title = notification.getString("title");
        String body = notification.getString("body");
        holder.heading.setText((unread ? "\u2022  " : "")
                + (title == null ? "LifeLink update" : title));
        holder.heading.setTypeface(null, unread ? Typeface.BOLD : Typeface.NORMAL);
        holder.body.setText(body == null ? "" : body);
        Timestamp timestamp = notification.getTimestamp("createdAt");
        holder.date.setText(timestamp == null ? "" : DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM, DateFormat.SHORT).format(timestamp.toDate()));
        holder.card.setCardBackgroundColor(unread
                ? Color.rgb(255, 247, 247) : Color.WHITE);
        holder.card.setOnClickListener(view -> listener.onOpen(notification));
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    private static long createdAt(DocumentSnapshot snapshot) {
        Timestamp timestamp = snapshot.getTimestamp("createdAt");
        return timestamp == null ? 0L : timestamp.toDate().getTime();
    }

    private static int dp(View view, int value) {
        return (int) (value * view.getResources().getDisplayMetrics().density + 0.5f);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final com.google.android.material.card.MaterialCardView card;
        final TextView heading;
        final TextView body;
        final TextView date;

        Holder(com.google.android.material.card.MaterialCardView card, TextView heading,
               TextView body, TextView date) {
            super(card);
            this.card = card;
            this.heading = heading;
            this.body = body;
            this.date = date;
        }
    }
}
