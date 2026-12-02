package com.lifelink.app.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.Timestamp;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Room entity + Firestore document: donors/{uid} */
@Entity(tableName = "donors")
public class Donor {
    @PrimaryKey @NonNull public String id = "";
    public String name = "";
    public String bloodGroup = "";
    public String city = "";
    public String cityLower = "";
    public boolean available = true;
    public boolean showPhone = false;
    public long lastDonation = 0L; // epoch millis, 0 = never
    @Ignore public int age;
    @Ignore public boolean isVerified;
    @Ignore public int totalDonations;
    @Ignore public boolean profileExists;
    @Ignore public long updatedAt;

    /** Not stored in Room; loaded from donors/{uid}/private/contact */
    @Ignore public String phone = "";

    public Donor() { }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("uid", id);
        m.put("name", name);
        m.put("bloodGroup", bloodGroup);
        m.put("age", age);
        m.put("district", city);
        m.put("city", city);
        m.put("cityLower", city.toLowerCase(Locale.ROOT));
        m.put("isAvailable", available);
        m.put("available", available);
        m.put("isVerified", isVerified);
        m.put("showPhone", showPhone);
        m.put("lastDonation", lastDonation <= 0 ? null : lastDonation);
        m.put("totalDonations", Math.max(0, totalDonations));
        return m;
    }

    public static Donor from(DocumentSnapshot d) {
        Donor x = new Donor();
        x.id = d.getId();
        x.profileExists = true;
        x.name = s(d.getString("name"));
        x.bloodGroup = s(d.getString("bloodGroup"));
        Long age = d.getLong("age");
        x.age = age == null ? 0 : age.intValue();
        x.city = s(d.getString("district"));
        if (x.city.isEmpty()) x.city = s(d.getString("city"));
        x.cityLower = s(d.getString("cityLower"));
        if (x.cityLower.isEmpty()) x.cityLower = x.city.toLowerCase(Locale.ROOT);
        Boolean a = d.getBoolean("isAvailable");
        if (a == null) a = d.getBoolean("available");
        x.available = a == null || a;
        Boolean sp = d.getBoolean("showPhone");
        x.showPhone = sp != null && sp;
        Boolean verified = d.getBoolean("isVerified");
        x.isVerified = verified != null && verified;
        Long donationCount = d.getLong("totalDonations");
        x.totalDonations = donationCount == null ? 0 : donationCount.intValue();
        Object rawLastDonation = d.get("lastDonation");
        if (rawLastDonation instanceof Number) {
            x.lastDonation = ((Number) rawLastDonation).longValue();
        } else if (rawLastDonation instanceof Timestamp) {
            x.lastDonation = ((Timestamp) rawLastDonation).toDate().getTime();
        }
        Timestamp updatedAt = d.getTimestamp("updatedAt");
        x.updatedAt = updatedAt == null ? 0L : updatedAt.toDate().getTime();
        return x;
    }

    private static String s(String v) { return v == null ? "" : v; }
}
