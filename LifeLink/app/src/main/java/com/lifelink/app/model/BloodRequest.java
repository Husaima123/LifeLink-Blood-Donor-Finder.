package com.lifelink.app.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Room entity + Firestore document: bloodRequests/{id} */
@Entity(tableName = "requests")
public class BloodRequest {
    public static final long URGENT_WINDOW_MILLIS = 24L * 60L * 60L * 1000L;

    @PrimaryKey @NonNull public String id = "";
    public String requesterId = "";
    @Ignore public String seekerUid = "";
    public String requesterName = "";
    public String bloodGroup = "";
    public String city = "";
    public String cityLower = "";
    public String hospital = "";
    public int units = 1;
    public String phone = "";
    public String note = "";
    public String status = "open";
    public String urgency = "Normal";
    public long createdAt = 0L;

    public boolean isUrgent() {
        if (!urgency.isEmpty()) {
            return "open".equals(status) && !"Normal".equalsIgnoreCase(urgency);
        }
        long age = System.currentTimeMillis() - createdAt;
        return "open".equals(status) && age >= 0 && age <= URGENT_WINDOW_MILLIS;
    }

    public String displayUrgency() {
        return urgency.isEmpty() ? (isUrgent() ? "Urgent" : "Normal") : urgency;
    }

    public BloodRequest() { }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("requesterId", requesterId);
        m.put("seekerUid", seekerUid.isEmpty() ? requesterId : seekerUid);
        m.put("requesterName", requesterName);
        m.put("bloodGroup", bloodGroup);
        m.put("city", city);
        m.put("cityLower", city.toLowerCase(Locale.ROOT));
        m.put("hospital", hospital);
        m.put("units", units);
        m.put("phone", phone);
        if (note != null && !note.isEmpty()) m.put("note", note);
        m.put("urgency", urgency);
        m.put("status", "open");
        m.put("createdAt", FieldValue.serverTimestamp());
        return m;
    }

    public static BloodRequest from(DocumentSnapshot d) {
        BloodRequest x = new BloodRequest();
        x.id = d.getId();
        x.requesterId = s(d.getString("requesterId"));
        x.seekerUid = s(d.getString("seekerUid"));
        if (x.requesterId.isEmpty()) x.requesterId = x.seekerUid;
        if (x.seekerUid.isEmpty()) x.seekerUid = x.requesterId;
        x.requesterName = s(d.getString("requesterName"));
        x.bloodGroup = s(d.getString("bloodGroup"));
        x.city = s(d.getString("city"));
        x.cityLower = s(d.getString("cityLower"));
        x.hospital = s(d.getString("hospital"));
        Long u = d.getLong("units");
        x.units = u == null ? 1 : u.intValue();
        x.phone = s(d.getString("phone"));
        x.note = s(d.getString("note"));
        x.status = s(d.getString("status")).toLowerCase(Locale.ROOT);
        x.urgency = s(d.getString("urgency"));
        Timestamp t = d.getTimestamp("createdAt",
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        x.createdAt = t == null ? System.currentTimeMillis() : t.toDate().getTime();
        return x;
    }

    private static String s(String v) { return v == null ? "" : v; }
}
