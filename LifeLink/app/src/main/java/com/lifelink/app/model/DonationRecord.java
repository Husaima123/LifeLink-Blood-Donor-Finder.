package com.lifelink.app.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Date;

public class DonationRecord {
    public String id = "";
    public String requestId = "";
    public String hospital = "";
    public long date = 0L;

    public static DonationRecord from(DocumentSnapshot snapshot) {
        DonationRecord record = new DonationRecord();
        record.id = snapshot.getId();
        record.requestId = value(snapshot.getString("requestId"));
        record.hospital = value(snapshot.getString("hospital"));
        Object rawDate = snapshot.get("date");
        if (rawDate instanceof Timestamp) {
            record.date = ((Timestamp) rawDate).toDate().getTime();
        } else if (rawDate instanceof Date) {
            record.date = ((Date) rawDate).getTime();
        } else if (rawDate instanceof Number) {
            record.date = ((Number) rawDate).longValue();
        }
        return record;
    }

    private static String value(String text) {
        return text == null ? "" : text;
    }
}
