package com.lifelink.app.ui;

import android.text.format.DateUtils;

import java.text.DateFormat;
import java.util.Date;

public final class Util {
    private Util() { }

    /** Days between whole-blood donations (adjust to your local guideline). */
    public static final long ELIGIBLE_DAYS = 90;

    public static String date(long ms) {
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(ms));
    }

    public static boolean eligible(long lastDonation) {
        return lastDonation == 0
                || System.currentTimeMillis() - lastDonation >= ELIGIBLE_DAYS * 86_400_000L;
    }

    public static long nextEligibleAt(long lastDonation) {
        return lastDonation <= 0 ? 0 : lastDonation + ELIGIBLE_DAYS * 86_400_000L;
    }

    public static boolean validPhone(String p) {
        return p != null && p.matches("\\+?[0-9]{7,15}");
    }

    public static CharSequence ago(long ms) {
        return DateUtils.getRelativeTimeSpanString(ms, System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS);
    }
}
